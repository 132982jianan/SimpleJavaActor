package game.center.modules.gomokuroommgr.actor;

import game.center.modules.gomokuroommgr.model.GomokuRoomRouteInfo;
import game.common.actor.ActorStateBase;
import java.util.HashMap;
import java.util.Map;

/*
 功能：GomokuRoomMgrActor 纯内存状态（roomId -> 房间路由，playerId -> 活跃房间 ID）。
 */
public final class GomokuRoomMgrActorState implements ActorStateBase<GomokuRoomMgrActorId> {
    private final Map<Long, GomokuRoomRouteInfo> roomId2RoomRouteInfoMap = new HashMap<>();
    private final Map<Long, Long> playerId2RoomIdMap = new HashMap<>();

    public Map<Long, GomokuRoomRouteInfo> getRoomId2RoomRouteInfoMap() {
        return roomId2RoomRouteInfoMap;
    }

    public Map<Long, Long> getPlayerId2RoomIdMap() {
        return playerId2RoomIdMap;
    }
}
