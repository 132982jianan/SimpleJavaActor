package game.center.modules.actorHandler;

import game.center.modules.gomokuroommgr.GomokuRoomRouteService;
import game.center.modules.gomokuroommgr.actor.GomokuRoomMgrActor;
import game.center.modules.gomokuroommgr.actor.GomokuRoomMgrActorId;
import game.center.modules.gomokuroommgr.actor.GomokuRoomMgrActorState;
import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.rpc.proto.CenterGomokuRoomFinishedAnswer;
import game.rpc.proto.CenterGomokuRoomFinishedAsk;
import game.rpc.proto.GomokuRoomMgrQueryPlayerAnswer;
import game.rpc.proto.GomokuRoomMgrQueryPlayerAsk;
import game.rpc.proto.GomokuRoomMgrRegisterAnswer;
import game.rpc.proto.GomokuRoomMgrRegisterAsk;

/*
 功能：GomokuRoomMgrActor 的消息注册入口（通过泛型明确绑定 GomokuRoomMgrActor）。
 */
public final class GomokuRoomMgrActorHandler
        extends AbsActorHandler<GomokuRoomMgrActorId, GomokuRoomMgrActorState, GomokuRoomMgrActor> {

    // 处理五子棋房间路由的登记、终局清理与按玩家查询
    private GomokuRoomRouteService gomokuRoomRouteService;

    @Override
    public void onInit() {
        gomokuRoomRouteService = GomokuRoomRouteService.getIns();
    }

    @Override
    protected void configure(
            ActorRegistryBuilder<GomokuRoomMgrActorId, GomokuRoomMgrActorState, GomokuRoomMgrActor> builder
    ) {
        /*******************非玩家请求*******************/

        //功能：（Center.GomokuMatchActor -> Center.GomokuRoomMgrActor）记录五子棋房间所在节点及两名玩家的房间归属。
        builder.protoRequestSpawn(GomokuRoomMgrRegisterAsk.class, GomokuRoomMgrRegisterAnswer.class, (actor, ask) ->
                gomokuRoomRouteService.handleGomokuRoomRouteRegister(actor, ask)
        );

        //功能：（Room.GomokuRoomActor -> Center.GomokuRoomMgrActor）删除已结束五子棋房间的路由，并清理仍指向该房间的玩家索引。
        builder.protoRequestSpawn(CenterGomokuRoomFinishedAsk.class, CenterGomokuRoomFinishedAnswer.class, (actor, ask) ->
                gomokuRoomRouteService.handleGomokuRoomRouteRemove(actor, ask)
        );

        //功能：（Game.PlayerActor -> Center.CenterRpcImpl.playerOnline -> Center.GomokuRoomMgrActor）查询玩家是否有未结束的五子棋对局。
        builder.protoRequestSpawn(GomokuRoomMgrQueryPlayerAsk.class, GomokuRoomMgrQueryPlayerAnswer.class, (actor, ask) ->
                gomokuRoomRouteService.handleGomokuRoomRouteQueryPlayer(actor, ask)
        );
    }
}
