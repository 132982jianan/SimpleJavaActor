package game.game.modules.map.engine;

import game.proto.ErrorCode;

/*
 功能：分线路由与原子预占结果。
 */
public record SubLineRouteResult(
        ErrorCode code,
        int mapId,
        int lineId,
        long mapIndex,
        long reservationToken
) {
    public boolean isOk() {
        return code == ErrorCode.ErrOk;
    }

    public static SubLineRouteResult fail(ErrorCode code, int mapId) {
        return new SubLineRouteResult(code, mapId, 0, 0L, 0L);
    }
}
