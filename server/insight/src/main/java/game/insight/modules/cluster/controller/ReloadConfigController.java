package game.insight.modules.cluster.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEmpty;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.common.service.SingletonFactory;
import game.insight.modules.cluster.InsightClusterService;
import game.insight.modules.cluster.model.NodeConfigReloadResponse;
import java.util.List;

/*
 功能：处理 POST /api/config/reload 请求，通知全集群节点热重载 Luban 配置并返回逐节点结果。
 */
@HttpEndpoint(HttpVerb.POST)
public final class ReloadConfigController
        implements IResourceHandler<ReloadConfigController.Path, HttpEmpty, List<NodeConfigReloadResponse>> {

    @HttpPath("/api/config/reload")
    public record Path() {
    }

    private InsightClusterService insightClusterService() {
        return SingletonFactory.getInst(InsightClusterService.class);
    }

    @Override
    public List<NodeConfigReloadResponse> handlerCall(HttpCallContext ctx, Path path, HttpEmpty req) {
        return insightClusterService().callAllDaemonReloadConfig();
    }
}
