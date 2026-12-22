package game.game.modules.map;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.map.actor.MapActor;
import game.game.modules.map.engine.SubLineRouteResult;
import game.game.modules.map.manager.MapActorManager;
import game.game.modules.map.manager.MapGameplayManager;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapChangeMapReq;
import game.proto.MapCopyMatchCancelReq;
import game.proto.MapCopyMatchStartReq;
import game.proto.MapEnterReq;
import game.proto.MapInspectPlayerReq;
import game.proto.MapLineInfo;
import game.proto.MapLineListReq;
import game.proto.MapMoveReq;
import game.proto.MapPickItemReq;
import game.proto.MapRespawnReq;
import game.proto.MapSwitchLineReq;
import game.proto.MapUseSkillReq;
import game.rpc.proto.MapActorChatAnswer;
import game.rpc.proto.MapActorChatAsk;
import game.rpc.proto.MapActorDropItemAnswer;
import game.rpc.proto.MapActorDropItemAsk;
import game.rpc.proto.MapActorEnterAnswer;
import game.rpc.proto.MapActorEnterAsk;
import game.rpc.proto.MapActorGmSpawnBossAnswer;
import game.rpc.proto.MapActorGmSpawnBossAsk;
import game.rpc.proto.MapActorInitAnswer;
import game.rpc.proto.MapActorInitAsk;
import game.rpc.proto.MapActorInspectAnswer;
import game.rpc.proto.MapActorInspectAsk;
import game.rpc.proto.MapActorLeaveAnswer;
import game.rpc.proto.MapActorLeaveAsk;
import game.rpc.proto.MapActorMoveAnswer;
import game.rpc.proto.MapActorMoveAsk;
import game.rpc.proto.MapActorPickItemAnswer;
import game.rpc.proto.MapActorPickItemAsk;
import game.rpc.proto.MapActorRespawnAnswer;
import game.rpc.proto.MapActorRespawnAsk;
import game.rpc.proto.MapActorShutdownAnswer;
import game.rpc.proto.MapActorShutdownAsk;
import game.rpc.proto.MapActorSyncPlayerAnswer;
import game.rpc.proto.MapActorSyncPlayerAsk;
import game.rpc.proto.MapActorTickAnswer;
import game.rpc.proto.MapActorTickAsk;
import game.rpc.proto.MapActorUsePotionAnswer;
import game.rpc.proto.MapActorUsePotionAsk;
import game.rpc.proto.MapActorUseSkillAnswer;
import game.rpc.proto.MapActorUseSkillAsk;
import game.rpc.proto.MapCheckValidAnswer;
import game.rpc.proto.MapCheckValidAsk;
import game.rpc.proto.MapCreateCopyAnswer;
import game.rpc.proto.MapCreateCopyAsk;
import game.rpc.proto.MapQueryLinesAnswer;
import game.rpc.proto.MapQueryLinesAsk;
import game.rpc.proto.MapReleaseLineReserveAnswer;
import game.rpc.proto.MapReleaseLineReserveAsk;
import game.rpc.proto.MapRouteLineAnswer;
import game.rpc.proto.MapRouteLineAsk;
import java.util.List;

/*
 功能：统一地图领域服务唯一入口（归属 :game 模块，本服 normal 与跨服 cross 共用一套同进程 MapActor 运行时与玩法处理器）。
 */
public final class MapService implements IService {
    // 托管本进程 MapActor 生命周期、静态分线调度、200ms Tick 驱动与场景引擎消息处理
    private MapActorManager mapActorManager;
    // 托管玩家地图进出、寻路、施法、切图/跨服迁移触发、复活、分线查询切换与副本匹配
    private MapGameplayManager mapGameplayManager;

    public static MapService getIns() {
        return SingletonFactory.getInst(MapService.class);
    }

    @Override
    public void onInit() {
        mapActorManager = SingletonFactory.getInst(MapActorManager.class);
        mapGameplayManager = SingletonFactory.getInst(MapGameplayManager.class);
    }

    /*
     功能：按普通服或跨服模式启动本进程常驻公共大地图基础分线与 200ms 场景心跳。
     */
    public void startMapsAndTicker(boolean crossMode) {
        mapGameplayManager.startMapsAndTicker(crossMode);
    }

    /*
     功能：优雅关闭本节点全部地图 Actor。
     */
    public void shutdownAllMaps(String reason) {
        mapActorManager.shutdownAllMaps(reason);
    }

    // ==================== 玩家地图玩法客户端请求入口 ====================

    /*
     功能：处理玩家进入当前绑定地图。
     */
    public void handleMapEnter(PlayerActor actor, MapEnterReq req) {
        mapGameplayManager.handleMapEnter(actor, req);
    }

    /*
     功能：处理玩家寻路移动。
     */
    public void handleMapMove(PlayerActor actor, MapMoveReq req) {
        mapGameplayManager.handleMapMove(actor, req);
    }

    /*
     功能：处理玩家释放战法道技能。
     */
    public void handleMapUseSkill(PlayerActor actor, MapUseSkillReq req) {
        mapGameplayManager.handleMapUseSkill(actor, req);
    }

