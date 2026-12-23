package game.game.modules.map.engine.module;

import game.common.modules.combat.config.CombatConfigModule;
import game.common.modules.combat.config.param.DispelBuffParam;
import game.common.modules.combat.config.param.SpawnDotZoneParam;
import game.common.modules.combat.config.param.SpawnTrapParam;
import game.common.modules.combat.config.param.SummonUnitParam;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.ItemConfig;
import game.common.xls.SkillConfig;
import game.common.xls.SummonConfig;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapSummonEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.game.modules.map.engine.buff.BuffAddResult;
import game.game.modules.map.engine.buff.BuffRemoveReason;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.EffectEngine;
import game.game.modules.map.engine.skill.DamageSettlementEngine;
import game.game.modules.map.engine.skill.SkillPipeline;
import game.game.modules.map.engine.zone.ActiveDotZone;
import game.game.modules.map.engine.zone.ActiveTrapZone;
import game.proto.ErrorCode;
import game.proto.MapEntityChangePush;
import game.proto.MapEntityType;
import game.proto.MapMovePush;
import game.proto.MapPlayerDeadPush;
import game.proto.MapPoint;
import game.proto.MapSkillEffectPush;
import game.proto.MapSkillOverPush;
import game.proto.MapSkillStatePush;
import game.proto.MapSkillTickPush;
import game.proto.SkillEffectKind;
import game.proto.SkillHitEffect;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.MapActorGmCombatAnswer;
import game.rpc.proto.MapActorGmCombatAsk;
import game.rpc.proto.MapActorRespawnAnswer;
import game.rpc.proto.MapActorUsePotionAnswer;
import game.rpc.proto.MapActorUseSkillAnswer;
import game.rpc.proto.MapActorUseSkillAsk;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import lombok.Getter;

/*
 功能：场景战斗协调门面组件（协调 SkillPipeline / EffectEngine / DamageSettlementEngine / 持续区域 / 陷阱 / 召唤物 AI / 喝药复活与战斗 GM）。
 */
public final class MapModCombat extends AbsMapModule {
    @Getter
    private final EffectEngine effectEngine = new EffectEngine();
    @Getter
    private final DamageSettlementEngine damageEngine = new DamageSettlementEngine();
    @Getter
    private final SkillPipeline skillPipeline = new SkillPipeline();

    private int nextZoneObjectId = 1;
    private final List<ActiveDotZone> activeDotZones = new ArrayList<>();
    private final List<ActiveTrapZone> activeTraps = new ArrayList<>();
    private final List<MapSummonEntity> activeSummons = new ArrayList<>();
    private int summonAiAccumMillis;

    public MapModCombat(MapWorldEngine scene) {
        super(scene);
    }

    @Override
    public void onPlayerLeave(MapPlayerEntity player, long nowMillis) {
        skillPipeline.interruptCast(scene, player, false, false, true);
        removeDotZonesOfCaster(player.getEntityId());
        removeTrapsOfCaster(player.getEntityId());
        removeSummonsOfOwner(player.getEntityId());
    }

    /*
     功能：50ms 场景战斗心跳——驱动持续区域跳伤、地面陷阱触发与召唤物平滑移动及协战 AI。
     */
    @Override
    public void onTick(long nowMillis, int deltaMillis) {
        tickDotZones(nowMillis);
        tickTraps(nowMillis);
        tickSummons(nowMillis, deltaMillis);
    }

    /*
     功能：玩家释放技能入口（委托 SkillPipeline 全配置化管线执行）。
     */
    public MapActorUseSkillAnswer useSkill(MapActorUseSkillAsk ask) {
        MapPlayerEntity caster = scene.getModObjs().getPlayer(ask.getRoleId());
        if (caster == null) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        return skillPipeline.castPlayerSkill(
                scene, caster, ask.getSkillId(), ask.getTargetEntityId(), ask.getX(), ask.getY(), GameClock.nowMillis()
        );
    }

    /*
     功能：怪物或召唤物释放技能入口（100% 复用 SkillPipeline）。
     */
    public void castNpcSkill(
            MapEntityBase caster,
            SkillConfig skillConfig,
            MapEntityBase target,
            double castX,
            double castY,
            long nowMillis
    ) {
        skillPipeline.castNpcSkill(scene, caster, skillConfig, target, castX, castY, nowMillis);
    }

