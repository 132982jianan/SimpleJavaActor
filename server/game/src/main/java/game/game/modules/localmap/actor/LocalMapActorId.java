package game.game.modules.localmap.actor;

import game.common.actor.ActorIdBase;

/*
 功能：本服大世界地图 Actor 唯一标识（mapIndex：1=比奇主城 2=盟重荒野）。
 */
public record LocalMapActorId(long mapIndex) implements ActorIdBase {
}
