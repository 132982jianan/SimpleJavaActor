package game.center.modules.gomokuroommgr.manager;

import game.center.modules.gomokuroommgr.actor.GomokuRoomMgrActor;
import game.center.modules.gomokuroommgr.actor.GomokuRoomMgrActorId;
import game.center.modules.gomokuroommgr.actor.GomokuRoomMgrActorState;
import game.center.modules.gomokuroommgr.model.GomokuRoomRouteInfo;
import game.common.actor.ActorManagerService;
import game.common.nacos.NodeId;
import game.common.service.IService;
import game.rpc.proto.CenterGomokuRoomFinishedAnswer;
import game.rpc.proto.CenterGomokuRoomFinishedAsk;
import game.rpc.proto.GomokuRoomMgrQueryPlayerAnswer;
import game.rpc.proto.GomokuRoomMgrQueryPlayerAsk;
import game.rpc.proto.GomokuRoomMgrRegisterAnswer;
import game.rpc.proto.GomokuRoomMgrRegisterAsk;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：GomokuRoomMgrActor 生命周期与 100% Protobuf 五子棋房间路由索引管理器。
 */
public final class GomokuRoomMgrActorManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(GomokuRoomMgrActorManager.class);

    // 向 GomokuRoomMgrActor 邮箱投递房间登记、终局移除与玩家房间查询消息
    private ActorManagerService actorManagerService;

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
    }

    private GomokuRoomMgrActorState ensureState(GomokuRoomMgrActor actor) {
        if (!actor.hasState()) {
            actor.setState(new GomokuRoomMgrActorState());
        }
        return actor.getState();
    }

    /*
     功能：登记五子棋房间与参赛玩家的路由，用于断线重连。
     */
    public GomokuRoomMgrRegisterAnswer handleGomokuRoomRouteRegister(
            GomokuRoomMgrActor actor,
            GomokuRoomMgrRegisterAsk request
    ) {
        GomokuRoomMgrActorState state = ensureState(actor);
        List<Long> playerIds = List.copyOf(request.getPlayerIdsList());
        GomokuRoomRouteInfo roomRoute = new GomokuRoomRouteInfo(
                request.getRoomId(),
                new NodeId(request.getRoomNodeId()),
                playerIds
        );
        state.getRoomId2RoomRouteInfoMap().put(request.getRoomId(), roomRoute);
        for (Long playerId : playerIds) {
            state.getPlayerId2RoomIdMap().put(playerId, request.getRoomId());
        }
        logger.info("登记五子棋房间路由: roomId={}, roomNode={}, players={}",
                request.getRoomId(), request.getRoomNodeId(), playerIds);
        return GomokuRoomMgrRegisterAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：清除已结束五子棋房间的路由及关联玩家索引。
     */
    public CenterGomokuRoomFinishedAnswer handleGomokuRoomRouteRemove(
            GomokuRoomMgrActor actor,
            CenterGomokuRoomFinishedAsk request
    ) {
        GomokuRoomMgrActorState state = ensureState(actor);
        GomokuRoomRouteInfo removedRoomRoute = state.getRoomId2RoomRouteInfoMap().remove(request.getRoomId());
        List<Long> playerIdsToRemove = removedRoomRoute != null
                ? removedRoomRoute.playerIds()
                : request.getPlayerIdsList();
        for (Long playerId : playerIdsToRemove) {
            Long mappedRoomId = state.getPlayerId2RoomIdMap().get(playerId);
            if (mappedRoomId != null && mappedRoomId == request.getRoomId()) {
                state.getPlayerId2RoomIdMap().remove(playerId);
            }
        }
        logger.info("清理终局五子棋房间路由: roomId={}, players={}", request.getRoomId(), playerIdsToRemove);
        return CenterGomokuRoomFinishedAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：按玩家 ID 查询未结束五子棋对局的房间及 Room 节点。
     */
    public GomokuRoomMgrQueryPlayerAnswer handleGomokuRoomRouteQueryPlayer(
            GomokuRoomMgrActor actor,
            GomokuRoomMgrQueryPlayerAsk request
    ) {
        GomokuRoomMgrActorState state = ensureState(actor);
        Long roomId = state.getPlayerId2RoomIdMap().get(request.getPlayerId());
        GomokuRoomRouteInfo roomRoute = roomId != null ? state.getRoomId2RoomRouteInfoMap().get(roomId) : null;
        if (roomRoute == null) {
            return GomokuRoomMgrQueryPlayerAnswer.newBuilder().setInRoom(false).build();
        }
        return GomokuRoomMgrQueryPlayerAnswer.newBuilder()
                .setInRoom(true)
                .setRoomId(roomRoute.roomId())
                .setRoomNodeId(roomRoute.roomNodeId().id())
                .build();
    }

    /*
     功能：使用 Protobuf 登记新建五子棋对局房间路由。
     */
    public GomokuRoomMgrRegisterAnswer callGomokuRoomMgrActorRegisterRoom(GomokuRoomMgrRegisterAsk request) {
        GomokuRoomMgrRegisterAnswer answer = actorManagerService.callProto(GomokuRoomMgrActorId.INSTANCE, request);
        return answer != null ? answer : GomokuRoomMgrRegisterAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：使用 Protobuf 清理终局五子棋房间路由。
     */
    public CenterGomokuRoomFinishedAnswer callGomokuRoomMgrActorFinishRoom(CenterGomokuRoomFinishedAsk request) {
        CenterGomokuRoomFinishedAnswer answer = actorManagerService.callProto(GomokuRoomMgrActorId.INSTANCE, request);
        return answer != null ? answer : CenterGomokuRoomFinishedAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：使用 Protobuf 查询玩家当前活跃五子棋房间路由。
     */
    public GomokuRoomMgrQueryPlayerAnswer callGomokuRoomMgrActorQueryPlayerRoom(GomokuRoomMgrQueryPlayerAsk request) {
        GomokuRoomMgrQueryPlayerAnswer answer = actorManagerService.callProto(GomokuRoomMgrActorId.INSTANCE, request);
        return answer != null ? answer : GomokuRoomMgrQueryPlayerAnswer.newBuilder().setInRoom(false).build();
    }
}
