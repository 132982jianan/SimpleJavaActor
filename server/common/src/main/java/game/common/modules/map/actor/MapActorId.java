package game.common.modules.map.actor;

import game.common.actor.ActorIdBase;

/*
 功能：统一地图 Actor 唯一标识（本服与跨服共用：静态分线按 mapId*100+lineId 编码，动态副本使用全局唯一发号）。
 */
public record MapActorId(long mapIndex) implements ActorIdBase {
}
