package game.game.modules.account.actor;

import game.common.actor.ActorIdBase;

/*
 功能：账号 Actor 唯一标识（按 accountId 隔离）。
 */
public record AccountActorId(String accountId) implements ActorIdBase {
}
