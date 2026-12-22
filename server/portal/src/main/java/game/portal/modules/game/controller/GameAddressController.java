package game.portal.modules.game.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEmpty;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.portal.modules.game.GameRouteService;
import game.portal.modules.game.model.GameAddressResponse;

/*
 功能：处理客户端 GET /game 请求，返回轮询分配的 Game 接入地址。
 */
@HttpEndpoint(HttpVerb.GET)
public final class GameAddressController
        implements IResourceHandler<GameAddressController.Path, HttpEmpty, GameAddressResponse> {

    @HttpPath("/game")
    public record Path() {
    }

    // 轮询获取可用 Game 节点的公网 WebSocket 接入地址
    private GameRouteService gameRouteService;

    @Override
    public void onInit() {
        gameRouteService = GameRouteService.getIns();
    }

    /*
     功能：处理 GET /game 请求，返回轮询分配的可用 Game 节点接入地址。
     */
    @Override
    public GameAddressResponse handlerCall(HttpCallContext httpCallContext, Path path, HttpEmpty httpEmpty) {
        return gameRouteService.selectGameAddress();
    }
}
