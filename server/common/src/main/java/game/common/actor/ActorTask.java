package game.common.actor;

import com.google.protobuf.MessageLite;

/*
 功能：注册到 ActorRegistry 的不可变消息任务描述。
 */
public record ActorTask<
        ActorId extends ActorIdBase,
        ActorState extends ActorStateBase<ActorId>,
        A extends Actor<ActorId, ActorState>,
        Answer extends MessageLite,
        Ask extends MessageLite
>(
        boolean spawn,
        boolean request,
        IActorTaskFunc<ActorId, ActorState, A, Answer, Ask> func
) {
}
