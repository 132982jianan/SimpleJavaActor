package game.game.modules.map.engine.module;

import game.common.modules.combat.config.CombatConfigModule;
import game.common.modules.combat.config.NumericType;
import game.common.xls.SkillConfig;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.game.modules.map.engine.buff.BuffContainer;
import game.game.modules.map.engine.buff.BuffRemoveReason;
import game.proto.EntityNumericState;
import game.proto.MapBuffChange;
import game.proto.MapBuffChangePush;
import game.proto.MapNumericSyncPush;
import game.proto.NumericValue;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/*
 功能：场景级 Buff 与属性同步管理组件（负责 Buff 实例发号、玩家被动/光环挂载切换、长效 Buff 恢复与每 50ms Tick 批量 AOI 同步）。
 */
public final class MapModBuff extends AbsMapModule {
    private int nextBuffInstanceId = 1;
    private final Set<Integer> dirtyBuffEntityIdSet = new LinkedHashSet<>();

    public MapModBuff(MapWorldEngine scene) {
        super(scene);
    }

    /*
     功能：分配本场景内唯一递增 Buff 实例 ID。
     */
    public int allocateBuffInstanceId() {
        return nextBuffInstanceId++;
    }

    /*
     功能：标记实体的 Buff 队列存在待推送变化。
     */
    public void markEntityDirty(MapEntityBase entity) {
        if (entity != null) {
            dirtyBuffEntityIdSet.add(entity.getEntityId());
        }
    }

    /*
     功能：玩家入图时恢复长效持久化 Buff 并挂载所有已启用的被动/光环技能 Buff。
     */
    @Override
    public void onPlayerEnter(MapPlayerEntity player, long nowMillis) {
        player.getBuffs().restorePersistentBuffs(scene, player.getInitialSavedBuffs(), nowMillis);
        syncPlayerPassiveBuffs(player, nowMillis);
        flushDirtySyncs();
        // 首次入图主动推一次完整自身面板属性
        sendSelfPanel(player);
    }

    /*
     功能：玩家离图时清理场景内 Buff 定时器、可回滚状态与事件监听器。
     */
    @Override
    public void onPlayerLeave(MapPlayerEntity player, long nowMillis) {
        dirtyBuffEntityIdSet.remove(player.getEntityId());
        player.getBuffs().clearAllOnLeave(scene);
        scene.getEventBus().clearEntity(player.getEntityId());
    }

    /*
     功能：每 50ms 场景 Tick 末尾批量合并推送脏 Buff 变更与脏属性/护盾/状态位增量。
     */
    @Override
    public void onTick(long nowMillis, int deltaMillis) {
        flushDirtySyncs();
    }

    /*
     功能：按玩家已学技能与 disabledPassives 列表同步挂载或卸载被动/光环 Buff（原因 MANUAL）。
     */
    public void syncPlayerPassiveBuffs(MapPlayerEntity player, long nowMillis) {
        Set<Integer> desiredBuffIds = new LinkedHashSet<>();
        for (int skillId : player.getLearnedSkills()) {
            SkillConfig skill = CombatConfigModule.getSkill(skillId);
            if (skill == null || (skill.category != 3 && skill.category != 4)) {
                continue;
            }
            if (player.isPassiveDisabled(skillId)) {
                continue;
            }
            desiredBuffIds.addAll(skill.passiveBuffs);
        }

        // 1. 移除已关闭或不属于当前职业的旧被动/光环 Buff（category 4 或 5，非他人光环增益）
        List<Integer> toRemove = new ArrayList<>();
        for (var inst : player.getBuffs().getAllBuffs()) {
            int cat = inst.getConfig().category;
            if ((cat == 4 || (cat == 5 && inst.getConfig().durationMs == 0))
                    && !desiredBuffIds.contains(inst.getConfig().id)) {
                toRemove.add(inst.getInstanceId());
            }
        }
        for (int instId : toRemove) {
            player.getBuffs().removeBuffByInstanceId(scene, instId, BuffRemoveReason.MANUAL, nowMillis, 0, null);
        }

        // 2. 挂载尚未存在的被动/光环 Buff
        for (int buffId : desiredBuffIds) {
            if (!player.getBuffs().hasBuff(buffId)) {
                player.getBuffs().addBuff(scene, player, buffId, 1, 0, nowMillis, 0, null);
            }
        }
    }

