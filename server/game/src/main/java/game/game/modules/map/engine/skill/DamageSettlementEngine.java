package game.game.modules.map.engine.skill;

import game.common.modules.combat.config.DamageType;
import game.common.modules.combat.config.NumericType;
import game.game.modules.map.engine.MapDummyEntity;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapMonsterEntity;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapSummonEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.game.modules.map.engine.buff.BuffRemoveReason;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.event.CombatEvent;
import game.game.modules.map.engine.event.CombatEventType;
import game.game.modules.map.engine.module.MapModTraining;
import game.proto.MapEntityType;
import game.proto.SkillHitEffect;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/*
 功能：统一伤害与治疗结算管线（无敌拦截 → 命中闪避 → 护甲穿透 → 增减伤/浮动 → 暴击 → 护盾吸收与破盾 → 致死拦截 → 扣血/吸血/反伤 → 战斗事件与死亡）。
 */
public final class DamageSettlementEngine {
    /*
     功能：执行统一伤害结算并写入击杀/仇恨/反伤/吸血与同步事件钩子。
     */
    public SkillHitEffect settleDamage(
            EffectContext ctx,
            MapEntityBase attacker,
            MapEntityBase defender,
            DamageType damageType,
            int rawBaseDamage,
            int bonusCrit,
            int ignoreArmorPct,
            int extraLifestealPct,
            boolean isReflect,
            boolean canDodge,
            boolean canCrit
    ) {
        if (defender == null || defender.isDead() || attacker == null) {
            return null;
        }
        MapWorldEngine scene = ctx.getScene();
        long nowMillis = ctx.getNowMillis();
        int sourceEntityId = attacker.getEntityId();

        // 1. 无敌状态拦截一切伤害
        if (defender.getNumeric().hasState(NumericType.STATE_INVINCIBLE)) {
            return SkillHitEffect.newBuilder()
                    .setTargetEntityId(defender.getEntityId())
                    .setValue(0)
                    .setIsHeal(false)
                    .setHpAfter(defender.getHp())
                    .setKilled(false)
                    .setIsImmune(true)
                    .setIsReflect(isReflect)
                    .setDamageType(damageType.getCode())
                    .setSourceEntityId(sourceEntityId)
                    .build();
        }

        // 2. 命中与闪避判定（真伤、眩晕目标与测试木桩不可闪避）
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (canDodge && damageType != DamageType.TRUE && !defender.isStunned()
                && defender.getType() != MapEntityType.EntityDummy) {
            int hitRate = attacker.getNumeric().getFinal(NumericType.HIT_RATE);
            int dodgeRate = defender.getNumeric().getFinal(NumericType.DODGE_RATE);
            int hitChance = Math.max(100, Math.min(1000, hitRate - Math.min(dodgeRate, 600)));
            if (random.nextInt(1000) >= hitChance) {
                return SkillHitEffect.newBuilder()
                        .setTargetEntityId(defender.getEntityId())
                        .setValue(0)
                        .setIsHeal(false)
                        .setHpAfter(defender.getHp())
                        .setKilled(false)
                        .setIsDodge(true)
                        .setIsReflect(isReflect)
                        .setDamageType(damageType.getCode())
                        .setSourceEntityId(sourceEntityId)
                        .build();
            }
        }

        // 3. 攻防与穿透平滑减伤曲线：max(0.15, 1 - effArmor / (effArmor + 100))
        double armorFactor = 1.0;
        if (damageType != DamageType.TRUE) {
            int armor = damageType == DamageType.MAGIC
                    ? defender.getNumeric().getFinal(NumericType.ARMOR_M)
                    : defender.getNumeric().getFinal(NumericType.ARMOR_P);
            int totalPen = Math.max(0, Math.min(1000,
                    ignoreArmorPct + attacker.getNumeric().getFinal(NumericType.ARMOR_PEN_PCT)));
            double effArmor = Math.max(0.0, armor * (1000.0 - totalPen) / 1000.0);
            armorFactor = Math.max(0.15, 1.0 - effArmor / (effArmor + 100.0));
        }

        // 4. 增减伤、链式衰减、±8% 伤害浮动与暴击倍率
        int incPct = attacker.getNumeric().getRawFinal(NumericType.DMG_INC_PCT);
        int redPct = defender.getNumeric().getRawFinal(NumericType.DMG_RED_PCT);
        double dmgMod = isReflect ? 1.0 : Math.max(0.10, (1000.0 + incPct - redPct) / 1000.0);
        double variance = isReflect ? 1.0 : (0.92 + random.nextDouble() * 0.16);
        double chainFactor = ctx.getDamageMultiplierPermille() / 1000.0;

        boolean isCrit = false;
        double critMult = 1.0;
        if (canCrit && !isReflect) {
            int critRate = Math.max(0, Math.min(1000, attacker.getNumeric().getFinal(NumericType.CRIT_RATE) + bonusCrit));
            isCrit = critRate >= 1000 || (critRate > 0 && random.nextInt(1000) < critRate);
            if (isCrit) {
                critMult = (1000.0 + attacker.getNumeric().getFinal(NumericType.CRIT_DAMAGE)) / 1000.0;
            }
        }

        int finalDamage = Math.max(1, (int) Math.round(
                rawBaseDamage * armorFactor * dmgMod * variance * chainFactor * critMult
        ));

        // 5. 护盾优先吸收，耗尽的护盾立即以 SHIELD_BROKEN 移除并触发破碎效果
        List<Integer> brokenShieldBuffIds = new ArrayList<>();
        int absorbed = defender.getBuffs().absorbDamage(finalDamage, brokenShieldBuffIds);
        int hpDamage = Math.max(0, finalDamage - absorbed);
        for (int brokenInstId : brokenShieldBuffIds) {
            defender.getBuffs().removeBuffByInstanceId(
                    scene, brokenInstId, BuffRemoveReason.SHIELD_BROKEN, nowMillis, ctx.getChainDepth(), ctx.getOutHits()
            );
        }

        // 6. 致死前钩子（ON_BEFORE_FATAL，不屈意志等被动可拦截致死并保留 1 点生命）
        int beforeHp = defender.getHp();
        if (hpDamage >= beforeHp && beforeHp > 0
                && defender.getType() != MapEntityType.EntityDummy
                && ctx.getChainDepth() < EffectContext.MAX_CHAIN_DEPTH) {
            CombatEvent fatalEvent = new CombatEvent(
                    CombatEventType.ON_BEFORE_FATAL, attacker, defender, ctx.getSkillId(),
                    hpDamage, isCrit, isReflect, ctx.getChainDepth(), nowMillis, ctx.getOutHits()
            );
            scene.getEventBus().dispatch(defender.getEntityId(), fatalEvent);
            if (fatalEvent.isFatalPrevented()) {
                hpDamage = Math.max(0, beforeHp - 1);
            }
        }

        // 7. 实际扣血（测试木桩最低保留 1 血以便连续测斩杀，非木桩归零判定击杀）
        boolean killed = false;
        if (defender instanceof MapDummyEntity) {
            defender.setHp(Math.max(1, beforeHp - hpDamage));
        } else {
            defender.setHp(Math.max(0, beforeHp - hpDamage));
            killed = beforeHp > 0 && defender.getHp() == 0;
        }

        // 8. 结算攻击者吸血回复（受重伤 HEAL_RECV_PCT 影响，反伤不可吸血）
        int lifesteal = 0;
        if (!isReflect && hpDamage > 0 && !attacker.isDead()) {
            int totalLifestealPct = extraLifestealPct + attacker.getNumeric().getFinal(NumericType.LIFESTEAL_PCT);
            if (totalLifestealPct > 0) {
                int rawSteal = Math.max(1, (hpDamage * totalLifestealPct) / 1000);
                int recvMod = Math.max(0, 1000 + attacker.getNumeric().getRawFinal(NumericType.HEAL_RECV_PCT));
                int healVal = (rawSteal * recvMod) / 1000;
                if (healVal > 0) {
                    int prev = attacker.getHp();
                    attacker.setHp(prev + healVal);
                    lifesteal = attacker.getHp() - prev;
                    if (lifesteal > 0) {
                        scene.getModAoi().broadcastEntityStat(attacker);
                    }
                }
            }
        }

        // 9. 反伤结算（受 chainDepth 上限与 isReflect 标记双重保护，绝不死循环）
        if (!isReflect && finalDamage > 0 && !attacker.isDead()
                && ctx.getChainDepth() < EffectContext.MAX_CHAIN_DEPTH) {
            int reflectPct = defender.getNumeric().getFinal(NumericType.REFLECT_PCT);
            if (reflectPct > 0) {
                int reflectDmg = Math.max(1, (finalDamage * reflectPct) / 1000);
                SkillHitEffect reflectHit = settleDamage(
                        ctx.nextChain(defender, attacker, 0),
                        defender, attacker, DamageType.TRUE, reflectDmg,
                        0, 0, 0, true, false, false
                );
                if (reflectHit != null) {
                    ctx.getOutHits().add(reflectHit);
                }
            }
        }

        // 10. 发布同步战斗事件（ON_HIT / ON_CRIT / ON_DAMAGED / ON_KILL）
        if (!isReflect && ctx.getChainDepth() < EffectContext.MAX_CHAIN_DEPTH) {
            scene.getEventBus().dispatch(attacker.getEntityId(), new CombatEvent(
                    CombatEventType.ON_HIT, attacker, defender, ctx.getSkillId(),
                    finalDamage, isCrit, false, ctx.getChainDepth(), nowMillis, ctx.getOutHits()
            ));
            if (isCrit) {
                scene.getEventBus().dispatch(attacker.getEntityId(), new CombatEvent(
                        CombatEventType.ON_CRIT, attacker, defender, ctx.getSkillId(),
                        finalDamage, true, false, ctx.getChainDepth(), nowMillis, ctx.getOutHits()
                ));
            }
            if (finalDamage > 0) {
                scene.getEventBus().dispatch(defender.getEntityId(), new CombatEvent(
                        CombatEventType.ON_DAMAGED, attacker, defender, ctx.getSkillId(),
                        finalDamage, isCrit, false, ctx.getChainDepth(), nowMillis, ctx.getOutHits()
                ));
            }
            if (killed) {
                scene.getEventBus().dispatch(attacker.getEntityId(), new CombatEvent(
                        CombatEventType.ON_KILL, attacker, defender, ctx.getSkillId(),
                        finalDamage, isCrit, false, ctx.getChainDepth(), nowMillis, ctx.getOutHits()
                ));
            }
        }

        // 11. 仇恨/Boss 伤害榜/木桩 DPS/血量广播与死亡收口
        MapPlayerEntity creditPlayer = resolveCreditPlayer(scene, attacker);
        if (creditPlayer != null && defender != creditPlayer) {
            creditPlayer.setLastAttackTargetEntityId(defender.getEntityId());
        }
        if (defender instanceof MapMonsterEntity monster) {
            if (creditPlayer != null) {
                monster.recordBossDamage(creditPlayer, finalDamage);
            }
            if (!killed && monster.getTargetEntityId() == 0) {
                monster.setTargetEntityId(attacker.getEntityId());
                monster.setAiState(MapMonsterEntity.AiState.ATTACK);
                monster.setNextActionMillis(nowMillis + 600L);
            }
            if (killed) {
                monster.getBuffs().onOwnerDeath(scene, nowMillis);
                scene.getModMonster().handleMonsterDeath(monster, creditPlayer != null ? creditPlayer : attacker, nowMillis);
            } else {
                scene.getModAoi().broadcastEntityStat(monster);
            }
        } else if (defender instanceof MapDummyEntity dummy) {
            dummy.markDamaged(nowMillis);
            scene.getModAoi().broadcastEntityStat(dummy);
            MapModTraining training = scene.getModule(MapModTraining.class);
            if (training != null && creditPlayer != null) {
                training.recordDummyDamage(creditPlayer, dummy, finalDamage, nowMillis);
            }
        } else if (defender instanceof MapPlayerEntity victim) {
            scene.getModAoi().broadcastEntityStat(victim);
            if (killed) {
                scene.getModCombat().handlePlayerDeath(victim, attacker, nowMillis);
            }
        } else if (defender instanceof MapSummonEntity summon) {
            scene.getModAoi().broadcastEntityStat(summon);
            if (killed) {
                scene.getModCombat().handleSummonDeath(summon, nowMillis);
            }
        }

        return SkillHitEffect.newBuilder()
                .setTargetEntityId(defender.getEntityId())
                .setValue(hpDamage)
                .setIsHeal(false)
                .setHpAfter(defender.getHp())
                .setKilled(killed)
                .setIsCrit(isCrit)
                .setIsDodge(false)
                .setLifesteal(lifesteal)
                .setAbsorbed(absorbed)
                .setIsImmune(false)
                .setIsReflect(isReflect)
                .setDamageType(damageType.getCode())
                .setSourceEntityId(sourceEntityId)
                .build();
    }

