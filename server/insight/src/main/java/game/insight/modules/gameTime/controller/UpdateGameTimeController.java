package game.insight.modules.gameTime.controller;

import game.common.http.HttpCallContext;
import game.common.http.HttpEndpoint;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.common.modules.gameTime.model.UpdateGameTimeResponse;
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

    // 执行分布式逻辑时间推进或重置并汇总全集群同步结果
    private InsightTimeService insightTimeService;

    @Override
    public void onInit() {
        insightTimeService = InsightTimeService.getIns();
    }

    /*
     功能：处理 POST /api/game-time/update 请求，推进或重置全集群分布式逻辑时间并返回同步结果。
     */
    @Override
    public UpdateGameTimeResponse handlerCall(
            HttpCallContext httpCallContext,
            Path path,
            UpdateGameTimeRequest updateGameTimeRequest
    ) {
        return insightTimeService.updateGameTime(updateGameTimeRequest);
    }
}