    /*
     功能：立即刷新所有脏实体的 Buff 增量推送与属性/护盾/状态位增量推送。
     */
    public void flushDirtySyncs() {
        // 1. 批量推送 Buff 增/改/删变更（区分 AOI 广播与仅自身可见）
        if (!dirtyBuffEntityIdSet.isEmpty()) {
            List<Integer> entityIds = new ArrayList<>(dirtyBuffEntityIdSet);
            dirtyBuffEntityIdSet.clear();
            for (int entityId : entityIds) {
                MapEntityBase entity = scene.getModObjs().getEntity(entityId);
                if (entity == null) {
                    continue;
                }
                List<BuffContainer.PendingBuffChange> changes = entity.getBuffs().drainPendingChanges();
                if (changes.isEmpty()) {
                    continue;
                }
                List<MapBuffChange> aoiList = new ArrayList<>();
                List<MapBuffChange> selfList = new ArrayList<>();
                for (BuffContainer.PendingBuffChange pending : changes) {
                    if (pending.broadcastType() == 2) {
                        aoiList.add(pending.change());
                    } else if (pending.broadcastType() == 1) {
                        selfList.add(pending.change());
                    }
                }
                if (!aoiList.isEmpty()) {
                    scene.getModAoi().sendToAoi(entity, MapBuffChangePush.newBuilder()
                            .setEntityId(entityId)
                            .addAllChanges(aoiList)
                            .build());
                }
                if (!selfList.isEmpty() && entity instanceof MapPlayerEntity player) {
                    scene.getTransport().sendToPlayer(player.getRoleId(), player.getSectorId(), MapBuffChangePush.newBuilder()
                            .setEntityId(entityId)
                            .addAllChanges(selfList)
                            .build());
                }
            }
        }

        // 2. 扫描场景所有可战斗实体，合并推送护盾/状态位/移速 AOI 变更与玩家自身面板变更
        for (MapEntityBase entity : scene.getModObjs().getAllCombatEntities()) {
            boolean aoiDirty = entity.getNumeric().isAoiDirty();
            boolean panelDirty = entity.getNumeric().isPanelDirty();
            if (!aoiDirty && !panelDirty) {
                continue;
            }
            entity.getNumeric().clearDirty();

            if (aoiDirty) {
                EntityNumericState state = EntityNumericState.newBuilder()
                        .setEntityId(entity.getEntityId())
                        .setShield(entity.getBuffs().getTotalShield())
                        .setShieldMax(entity.getBuffs().getTotalShieldMax())
                        .setStateFlags(entity.getNumeric().getStateFlags())
                        .setMoveSpeed(entity.getNumeric().getFinal(NumericType.MOVE_SPEED))
                        .build();
                scene.getModAoi().sendToAoi(entity, MapNumericSyncPush.newBuilder()
                        .addEntities(state)
                        .build());
                scene.getModAoi().broadcastEntityStat(entity);
            }
            if (panelDirty && entity instanceof MapPlayerEntity player) {
                sendSelfPanel(player);
            }
        }
    }

    /*
     功能：向玩家本人推送完整自身战斗属性面板。
     */
    public void sendSelfPanel(MapPlayerEntity player) {
        List<NumericValue> panel = player.getNumeric().buildPanelProto();
        EntityNumericState selfState = EntityNumericState.newBuilder()
                .setEntityId(player.getEntityId())
                .setShield(player.getBuffs().getTotalShield())
                .setShieldMax(player.getBuffs().getTotalShieldMax())
                .setStateFlags(player.getNumeric().getStateFlags())
                .setMoveSpeed(player.getNumeric().getFinal(NumericType.MOVE_SPEED))
                .build();
        scene.getTransport().sendToPlayer(player.getRoleId(), player.getSectorId(), MapNumericSyncPush.newBuilder()
                .addEntities(selfState)
                .addAllPanel(panel)
                .build());
    }
}
