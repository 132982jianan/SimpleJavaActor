package game.insight.modules.cluster.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEmpty;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.common.service.SingletonFactory;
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

    private InsightClusterService insightClusterService() {
        return SingletonFactory.getInst(InsightClusterService.class);
    }

    @Override
    public List<ClusterNodeStatusResponse> handlerCall(HttpCallContext ctx, Path path, HttpEmpty req) {
        return insightClusterService().callAllDaemonNodeStatus();
    }
}
