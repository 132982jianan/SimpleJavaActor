package game.common.actor;

/*
 功能：目标 Actor 已关闭或邮箱被排空时用于唤醒等待方（callProto）的异常。
 */
public final class ActorNotFoundException extends RuntimeException {
    private final ActorIdBase actorId;

    public ActorNotFoundException(ActorIdBase actorId) {
        super("Actor 已关闭或不存在: " + actorId);
        this.actorId = actorId;
    }

    public ActorIdBase getActorId() {
        return actorId;
    }
}
