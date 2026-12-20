package game.insight.modules.gameTime.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.common.modules.gameTime.model.UpdateGameTimeResponse;
import game.common.service.SingletonFactory;
import game.insight.modules.gameTime.InsightTimeService;
import game.insight.modules.gameTime.model.UpdateGameTimeRequest;

/*
 功能：处理 POST /api/game-time/update 请求，推进或重置全集群逻辑时间并返回逐节点同步结果。
 */
@HttpEndpoint(HttpVerb.POST)
public final class UpdateGameTimeController
        implements IResourceHandler<UpdateGameTimeController.Path, UpdateGameTimeRequest, UpdateGameTimeResponse> {

    @HttpPath("/api/game-time/update")
    public record Path() {
    }

    private InsightTimeService insightTimeService() {
        return SingletonFactory.getInst(InsightTimeService.class);
    }

    @Override
    public UpdateGameTimeResponse handlerCall(HttpCallContext ctx, Path path, UpdateGameTimeRequest req) {
        return insightTimeService().updateGameTime(req);
    }
}