    /*
     功能：玩家主动取消当前引导或前摇施法。
     */
    public ErrorCode interruptPlayerSkill(long roleId) {
        MapPlayerEntity player = scene.getModObjs().getPlayer(roleId);
        if (player == null) {
            return ErrorCode.MapNotFound;
        }
        skillPipeline.interruptCast(scene, player, false, false, true);
        return ErrorCode.ErrOk;
    }

    public void interruptCastOnMove(MapEntityBase entity) {
        skillPipeline.interruptCast(scene, entity, true, false, false);
    }

    public void interruptCastOnControl(MapEntityBase entity) {
        skillPipeline.interruptCast(scene, entity, false, true, false);
    }

    // ==================== 持续区域 / 地面陷阱 / 召唤物生成与清理 ====================

    public void spawnDotZone(
            MapEntityBase caster,
            int skillId,
            boolean followCaster,
            double centerX,
            double centerY,
            SpawnDotZoneParam param,
            long nowMillis
    ) {
        int objectId = nextZoneObjectId++;
        boolean friendly = param.faction() == SpawnDotZoneParam.FactionKind.ALLY;
        ActiveDotZone zone = new ActiveDotZone(
                objectId,
                caster.getEntityId(),
                skillId,
                followCaster,
                centerX,
                centerY,
                param.radius(),
                param.intervalMs(),
                nowMillis,
                nowMillis + param.durationMs(),
                param.tickEffectIds(),
                param.tickBuffIds(),
                friendly
        );
        activeDotZones.add(zone);
        scene.getModAoi().sendToAoi(caster, MapSkillEffectPush.newBuilder()
                .setKind(SkillEffectKind.FxZoneSpawn)
                .setCasterId(caster.getEntityId())
                .setSkillId(skillId)
                .setFromX((int) Math.round(centerX))
                .setFromY((int) Math.round(centerY))
                .setToX((int) Math.round(centerX))
                .setToY((int) Math.round(centerY))
                .setDurationMs(param.durationMs())
                .setRadius(param.radius())
                .setObjectId(objectId)
                .setFriendly(friendly)
                .build());
    }

    public void spawnTrap(
            MapEntityBase caster,
            int skillId,
            double x,
            double y,
            SpawnTrapParam param,
            long nowMillis
    ) {
        // 超过同一施法者 maxTraps 上限时顶掉最早的一个陷阱
        List<ActiveTrapZone> ownTraps = new ArrayList<>();
        for (ActiveTrapZone trap : activeTraps) {
            if (trap.getCasterEntityId() == caster.getEntityId()) {
                ownTraps.add(trap);
            }
        }
        while (ownTraps.size() >= param.maxTraps()) {
            ActiveTrapZone oldest = ownTraps.removeFirst();
            activeTraps.remove(oldest);
            broadcastTrapEnd(caster, oldest);
        }

        int objectId = nextZoneObjectId++;
        ActiveTrapZone trap = new ActiveTrapZone(
                objectId,
                caster.getEntityId(),
                skillId,
                x,
                y,
                param.triggerRadius(),
                param.effectRadius(),
                nowMillis + param.armDelayMs(),
                nowMillis + param.durationMs(),
                param.triggerEffectIds(),
                param.triggerBuffIds()
        );
        activeTraps.add(trap);
        scene.getModAoi().sendToAoi(caster, MapSkillEffectPush.newBuilder()
                .setKind(SkillEffectKind.FxTrapSpawn)
                .setCasterId(caster.getEntityId())
                .setSkillId(skillId)
                .setFromX((int) Math.round(x))
                .setFromY((int) Math.round(y))
                .setToX((int) Math.round(x))
                .setToY((int) Math.round(y))
                .setDurationMs(param.durationMs())
                .setRadius(param.triggerRadius())
                .setObjectId(objectId)
                .build());
    }

