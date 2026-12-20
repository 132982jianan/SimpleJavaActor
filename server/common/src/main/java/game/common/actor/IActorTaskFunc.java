package game.common.actor;

import com.google.protobuf.MessageLite;

/*
 功能：Actor 消息处理函数接口（含 spawning 标记）。
 */
@FunctionalInterface
public interface IActorTaskFunc<
        ActorId extends ActorIdBase,
        ActorState extends ActorStateBase<ActorId>,
        A extends Actor<ActorId, ActorState>,
        Answer extends MessageLite,
        Ask extends MessageLite
> {
    Answer invoke(A actor, Ask ask, boolean spawning);
}
