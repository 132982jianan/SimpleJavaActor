package game.common.modules.combat.config;

import game.common.modules.combat.config.param.AddBuffParam;
import game.common.modules.combat.config.param.AddShieldParam;
import game.common.modules.combat.config.param.AuraPulseParam;
import game.common.modules.combat.config.param.ChainBounceParam;
import game.common.modules.combat.config.param.DamageByTargetBuffParam;
import game.common.modules.combat.config.param.DamageCalcParam;
import game.common.modules.combat.config.param.DamagePercentHpParam;
import game.common.modules.combat.config.param.DashChargeParam;
import game.common.modules.combat.config.param.DispelBuffParam;
import game.common.modules.combat.config.param.HealCalcParam;
import game.common.modules.combat.config.param.KnockbackParam;
import game.common.modules.combat.config.param.ModifyMpParam;
import game.common.modules.combat.config.param.ModifyNumericParam;
import game.common.modules.combat.config.param.PullGatherParam;
import game.common.modules.combat.config.param.ReduceCooldownParam;
import game.common.modules.combat.config.param.RegisterTriggerParam;
import game.common.modules.combat.config.param.SetStateFlagParam;
import game.common.modules.combat.config.param.SpawnDotZoneParam;
import game.common.modules.combat.config.param.SpawnTrapParam;
import game.common.modules.combat.config.param.SummonUnitParam;
import game.common.modules.combat.config.param.TauntParam;
import game.common.modules.combat.config.param.TeleportParam;
import game.common.modules.config.model.IConfigModule;
import game.common.xls.BuffConfig;
import game.common.xls.EffectConfig;
import game.common.xls.HeroConfig;
import game.common.xls.SkillConfig;
import game.common.xls.SummonConfig;
import game.common.xls.Tables;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 功能：MMO 战斗配置编译与校验模块（负责 EffectConfig / BuffConfig / SummonConfig / SkillConfig 的原子编译、全量交叉引用校验与热重载回滚保护）。
 */
public final class CombatConfigModule implements IConfigModule {
    public record CombatSnapshot(
            Map<Integer, CompiledEffect> effectId2CompiledMap,
            Map<Integer, BuffConfig> buffId2ConfigMap,
            Map<Integer, SummonConfig> summonId2ConfigMap,
            Map<Integer, SkillConfig> skillId2ConfigMap
    ) {
    }

    private static volatile CombatSnapshot snapshot = new CombatSnapshot(Map.of(), Map.of(), Map.of(), Map.of());

    public static CompiledEffect getEffect(int effectId) {
        return snapshot.effectId2CompiledMap().get(effectId);
    }

    public static Map<Integer, CompiledEffect> getAllEffects() {
        return snapshot.effectId2CompiledMap();
    }

    public static BuffConfig getBuff(int buffId) {
        return snapshot.buffId2ConfigMap().get(buffId);
    }

    public static Map<Integer, BuffConfig> getAllBuffs() {
        return snapshot.buffId2ConfigMap();
    }

    public static SummonConfig getSummon(int summonId) {
        return snapshot.summonId2ConfigMap().get(summonId);
    }

    public static Map<Integer, SummonConfig> getAllSummons() {
        return snapshot.summonId2ConfigMap();
    }

    public static SkillConfig getSkill(int skillId) {
        return snapshot.skillId2ConfigMap().get(skillId);
    }

    public static Map<Integer, SkillConfig> getAllSkills() {
        return snapshot.skillId2ConfigMap();
    }