    /*
     功能：处理玩家通过传送阵切换本服或跨服公共地图。
     */
    public void handleMapChangeMap(PlayerActor actor, MapChangeMapReq req) {
        mapGameplayManager.handleMapChangeMap(actor, req);
    }

    /*
     功能：处理玩家拾取地面掉落物品。
     */
    public void handleMapPickItem(PlayerActor actor, MapPickItemReq req) {
        mapGameplayManager.handleMapPickItem(actor, req);
    }

    /*
     功能：处理查看场景内目标玩家详情。
     */
    public void handleMapInspectPlayer(PlayerActor actor, MapInspectPlayerReq req) {
        mapGameplayManager.handleMapInspectPlayer(actor, req);
    }

    /*
     功能：处理提交跨服副本（魔龙巢穴）匹配。
     */
    public void handleCopyMatchStart(PlayerActor actor, MapCopyMatchStartReq req) {
        mapGameplayManager.handleCopyMatchStart(actor, req);
    }

    /*
     功能：处理取消跨服副本匹配。
     */
    public void handleCopyMatchCancel(PlayerActor actor, MapCopyMatchCancelReq req) {
        mapGameplayManager.handleCopyMatchCancel(actor, req);
    }

    /*
     功能：处理角色死亡后免费回城或消耗金币原地复活。
     */
    public void handleMapRespawn(PlayerActor actor, MapRespawnReq req) {
        mapGameplayManager.handleMapRespawn(actor, req);
    }

    /*
     功能：查询指定或当前静态地图的所有活跃分线摘要。
     */
    public void handleMapLineList(PlayerActor actor, MapLineListReq req) {
        mapGameplayManager.handleMapLineList(actor, req);
    }

    /*
     功能：切换当前地图分线（支持指定分线号或一键跟随队长分线）。
     */
    public void handleMapSwitchLine(PlayerActor actor, MapSwitchLineReq req) {
        mapGameplayManager.handleMapSwitchLine(actor, req);
    }

    /*
     功能：供 GM 指令调用的切线方法。
     */
    public String executeGmSwitchLine(PlayerActor actor, int targetLineId) {
        return mapGameplayManager.executeGmSwitchLine(actor, targetLineId);
    }

    /*
     功能：供 GM 指令调用的当前地图分线总览文本。
     */
    public String formatGmSubLineSummary(PlayerActor actor) {
        return mapGameplayManager.formatGmSubLineSummary(actor);
    }

    // ==================== 同进程 MapActor 调度与跨服地图 RPC 调度入口 ====================

    /*
     功能：公共大地图分线选线、按需动态扩线与原子预占。
     */
    public SubLineRouteResult routeLine(
            int mapId,
            int preferredLineId,
            boolean requireExactLine,
            boolean ignoreLoad
    ) {
        return mapActorManager.routeLine(mapId, preferredLineId, requireExactLine, ignoreLoad);
    }

    /*
     功能：跨进程 RPC 分线选线、动态扩线与原子预占（Center -> CrossGame）。
     */
    public MapRouteLineAnswer routeLine(MapRouteLineAsk ask) {
        return mapActorManager.routeLine(ask);
    }

    /*
     功能：只读查询指定静态地图所有活跃分线摘要。
     */
    public List<MapLineInfo> queryLines(int mapId) {
        return mapActorManager.queryLines(mapId);
    }

    /*
     功能：跨进程 RPC 查询静态地图活跃分线列表（Center -> CrossGame）。
     */
    public MapQueryLinesAnswer queryLines(MapQueryLinesAsk ask) {
        return mapActorManager.queryLines(ask);
    }

    /*
     功能：进图失败或中途登出时释放分线预占令牌。
     */
    public boolean releaseLineReservation(int mapId, int lineId, long reservationToken) {
        return mapActorManager.releaseLineReservation(mapId, lineId, reservationToken);
    }

    /*
     功能：跨进程 RPC 释放分线预占令牌。
     */
    public MapReleaseLineReserveAnswer releaseLineReservation(MapReleaseLineReserveAsk ask) {
        return mapActorManager.releaseLineReservation(ask);
    }

    /*
     功能：创建动态副本实例（Center -> CrossGame）。
     */
    public MapCreateCopyAnswer createCopyMap(MapCreateCopyAsk ask) {
        return mapActorManager.createCopyMap(ask);
    }

    /*
     功能：玩家离开本进程地图。
     */
    public MapActorLeaveAnswer leaveMap(MapActorLeaveAsk ask) {
        return mapActorManager.leaveMap(ask);
    }

    /*
     功能：异步向本进程地图地面丢弃物品。
     */
    public void postDropItem(MapActorDropItemAsk ask) {
        mapActorManager.postDropItem(ask);
    }

    /*
     功能：玩家在本进程地图内快捷喝药。
     */
    public MapActorUsePotionAnswer usePotion(MapActorUsePotionAsk ask) {
        return mapActorManager.usePotion(ask);
    }

