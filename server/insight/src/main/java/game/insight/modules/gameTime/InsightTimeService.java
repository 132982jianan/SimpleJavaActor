package game.insight.modules.gameTime;

import game.common.modules.gameTime.model.UpdateGameTimeResponse;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.insight.modules.gameTime.manager.InsightTimeManager;
import game.insight.modules.gameTime.model.GameTimeResponse;
import game.insight.modules.gameTime.model.UpdateGameTimeRequest;

/*
 功能：Insight 分布式逻辑时间运维领域服务唯一入口。
 */
public final class InsightTimeService implements IService {
    private InsightTimeManager insightTimeManager() {
        return SingletonFactory.getInst(InsightTimeManager.class);
    }

    /*
     功能：获取当前逻辑时间与偏移快照。
     */
    public GameTimeResponse getGameTime() {
        return insightTimeManager().getGameTime();
    }

    /*
     功能：推进或重置全集群分布式逻辑时间。
     */
    public UpdateGameTimeResponse updateGameTime(UpdateGameTimeRequest req) {
        return insightTimeManager().updateGameTime(req);
    }
}