    /*
     功能：加载并原子编译全部战斗配置表，启动与热重载期对所有交叉引用执行 fail-fast 校验，失败时保留旧快照。
     */
    @Override
    public void loadConfig(Tables tables) {
        // 1. 提取原始配置表映射
        Map<Integer, EffectConfig> rawEffects = tables.getTbEffectConfig().getDataMap();
        Map<Integer, BuffConfig> rawBuffs = new LinkedHashMap<>(tables.getTbBuffConfig().getDataMap());
        Map<Integer, SummonConfig> rawSummons = new LinkedHashMap<>(tables.getTbSummonConfig().getDataMap());
        Map<Integer, SkillConfig> rawSkills = new LinkedHashMap<>(tables.getTbSkillConfig().getDataMap());
        Map<Integer, HeroConfig> rawHeroes = tables.getTbHeroConfig().getDataMap();
        if (rawEffects.isEmpty() || rawBuffs.isEmpty() || rawSkills.isEmpty()) {
            throw new IllegalArgumentException("CombatConfigModule 核心战斗配置表不能为空");
        }

        // 2. 编译全部 EffectConfig 为强类型不可变 CompiledEffect
        Map<Integer, CompiledEffect> compiledEffects = new LinkedHashMap<>(rawEffects.size());
        for (EffectConfig effectConfig : rawEffects.values()) {
            CompiledEffect compiled = compileEffect(effectConfig);
            compiledEffects.put(compiled.effectId(), compiled);
        }

        // 3. 校验全部交叉引用（Effect -> Effect/Buff/Summon/Skill，Buff -> Effect/Buff，Summon -> Skill，Skill -> Effect/Buff/Skill，Hero -> Skill）
        validateEffectReferences(compiledEffects, rawBuffs, rawSummons, rawSkills);
        validateBuffReferences(rawBuffs, compiledEffects);
        validateSummonReferences(rawSummons, rawSkills);
        validateSkillReferences(rawSkills, compiledEffects, rawBuffs);
        validateHeroSkillReferences(rawHeroes, rawSkills);

        // 4. 校验全部通过后原子替换全局不可变快照
        snapshot = new CombatSnapshot(
                Collections.unmodifiableMap(compiledEffects),
                Collections.unmodifiableMap(rawBuffs),
                Collections.unmodifiableMap(rawSummons),
                Collections.unmodifiableMap(rawSkills)
        );
    }

    public static CompiledEffect compileEffect(EffectConfig config) {
        if (config == null) {
            throw new IllegalArgumentException("EffectConfig 不能为空");
        }
        String rawType = config.effectType != null ? config.effectType.trim().toUpperCase() : "";
        EffectType effectType;
        try {
            effectType = EffectType.valueOf(rawType);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("EffectConfig[" + config.id + "] 未知 effectType: " + config.effectType, ex);
        }
        EffectParamReader reader = new EffectParamReader(config.id, config.params);
        IEffectParam param = switch (effectType) {
            case MODIFY_NUMERIC -> ModifyNumericParam.compile(reader);
            case SET_STATE_FLAG -> SetStateFlagParam.compile(reader);
            case DAMAGE_CALC -> DamageCalcParam.compile(reader);
            case DAMAGE_PERCENT_HP -> DamagePercentHpParam.compile(reader);
            case DAMAGE_BY_TARGET_BUFF -> DamageByTargetBuffParam.compile(reader);
            case HEAL_CALC -> HealCalcParam.compile(reader);
            case MODIFY_MP -> ModifyMpParam.compile(reader);
            case ADD_SHIELD -> AddShieldParam.compile(reader);
            case ADD_BUFF -> AddBuffParam.compile(reader);
            case DISPEL_BUFF -> DispelBuffParam.compile(reader);
            case TELEPORT -> TeleportParam.compile(reader);
            case DASH_CHARGE -> DashChargeParam.compile(reader);
            case KNOCKBACK -> KnockbackParam.compile(reader);
            case PULL_GATHER -> PullGatherParam.compile(reader);
            case SPAWN_DOT_ZONE -> SpawnDotZoneParam.compile(reader);
            case SPAWN_TRAP -> SpawnTrapParam.compile(reader);
            case CHAIN_BOUNCE -> ChainBounceParam.compile(reader);
            case SUMMON_UNIT -> SummonUnitParam.compile(reader);
            case REDUCE_COOLDOWN -> ReduceCooldownParam.compile(reader);
            case TAUNT -> TauntParam.compile(reader);
            case AURA_PULSE -> AuraPulseParam.compile(reader);
            case REGISTER_TRIGGER -> RegisterTriggerParam.compile(reader);
        };
        return new CompiledEffect(config.id, config.name, effectType, param);
    }