    /*
     功能：执行统一治疗结算（综合施法者 HEAL_INC_PCT 与受疗者 HEAL_RECV_PCT，如重伤 -50%）。
     */
    public SkillHitEffect settleHeal(
            MapWorldEngine scene,
            MapEntityBase caster,
            MapEntityBase target,
            int rawHeal
    ) {
        if (target == null || target.isDead() || rawHeal <= 0) {
            return null;
        }
        int incMod = Math.max(0, 1000 + (caster != null ? caster.getNumeric().getRawFinal(NumericType.HEAL_INC_PCT) : 0));
        int recvMod = Math.max(0, 1000 + target.getNumeric().getRawFinal(NumericType.HEAL_RECV_PCT));
        int finalHeal = Math.max(0, (int) Math.round(rawHeal * (incMod / 1000.0) * (recvMod / 1000.0)));
        int before = target.getHp();
        target.setHp(before + finalHeal);
        int actual = target.getHp() - before;
        if (actual > 0) {
            scene.getModAoi().broadcastEntityStat(target);
        }
        return SkillHitEffect.newBuilder()
                .setTargetEntityId(target.getEntityId())
                .setValue(actual)
                .setIsHeal(true)
                .setHpAfter(target.getHp())
                .setSourceEntityId(caster != null ? caster.getEntityId() : 0)
                .build();
    }

    private static MapPlayerEntity resolveCreditPlayer(MapWorldEngine scene, MapEntityBase attacker) {
        if (attacker instanceof MapPlayerEntity player) {
            return player;
        }
        if (attacker instanceof MapSummonEntity summon) {
            MapEntityBase owner = scene.getModObjs().getEntity(summon.getOwnerEntityId());
            if (owner instanceof MapPlayerEntity ownerPlayer) {
                return ownerPlayer;
            }
        }
        return null;
    }
}
