package game.game.modules.map.engine;

import com.google.protobuf.Message;
import game.rpc.proto.GameMapCallbackAsk;

/*
 功能：地图引擎通信传输抽象接口——本服 Game 节点走同进程内存直投，跨服 Map 节点走 Cluster gRPC 回传目标 Game。
 */
public interface IMapTransport {
    void sendToPlayer(long roleId, int sectorId, Message clientPush);

    void broadcastMarquee(String text, String category, boolean crossAllServers);

    void sendCallback(int targetSectorId, GameMapCallbackAsk callback);

    void onCopyMapExpiredOrEmpty(long mapIndex);

    default void onLineRuntimeStateChanged(
            int mapId,
            int lineId,
            int onlineCount,
            boolean hasBoss,
            boolean bossAlive,
            String bossName,
            long bossRespawnAtMillis
    ) {
        // 默认空实现，由分线管理器覆写上报状态
    }
}