    private static void validateEffectReferences(
            Map<Integer, CompiledEffect> effectId2CompiledMap,
            Map<Integer, BuffConfig> buffId2ConfigMap,
            Map<Integer, SummonConfig> summonId2ConfigMap,
            Map<Integer, SkillConfig> skillId2ConfigMap
    ) {
        for (CompiledEffect compiled : effectId2CompiledMap.values()) {
            IEffectParam param = compiled.param();
            int effectId = compiled.effectId();
            if (param instanceof AddBuffParam addBuffParam) {
                requireExists(buffId2ConfigMap, addBuffParam.buffId(), "Effect[" + effectId + "].buffId");
            } else if (param instanceof DispelBuffParam dispelParam && dispelParam.specificBuffId() > 0) {
                requireExists(buffId2ConfigMap, dispelParam.specificBuffId(), "Effect[" + effectId + "].specificBuffId");
            } else if (param instanceof DamageByTargetBuffParam byBuffParam) {
                for (int buffId : byBuffParam.buffIds()) {
                    requireExists(buffId2ConfigMap, buffId, "Effect[" + effectId + "].buffIds");
                }
            } else if (param instanceof KnockbackParam knockbackParam && knockbackParam.wallStunBuffId() > 0) {
                requireExists(buffId2ConfigMap, knockbackParam.wallStunBuffId(), "Effect[" + effectId + "].wallStunBuffId");
            } else if (param instanceof SpawnDotZoneParam dotZoneParam) {
                for (int subEffectId : dotZoneParam.tickEffectIds()) {
                    requireExists(effectId2CompiledMap, subEffectId, "Effect[" + effectId + "].tickEffectIds");
                }
                for (int subBuffId : dotZoneParam.tickBuffIds()) {
                    requireExists(buffId2ConfigMap, subBuffId, "Effect[" + effectId + "].tickBuffIds");
                }
            } else if (param instanceof SpawnTrapParam trapParam) {
                for (int subEffectId : trapParam.triggerEffectIds()) {
                    requireExists(effectId2CompiledMap, subEffectId, "Effect[" + effectId + "].triggerEffectIds");
                }
                for (int subBuffId : trapParam.triggerBuffIds()) {
                    requireExists(buffId2ConfigMap, subBuffId, "Effect[" + effectId + "].triggerBuffIds");
                }
            } else if (param instanceof ChainBounceParam chainParam) {
                requireExists(effectId2CompiledMap, chainParam.effectId(), "Effect[" + effectId + "].effectId");
                if (chainParam.firstTargetBuffId() > 0) {
                    requireExists(buffId2ConfigMap, chainParam.firstTargetBuffId(), "Effect[" + effectId + "].firstTargetBuffId");
                }
            } else if (param instanceof SummonUnitParam summonParam) {
                requireExists(summonId2ConfigMap, summonParam.summonConfigId(), "Effect[" + effectId + "].summonConfigId");
            } else if (param instanceof ReduceCooldownParam reduceCdParam && !reduceCdParam.allSkills()) {
                requireExists(skillId2ConfigMap, reduceCdParam.targetSkillId(), "Effect[" + effectId + "].targetSkillId");
            } else if (param instanceof AuraPulseParam auraParam) {
                requireExists(buffId2ConfigMap, auraParam.buffId(), "Effect[" + effectId + "].buffId");
            } else if (param instanceof RegisterTriggerParam triggerParam) {
                if (triggerParam.skillIdFilter() > 0) {
                    requireExists(skillId2ConfigMap, triggerParam.skillIdFilter(), "Effect[" + effectId + "].skillIdFilter");
                }
                for (int subEffectId : triggerParam.triggerEffectIds()) {
                    requireExists(effectId2CompiledMap, subEffectId, "Effect[" + effectId + "].triggerEffectIds");
                }
            }
        }
    }

