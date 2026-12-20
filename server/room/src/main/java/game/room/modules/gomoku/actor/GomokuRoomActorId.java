package game.room.modules.gomoku.actor;

import game.common.actor.ActorIdBase;

/*
 功能：五子棋对局房间 Actor 唯一标识（按 roomId 隔离）。
 */
public record GomokuRoomActorId(long roomId) implements ActorIdBase {
}