    /*
     功能：异步同步角色装备/等级/称号/队伍变化到本进程地图实体。
     */
    public void postSyncPlayer(MapActorSyncPlayerAsk ask) {
        mapActorManager.postSyncPlayer(ask);
    }

    /*
     功能：广播本进程地图频道聊天。
     */
    public MapActorChatAnswer mapChat(MapActorChatAsk ask) {
        return mapActorManager.mapChat(ask);
    }

    /*
     功能：GM 立即召唤当前本进程地图世界 Boss。
     */
    public MapActorGmSpawnBossAnswer gmSpawnBoss(MapActorGmSpawnBossAsk ask) {
        return mapActorManager.gmSpawnBoss(ask);
    }

    // ==================== MapActor 邮箱内串行处理方法 ====================

    /*
     功能：MapActor 邮箱内幂等初始化场景引擎。
     */
    public MapActorInitAnswer handleMapInit(MapActor actor, MapActorInitAsk ask, boolean spawning) {
        return mapActorManager.handleMapInit(actor, ask, spawning);
    }

    /*
     功能：MapActor 邮箱内校验地图准入。
     */
    public MapCheckValidAnswer handleMapCheckValid(MapActor actor, MapCheckValidAsk ask) {
        return mapActorManager.handleMapCheckValid(actor, ask);
    }

    /*
     功能：MapActor 邮箱内处理玩家入图。
     */
    public MapActorEnterAnswer handleMapEnter(MapActor actor, MapActorEnterAsk ask) {
        return mapActorManager.handleMapEnter(actor, ask);
    }

    /*
     功能：MapActor 邮箱内处理玩家离图。
     */
    public MapActorLeaveAnswer handleMapLeave(MapActor actor, MapActorLeaveAsk ask) {
        return mapActorManager.handleMapLeave(actor, ask);
    }

    /*
     功能：MapActor 邮箱内处理玩家移动。
     */
    public MapActorMoveAnswer handleMapMove(MapActor actor, MapActorMoveAsk ask) {
        return mapActorManager.handleMapMove(actor, ask);
    }

    /*
     功能：MapActor 邮箱内处理玩家释放技能。
     */
    public MapActorUseSkillAnswer handleMapUseSkill(MapActor actor, MapActorUseSkillAsk ask) {
        return mapActorManager.handleMapUseSkill(actor, ask);
    }

    /*
     功能：MapActor 邮箱内处理拾取掉落。
     */
    public MapActorPickItemAnswer handleMapPickItem(MapActor actor, MapActorPickItemAsk ask) {
        return mapActorManager.handleMapPickItem(actor, ask);
    }

    /*
     功能：MapActor 邮箱内处理丢弃道具。
     */
    public MapActorDropItemAnswer handleMapDropItem(MapActor actor, MapActorDropItemAsk ask) {
        return mapActorManager.handleMapDropItem(actor, ask);
    }

    /*
     功能：MapActor 邮箱内处理快捷喝药。
     */
    public MapActorUsePotionAnswer handleMapUsePotion(MapActor actor, MapActorUsePotionAsk ask) {
        return mapActorManager.handleMapUsePotion(actor, ask);
    }

    /*
     功能：MapActor 邮箱内同步玩家快照。
     */
    public MapActorSyncPlayerAnswer handleMapSyncPlayer(MapActor actor, MapActorSyncPlayerAsk ask) {
        return mapActorManager.handleMapSyncPlayer(actor, ask);
    }

    /*
     功能：MapActor 邮箱内查看目标玩家资料。
     */
    public MapActorInspectAnswer handleMapInspect(MapActor actor, MapActorInspectAsk ask) {
        return mapActorManager.handleMapInspect(actor, ask);
    }

    /*
     功能：MapActor 邮箱内广播地图聊天。
     */
    public MapActorChatAnswer handleMapChat(MapActor actor, MapActorChatAsk ask) {
        return mapActorManager.handleMapChat(actor, ask);
    }

    /*
     功能：MapActor 邮箱内处理玩家复活。
     */
    public MapActorRespawnAnswer handleMapRespawn(MapActor actor, MapActorRespawnAsk ask) {
        return mapActorManager.handleMapRespawn(actor, ask);
    }

    /*
     功能：MapActor 邮箱内 GM 立即召唤 Boss。
     */
    public MapActorGmSpawnBossAnswer handleMapGmSpawnBoss(MapActor actor, MapActorGmSpawnBossAsk ask) {
        return mapActorManager.handleMapGmSpawnBoss(actor, ask);
    }

    /*
     功能：MapActor 邮箱内执行 200ms 场景 Tick。
     */
    public MapActorTickAnswer handleMapTick(MapActor actor, MapActorTickAsk ask) {
        return mapActorManager.handleMapTick(actor, ask);
    }

    /*
     功能：MapActor 邮箱内关闭当前地图。
     */
    public MapActorShutdownAnswer handleMapShutdown(MapActor actor, MapActorShutdownAsk ask) {
        return mapActorManager.handleMapShutdown(actor, ask);
    }
}
