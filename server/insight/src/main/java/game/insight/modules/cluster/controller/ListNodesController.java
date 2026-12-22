package game.insight.modules.cluster.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEmpty;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.insight.modules.cluster.InsightClusterService;
import game.insight.modules.cluster.model.ClusterNodeStatusResponse;
import java.util.List;

/*
 功能：处理 GET /api/nodes 请求，列出全集群所有节点运行状态。
 */
@HttpEndpoint(HttpVerb.GET)
public final class ListNodesController
        implements IResourceHandler<ListNodesController.Path, HttpEmpty, List<ClusterNodeStatusResponse>> {

    @HttpPath("/api/nodes")
    public record Path() {
    }

    // 采集并返回全集群所有节点的实时运行巡检状态
    private InsightClusterService insightClusterService;

    @Override
    public void onInit() {
        insightClusterService = InsightClusterService.getIns();
    }

    /*
     功能：处理 GET /api/nodes 请求，采集并返回全集群各节点的运行巡检状态列表。
     */
    @Override
    public List<ClusterNodeStatusResponse> handlerCall(HttpCallContext httpCallContext, Path path, HttpEmpty httpEmpty) {
        return insightClusterService.callAllDaemonNodeStatus();
    }
}
