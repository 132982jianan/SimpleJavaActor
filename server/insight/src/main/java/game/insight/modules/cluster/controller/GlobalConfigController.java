package game.insight.modules.cluster.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEmpty;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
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

    // 读取当前节点生效的 Luban 全局配置表快照
    private InsightClusterService insightClusterService;

    @Override
    public void onInit() {
        insightClusterService = InsightClusterService.getIns();
    }

    /*
     功能：处理 GET /api/config/global 请求，返回当前节点生效的 Luban 全局配置快照。
     */
    @Override
    public Map<String, Object> handlerCall(HttpCallContext httpCallContext, Path path, HttpEmpty httpEmpty) {
        return insightClusterService.getGlobalConfig();
    }
}
