package game.game.modules.session.actor;

import game.common.actor.ActorIdBase;

/*
 功能：WebSocket 会话 Actor 唯一标识（按进程内 sessionId 隔离）。
 */
public record SessionActorId(long sessionId) implements ActorIdBase {
}
