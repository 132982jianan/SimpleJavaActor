package game.map.rpc;

import game.common.rpc.RpcUnary;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.map.modules.crossmap.CrossMapService;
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
 功能：跨服 Map 节点 gRPC 服务端实现，零 Bean 转换直接透传 Protobuf 至 CrossMapService。
 */
public final class MapRpcImpl extends MapRpcServiceGrpc.MapRpcServiceImplBase implements IService {
    // 委托跨服地图服务调度对应 CrossMapActor
    private CrossMapService crossMapService;

    public static MapRpcImpl getIns() {
        return SingletonFactory.getInst(MapRpcImpl.class);
    }

    @Override
    public void onInit() {
        crossMapService = CrossMapService.getIns();
    }

    @Override
    public void createCopyMap(MapCreateCopyAsk request, StreamObserver<MapCreateCopyAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.createCopyMap(request));
    }

    @Override
    public void checkMapValid(MapCheckValidAsk request, StreamObserver<MapCheckValidAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.checkMapValid(request));
    }

    @Override
    public void enterMap(MapActorEnterAsk request, StreamObserver<MapActorEnterAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.enterMap(request));
    }

    @Override
    public void leaveMap(MapActorLeaveAsk request, StreamObserver<MapActorLeaveAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.leaveMap(request));
    }

    @Override
    public void move(MapActorMoveAsk request, StreamObserver<MapActorMoveAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.move(request));
    }

    @Override
    public void useSkill(MapActorUseSkillAsk request, StreamObserver<MapActorUseSkillAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.useSkill(request));
    }

    @Override
    public void pickItem(MapActorPickItemAsk request, StreamObserver<MapActorPickItemAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.pickItem(request));
    }

    @Override
    public void dropItem(MapActorDropItemAsk request, StreamObserver<MapActorDropItemAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.dropItem(request));
    }

    @Override
    public void usePotion(MapActorUsePotionAsk request, StreamObserver<MapActorUsePotionAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.usePotion(request));
    }

    @Override
    public void syncPlayerSnapshot(MapActorSyncPlayerAsk request, StreamObserver<MapActorSyncPlayerAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.syncPlayer(request));
    }

    @Override
    public void inspectPlayer(MapActorInspectAsk request, StreamObserver<MapActorInspectAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.inspectPlayer(request));
    }

    @Override
    public void mapChat(MapActorChatAsk request, StreamObserver<MapActorChatAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.mapChat(request));
    }

    @Override
    public void respawn(MapActorRespawnAsk request, StreamObserver<MapActorRespawnAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.respawn(request));
    }

    @Override
    public void gmSpawnBoss(MapActorGmSpawnBossAsk request, StreamObserver<MapActorGmSpawnBossAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.gmSpawnBoss(request));
    }

    @Override
    public void routeCrossLine(MapRouteLineAsk request, StreamObserver<MapRouteLineAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.routeCrossLine(request));
    }

    @Override
    public void queryCrossLines(MapQueryLinesAsk request, StreamObserver<MapQueryLinesAnswer> responseObserver) {
        RpcUnary.reply(responseObserver, () -> crossMapService.queryCrossLines(request));
    }

    @Override
    public void releaseLineReservation(
            MapReleaseLineReserveAsk request,
            StreamObserver<MapReleaseLineReserveAnswer> responseObserver
    ) {
        RpcUnary.reply(responseObserver, () -> crossMapService.releaseLineReservation(request));
    }
}
