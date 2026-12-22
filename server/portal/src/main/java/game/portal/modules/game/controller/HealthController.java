package game.portal.modules.game.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEmpty;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.portal.modules.game.GameRouteService;
import game.portal.modules.game.model.HealthResponse;

/*
 功能：处理 GET /health 请求，返回核心业务节点存活数量。
 */
@HttpEndpoint(HttpVerb.GET)
public final class HealthController
        implements IResourceHandler<HealthController.Path, HttpEmpty, HealthResponse> {

    @HttpPath("/health")
    public record Path() {
    }

    // 采集核心业务节点存活数量用于健康检查响应
    private GameRouteService gameRouteService;

    @Override
    public void onInit() {
        gameRouteService = GameRouteService.getIns();
    }

    /*
     功能：处理 GET /health 请求，返回核心业务节点健康存活统计。
     */
    @Override
    public HealthResponse handlerCall(HttpCallContext httpCallContext, Path path, HttpEmpty httpEmpty) {
        return gameRouteService.getHealthStatus();
    }
}
