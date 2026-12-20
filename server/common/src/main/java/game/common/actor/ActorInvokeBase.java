package game.common.actor;

/*
 功能：Actor 邮箱内待执行消息单元统一抽象接口。
 */
public interface ActorInvokeBase<
        ActorId extends ActorIdBase,
        ActorState extends ActorStateBase<ActorId>,
        A extends Actor<ActorId, ActorState>
> {
    void callProcess(A actor, boolean spawning);

    void returnException(Throwable cause);

    boolean canSpawn();

    boolean canRequest();
}
