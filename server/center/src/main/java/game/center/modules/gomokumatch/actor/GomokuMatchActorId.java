package game.center.modules.gomokumatch.actor;

import game.common.actor.ActorIdBase;

/*
 功能：五子棋全局 FIFO 匹配单例 Actor 唯一标识。
 */
public enum GomokuMatchActorId implements ActorIdBase {
    INSTANCE;

    @Override
    public String toString() {
        return "GomokuMatchActorId";
    }
}
