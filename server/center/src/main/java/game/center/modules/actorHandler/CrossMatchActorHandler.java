package game.center.modules.actorHandler;

import game.center.modules.crossmatch.CrossMatchService;
import game.center.modules.crossmatch.actor.CrossMatchActor;
import game.center.modules.crossmatch.actor.CrossMatchActorId;
import game.center.modules.crossmatch.actor.CrossMatchActorState;
import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.rpc.proto.CenterCancelCopyMatchAnswer;
import game.rpc.proto.CenterCancelCopyMatchAsk;
import game.rpc.proto.CenterMatchTickAnswer;
import game.rpc.proto.CenterMatchTickAsk;
import game.rpc.proto.CenterStartCopyMatchAnswer;
import game.rpc.proto.CenterStartCopyMatchAsk;

/*
 功能：Center 跨服副本匹配 CrossMatchActor 消息注册处理器。
 */
public final class CrossMatchActorHandler extends AbsActorHandler<CrossMatchActorId, CrossMatchActorState, CrossMatchActor> {
    // 委托 CrossMatchService 执行跨服副本排队、取消与定时开房逻辑
    private CrossMatchService crossMatchService;

    @Override
    public void onInit() {
        crossMatchService = CrossMatchService.getIns();
    }

    @Override
    protected void configure(ActorRegistryBuilder<CrossMatchActorId, CrossMatchActorState, CrossMatchActor> builder) {
        /*******************非玩家请求*******************/

        //功能：（Game.PlayerActor -> Center.CrossMatchActor）提交单人或跨服队伍魔龙巢穴副本匹配。
        builder.protoRequestSpawn(
                CenterStartCopyMatchAsk.class,
                CenterStartCopyMatchAnswer.class,
                (actor, ask, spawning) -> crossMatchService.handleStartCopyMatch(actor, ask, spawning)
        );

        //功能：（主动取消由 Game.PlayerActor -> Center.CrossMatchActor；离线由 Game.PlayerActor -> Center.CenterRpcImpl.playerOffline -> Center.CrossMatchActor）取消跨服副本匹配。
        builder.protoRequestSpawn(
                CenterCancelCopyMatchAsk.class,
                CenterCancelCopyMatchAnswer.class,
                (actor, ask, spawning) -> crossMatchService.handleCancelCopyMatch(actor, ask, spawning)
        );

        //功能：（Center.CrossMatchActorManager 定时器 -> Center.CrossMatchActor）每秒巡检跨服副本队列并处理超时开房。
        builder.protoRequestSpawn(
                CenterMatchTickAsk.class,
                CenterMatchTickAnswer.class,
                (actor, ask, spawning) -> crossMatchService.handleMatchTick(actor, ask, spawning)
        );
    }
}
