package game.common.modules.map;

import game.common.mapengine.IMapTransport;
import game.common.mapengine.SubLineRouteResult;
import game.common.modules.map.actor.MapActor;
import game.common.modules.map.manager.MapActorManager;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.proto.MapLineInfo;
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
 功能：统一地图领域服务唯一入口（本服 Game 节点与跨服 Map 节点共用一套 MapActor 运行时与分线调度）。
 */
public final class MapService implements IService {
    // 托管统一 MapActor 路由、分线管理、200ms Tick 驱动与场景引擎处理
    private MapActorManager mapActorManager;

    public static MapService getIns() {
        return SingletonFactory.getInst(MapService.class);
    }

    @Override
    public void onInit() {
        mapActorManager = SingletonFactory.getInst(MapActorManager.class);
    }

    /*
     功能：按本服或跨服模式启动常驻公共大地图与 200ms 场景心跳。
     */
    public void startPublicMapsAndTicker(boolean crossMode, IMapTransport transport) {
        mapActorManager.startPublicMapsAndTicker(crossMode, transport);
    }

    /*
     功能：优雅关闭本节点全部地图 Actor。
     */
    public void shutdownAllMaps(String reason) {
        mapActorManager.shutdownAllMaps(reason);
    }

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
     功能：跨进程 RPC 分线选线、动态扩线与原子预占。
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
     功能：跨进程 RPC 查询静态地图活跃分线列表。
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
     功能：创建动态副本实例。
     */
    public MapCreateCopyAnswer createCopyMap(MapCreateCopyAsk ask) {
        return mapActorManager.createCopyMap(ask);
    }

    /*
     功能：校验地图实例与角色准入权限。
     */
    public MapCheckValidAnswer checkMapValid(MapCheckValidAsk ask) {
        return mapActorManager.checkMapValid(ask);
    }

    /*
     功能：玩家进入地图。
     */
    public MapActorEnterAnswer enterMap(MapActorEnterAsk ask) {
        return mapActorManager.enterMap(ask);
    }

    /*
     功能：玩家离开地图。
     */
    public MapActorLeaveAnswer leaveMap(MapActorLeaveAsk ask) {
        return mapActorManager.leaveMap(ask);
    }

    /*
     功能：玩家在地图内寻路移动。
     */
    public MapActorMoveAnswer move(MapActorMoveAsk ask) {
        return mapActorManager.move(ask);
    }

    /*
     功能：玩家在地图内释放技能。
     */
    public MapActorUseSkillAnswer useSkill(MapActorUseSkillAsk ask) {
        return mapActorManager.useSkill(ask);
    }

    /*
     功能：玩家拾取地图掉落物。
     */
    public MapActorPickItemAnswer pickItem(MapActorPickItemAsk ask) {
        return mapActorManager.pickItem(ask);
    }

    /*
     功能：同步向地图地面丢弃物品。
     */
    public MapActorDropItemAnswer dropItem(MapActorDropItemAsk ask) {
        return mapActorManager.dropItem(ask);
    }

    /*
     功能：异步向地图地面丢弃物品。
     */
    public void postDropItem(MapActorDropItemAsk ask) {
        mapActorManager.postDropItem(ask);
    }

    /*
     功能：玩家在地图内快捷喝药。
     */
    public MapActorUsePotionAnswer usePotion(MapActorUsePotionAsk ask) {
        return mapActorManager.usePotion(ask);
    }

    /*
     功能：同步角色装备/等级/称号/队伍变化到地图实体。
     */
    public MapActorSyncPlayerAnswer syncPlayer(MapActorSyncPlayerAsk ask) {
        return mapActorManager.syncPlayer(ask);
    }

    /*
     功能：异步同步角色装备/等级/称号/队伍变化到地图实体。
     */
    public void postSyncPlayer(MapActorSyncPlayerAsk ask) {
        mapActorManager.postSyncPlayer(ask);
    }

    /*
     功能：查看地图中目标玩家资料。
     */
    public MapActorInspectAnswer inspectPlayer(MapActorInspectAsk ask) {
        return mapActorManager.inspectPlayer(ask);
    }

    /*
     功能：广播地图频道聊天。
     */
    public MapActorChatAnswer mapChat(MapActorChatAsk ask) {
        return mapActorManager.mapChat(ask);
    }

    /*
     功能：处理地图内玩家复活。
     */
    public MapActorRespawnAnswer respawn(MapActorRespawnAsk ask) {
        return mapActorManager.respawn(ask);
    }

    /*
     功能：GM 立即召唤当前地图世界 Boss。
     */
    public MapActorGmSpawnBossAnswer gmSpawnBoss(MapActorGmSpawnBossAsk ask) {
        return mapActorManager.gmSpawnBoss(ask);
    }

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
