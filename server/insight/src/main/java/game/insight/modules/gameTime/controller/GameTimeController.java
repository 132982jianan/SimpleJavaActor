package game.insight.modules.gameTime.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEmpty;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.insight.modules.gameTime.InsightTimeService;
import game.insight.modules.gameTime.model.GameTimeResponse;

/*
 功能：处理 GET /api/game-time 请求，返回当前逻辑时间和偏移量。
 */
@HttpEndpoint(HttpVerb.GET)
public final class GameTimeController
        implements IResourceHandler<GameTimeController.Path, HttpEmpty, GameTimeResponse> {

    @HttpPath("/api/game-time")
    public record Path() {
    }

    // 查询当前集群分布式逻辑时间、偏移量与业务日标识
    private InsightTimeService insightTimeService;

    @Override
    public void onInit() {
        insightTimeService = InsightTimeService.getIns();
    }

    /*
     功能：处理 GET /api/game-time 请求，返回当前分布式逻辑时间、偏移量与业务日。
     */
    @Override
    public GameTimeResponse handlerCall(HttpCallContext httpCallContext, Path path, HttpEmpty httpEmpty) {
        return insightTimeService.getGameTime();
    }
}
