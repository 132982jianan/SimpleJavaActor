package game.common.actor;

/*
 功能：Actor 实例工厂函数接口，支持为每个业务领域构造强类型子类（如 GomokuRoomActor / PlayerActor）。
 */
@FunctionalInterface
public interface IActorFactory<
        ActorId extends ActorIdBase,
        ActorState extends ActorStateBase<ActorId>,
        A extends Actor<ActorId, ActorState>
> {
    A create(
            ActorId actorId,
            ActorGroup<ActorId, ActorState, A> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    );
}
