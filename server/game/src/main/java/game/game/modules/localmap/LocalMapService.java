package game.game.modules.localmap;

import game.common.mapengine.SubLineRouteResult;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.localmap.actor.LocalMapActor;
import game.game.modules.localmap.manager.LocalMapActorManager;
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
import java.util.List;

/*
 功能：本服常驻大世界地图领域服务唯一入口（承载 map1 比奇主城与 map2 盟重荒野）。
 */
public final class LocalMapService implements IService {
    // 托管本服 LocalMapActor 路由、200ms Tick 驱动与共享地图战斗引擎处理
    private LocalMapActorManager localMapActorManager;

    public static LocalMapService getIns() {
        return SingletonFactory.getInst(LocalMapService.class);
    }

    @Override
    public void onInit() {
        localMapActorManager = SingletonFactory.getInst(LocalMapActorManager.class);
    }

    /*
     功能：启动本服全部常驻大世界地图与 200ms 心跳。
     */
    public void startLocalMapsAndTicker() {
        localMapActorManager.startLocalMapsAndTicker();
    }

    /*
     功能：优雅关闭所有本服地图 Actor。
     */
    public void shutdownAllLocalMaps(String reason) {
        localMapActorManager.shutdownAllLocalMaps(reason);
    }

    /*
     功能：本服大世界地图分线选线、按需动态扩线与原子预占。
     */
    public SubLineRouteResult routeLocalLine(
            int mapId,
            int preferredLineId,
            boolean requireExactLine,
            boolean ignoreLoad
    ) {
        return localMapActorManager.routeLocalLine(mapId, preferredLineId, requireExactLine, ignoreLoad);
    }

    /*
     功能：只读查询本服静态地图所有活跃分线摘要。
     */
    public List<MapLineInfo> queryLocalLines(int mapId) {
        return localMapActorManager.queryLocalLines(mapId);
    }

    /*
     功能：进图失败或中途登出时释放本服分线预占令牌。
     */
    public boolean releaseLineReservation(int mapId, int lineId, long reservationToken) {
        return localMapActorManager.releaseLineReservation(mapId, lineId, reservationToken);
    }

    /*
     功能：玩家进入本服大世界地图。
     */
    public MapActorEnterAnswer enterMap(MapActorEnterAsk ask) {
        return localMapActorManager.enterMap(ask);
    }

    /*
     功能：玩家离开本服大世界地图。
     */
    public MapActorLeaveAnswer leaveMap(MapActorLeaveAsk ask) {
        return localMapActorManager.leaveMap(ask);
    }

    /*
     功能：玩家在本服地图寻路移动。
     */
    public MapActorMoveAnswer move(MapActorMoveAsk ask) {
        return localMapActorManager.move(ask);
    }

    /*
     功能：玩家在本服地图释放技能。
     */
    public MapActorUseSkillAnswer useSkill(MapActorUseSkillAsk ask) {
        return localMapActorManager.useSkill(ask);
    }

    /*
     功能：玩家拾取本服地图掉落物。
     */
    public MapActorPickItemAnswer pickItem(MapActorPickItemAsk ask) {
        return localMapActorManager.pickItem(ask);
    }

    /*
     功能：异步向本服地图地面丢弃物品。
     */
    public void postDropItem(MapActorDropItemAsk ask) {
        localMapActorManager.postDropItem(ask);
    }

    /*
     功能：玩家在本服地图快捷喝药。
     */
    public MapActorUsePotionAnswer usePotion(MapActorUsePotionAsk ask) {
        return localMapActorManager.usePotion(ask);
    }

    /*
     功能：异步同步角色最新属性/装备/称号/队伍到本服地图实体。
     */
    public void postSyncPlayer(MapActorSyncPlayerAsk ask) {
        localMapActorManager.postSyncPlayer(ask);
    }

    /*
     功能：查看本服地图目标玩家详情。
     */
    public MapActorInspectAnswer inspectPlayer(MapActorInspectAsk ask) {
        return localMapActorManager.inspectPlayer(ask);
    }

