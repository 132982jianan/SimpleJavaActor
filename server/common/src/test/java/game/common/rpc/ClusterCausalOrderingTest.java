package game.common.rpc;

import game.common.log.CallOrigin;
import game.common.log.CallOriginSnapshot;
import game.common.nacos.NodeId;
import game.common.nacos.NodeKind;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/*
 功能：验证 Cluster 框架级因果屏障——同一调用源发往同一目标节点的先发异步 post 必须在后发同步 call 前完成，杜绝 call 反超 post。
 */
class ClusterCausalOrderingTest {
    @Test
    void flushPostLanePreventsCallFromOvertakingEarlierPostsOnSameLane() {
        List<String> order = new CopyOnWriteArrayList<>();
        NodeKind targetKind = NodeKind.game;
        NodeId targetNodeId = new NodeId(1);
        String origin = "room1.GomokuRoomActor(99)";

        CallOrigin.runWithSnapshot(new CallOriginSnapshot(origin), () -> {
            Cluster.enqueuePostForTest(origin, targetKind, targetNodeId, () -> {
                try {
                    Thread.sleep(40L);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                order.add("post-1");
            });
            Cluster.enqueuePostForTest(origin, targetKind, targetNodeId, () -> {
                try {
                    Thread.sleep(20L);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
                order.add("post-2");
            });

            // 模拟紧随 post 之后发起同步 Cluster.call 的因果屏障
            Cluster.flushPostLane(targetKind, targetNodeId);
            order.add("call-after-flush");
        });

        assertEquals(List.of("post-1", "post-2", "call-after-flush"), order);
    }
}