    public void spawnSummon(MapEntityBase owner, SummonUnitParam param, long nowMillis) {
        SummonConfig config = CombatConfigModule.getSummon(param.summonConfigId());
        if (config == null) {
            return;
        }
        int maxCount = param.maxCount() > 0 ? param.maxCount() : Math.max(1, config.maxCount);
        List<MapSummonEntity> ownSummons = new ArrayList<>();
        for (MapSummonEntity s : activeSummons) {
            if (s.getOwnerEntityId() == owner.getEntityId() && s.getSummonConfigId() == config.id) {
                ownSummons.add(s);
            }
        }
        while (ownSummons.size() >= maxCount) {
            MapSummonEntity oldest = ownSummons.removeFirst();
            destroySummon(oldest);
        }

        double[] pos = scene.getModAoi().getGrid().findNearestWalkable(owner.getX() + 64, owner.getY() + 32);
        MapSummonEntity summon = new MapSummonEntity(
                scene.getModObjs().allocateEntityId(),
                config,
                owner,
                param.inheritAtkPct(),
                param.inheritHpPct(),
                param.durationMs(),
                pos[0],
                pos[1],
                nowMillis
        );
        activeSummons.add(summon);
        scene.getModObjs().addSummon(summon);
        List<MapPlayerEntity> watchers = scene.getModAoi().addObject(summon);
        if (!watchers.isEmpty()) {
            scene.getModAoi().sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addAddEntities(summon.toProto(nowMillis))
                    .build(), 0L);
        }
    }

    public void handleSummonDeath(MapSummonEntity summon, long nowMillis) {
        summon.getBuffs().onOwnerDeath(scene, nowMillis);
        destroySummon(summon);
    }

    public void removeDotZonesOfCaster(int casterEntityId) {
        Iterator<ActiveDotZone> it = activeDotZones.iterator();
        while (it.hasNext()) {
            ActiveDotZone zone = it.next();
            if (zone.getCasterEntityId() == casterEntityId) {
                it.remove();
                MapEntityBase caster = scene.getModObjs().getEntity(casterEntityId);
                if (caster != null) {
                    broadcastZoneEnd(caster, zone);
                }
            }
        }
    }

    public void removeTrapsOfCaster(int casterEntityId) {
        Iterator<ActiveTrapZone> it = activeTraps.iterator();
        while (it.hasNext()) {
            ActiveTrapZone trap = it.next();
            if (trap.getCasterEntityId() == casterEntityId) {
                it.remove();
                MapEntityBase caster = scene.getModObjs().getEntity(casterEntityId);
                if (caster != null) {
                    broadcastTrapEnd(caster, trap);
                }
            }
        }
    }

    public void removeSummonsOfOwner(int ownerEntityId) {
        List<MapSummonEntity> toRemove = new ArrayList<>();
        for (MapSummonEntity summon : activeSummons) {
            if (summon.getOwnerEntityId() == ownerEntityId) {
                toRemove.add(summon);
            }
        }
        for (MapSummonEntity summon : toRemove) {
            destroySummon(summon);
        }
    }

    private void destroySummon(MapSummonEntity summon) {
        if (!activeSummons.remove(summon)) {
            return;
        }
        skillPipeline.interruptCast(scene, summon, false, false, true);
        summon.getBuffs().clearAllOnLeave(scene);
        scene.getEventBus().clearEntity(summon.getEntityId());
        scene.getModObjs().removeSummon(summon);
        List<MapPlayerEntity> watchers = scene.getModAoi().removeObject(summon);
        if (!watchers.isEmpty()) {
            scene.getModAoi().sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addDelEntityIds(summon.getEntityId())
                    .build(), 0L);
        }
    }

    // ==================== 喝药、死亡爆装与复活 ====================

    public MapActorUsePotionAnswer usePotion(long roleId, int itemId) {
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
        int recover = 0;
        if (itemConfig.type == 6) {
            SkillHitEffect healHit = damageEngine.settleHeal(scene, player, player, itemConfig.num);
            recover = healHit != null ? healHit.getValue() : 0;
        } else if (itemConfig.type == 7) {
            int before = player.getMp();
            player.setMp(before + itemConfig.num);
            recover = player.getMp() - before;
            scene.getModAoi().broadcastEntityStat(player);
        }
        return MapActorUsePotionAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRecover(recover)
                .build();
    }

    public void handlePlayerDeath(MapPlayerEntity victim, MapEntityBase killer, long nowMillis) {
        // 1. 中断施法、清理持续区域/陷阱/召唤物、执行 deathRemove Buff 清理并清空路径
        skillPipeline.interruptCast(scene, victim, false, false, true);
        removeDotZonesOfCaster(victim.getEntityId());
        removeTrapsOfCaster(victim.getEntityId());
        removeSummonsOfOwner(victim.getEntityId());
        victim.getBuffs().onOwnerDeath(scene, nowMillis);
        victim.getPath().clear();

        // 2. 佩戴死亡爆装神兵（屠龙宝刀 1107）时爆出地面掉落并跑马灯全服播报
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

        // 3. 记录复活就绪时间并向阵亡玩家推送死亡弹窗信息
        long respawnReadyAtMillis = nowMillis + Math.max(1, globalConfig.respawnCooldownSec) * 1000L;
        victim.setRespawnReadyAtMillis(respawnReadyAtMillis);
        String killerName = resolveKillerName(killer);
        scene.getTransport().sendToPlayer(victim.getRoleId(), victim.getSectorId(), MapPlayerDeadPush.newBuilder()
                .setKillerName(killerName)
                .setDroppedItemId(droppedItemId)
                .setRespawnReadyAtMillis(respawnReadyAtMillis)
                .setInPlaceGold(globalConfig.respawnInPlaceGold)
                .build());
    }

    public MapActorRespawnAnswer respawnPlayer(long roleId, boolean inPlace) {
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

        GlobalConfig globalConfig = LegendConfigModule.getGlobal();
        if (scene.getMapId() == globalConfig.safeZoneMapId && !scene.isCrossMap()) {
            player.reviveFull(globalConfig.safeZoneCenterX, globalConfig.safeZoneCenterY);
            scene.getModAoi().updateEntityAoi(player, nowMillis);
            scene.getModAoi().broadcastEntityStat(player);
            scene.getModAoi().sendToAoi(player, MapMovePush.newBuilder()
                    .setEntityId(player.getEntityId())
                    .setX((int) Math.round(player.getX()))
                    .setY((int) Math.round(player.getY()))
                    .build());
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

    // ==================== 战斗 GM 串行执行入口 ====================

    public MapActorGmCombatAnswer executeGmCombat(MapActorGmCombatAsk ask) {
        MapPlayerEntity player = scene.getModObjs().getPlayer(ask.getRoleId());
        if (player == null) {
            return MapActorGmCombatAnswer.newBuilder().setOk(false).setMessage("角色当前不在场景中").build();
        }
        long nowMillis = GameClock.nowMillis();
        String op = ask.getOp() != null ? ask.getOp().trim().toLowerCase() : "";
        List<String> args = ask.getArgsList();

        return switch (op) {
            case "resetcd" -> {
                player.getSkillState().resetAll();
                scene.getTransport().sendToPlayer(
                        player.getRoleId(),
                        player.getSectorId(),
                        MapSkillStatePush.newBuilder().setResetAll(true).build()
                );
                yield gmOk("已清空全部技能冷却、补满充能并重置连招");
            }
            case "full" -> {
                player.setHp(player.getHpMax());
                player.setMp(player.getMpMax());
                int removed = player.getBuffs().dispel(
                        scene, DispelBuffParam.DispelKind.DEBUFF_ALL, 99, 0, nowMillis, 0, null
                );
                // 连不可驱散的负面/硬控也一并清理
                for (var inst : new ArrayList<>(player.getBuffs().getAllBuffs())) {
                    int cat = inst.getConfig().category;
                    if (cat == 2 || cat == 3) {
                        if (player.getBuffs().removeBuffByInstanceId(scene, inst.getInstanceId(), BuffRemoveReason.MANUAL, nowMillis, 0, null)) {
                            removed++;
                        }
                    }
                }
                scene.getModAoi().broadcastEntityStat(player);
                scene.getModBuff().flushDirtySyncs();
                yield gmOk("已恢复满血满蓝（HP=" + player.getHp() + "/" + player.getHpMax()
                        + " MP=" + player.getMp() + "/" + player.getMpMax() + "），清除负面/控制 Buff " + removed + " 个");
            }
            case "addbuff" -> {
                if (args.isEmpty()) {
                    yield gmFail("缺少 buffId 参数");
                }
                int buffId = Integer.parseInt(args.get(0));
                int layer = args.size() >= 2 ? Math.max(1, Integer.parseInt(args.get(1))) : 1;
                String targetSpec = args.size() >= 3 ? args.get(2) : "self";
                MapEntityBase target = resolveGmTarget(player, targetSpec);
                if (target == null) {
                    yield gmFail("未找到目标实体（请先攻击/选中一个目标或使用 self）");
                }
                if (CombatConfigModule.getBuff(buffId) == null) {
                    yield gmFail("BuffConfig 中不存在 buffId=" + buffId);
                }
                BuffAddResult res = target.getBuffs().addBuff(scene, player, buffId, layer, 0, nowMillis, 0, null);
                scene.getModBuff().flushDirtySyncs();
                yield gmOk("对实体[" + target.getEntityId() + "] 施加 Buff " + buffId + " x" + layer + " -> " + res);
            }
            case "delbuff" -> {
                if (args.isEmpty()) {
                    yield gmFail("缺少 buffId 或 all 参数");
                }
                String buffSpec = args.get(0);
                String targetSpec = args.size() >= 2 ? args.get(1) : "self";
                MapEntityBase target = resolveGmTarget(player, targetSpec);
                if (target == null) {
                    yield gmFail("未找到目标实体");
                }
                int count;
                if ("all".equalsIgnoreCase(buffSpec)) {
                    count = target.getBuffs().clearAllCombatBuffs(scene, nowMillis);
                } else {
                    int buffId = Integer.parseInt(buffSpec);
                    count = target.getBuffs().removeAllByConfigId(scene, buffId, BuffRemoveReason.MANUAL, nowMillis, 0, null);
                }
                scene.getModBuff().flushDirtySyncs();
                yield gmOk("从实体[" + target.getEntityId() + "] 移除 Buff " + count + " 个");
            }
            case "stats" -> {
                String targetSpec = args.isEmpty() ? "self" : args.get(0);
                MapEntityBase target = resolveGmTarget(player, targetSpec);
                if (target == null) {
                    yield gmFail("未找到目标实体");
                }
                String report = "实体[" + target.getEntityId() + "] HP=" + target.getHp() + "/" + target.getHpMax()
                        + " MP=" + target.getMp() + "/" + target.getMpMax()
                        + " Shield=" + target.getBuffs().getTotalShield() + "/" + target.getBuffs().getTotalShieldMax()
                        + "\n" + target.getNumeric().formatDebugSummary()
                        + "\nBuffs: " + target.getBuffs().formatDebugSummary(nowMillis);
                yield gmOk(report);
            }
            case "dummy" -> {
                int count = args.isEmpty() ? 1 : Integer.parseInt(args.get(0));
                MapModTraining training = scene.getModule(MapModTraining.class);
                if (training == null) {
                    yield gmFail("当前场景未挂载木桩训练组件");
                }
                yield gmOk(training.spawnTempDummies(player, count, nowMillis));
            }
            case "dps" -> {
                boolean reset = !args.isEmpty() && "reset".equalsIgnoreCase(args.get(0));
                MapModTraining training = scene.getModule(MapModTraining.class);
                if (training == null) {
                    yield gmFail("当前场景未挂载木桩训练组件");
                }
                yield gmOk(training.queryOrResetDps(player, reset));
            }
            default -> gmFail("未知战斗 GM 操作: " + op);
        };
    }

    // ==================== 阵营与范围筛选辅助 ====================

    public boolean isHostile(MapEntityBase attacker, MapEntityBase target) {
        if (attacker == null || target == null || attacker == target) {
            return false;
        }
        if (target.getType() == MapEntityType.EntityDropItem) {
            return false;
        }
        if (target.getType() == MapEntityType.EntityDummy) {
            return attacker.getType() == MapEntityType.EntityPlayer || attacker.getType() == MapEntityType.EntitySummon;
        }
        if (attacker.getType() == MapEntityType.EntityMonster) {
            return target.getType() == MapEntityType.EntityPlayer || target.getType() == MapEntityType.EntitySummon;
        }
        if (target.getType() == MapEntityType.EntityMonster) {
            return true;
        }
        return !isFriendly(attacker, target);
    }

    public boolean isFriendly(MapEntityBase a, MapEntityBase b) {
        if (a == null || b == null) {
            return false;
        }
        if (a == b) {
            return true;
        }
        if (a.getType() == MapEntityType.EntityMonster && b.getType() == MapEntityType.EntityMonster) {
            return true;
        }
        long teamA = resolveTeamId(a);
        long teamB = resolveTeamId(b);
        if (teamA > 0L && teamA == teamB) {
            return true;
        }
        if (a instanceof MapSummonEntity summonA && summonA.getOwnerEntityId() == b.getEntityId()) {
            return true;
        }
        if (b instanceof MapSummonEntity summonB && summonB.getOwnerEntityId() == a.getEntityId()) {
            return true;
        }
        if (a instanceof MapSummonEntity summonA && b instanceof MapSummonEntity summonB) {
            return summonA.getOwnerEntityId() == summonB.getOwnerEntityId();
        }
        return false;
    }

    public boolean isPkBlockedBySafeZone(MapEntityBase attacker, MapEntityBase target) {
        boolean attackerPlayerSide = attacker.getType() == MapEntityType.EntityPlayer
                || attacker.getType() == MapEntityType.EntitySummon;
        boolean targetPlayerSide = target.getType() == MapEntityType.EntityPlayer
                || target.getType() == MapEntityType.EntitySummon;
        if (!attackerPlayerSide || !targetPlayerSide) {
            return false;
        }
        return LegendConfigModule.isInSafeZone(scene.getMapId(), attacker.getX(), attacker.getY())
                || LegendConfigModule.isInSafeZone(scene.getMapId(), target.getX(), target.getY());
    }

    public List<MapEntityBase> findEnemiesInRadius(MapEntityBase caster, double centerX, double centerY, int radius) {
        return skillPipeline.getTargetSelector().selectInCircle(scene, caster, centerX, centerY, radius, 1, 64);
    }

    public List<MapEntityBase> findAlliesInRadius(MapEntityBase caster, double centerX, double centerY, int radius) {
        return skillPipeline.getTargetSelector().selectInCircle(scene, caster, centerX, centerY, radius, 2, 64);
    }

    // ==================== 区域 / 陷阱 / 召唤物 Tick 实现 ====================

    private void tickDotZones(long nowMillis) {
        if (activeDotZones.isEmpty()) {
            return;
        }
        Iterator<ActiveDotZone> it = activeDotZones.iterator();
        while (it.hasNext()) {
            ActiveDotZone zone = it.next();
            MapEntityBase caster = scene.getModObjs().getEntity(zone.getCasterEntityId());
            if (caster == null || caster.isDead()) {
                it.remove();
                if (caster != null) {
                    broadcastZoneEnd(caster, zone);
                }
                continue;
            }
            if (nowMillis < zone.getNextTickMillis()) {
                continue;
            }

            double centerX = zone.isFollowCaster() ? caster.getX() : zone.getFixedX();
            double centerY = zone.isFollowCaster() ? caster.getY() : zone.getFixedY();
            List<MapEntityBase> targets = zone.isFriendly()
                    ? findAlliesInRadius(caster, centerX, centerY, zone.getRadius())
                    : findEnemiesInRadius(caster, centerX, centerY, zone.getRadius());
            List<SkillHitEffect> hits = new ArrayList<>();
            for (MapEntityBase target : targets) {
                EffectContext ctx = EffectContext.forSkill(
                        scene, caster, target, target, zone.getSkillId(), centerX, centerY, nowMillis, hits
                );
                effectEngine.executeList(ctx, zone.getTickEffectIds(), null);
                for (int buffId : zone.getTickBuffIds()) {
                    target.getBuffs().addBuff(scene, caster, buffId, 1, 0, nowMillis, 0, hits);
                }
            }
            if (!hits.isEmpty()) {
                scene.getModAoi().sendToAoi(caster, MapSkillTickPush.newBuilder()
                        .setCasterId(caster.getEntityId())
                        .setSkillId(zone.getSkillId())
                        .setX((int) Math.round(centerX))
                        .setY((int) Math.round(centerY))
                        .setObjectId(zone.getObjectId())
                        .addAllHits(hits)
                        .build());
            }

            zone.advanceNextTick();
            if (zone.getNextTickMillis() > zone.getExpireAtMillis()) {
                it.remove();
                broadcastZoneEnd(caster, zone);
            }
        }
    }

    private void tickTraps(long nowMillis) {
        if (activeTraps.isEmpty()) {
            return;
        }
        Iterator<ActiveTrapZone> it = activeTraps.iterator();
        while (it.hasNext()) {
            ActiveTrapZone trap = it.next();
            MapEntityBase caster = scene.getModObjs().getEntity(trap.getCasterEntityId());
            if (caster == null || caster.isDead() || nowMillis >= trap.getExpireAtMillis()) {
                it.remove();
                if (caster != null) {
                    broadcastTrapEnd(caster, trap);
                }
                continue;
            }
            if (!trap.isArmed(nowMillis)) {
                continue;
            }
            List<MapEntityBase> triggered = findEnemiesInRadius(caster, trap.getX(), trap.getY(), trap.getTriggerRadius());
            if (triggered.isEmpty()) {
                continue;
            }
            // 敌人踩中触发半径：引爆 effectRadius 范围内全部敌人并销毁陷阱
            it.remove();
            List<MapEntityBase> affected = findEnemiesInRadius(caster, trap.getX(), trap.getY(), trap.getEffectRadius());
            List<SkillHitEffect> hits = new ArrayList<>();
            for (MapEntityBase enemy : affected) {
                EffectContext ctx = EffectContext.forSkill(
                        scene, caster, enemy, enemy, trap.getSkillId(), trap.getX(), trap.getY(), nowMillis, hits
                );
                effectEngine.executeList(ctx, trap.getTriggerEffectIds(), null);
                for (int buffId : trap.getTriggerBuffIds()) {
                    enemy.getBuffs().addBuff(scene, caster, buffId, 1, 0, nowMillis, 0, hits);
                }
            }
            scene.getModAoi().sendToAoi(caster, MapSkillEffectPush.newBuilder()
                    .setKind(SkillEffectKind.FxTrapTrigger)
                    .setCasterId(caster.getEntityId())
                    .setSkillId(trap.getSkillId())
                    .setFromX((int) Math.round(trap.getX()))
                    .setFromY((int) Math.round(trap.getY()))
                    .setToX((int) Math.round(trap.getX()))
                    .setToY((int) Math.round(trap.getY()))
                    .setRadius(trap.getEffectRadius())
                    .setObjectId(trap.getObjectId())
                    .build());
            if (!hits.isEmpty()) {
                scene.getModAoi().sendToAoi(caster, MapSkillTickPush.newBuilder()
                        .setCasterId(caster.getEntityId())
                        .setSkillId(trap.getSkillId())
                        .setX((int) Math.round(trap.getX()))
                        .setY((int) Math.round(trap.getY()))
                        .setObjectId(trap.getObjectId())
                        .addAllHits(hits)
                        .build());
            }
        }
    }

    private void tickSummons(long nowMillis, int deltaMillis) {
        if (activeSummons.isEmpty()) {
            return;
        }
        double deltaSec = Math.max(0.01, deltaMillis / 1000.0);
        summonAiAccumMillis += deltaMillis;
        boolean runAi = summonAiAccumMillis >= 200;
        if (runAi) {
            summonAiAccumMillis = 0;
        }

        List<MapSummonEntity> expired = new ArrayList<>();
        for (MapSummonEntity summon : activeSummons) {
            MapEntityBase owner = scene.getModObjs().getEntity(summon.getOwnerEntityId());
            if (owner == null || owner.isDead() || summon.isDead()
                    || (summon.getExpireAtMillis() > 0L && nowMillis >= summon.getExpireAtMillis())) {
                expired.add(summon);
                continue;
            }
            if (summon.advanceMovement(deltaSec)) {
                scene.getModAoi().updateEntityAoi(summon, nowMillis);
            }
            if (runAi && nowMillis >= summon.getNextAiActionMillis() && !summon.isStunned()) {
                tickSummonAi(summon, owner, nowMillis);
            }
        }
        for (MapSummonEntity summon : expired) {
            destroySummon(summon);
        }
    }

    private void tickSummonAi(MapSummonEntity summon, MapEntityBase owner, long nowMillis) {
        double distOwner = MapWorldEngine.dist(summon.getX(), summon.getY(), owner.getX(), owner.getY());
        // 1. 距离主人超过 900px 直接瞬移回主人身边
        if (distOwner > 900.0) {
            double[] pos = scene.getModAoi().getGrid().findNearestWalkable(owner.getX() + 48, owner.getY() + 32);
            summon.getPath().clear();
            summon.setPosition(pos[0], pos[1]);
            scene.getModAoi().updateEntityAoi(summon, nowMillis);
            scene.getModAoi().sendToAoi(summon, MapMovePush.newBuilder()
                    .setEntityId(summon.getEntityId())
                    .setX((int) Math.round(pos[0]))
                    .setY((int) Math.round(pos[1]))
                    .build());
            summon.setNextAiActionMillis(nowMillis + 500L);
            return;
        }

        // 2. 优先锁定主人当前攻击目标，其次索敌周边 360px 敌对怪物或测试木桩
        MapEntityBase target = null;
        if (owner instanceof MapPlayerEntity ownerPlayer && ownerPlayer.getLastAttackTargetEntityId() > 0) {
            MapEntityBase cand = scene.getModObjs().getEntity(ownerPlayer.getLastAttackTargetEntityId());
            if (cand != null && !cand.isDead() && isHostile(summon, cand)
                    && MapWorldEngine.dist(owner.getX(), owner.getY(), cand.getX(), cand.getY()) <= 500.0) {
                target = cand;
            }
        }
        if (target == null) {
            List<MapEntityBase> enemies = findEnemiesInRadius(summon, summon.getX(), summon.getY(), 360);
            for (MapEntityBase cand : enemies) {
                if (cand.getType() == MapEntityType.EntityMonster || cand.getType() == MapEntityType.EntityDummy) {
                    target = cand;
                    break;
                }
            }
        }

        if (target != null) {
            double distTarget = MapWorldEngine.dist(summon.getX(), summon.getY(), target.getX(), target.getY());
            if (distTarget <= summon.getAttackRange() + 32) {
                int skillId = summon.getSkillIds().isEmpty() ? 9001 : summon.getSkillIds().getFirst();
                SkillConfig skill = CombatConfigModule.getSkill(skillId);
                if (skill != null) {
                    castNpcSkill(summon, skill, target, target.getX(), target.getY(), nowMillis);
                    summon.setNextAiActionMillis(nowMillis + Math.max(1200L, skill.cdMs));
                    return;
                }
            } else if (summon.canMove()) {
                moveEntityToward(summon, target.getX(), target.getY());
                summon.setNextAiActionMillis(nowMillis + 450L);
                return;
            }
        }

        // 3. 无目标且距主人超过 240px 时跟随回到主人身边
        if (distOwner > 240.0 && summon.canMove()) {
            moveEntityToward(summon, owner.getX(), owner.getY());
        }
        summon.setNextAiActionMillis(nowMillis + 500L);
    }

    private void moveEntityToward(MapEntityBase entity, double destX, double destY) {
        List<MapPoint> path = scene.getModAoi().findPath(entity.getX(), entity.getY(), destX, destY);
        if (!path.isEmpty()) {
            entity.getPath().clear();
            entity.getPath().addAll(path);
            scene.getModAoi().sendToAoi(entity, MapMovePush.newBuilder()
                    .setEntityId(entity.getEntityId())
                    .setX((int) Math.round(entity.getX()))
                    .setY((int) Math.round(entity.getY()))
                    .addAllPath(path)
                    .build());
        }
    }

    private void broadcastZoneEnd(MapEntityBase caster, ActiveDotZone zone) {
        scene.getModAoi().sendToAoi(caster, MapSkillEffectPush.newBuilder()
                .setKind(SkillEffectKind.FxZoneEnd)
                .setCasterId(zone.getCasterEntityId())
                .setSkillId(zone.getSkillId())
                .setObjectId(zone.getObjectId())
                .build());
        scene.getModAoi().sendToAoi(caster, MapSkillOverPush.newBuilder()
                .setCasterId(zone.getCasterEntityId())
                .setSkillId(zone.getSkillId())
                .build());
    }

    private void broadcastTrapEnd(MapEntityBase caster, ActiveTrapZone trap) {
        scene.getModAoi().sendToAoi(caster, MapSkillEffectPush.newBuilder()
                .setKind(SkillEffectKind.FxTrapEnd)
                .setCasterId(trap.getCasterEntityId())
                .setSkillId(trap.getSkillId())
                .setObjectId(trap.getObjectId())
                .build());
    }

    private MapEntityBase resolveGmTarget(MapPlayerEntity player, String targetSpec) {
        if (targetSpec == null || targetSpec.isBlank() || "self".equalsIgnoreCase(targetSpec)) {
            return player;
        }
        if ("target".equalsIgnoreCase(targetSpec)) {
            if (player.getLastAttackTargetEntityId() > 0) {
                MapEntityBase target = scene.getModObjs().getEntity(player.getLastAttackTargetEntityId());
                if (target != null) {
                    return target;
                }
            }
            List<MapEntityBase> nearby = findEnemiesInRadius(player, player.getX(), player.getY(), 400);
            return nearby.isEmpty() ? null : nearby.getFirst();
        }
        try {
            int entityId = Integer.parseInt(targetSpec);
            return scene.getModObjs().getEntity(entityId);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static long resolveTeamId(MapEntityBase entity) {
        if (entity instanceof MapPlayerEntity player) {
            return player.getTeamId();
        }
        if (entity instanceof MapSummonEntity summon) {
            return summon.getOwnerTeamId();
        }
        return 0L;
    }

    private static String resolveKillerName(MapEntityBase killer) {
        if (killer instanceof MapPlayerEntity killerPlayer) {
            return killerPlayer.getNickname();
        }
        if (killer instanceof MapSummonEntity summon) {
            return summon.getName();
        }
        if (killer instanceof game.game.modules.map.engine.MapMonsterEntity monster) {
            return monster.getName();
        }
        return "未知强敌";
    }

    private static MapActorGmCombatAnswer gmOk(String msg) {
        return MapActorGmCombatAnswer.newBuilder().setOk(true).setMessage(msg).build();
    }

    private static MapActorGmCombatAnswer gmFail(String msg) {
        return MapActorGmCombatAnswer.newBuilder().setOk(false).setMessage(msg).build();
    }
}
