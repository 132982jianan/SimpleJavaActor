package game.map.modules.crossmap.actor;

import game.common.actor.ActorIdBase;

/*
 功能：跨服地图 Actor 唯一标识（mapIndex：公共跨服地图为 4，动态跨服副本为全局发号 10001+）。
 */
public record CrossMapActorId(long mapIndex) implements ActorIdBase {
}
