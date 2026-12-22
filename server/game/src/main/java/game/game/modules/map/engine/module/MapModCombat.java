package game.game.modules.map.engine.module;

import game.game.modules.map.engine.ActiveDotZone;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapMonsterEntity;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.ItemConfig;
import game.common.xls.SkillConfig;
import game.proto.ErrorCode;
import game.proto.MapBuffChangePush;
import game.proto.MapEntityType;
import game.proto.MapMovePush;
import game.proto.MapPlayerDeadPush;
import game.proto.MapSkillCastPush;
import game.proto.MapSkillOverPush;
import game.proto.MapSkillTickPush;
import game.proto.SkillHitEffect;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.MapActorRespawnAnswer;
import game.rpc.proto.MapActorUsePotionAnswer;
import game.rpc.proto.MapActorUseSkillAnswer;
import game.rpc.proto.MapActorUseSkillAsk;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/*
 功能：场景战斗与技能结算组件（负责战法道 12 技能、暴击/闪避/吸血/护盾/破防蚀毒、眩晕 Buff、持续 DOT 区域、喝药与死亡爆装复活）。
 */
public final class MapModCombat extends AbsMapModule {
    // 眩晕控制默认持续时长（毫秒）
    private static final long STUN_DURATION_MILLIS = 3_000L;
    // 持续技能（旋风/火墙/毒雾）单次跳伤间隔（毫秒）
    private static final long DOT_TICK_INTERVAL_MILLIS = 500L;
    // 持续技能总跳伤次数
    private static final int DOT_TOTAL_TICKS = 6;

    // 场景内活跃的持续伤害/毒雾技能区域列表
    private final List<ActiveDotZone> activeDotZones = new ArrayList<>();
    // 当前处于眩晕 Buff 状态的实体 ID 集合
    private final Set<Integer> stunnedEntityIdSet = new HashSet<>();

    public MapModCombat(MapWorldEngine scene) {
        super(scene);
    }

    /*
     功能：玩家离场时清理其施放的持续技能区域与眩晕追踪记录。
     */
    @Override
    public void onPlayerLeave(MapPlayerEntity player, long nowMillis) {
        removeDotZonesOfCaster(player.getEntityId());
        stunnedEntityIdSet.remove(player.getEntityId());
    }

    /*
     功能：200ms 场景心跳——解除到期眩晕 Buff 并驱动持续 AOE 技能跳伤。
     */
    @Override
    public void onTick(long nowMillis, int deltaMillis) {
        // 1. 解除到期眩晕 Buff 并广播 Buff 移除通知
        if (!stunnedEntityIdSet.isEmpty()) {
            Iterator<Integer> stunIterator = stunnedEntityIdSet.iterator();
            while (stunIterator.hasNext()) {
                int entityId = stunIterator.next();
                MapEntityBase entity = scene.getModObjs().getEntity(entityId);
                if (entity == null || !entity.isStunned(nowMillis)) {
                    stunIterator.remove();
                    if (entity != null) {
                        scene.getModAoi().sendToAoi(entity, MapBuffChangePush.newBuilder()
                                .setEntityId(entityId)
                                .setBuffId(1)
                                .setAdded(false)
                                .build());
                    }
                }
            }
        }

        // 2. 驱动持续 AOE 技能跳伤（烈火旋风 / 火墙术 / 群体施毒术）
        tickDotZones(nowMillis);
    }

    /*
     功能：移除指定施法者创建的全部持续技能区域。
     */
    public void removeDotZonesOfCaster(int casterEntityId) {
        activeDotZones.removeIf(zone -> zone.getCasterEntityId() == casterEntityId);
    }

    /*
     功能：移除指定实体的眩晕状态索引记录。
     */
    public void clearStun(int entityId) {
        stunnedEntityIdSet.remove(entityId);
    }

