package game.map.modules.crossmap;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.map.modules.crossmap.actor.CrossMapActor;
import game.map.modules.crossmap.manager.CrossMapActorManager;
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

/*
 功能：跨服地图领域服务唯一入口，对外封装跨服公共图（map4）与动态跨服副本（map3）全部调度与 Actor 处理。
 */
public final class CrossMapService implements IService {
    // 托管跨服地图 Actor 路由、200ms Tick 驱动与 MapWorldEngine 业务处理
    private CrossMapActorManager crossMapActorManager;

    public static CrossMapService getIns() {
        return SingletonFactory.getInst(CrossMapService.class);
    }

    @Override
    public void onInit() {
        crossMapActorManager = SingletonFactory.getInst(CrossMapActorManager.class);
    }

    /*
     功能：启动跨服公共大地图与 200ms 场景心跳。
     */
    public void startPublicCrossMapsAndTicker() {
        crossMapActorManager.startPublicCrossMapsAndTicker();
    }

    /*
     功能：优雅关闭所有跨服地图 Actor。
     */
    public void shutdownAllMaps(String reason) {
        crossMapActorManager.shutdownAllMaps(reason);
    }

    /*
     功能：创建动态跨服副本实例。
     */
    public MapCreateCopyAnswer createCopyMap(MapCreateCopyAsk ask) {
        return crossMapActorManager.createCopyMap(ask);
    }

    /*
     功能：校验跨服地图实例与准入权限。
     */
    public MapCheckValidAnswer checkMapValid(MapCheckValidAsk ask) {
        return crossMapActorManager.checkMapValid(ask);
    }

    /*
     功能：玩家进入跨服地图。
     */
    public MapActorEnterAnswer enterMap(MapActorEnterAsk ask) {
        return crossMapActorManager.enterMap(ask);
    }

    /*
     功能：玩家离开跨服地图。
     */
    public MapActorLeaveAnswer leaveMap(MapActorLeaveAsk ask) {
        return crossMapActorManager.leaveMap(ask);
    }

    /*
     功能：玩家在跨服地图寻路移动。
     */
    public MapActorMoveAnswer move(MapActorMoveAsk ask) {
        return crossMapActorManager.move(ask);
    }

    /*
     功能：玩家在跨服地图释放技能。
     */
    public MapActorUseSkillAnswer useSkill(MapActorUseSkillAsk ask) {
        return crossMapActorManager.useSkill(ask);
    }

    /*
     功能：玩家拾取跨服地图掉落物。
     */
    public MapActorPickItemAnswer pickItem(MapActorPickItemAsk ask) {
        return crossMapActorManager.pickItem(ask);
    }

    /*
     功能：玩家向跨服地图地面丢弃物品。
     */
    public MapActorDropItemAnswer dropItem(MapActorDropItemAsk ask) {
        return crossMapActorManager.dropItem(ask);
    }

    /*
     功能：玩家在跨服地图快捷喝药。
     */
    public MapActorUsePotionAnswer usePotion(MapActorUsePotionAsk ask) {
        return crossMapActorManager.usePotion(ask);
    }

    /*
     功能：同步角色装备/等级/称号/队伍变化到跨服地图实体。
     */
    public MapActorSyncPlayerAnswer syncPlayer(MapActorSyncPlayerAsk ask) {
        return crossMapActorManager.syncPlayer(ask);
    }

    /*
     功能：查看跨服地图中目标玩家资料。
     */
    public MapActorInspectAnswer inspectPlayer(MapActorInspectAsk ask) {
        return crossMapActorManager.inspectPlayer(ask);
    }

    /*
     功能：广播跨服地图频道聊天。
     */
    public MapActorChatAnswer mapChat(MapActorChatAsk ask) {
        return crossMapActorManager.mapChat(ask);
    }

    /*
     功能：处理跨服地图内玩家复活。
     */
    public MapActorRespawnAnswer respawn(MapActorRespawnAsk ask) {
        return crossMapActorManager.respawn(ask);
    }

    /*
     功能：GM 立即召唤本跨服地图 Boss。
     */
    public MapActorGmSpawnBossAnswer gmSpawnBoss(MapActorGmSpawnBossAsk ask) {
        return crossMapActorManager.gmSpawnBoss(ask);
    }

    /*
     功能：跨服公共大地图分线选线、动态扩线与原子预占。
     */
    public MapRouteLineAnswer routeCrossLine(MapRouteLineAsk ask) {
        return crossMapActorManager.routeCrossLine(ask);
    }

    /*
     功能：只读查询跨服公共大地图活跃分线列表。
     */
    public MapQueryLinesAnswer queryCrossLines(MapQueryLinesAsk ask) {
        return crossMapActorManager.queryCrossLines(ask);
    }

