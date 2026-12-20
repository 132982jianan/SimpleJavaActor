package game.center.modules.actorHandler;

import game.center.modules.gomokumatch.GomokuMatchService;
import game.center.modules.gomokumatch.actor.GomokuMatchActor;
import game.center.modules.gomokumatch.actor.GomokuMatchActorId;
import game.center.modules.gomokumatch.actor.GomokuMatchActorState;
import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.rpc.proto.CenterCancelGomokuMatchAnswer;
import game.rpc.proto.CenterCancelGomokuMatchAsk;
import game.rpc.proto.CenterJoinGomokuMatchAnswer;
import game.rpc.proto.CenterJoinGomokuMatchAsk;

/*
 功能：GomokuMatchActor 的消息注册入口（通过泛型明确绑定 GomokuMatchActor）。
 */
public final class GomokuMatchActorHandler
        extends AbsActorHandler<GomokuMatchActorId, GomokuMatchActorState, GomokuMatchActor> {

    // 处理五子棋匹配入队与取消匹配的邮箱业务逻辑
    private GomokuMatchService gomokuMatchService;

    @Override
    public void onInit() {
        gomokuMatchService = GomokuMatchService.getIns();
    }

    @Override
    protected void configure(
            ActorRegistryBuilder<GomokuMatchActorId, GomokuMatchActorState, GomokuMatchActor> builder
    ) {
        /*******************玩家请求*******************/

        //功能：（Game.PlayerActor -> Center.GomokuMatchActor）将玩家加入五子棋匹配队列，有合适对手时发起建房。
        builder.protoRequestSpawn(CenterJoinGomokuMatchAsk.class, CenterJoinGomokuMatchAnswer.class, (actor, ask) ->
                gomokuMatchService.handleGomokuMatchJoinQueue(actor, ask)
        );

        //功能：（Game.PlayerActor -> Center.GomokuMatchActor）玩家主动取消匹配或离线时移出队列，返回是否移除成功。
        builder.protoRequestSpawn(CenterCancelGomokuMatchAsk.class, CenterCancelGomokuMatchAnswer.class, (actor, ask) ->
                gomokuMatchService.handleGomokuMatchCancelQueue(actor, ask)
        );
    }
}
