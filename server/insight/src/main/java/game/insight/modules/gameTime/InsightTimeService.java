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
    // 解析逻辑时间查询与 GM 调时/重置指令并执行分布式时钟更新
    private InsightTimeManager insightTimeManager;

    public static InsightTimeService getIns() {
        return SingletonFactory.getInst(InsightTimeService.class);
    }

    @Override
    public void onInit() {
        insightTimeManager = SingletonFactory.getInst(InsightTimeManager.class);
    }

    /*
     功能：获取当前逻辑时间与偏移快照。
     */
    public GameTimeResponse getGameTime() {
        return insightTimeManager.getGameTime();
    }

    /*
     功能：推进或重置全集群分布式逻辑时间。
     */
    public UpdateGameTimeResponse updateGameTime(UpdateGameTimeRequest updateGameTimeRequest) {
        return insightTimeManager.updateGameTime(updateGameTimeRequest);
    }
}