    /*
     功能：释放跨服分线预占令牌。
     */
    public MapReleaseLineReserveAnswer releaseLineReservation(MapReleaseLineReserveAsk ask) {
        return crossMapActorManager.releaseLineReservation(ask);
    }

    /*
     功能：Actor 邮箱内幂等初始化跨服地图引擎。
     */
    public MapActorInitAnswer handleMapInit(CrossMapActor actor, MapActorInitAsk ask, boolean spawning) {
        return crossMapActorManager.handleMapInit(actor, ask, spawning);
    }

    /*
     功能：Actor 邮箱内校验地图准入。
     */
    public MapCheckValidAnswer handleMapCheckValid(CrossMapActor actor, MapCheckValidAsk ask) {
        return crossMapActorManager.handleMapCheckValid(actor, ask);
    }

    /*
     功能：Actor 邮箱内处理玩家入图。
     */
    public MapActorEnterAnswer handleMapEnter(CrossMapActor actor, MapActorEnterAsk ask) {
        return crossMapActorManager.handleMapEnter(actor, ask);
    }

    /*
     功能：Actor 邮箱内处理玩家离图。
     */
    public MapActorLeaveAnswer handleMapLeave(CrossMapActor actor, MapActorLeaveAsk ask) {
        return crossMapActorManager.handleMapLeave(actor, ask);
    }

    /*
     功能：Actor 邮箱内处理玩家移动。
     */
    public MapActorMoveAnswer handleMapMove(CrossMapActor actor, MapActorMoveAsk ask) {
        return crossMapActorManager.handleMapMove(actor, ask);
    }

    /*
     功能：Actor 邮箱内处理玩家释放技能。
     */
    public MapActorUseSkillAnswer handleMapUseSkill(CrossMapActor actor, MapActorUseSkillAsk ask) {
        return crossMapActorManager.handleMapUseSkill(actor, ask);
    }

    /*
     功能：Actor 邮箱内处理拾取掉落。
     */
    public MapActorPickItemAnswer handleMapPickItem(CrossMapActor actor, MapActorPickItemAsk ask) {
        return crossMapActorManager.handleMapPickItem(actor, ask);
    }

    /*
     功能：Actor 邮箱内处理丢弃道具。
     */
    public MapActorDropItemAnswer handleMapDropItem(CrossMapActor actor, MapActorDropItemAsk ask) {
        return crossMapActorManager.handleMapDropItem(actor, ask);
    }

    /*
     功能：Actor 邮箱内处理快捷喝药。
     */
    public MapActorUsePotionAnswer handleMapUsePotion(CrossMapActor actor, MapActorUsePotionAsk ask) {
        return crossMapActorManager.handleMapUsePotion(actor, ask);
    }

    /*
     功能：Actor 邮箱内同步玩家快照。
     */
    public MapActorSyncPlayerAnswer handleMapSyncPlayer(CrossMapActor actor, MapActorSyncPlayerAsk ask) {
        return crossMapActorManager.handleMapSyncPlayer(actor, ask);
    }

    /*
     功能：Actor 邮箱内查看目标玩家资料。
     */
    public MapActorInspectAnswer handleMapInspect(CrossMapActor actor, MapActorInspectAsk ask) {
        return crossMapActorManager.handleMapInspect(actor, ask);
    }

    /*
     功能：Actor 邮箱内广播地图聊天。
     */
    public MapActorChatAnswer handleMapChat(CrossMapActor actor, MapActorChatAsk ask) {
        return crossMapActorManager.handleMapChat(actor, ask);
    }

    /*
     功能：Actor 邮箱内处理玩家复活。
     */
    public MapActorRespawnAnswer handleMapRespawn(CrossMapActor actor, MapActorRespawnAsk ask) {
        return crossMapActorManager.handleMapRespawn(actor, ask);
    }

    /*
     功能：Actor 邮箱内 GM 立即召唤 Boss。
     */
    public MapActorGmSpawnBossAnswer handleMapGmSpawnBoss(CrossMapActor actor, MapActorGmSpawnBossAsk ask) {
        return crossMapActorManager.handleMapGmSpawnBoss(actor, ask);
    }

    /*
     功能：Actor 邮箱内执行 200ms 场景 Tick。
     */
    public MapActorTickAnswer handleMapTick(CrossMapActor actor, MapActorTickAsk ask) {
        return crossMapActorManager.handleMapTick(actor, ask);
    }

    /*
     功能：Actor 邮箱内关闭当前跨服地图。
     */
    public MapActorShutdownAnswer handleMapShutdown(CrossMapActor actor, MapActorShutdownAsk ask) {
        return crossMapActorManager.handleMapShutdown(actor, ask);
    }
}
