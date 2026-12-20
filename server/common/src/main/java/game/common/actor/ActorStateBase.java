package game.common.actor;

/*
 功能：Actor 独占内存状态基础标记接口，同一 ActorId 的状态仅在其专属虚拟线程内串行读写。
 */
public interface ActorStateBase<ActorId extends ActorIdBase> {
}
