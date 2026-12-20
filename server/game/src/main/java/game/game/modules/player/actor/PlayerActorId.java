package game.game.modules.player.actor;

import game.common.actor.ActorIdBase;

/*
 功能：玩家角色 Actor 唯一标识（按 playerId 隔离）。
 */
public record PlayerActorId(long playerId) implements ActorIdBase {
}
