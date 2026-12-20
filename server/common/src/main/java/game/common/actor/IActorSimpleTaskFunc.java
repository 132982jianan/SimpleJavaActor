package game.common.actor;

import com.google.protobuf.MessageLite;

/*
 功能：Actor 消息处理函数接口（双参简化版）。
 */
@FunctionalInterface
public interface IActorSimpleTaskFunc<
        ActorId extends ActorIdBase,
        ActorState extends ActorStateBase<ActorId>,
        A extends Actor<ActorId, ActorState>,
        Answer extends MessageLite,
        Ask extends MessageLite
> {
    Answer invoke(A actor, Ask ask);
}
