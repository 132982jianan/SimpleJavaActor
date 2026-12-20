package game.insight.modules.cluster.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEmpty;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.common.service.SingletonFactory;
import game.insight.modules.cluster.InsightClusterService;
import java.util.Map;

/*
 功能：处理 GET /api/config/global 请求，返回当前节点生效的 Luban 全局配置。
 */
@HttpEndpoint(HttpVerb.GET)
public final class GlobalConfigController
        implements IResourceHandler<GlobalConfigController.Path, HttpEmpty, Map<String, Object>> {

    @HttpPath("/api/config/global")
    public record Path() {
    }

    private InsightClusterService insightClusterService() {
        return SingletonFactory.getInst(InsightClusterService.class);
    }

    @Override
    public Map<String, Object> handlerCall(HttpCallContext ctx, Path path, HttpEmpty req) {
        return insightClusterService().getGlobalConfig();
    }
}
