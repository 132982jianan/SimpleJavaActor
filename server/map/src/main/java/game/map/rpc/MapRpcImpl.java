package game.map.rpc;

import game.common.modules.map.MapService;
import game.common.rpc.RpcUnary;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.rpc.proto.MapActorChatAnswer;
import game.rpc.proto.MapActorChatAsk;
import game.rpc.proto.MapActorDropItemAnswer;
import game.rpc.proto.MapActorDropItemAsk;
import game.rpc.proto.MapActorEnterAnswer;
import game.rpc.proto.MapActorEnterAsk;
import game.rpc.proto.MapActorGmSpawnBossAnswer;
import game.rpc.proto.MapActorGmSpawnBossAsk;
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
import game.rpc.proto.MapActorSyncPlayerAnswer;
import game.rpc.proto.MapActorSyncPlayerAsk;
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
import game.rpc.proto.MapRpcServiceGrpc;
import io.grpc.stub.StreamObserver;

/*
 功能：跨服 Map 节点 gRPC 服务端实现，零 Bean 转换直接透传 Protobuf 至统一 MapService。
 */
public final class MapRpcImpl extends MapRpcServiceGrpc.MapRpcServiceImplBase implements IService {
    // 委托统一地图服务调度本节点 MapActor
    private MapService mapService;

    public static MapRpcImpl getIns() {
        return SingletonFactory.getInst(MapRpcImpl.class);
    }

    @Override
    public void onInit() {
        mapService = MapService.getIns();
    }

    /*
     功能：受理 Center 发起的动态跨服副本创建 RPC 请求。
     */
    @Override
    public void createCopyMap(MapCreateCopyAsk request, StreamObserver<MapCreateCopyAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.createCopyMap(request));
    }

    /*
     功能：受理跨服地图实例有效性与玩家准入校验 RPC 请求。
     */
    @Override
    public void checkMapValid(MapCheckValidAsk request, StreamObserver<MapCheckValidAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.checkMapValid(request));
    }

    /*
     功能：受理玩家进入跨服地图并拉取首帧 AOI 快照的 RPC 请求。
     */
    @Override
    public void enterMap(MapActorEnterAsk request, StreamObserver<MapActorEnterAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.enterMap(request));
    }

    /*
     功能：受理玩家离开跨服地图的 RPC 请求。
     */
    @Override
    public void leaveMap(MapActorLeaveAsk request, StreamObserver<MapActorLeaveAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.leaveMap(request));
    }

    /*
     功能：受理玩家在跨服地图寻路移动的 RPC 请求。
     */
    @Override
    public void move(MapActorMoveAsk request, StreamObserver<MapActorMoveAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.move(request));
    }

    /*
     功能：受理玩家在跨服地图释放战法道技能的 RPC 请求。
     */
    @Override
    public void useSkill(MapActorUseSkillAsk request, StreamObserver<MapActorUseSkillAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.useSkill(request));
    }

    /*
     功能：受理玩家拾取跨服地图地面掉落物的 RPC 请求。
     */
    @Override
    public void pickItem(MapActorPickItemAsk request, StreamObserver<MapActorPickItemAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.pickItem(request));
    }

    /*
     功能：受理玩家向跨服地图地面丢弃物品的 RPC 请求。
     */
    @Override
    public void dropItem(MapActorDropItemAsk request, StreamObserver<MapActorDropItemAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.dropItem(request));
    }

    /*
     功能：受理玩家在跨服地图快捷喝药的 RPC 请求。
     */
    @Override
    public void usePotion(MapActorUsePotionAsk request, StreamObserver<MapActorUsePotionAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.usePotion(request));
    }

    /*
     功能：受理玩家属性、装备、称号或队伍变更快照同步至跨服地图实体的 RPC 请求。
     */
    @Override
    public void syncPlayerSnapshot(MapActorSyncPlayerAsk request, StreamObserver<MapActorSyncPlayerAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.syncPlayer(request));
    }

    /*
     功能：受理查看跨服地图内目标玩家资料详情的 RPC 请求。
     */
    @Override
    public void inspectPlayer(MapActorInspectAsk request, StreamObserver<MapActorInspectAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.inspectPlayer(request));
    }

    /*
     功能：受理跨服地图频道聊天广播 RPC 请求。
     */
    @Override
    public void mapChat(MapActorChatAsk request, StreamObserver<MapActorChatAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.mapChat(request));
    }

    /*
     功能：受理玩家在跨服地图原地或回城复活的 RPC 请求。
     */
    @Override
    public void respawn(MapActorRespawnAsk request, StreamObserver<MapActorRespawnAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.respawn(request));
    }

    /*
     功能：受理 GM 立即召唤当前跨服地图世界 Boss 的 RPC 请求。
     */
    @Override
    public void gmSpawnBoss(MapActorGmSpawnBossAsk request, StreamObserver<MapActorGmSpawnBossAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.gmSpawnBoss(request));
    }

    /*
     功能：受理跨服公共大地图分线路由、按需扩线与原子预占 RPC 请求。
     */
    @Override
    public void routeCrossLine(MapRouteLineAsk request, StreamObserver<MapRouteLineAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.routeLine(request));
    }

    /*
     功能：受理查询跨服公共大地图所有活跃分线摘要的 RPC 请求。
     */
    @Override
    public void queryCrossLines(MapQueryLinesAsk request, StreamObserver<MapQueryLinesAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> mapService.queryLines(request));
    }

    /*
     功能：受理进图失败或中途离图时释放跨服分线预占令牌的 RPC 请求。
     */
    @Override
    public void releaseLineReservation(
            MapReleaseLineReserveAsk request,
            StreamObserver<MapReleaseLineReserveAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> mapService.releaseLineReservation(request));
    }
}