    /*
     功能：广播本服当前地图频道聊天。
     */
    public MapActorChatAnswer mapChat(MapActorChatAsk ask) {
        return localMapActorManager.mapChat(ask);
    }

    /*
     功能：处理本服地图内玩家复活。
     */
    public MapActorRespawnAnswer respawn(MapActorRespawnAsk ask) {
        return localMapActorManager.respawn(ask);
    }

    /*
     功能：GM 立即召唤本服地图世界 Boss。
     */
    public MapActorGmSpawnBossAnswer gmSpawnBoss(MapActorGmSpawnBossAsk ask) {
        return localMapActorManager.gmSpawnBoss(ask);
    }

    /*
     功能：LocalMapActor 邮箱内幂等初始化地图引擎。
     */
    public MapActorInitAnswer handleMapInit(LocalMapActor actor, MapActorInitAsk ask, boolean spawning) {
        return localMapActorManager.handleMapInit(actor, ask, spawning);
    }

    /*
     功能：LocalMapActor 邮箱内处理入图。
     */
    public MapActorEnterAnswer handleMapEnter(LocalMapActor actor, MapActorEnterAsk ask) {
        return localMapActorManager.handleMapEnter(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内处理离图。
     */
    public MapActorLeaveAnswer handleMapLeave(LocalMapActor actor, MapActorLeaveAsk ask) {
        return localMapActorManager.handleMapLeave(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内处理移动。
     */
    public MapActorMoveAnswer handleMapMove(LocalMapActor actor, MapActorMoveAsk ask) {
        return localMapActorManager.handleMapMove(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内处理释放技能。
     */
    public MapActorUseSkillAnswer handleMapUseSkill(LocalMapActor actor, MapActorUseSkillAsk ask) {
        return localMapActorManager.handleMapUseSkill(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内处理拾取。
     */
    public MapActorPickItemAnswer handleMapPickItem(LocalMapActor actor, MapActorPickItemAsk ask) {
        return localMapActorManager.handleMapPickItem(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内处理丢弃道具。
     */
    public MapActorDropItemAnswer handleMapDropItem(LocalMapActor actor, MapActorDropItemAsk ask) {
        return localMapActorManager.handleMapDropItem(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内处理喝药。
     */
    public MapActorUsePotionAnswer handleMapUsePotion(LocalMapActor actor, MapActorUsePotionAsk ask) {
        return localMapActorManager.handleMapUsePotion(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内同步玩家快照。
     */
    public MapActorSyncPlayerAnswer handleMapSyncPlayer(LocalMapActor actor, MapActorSyncPlayerAsk ask) {
        return localMapActorManager.handleMapSyncPlayer(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内查看玩家信息。
     */
    public MapActorInspectAnswer handleMapInspect(LocalMapActor actor, MapActorInspectAsk ask) {
        return localMapActorManager.handleMapInspect(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内广播地图聊天。
     */
    public MapActorChatAnswer handleMapChat(LocalMapActor actor, MapActorChatAsk ask) {
        return localMapActorManager.handleMapChat(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内处理玩家复活。
     */
    public MapActorRespawnAnswer handleMapRespawn(LocalMapActor actor, MapActorRespawnAsk ask) {
        return localMapActorManager.handleMapRespawn(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内 GM 召唤世界 Boss。
     */
    public MapActorGmSpawnBossAnswer handleMapGmSpawnBoss(LocalMapActor actor, MapActorGmSpawnBossAsk ask) {
        return localMapActorManager.handleMapGmSpawnBoss(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内执行 200ms Tick。
     */
    public MapActorTickAnswer handleMapTick(LocalMapActor actor, MapActorTickAsk ask) {
        return localMapActorManager.handleMapTick(actor, ask);
    }

    /*
     功能：LocalMapActor 邮箱内关闭地图。
     */
    public MapActorShutdownAnswer handleMapShutdown(LocalMapActor actor, MapActorShutdownAsk ask) {
        return localMapActorManager.handleMapShutdown(actor, ask);
    }
}
