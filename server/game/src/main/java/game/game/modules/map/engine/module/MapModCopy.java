package game.game.modules.map.engine.module;

import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/*
 功能：动态副本玩法组件（仅副本场景按需挂载），负责入图白名单准入校验与无人超时自动销毁通知。
 */
public final class MapModCopy extends AbsMapModule {
    // 副本创建后始终无人进入的空闲自动销毁阈值（毫秒）
    private static final long COPY_IDLE_EXPIRE_MILLIS = 60_000L;

    // 副本允许进入的角色 ID 白名单（空集合表示不限制）
    private final Set<Long> allowedCopyRoleIdSet;
    // 副本进入空房状态的起始时间戳（毫秒）
    private long copyEmptySinceMillis;
    // 副本创建以来是否已有至少一名玩家进入过
    private boolean hadPlayerEntered;

    public MapModCopy(MapWorldEngine scene, List<Long> allowedRoleIds) {
        super(scene);
        this.allowedCopyRoleIdSet = (allowedRoleIds != null && !allowedRoleIds.isEmpty())
                ? new HashSet<>(allowedRoleIds)
                : Set.of();
    }

    /*
     功能：记录副本创建时间作为初始空房计时起点。
     */
    @Override
    public void onInit(long nowMillis) {
        this.copyEmptySinceMillis = nowMillis;
    }

    /*
     功能：校验指定角色是否位于副本准入白名单内。
     */
    public boolean isPlayerAllowed(long roleId) {
        return allowedCopyRoleIdSet.isEmpty() || allowedCopyRoleIdSet.contains(roleId);
    }

    /*
     功能：玩家进入副本时标记已有人入场并清除空房计时。
     */
    @Override
    public void onPlayerEnter(MapPlayerEntity player, long nowMillis) {
        hadPlayerEntered = true;
        copyEmptySinceMillis = 0L;
    }

    /*
     功能：最后一名玩家离开副本时立即触发空房自动销毁回调。
     */
    @Override
    public void onPlayerLeave(MapPlayerEntity player, long nowMillis) {
        if (scene.getModObjs().isPlayersEmpty()) {
            copyEmptySinceMillis = nowMillis;
            scene.getTransport().onCopyMapExpiredOrEmpty(scene.getMapIndex());
        }
    }

    /*
     功能：巡检副本创建后超过 60 秒仍无人进入时自动触发销毁回调。
     */
    @Override
    public void onTick(long nowMillis, int dtMillis) {
        if (!hadPlayerEntered
                && scene.getModObjs().isPlayersEmpty()
                && nowMillis - copyEmptySinceMillis >= COPY_IDLE_EXPIRE_MILLIS) {
            scene.getTransport().onCopyMapExpiredOrEmpty(scene.getMapIndex());
        }
    }
}