    private static void validateBuffReferences(
            Map<Integer, BuffConfig> buffId2ConfigMap,
            Map<Integer, CompiledEffect> effectId2CompiledMap
    ) {
        for (BuffConfig buff : buffId2ConfigMap.values()) {
            requireEffectList(effectId2CompiledMap, buff.addEffects, "Buff[" + buff.id + "].addEffects");
            requireEffectList(effectId2CompiledMap, buff.tickEffects, "Buff[" + buff.id + "].tickEffects");
            requireEffectList(effectId2CompiledMap, buff.removeEffects, "Buff[" + buff.id + "].removeEffects");
            requireEffectList(effectId2CompiledMap, buff.expireEffects, "Buff[" + buff.id + "].expireEffects");
            requireEffectList(effectId2CompiledMap, buff.maxLayerEffects, "Buff[" + buff.id + "].maxLayerEffects");
            for (int mutexId : buff.mutexBuffIds) {
                requireExists(buffId2ConfigMap, mutexId, "Buff[" + buff.id + "].mutexBuffIds");
            }
            for (int overlayId : buff.overlayBuffIds) {
                requireExists(buffId2ConfigMap, overlayId, "Buff[" + buff.id + "].overlayBuffIds");
            }
            if (buff.maxLayer < 1) {
                throw new IllegalArgumentException("Buff[" + buff.id + "].maxLayer 必须 >= 1");
            }
        }
    }

    private static void validateSummonReferences(
            Map<Integer, SummonConfig> summonId2ConfigMap,
            Map<Integer, SkillConfig> skillId2ConfigMap
    ) {
        for (SummonConfig summon : summonId2ConfigMap.values()) {
            for (int skillId : summon.skills) {
                requireExists(skillId2ConfigMap, skillId, "Summon[" + summon.id + "].skills");
            }
        }
    }

    private static void validateSkillReferences(
            Map<Integer, SkillConfig> skillId2ConfigMap,
            Map<Integer, CompiledEffect> effectId2CompiledMap,
            Map<Integer, BuffConfig> buffId2ConfigMap
    ) {
        for (SkillConfig skill : skillId2ConfigMap.values()) {
            requireEffectList(effectId2CompiledMap, skill.selfEffects, "Skill[" + skill.id + "].selfEffects");
            requireEffectList(effectId2CompiledMap, skill.targetEffects, "Skill[" + skill.id + "].targetEffects");
            for (int buffId : skill.selfBuffs) {
                requireExists(buffId2ConfigMap, buffId, "Skill[" + skill.id + "].selfBuffs");
            }
            for (int buffId : skill.targetBuffs) {
                requireExists(buffId2ConfigMap, buffId, "Skill[" + skill.id + "].targetBuffs");
            }
            for (int buffId : skill.passiveBuffs) {
                requireExists(buffId2ConfigMap, buffId, "Skill[" + skill.id + "].passiveBuffs");
            }
            if (skill.comboNextSkillId > 0) {
                requireExists(skillId2ConfigMap, skill.comboNextSkillId, "Skill[" + skill.id + "].comboNextSkillId");
            }
        }
    }

    private static void validateHeroSkillReferences(
            Map<Integer, HeroConfig> heroId2ConfigMap,
            Map<Integer, SkillConfig> skillId2ConfigMap
    ) {
        for (HeroConfig hero : heroId2ConfigMap.values()) {
            if (hero.initSkill > 0) {
                requireExists(skillId2ConfigMap, hero.initSkill, "Hero[" + hero.id + "].initSkill");
            }
            for (int skillId : hero.skills) {
                requireExists(skillId2ConfigMap, skillId, "Hero[" + hero.id + "].skills");
            }
        }
    }

    private static void requireEffectList(
            Map<Integer, CompiledEffect> effectId2CompiledMap,
            List<Integer> effectIds,
            String fieldDesc
    ) {
        for (int effectId : effectIds) {
            requireExists(effectId2CompiledMap, effectId, fieldDesc);
        }
    }

    private static void requireExists(Map<Integer, ?> map, int id, String fieldDesc) {
        if (!map.containsKey(id)) {
            throw new IllegalArgumentException("战斗配置交叉引用缺失: " + fieldDesc + " -> " + id);
        }
    }
}