    /*
     功能：校验并执行玩家技能释放请求（含冷却、蓝量、射程与安全区 PK 保护）。
     */
    public MapActorUseSkillAnswer useSkill(MapActorUseSkillAsk mapActorUseSkillAsk) {
        // 1. 校验施法者在图、存活、未眩晕且技能已装备、冷却结束、蓝量充足
        MapPlayerEntity caster = scene.getModObjs().getPlayer(mapActorUseSkillAsk.getRoleId());
        if (caster == null) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        if (caster.isDead()) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapRoleDead).build();
        }
        long nowMillis = GameClock.nowMillis();
        if (caster.isStunned(nowMillis)) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapRoleStunned).build();
        }
        SkillConfig skillConfig = LegendConfigModule.getSkill(mapActorUseSkillAsk.getSkillId());
        if (skillConfig == null) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
        }
        if (!caster.hasEquippedSkill(skillConfig.id)) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.SkillNotUnlocked).build();
        }
        long cooldownEndMillis = caster.getSkillCdEnd(skillConfig.id);
        if (cooldownEndMillis > nowMillis) {
            return MapActorUseSkillAnswer.newBuilder()
                    .setCode(ErrorCode.MapSkillOnCooldown)
                    .setCdEndMillis(cooldownEndMillis)
                    .build();
        }
        if (caster.getMp() < skillConfig.mpCost) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapMpNotEnough).build();
        }

        // 2. 校验目标合法性、施法距离与比奇安全区 PK 保护
        MapEntityBase target = mapActorUseSkillAsk.getTargetEntityId() > 0
                ? scene.getModObjs().getEntity(mapActorUseSkillAsk.getTargetEntityId())
                : null;
        if (skillConfig.targetType == 4) {
            if (target == null || target.isDead() || target.getType() == MapEntityType.EntityDropItem) {
                return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
            }
            if (!isHostile(caster, target)) {
                return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
            }
            if (target.getType() == MapEntityType.EntityPlayer && isPkBlockedBySafeZone(caster, target)) {
                return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapSafeZoneNoPk).build();
            }
            if (MapWorldEngine.dist(caster.getX(), caster.getY(), target.getX(), target.getY()) > skillConfig.targetDistance + 80) {
                return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapSkillOutOfRange).build();
            }
        } else if (skillConfig.targetType == 2) {
            double groundX = scene.getModAoi().clampX(mapActorUseSkillAsk.getX());
            double groundY = scene.getModAoi().clampY(mapActorUseSkillAsk.getY());
            if (MapWorldEngine.dist(caster.getX(), caster.getY(), groundX, groundY) > skillConfig.targetDistance + 100) {
                return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapSkillOutOfRange).build();
            }
        }

        // 3. 写入冷却时间、扣除魔法值并执行技能伤害/控制/治疗效果
        long newCooldownEndMillis = nowMillis + skillConfig.cd * 1000L;
        caster.setSkillCdEnd(skillConfig.id, newCooldownEndMillis);
        caster.setMp(Math.max(0, caster.getMp() - skillConfig.mpCost));
        scene.getModAoi().broadcastEntityStat(caster);

        executeSkillEffect(
                caster,
                skillConfig,
                target,
                scene.getModAoi().clampX(mapActorUseSkillAsk.getX()),
                scene.getModAoi().clampY(mapActorUseSkillAsk.getY()),
                nowMillis
        );
        return MapActorUseSkillAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setCdEndMillis(newCooldownEndMillis)
                .build();
    }

    /*
     功能：执行玩家或怪物技能效果并向 AOI 广播施法命中明细。
     */
    public void executeSkillEffect(
            MapEntityBase caster,
            SkillConfig skillConfig,
            MapEntityBase target,
            int targetX,
            int targetY,
            long nowMillis
    ) {
        // 1. 初始化本次施法命中结果集与默认落点坐标
        List<SkillHitEffect> hits = new ArrayList<>();
        int castX = targetX;
        int castY = targetY;

        // 2. 按技能 ID 执行单体/冲撞/护盾治疗/群疗/冰冻/定身或持续 DOT 区域效果
        switch (skillConfig.id) {
            case 1001, 1101, 1201 -> {
                // 战士基本剑术(带10%吸血) / 法师雷电术 / 道士灵魂火符：单体高伤
                if (target != null && !target.isDead()) {
                    boolean magic = skillConfig.id != 1001;
                    double lifestealRatio = skillConfig.id == 1001 ? 0.10 : 0.0;
                    hits.add(resolveAndApplyDamage(caster, target, caster.getAttack() + skillConfig.damage, magic, lifestealRatio, nowMillis));
                    castX = (int) Math.round(target.getX());
                    castY = (int) Math.round(target.getY());
                }
            }
            case 1002 -> {
                // 战士野蛮冲撞：瞬移至目标点 + 范围法伤 + 眩晕 3 秒
                caster.getPath().clear();
                caster.setPosition(castX, castY);
                scene.getModAoi().updateEntityAoi(caster, nowMillis);
                for (MapEntityBase enemy : findEnemiesInRadius(caster, castX, castY, skillConfig.range)) {
                    applyStun(enemy, nowMillis);
                    hits.add(resolveAndApplyDamage(caster, enemy, caster.getAttack() + skillConfig.damage, true, 0.0, nowMillis));
                }
            }
            case 1003 -> {
                // 战士金钟回血：单体治疗 + 5 秒金钟护盾 Buff(减伤30%)
                MapEntityBase healTarget = (target != null && !target.isDead() && !isHostile(caster, target)) ? target : caster;
                int healed = applyHeal(healTarget, skillConfig.damage);
                healTarget.setShieldUntilMillis(nowMillis + 5_000L);
                scene.getModAoi().sendToAoi(healTarget, MapBuffChangePush.newBuilder()
                        .setEntityId(healTarget.getEntityId())
                        .setBuffId(2)
                        .setAdded(true)
                        .build());
                hits.add(SkillHitEffect.newBuilder()
                        .setTargetEntityId(healTarget.getEntityId())
                        .setValue(healed)
                        .setIsHeal(true)
                        .setHpAfter(healTarget.getHp())
                        .build());
                castX = (int) Math.round(healTarget.getX());
                castY = (int) Math.round(healTarget.getY());
            }
            case 1102, 1202 -> {
                // 法师生命魔链 / 道士群体治愈术：范围群体治疗
                MapEntityBase center = (target != null && !target.isDead() && !isHostile(caster, target)) ? target : caster;
                castX = (int) Math.round(center.getX());
                castY = (int) Math.round(center.getY());
                for (MapEntityBase ally : findAlliesInRadius(caster, castX, castY, Math.max(120, skillConfig.range))) {
                    int healed = applyHeal(ally, skillConfig.damage);
                    hits.add(SkillHitEffect.newBuilder()
                            .setTargetEntityId(ally.getEntityId())
                            .setValue(healed)
                            .setIsHeal(true)
                            .setHpAfter(ally.getHp())
                            .build());
                }
            }
            case 1103 -> {
                // 法师冰咆哮：目标点范围法伤 + 冰冻眩晕 3 秒
                if (target != null && !target.isDead()) {
                    castX = (int) Math.round(target.getX());
                    castY = (int) Math.round(target.getY());
                    for (MapEntityBase enemy : findEnemiesInRadius(caster, castX, castY, Math.max(100, skillConfig.range))) {
                        applyStun(enemy, nowMillis);
                        hits.add(resolveAndApplyDamage(caster, enemy, caster.getAttack() + skillConfig.damage, true, 0.0, nowMillis));
                    }
                }
            }
            case 1203 -> {
                // 道士困魔咒：远程单体法伤 + 定身眩晕 3 秒
                if (target != null && !target.isDead()) {
                    castX = (int) Math.round(target.getX());
                    castY = (int) Math.round(target.getY());
                    applyStun(target, nowMillis);
                    hits.add(resolveAndApplyDamage(caster, target, caster.getAttack() + skillConfig.damage, true, 0.0, nowMillis));
                }
            }
            case 1004, 1104, 1204 -> {
                // 战士烈火旋风(跟随自身) / 法师火墙术(定点火海) / 道士群体施毒术(定点毒雾+破防蚀毒)：持续 3 秒共 6 跳 AOE
                boolean followCaster = (skillConfig.id == 1004);
                if (followCaster) {
                    castX = (int) Math.round(caster.getX());
                    castY = (int) Math.round(caster.getY());
                }
                int zoneRadius = Math.max(150, skillConfig.range);
                int perTickPower = Math.max(6, (caster.getAttack() / 2) + skillConfig.damage);
                activeDotZones.add(new ActiveDotZone(
                        caster.getEntityId(),
                        skillConfig.id,
                        followCaster,
                        castX,
                        castY,
                        zoneRadius,
                        perTickPower,
                        DOT_TOTAL_TICKS,
                        nowMillis
                ));
            }
            default -> {
                if (target != null && !target.isDead()) {
                    hits.add(resolveAndApplyDamage(caster, target, caster.getAttack() + skillConfig.damage, false, 0.0, nowMillis));
                }
            }
        }

        // 3. 向 AOI 视野广播本次技能施放与全部命中结算明细
        MapSkillCastPush castPush = MapSkillCastPush.newBuilder()
                .setCasterId(caster.getEntityId())
                .setSkillId(skillConfig.id)
                .setTargetEntityId(target != null ? target.getEntityId() : 0)
                .setX(castX)
                .setY(castY)
                .addAllHits(hits)
                .build();
        scene.getModAoi().sendToAoi(caster, castPush);
    }

    /*
     功能：处理玩家在场景内快捷喝红蓝药水并广播血蓝变化。
     */
    public MapActorUsePotionAnswer usePotion(long roleId, int itemId) {
        // 1. 校验玩家在图存活且药水道具配置合法
        MapPlayerEntity player = scene.getModObjs().getPlayer(roleId);
        if (player == null) {
            return MapActorUsePotionAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        if (player.isDead()) {
            return MapActorUsePotionAnswer.newBuilder().setCode(ErrorCode.MapRoleDead).build();
        }
        ItemConfig itemConfig = LegendConfigModule.getItem(itemId);
        if (itemConfig == null) {
            return MapActorUsePotionAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
        }

        // 2. 按药水类型恢复生命值或魔法值并广播实体最新状态
        int recover = 0;
        if (itemConfig.type == 6) {
            recover = applyHeal(player, itemConfig.num);
        } else if (itemConfig.type == 7) {
            int before = player.getMp();
            player.setMp(Math.min(player.getMpMax(), before + itemConfig.num));
            recover = player.getMp() - before;
            scene.getModAoi().broadcastEntityStat(player);
        }
        return MapActorUsePotionAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRecover(recover)
                .build();
    }

    /*
     功能：处理玩家阵亡后的原地复活或比奇安全区回城复活。
     */
    public MapActorRespawnAnswer respawnPlayer(long roleId, boolean inPlace) {
        // 1. 校验玩家在图、处于死亡状态且满足免费回城复活冷却要求
        MapPlayerEntity player = scene.getModObjs().getPlayer(roleId);
        if (player == null) {
            return MapActorRespawnAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        if (!player.isDead()) {
            return MapActorRespawnAnswer.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setX((int) Math.round(player.getX()))
                    .setY((int) Math.round(player.getY()))
                    .setHp(player.getHp())
                    .setMp(player.getMp())
                    .build();
        }
        long nowMillis = GameClock.nowMillis();
        if (!inPlace && player.getRespawnReadyAtMillis() > nowMillis) {
            return MapActorRespawnAnswer.newBuilder().setCode(ErrorCode.MapRespawnCooldown).build();
        }

        // 2. 原地复活分支：满血满蓝复苏、广播状态并同步回 Game 服
        if (inPlace) {
            player.reviveFull(player.getX(), player.getY());
            scene.getModAoi().broadcastEntityStat(player);
            scene.syncPlayerStateToGame(player, nowMillis, true);
            return MapActorRespawnAnswer.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setX((int) Math.round(player.getX()))
                    .setY((int) Math.round(player.getY()))
                    .setHp(player.getHp())
                    .setMp(player.getMp())
                    .build();
        }

        // 3. 安全区回城复活：若当前已在比奇城则直接瞬移回安全区，否则先离图由 Game 切回比奇城
        GlobalConfig globalConfig = LegendConfigModule.getGlobal();
        if (scene.getMapId() == globalConfig.safeZoneMapId && !scene.isCrossMap()) {
            player.reviveFull(globalConfig.safeZoneCenterX, globalConfig.safeZoneCenterY);
            scene.getModAoi().updateEntityAoi(player, nowMillis);
            scene.getModAoi().broadcastEntityStat(player);
            MapMovePush movePush = MapMovePush.newBuilder()
                    .setEntityId(player.getEntityId())
                    .setX((int) Math.round(player.getX()))
                    .setY((int) Math.round(player.getY()))
                    .build();
            scene.getModAoi().sendToAoi(player, movePush);
            scene.syncPlayerStateToGame(player, nowMillis, true);
            return MapActorRespawnAnswer.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setX(globalConfig.safeZoneCenterX)
                    .setY(globalConfig.safeZoneCenterY)
                    .setHp(player.getHp())
                    .setMp(player.getMp())
                    .build();
        }
        scene.leavePlayer(roleId);
        return MapActorRespawnAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setX(globalConfig.safeZoneCenterX)
                .setY(globalConfig.safeZoneCenterY)
                .setHp(player.getHpMax())
                .setMp(player.getMpMax())
                .build();
    }

    private void tickDotZones(long nowMillis) {
        // 1. 遍历全部活跃持续技能区域，施法者离场或死亡时立即终止并广播结束
        if (activeDotZones.isEmpty()) {
            return;
        }
        Iterator<ActiveDotZone> zoneIterator = activeDotZones.iterator();
        while (zoneIterator.hasNext()) {
            ActiveDotZone zone = zoneIterator.next();
            MapEntityBase caster = scene.getModObjs().getEntity(zone.getCasterEntityId());
            if (caster == null || caster.isDead()) {
                zoneIterator.remove();
                if (caster != null) {
                    scene.getModAoi().sendToAoi(caster, MapSkillOverPush.newBuilder()
                            .setCasterId(zone.getCasterEntityId())
                            .setSkillId(zone.getSkillId())
                            .build());
                }
                continue;
            }
            if (nowMillis < zone.getNextTickMillis()) {
                continue;
            }

            // 2. 到达跳伤时刻时计算区域中心并对范围内敌方结算伤害、破防蚀毒与吸血
            double centerX = zone.isFollowCaster() ? caster.getX() : zone.getFixedX();
            double centerY = zone.isFollowCaster() ? caster.getY() : zone.getFixedY();
            List<SkillHitEffect> hits = new ArrayList<>();
            for (MapEntityBase enemy : findEnemiesInRadius(caster, centerX, centerY, zone.getRadius())) {
                if (zone.getSkillId() == 1204) {
                    // 道士群体施毒术附加 4 秒破防蚀毒 Buff（受伤害加深 20%）
                    enemy.setPoisonUntilMillis(nowMillis + 4_000L);
                }
                double lifestealRatio = zone.getSkillId() == 1004 ? 0.10 : 0.0;
                hits.add(resolveAndApplyDamage(caster, enemy, zone.getBaseDamage(), true, lifestealRatio, nowMillis));
            }
            if (!hits.isEmpty()) {
                scene.getModAoi().sendToAoi(caster, MapSkillTickPush.newBuilder()
                        .setCasterId(caster.getEntityId())
                        .setSkillId(zone.getSkillId())
                        .setX((int) Math.round(centerX))
                        .setY((int) Math.round(centerY))
                        .addAllHits(hits)
                        .build());
            }

            // 3. 递减剩余跳数，全部跳完后移除区域并推送技能结束通知
            zone.consumeTick(DOT_TICK_INTERVAL_MILLIS);
            if (zone.getRemainingTicks() <= 0) {
                zoneIterator.remove();
                scene.getModAoi().sendToAoi(caster, MapSkillOverPush.newBuilder()
                        .setCasterId(caster.getEntityId())
                        .setSkillId(zone.getSkillId())
                        .build());
            }
        }
    }

    /*
     功能：综合伤害公式（闪避判定、暴击倍率、护盾减伤、蚀毒增伤、浮动区间与吸血）。
     */
    private SkillHitEffect resolveAndApplyDamage(
            MapEntityBase attacker,
            MapEntityBase defender,
            int rawPower,
            boolean magic,
            double lifestealRatio,
            long nowMillis
    ) {
        // 1. 非眩晕状态下先执行 8% 闪避判定，闪避成功直接返回免伤结果
        ThreadLocalRandom random = ThreadLocalRandom.current();
        if (!defender.isStunned(nowMillis) && random.nextInt(100) < 8) {
            return SkillHitEffect.newBuilder()
                    .setTargetEntityId(defender.getEntityId())
                    .setValue(0)
                    .setIsHeal(false)
                    .setHpAfter(defender.getHp())
                    .setKilled(false)
                    .setIsDodge(true)
                    .build();
        }

        // 2. 叠加攻防系数、护盾减伤、蚀毒增伤、伤害浮动与屠龙暴击倍率计算最终伤害
        double armorFactor = magic ? defender.getMagicDamageFactor() : defender.getPhysDamageFactor();
        double shieldFactor = defender.hasShield(nowMillis) ? 0.70 : 1.0;
        double poisonDeepen = defender.isPoisoned(nowMillis) ? 1.20 : 1.0;
        double variance = 0.90 + random.nextDouble() * 0.20;

        int critChance = 18;
        if (attacker instanceof MapPlayerEntity attackerPlayer
                && attackerPlayer.getEquip() != null
                && attackerPlayer.getEquip().getWeapon() == 1107) {
            critChance += 18;
        }
        boolean isCrit = random.nextInt(100) < critChance;
        double critMultiplier = isCrit ? 1.75 : 1.0;

        int finalDamage = Math.max(1, (int) Math.round(
                rawPower * armorFactor * shieldFactor * poisonDeepen * variance * critMultiplier
        ));

        // 3. 结算攻击者吸血回复并将最终伤害应用到受击者
        int lifesteal = 0;
        if (lifestealRatio > 0.0 && !attacker.isDead()) {
            int steal = Math.max(1, (int) Math.round(finalDamage * lifestealRatio));
            int before = attacker.getHp();
            attacker.setHp(Math.min(attacker.getHpMax(), before + steal));
            lifesteal = attacker.getHp() - before;
            if (lifesteal > 0) {
                scene.getModAoi().broadcastEntityStat(attacker);
            }
        }
        return applyDamage(attacker, defender, finalDamage, isCrit, lifesteal, nowMillis);
    }

    private SkillHitEffect applyDamage(
            MapEntityBase attacker,
            MapEntityBase defender,
            int damage,
            boolean isCrit,
            int lifesteal,
            long nowMillis
    ) {
        // 1. 扣减受击者血量并判定是否触发击杀
        int actual = Math.max(1, damage);
        defender.setHp(Math.max(0, defender.getHp() - actual));
        boolean killed = defender.getHp() == 0;

        // 2. 按受击实体类型分别记录 Boss 仇恨/伤害、广播血条并触发死亡结算
        if (defender instanceof MapMonsterEntity monster) {
            if (attacker instanceof MapPlayerEntity attackerPlayer) {
                monster.recordBossDamage(attackerPlayer, actual);
                if (!killed && monster.getTargetEntityId() == 0) {
                    monster.setTargetEntityId(attacker.getEntityId());
                    monster.setAiState(MapMonsterEntity.AiState.ATTACK);
                    monster.setNextActionMillis(nowMillis + 600L);
                }
            }
            if (killed) {
                scene.getModMonster().handleMonsterDeath(monster, attacker, nowMillis);
            }
        } else if (defender instanceof MapPlayerEntity victim) {
            scene.getModAoi().broadcastEntityStat(victim);
            if (killed) {
                handlePlayerDeath(victim, attacker, nowMillis);
            }
        }

        // 3. 返回本次受击结算明细供技能广播使用
        return SkillHitEffect.newBuilder()
                .setTargetEntityId(defender.getEntityId())
                .setValue(actual)
                .setIsHeal(false)
                .setHpAfter(defender.getHp())
                .setKilled(killed)
                .setIsCrit(isCrit)
                .setLifesteal(lifesteal)
                .build();
    }

    private void handlePlayerDeath(MapPlayerEntity victim, MapEntityBase killer, long nowMillis) {
        // 1. 清理阵亡玩家持续技能、眩晕与移动路径
        removeDotZonesOfCaster(victim.getEntityId());
        stunnedEntityIdSet.remove(victim.getEntityId());
        victim.getPath().clear();

        // 2. 若佩戴死亡爆装神兵（屠龙宝刀），卸下装备并在原地生成地面掉落与跑马灯
        GlobalConfig globalConfig = LegendConfigModule.getGlobal();
        int droppedItemId = 0;
        if (victim.getEquip() != null && victim.getEquip().getWeapon() == globalConfig.dropWeaponOnDeathItemId) {
            droppedItemId = globalConfig.dropWeaponOnDeathItemId;
            victim.clearWeaponEquip();
            double dropX = scene.getModAoi().clampX(victim.getX() + ThreadLocalRandom.current().nextInt(-48, 49));
            double dropY = scene.getModAoi().clampY(victim.getY() + ThreadLocalRandom.current().nextInt(-48, 49));
            scene.getModObjs().spawnDropItem(droppedItemId, 1, dropX, dropY, nowMillis);
            scene.getTransport().sendCallback(victim.getSectorId(), GameMapCallbackAsk.newBuilder()
                    .setRoleId(victim.getRoleId())
                    .setCallbackType(MapWorldEngine.CALLBACK_CLEAR_EQUIP)
                    .setEquipTypeToClear(1)
                    .build());
            scene.getModAoi().broadcastEntityStat(victim);
            scene.getTransport().broadcastMarquee(
                    "风云突变！" + scene.formatLineTag() + "【" + victim.getNickname() + "】阵亡时爆出了传世神兵【屠龙宝刀】！",
                    "drop",
                    scene.isCrossMap()
            );
        }

        // 3. 记录复活冷却、推送死亡弹窗并强制同步最新状态回 Game 服
        long readyAt = nowMillis + Math.max(1, globalConfig.respawnCooldownSec) * 1000L;
        victim.setRespawnReadyAtMillis(readyAt);
        String killerName = switch (killer) {
            case MapPlayerEntity killerPlayer -> killerPlayer.getNickname();
            case MapMonsterEntity killerMonster -> killerMonster.getName();
            default -> "未知强敌";
        };
        scene.getTransport().sendToPlayer(victim.getRoleId(), victim.getSectorId(), MapPlayerDeadPush.newBuilder()
                .setKillerName(killerName)
                .setDroppedItemId(droppedItemId)
                .setRespawnReadyAtMillis(readyAt)
                .setInPlaceGold(globalConfig.respawnInPlaceGold)
                .build());
        scene.syncPlayerStateToGame(victim, nowMillis, true);
    }

    private int applyHeal(MapEntityBase target, int amount) {
        int before = target.getHp();
        target.setHp(Math.min(target.getHpMax(), before + Math.max(1, amount)));
        scene.getModAoi().broadcastEntityStat(target);
        return target.getHp() - before;
    }

    private void applyStun(MapEntityBase target, long nowMillis) {
        // 1. 设置目标眩晕截止时间并打断当前移动路径
        target.setStunUntilMillis(nowMillis + STUN_DURATION_MILLIS);
        target.getPath().clear();

        // 2. 首次进入眩晕态时登记追踪集合并向 AOI 广播 Buff 生效
        if (stunnedEntityIdSet.add(target.getEntityId())) {
            scene.getModAoi().sendToAoi(target, MapBuffChangePush.newBuilder()
                    .setEntityId(target.getEntityId())
                    .setBuffId(1)
                    .setAdded(true)
                    .build());
        }
    }

    private boolean isHostile(MapEntityBase firstEntity, MapEntityBase secondEntity) {
        // 1. 排除自身及怪物之间的互伤关系
        if (firstEntity.getEntityId() == secondEntity.getEntityId()) {
            return false;
        }
        if (firstEntity.getType() == MapEntityType.EntityMonster && secondEntity.getType() == MapEntityType.EntityMonster) {
            return false;
        }

        // 2. 排除同队伍玩家间误伤，其余组合均视为敌对
        if (firstEntity instanceof MapPlayerEntity firstPlayer && secondEntity instanceof MapPlayerEntity secondPlayer) {
            if (firstPlayer.getTeamId() > 0 && firstPlayer.getTeamId() == secondPlayer.getTeamId()) {
                return false;
            }
        }
        return true;
    }

    private boolean isPkBlockedBySafeZone(MapEntityBase firstEntity, MapEntityBase secondEntity) {
        return LegendConfigModule.isInSafeZone(scene.getMapId(), firstEntity.getX(), firstEntity.getY())
                || LegendConfigModule.isInSafeZone(scene.getMapId(), secondEntity.getX(), secondEntity.getY());
    }

    private List<MapEntityBase> findEnemiesInRadius(MapEntityBase caster, double centerX, double centerY, int radius) {
        // 1. 经灯塔 AOI 粗筛中心点周围候选实体集合
        List<MapEntityBase> result = new ArrayList<>();
        double limit = radius + 48.0;

        // 2. 过滤死亡/非敌对/安全区 PK 保护对象并按精确欧氏距离收集命中敌方
        for (MapEntityBase candidate : scene.getModAoi().getObjectsAround(centerX, centerY, radius + 64)) {
            if (candidate.getType() == MapEntityType.EntityDropItem || candidate.isDead()) {
                continue;
            }
            if (!isHostile(caster, candidate)) {
                continue;
            }
            if (caster.getType() == MapEntityType.EntityPlayer
                    && candidate.getType() == MapEntityType.EntityPlayer
                    && isPkBlockedBySafeZone(caster, candidate)) {
                continue;
            }
            if (MapWorldEngine.dist(centerX, centerY, candidate.getX(), candidate.getY()) <= limit) {
                result.add(candidate);
            }
        }
        return result;
    }

    private List<MapEntityBase> findAlliesInRadius(MapEntityBase caster, double centerX, double centerY, int radius) {
        // 1. 经灯塔 AOI 粗筛中心点周围候选实体集合
        List<MapEntityBase> result = new ArrayList<>();
        double limit = radius + 48.0;

        // 2. 过滤死亡与敌对目标并按精确半径收集可治疗友方
        for (MapEntityBase candidate : scene.getModAoi().getObjectsAround(centerX, centerY, radius + 64)) {
            if (candidate.getType() == MapEntityType.EntityDropItem || candidate.isDead()) {
                continue;
            }
            if (isHostile(caster, candidate)) {
                continue;
            }
            if (MapWorldEngine.dist(centerX, centerY, candidate.getX(), candidate.getY()) <= limit) {
                result.add(candidate);
            }
        }
        return result;
    }
}
