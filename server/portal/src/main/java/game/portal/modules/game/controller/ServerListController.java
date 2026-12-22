package game.portal.modules.game.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEmpty;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.portal.modules.game.GameRouteService;
import game.portal.modules.game.model.ServerListResponse;

/*
 功能：处理 GET /servers 请求，返回 1服~10服 完整服务器列表与在线状态。
 */
@HttpEndpoint(HttpVerb.GET)
public final class ServerListController
        implements IResourceHandler<ServerListController.Path, HttpEmpty, ServerListResponse> {

    @HttpPath("/servers")
    public record Path() {
    }

    // 查询 1~10 服实时在线状态与 WS 接入地址
    private GameRouteService gameRouteService;

    @Override
    public void onInit() {
        gameRouteService = GameRouteService.getIns();
    }

    /*
     功能：处理 GET /servers 请求，返回 1服~10服 区服列表与实时在线状态。
     */
    @Override
    public ServerListResponse handlerCall(HttpCallContext httpCallContext, Path path, HttpEmpty httpEmpty) {
        return gameRouteService.listServers();
    }
}
