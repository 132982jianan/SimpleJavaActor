package game.insight.modules.cluster;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.insight.modules.cluster.manager.ClusterConfigManager;
import game.insight.modules.cluster.manager.ClusterMonitorManager;
import game.insight.modules.cluster.model.ClusterNodeStatusResponse;
import game.insight.modules.cluster.model.NodeConfigReloadResponse;
import java.util.List;
import java.util.Map;

/*
 功能：Insight 集群节点巡检与配置热重载领域服务唯一入口。
 */
public final class InsightClusterService implements IService {
    // 采集全集群各节点的实时逻辑时钟、堆内存与 CPU 核数状态
    private ClusterMonitorManager clusterMonitorManager;
    // 读取当前 Luban 全局配置快照并广播全集群节点热重载
    private ClusterConfigManager clusterConfigManager;

    public static InsightClusterService getIns() {
        return SingletonFactory.getInst(InsightClusterService.class);
    }

    @Override
    public void onInit() {
        clusterMonitorManager = SingletonFactory.getInst(ClusterMonitorManager.class);
        clusterConfigManager = SingletonFactory.getInst(ClusterConfigManager.class);
    }

    /*
     功能：采集全集群节点的实时状态、逻辑时钟与 JVM 堆内存信息。
     */
    public List<ClusterNodeStatusResponse> callAllDaemonNodeStatus() {
        return clusterMonitorManager.callAllDaemonNodeStatus();
    }

    /*
     功能：获取当前节点生效的 Luban 全局配置表快照。
     */
    public Map<String, Object> getGlobalConfig() {
        return clusterConfigManager.getGlobalConfigSnapshot();
    }

    /*
     功能：广播全集群节点执行 Luban 策划配置表热重载。
     */
    public List<NodeConfigReloadResponse> callAllDaemonReloadConfig() {
        return clusterConfigManager.callAllDaemonReloadConfig();
    }
}
