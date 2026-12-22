package game.game.modules.quest;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.quest.manager.QuestManager;
import game.proto.QuestClaimReq;

/*
 功能：任务领域的唯一对外服务入口（主线与日常任务奖励领取）。
 */
public final class QuestService implements IService {
    // 执行任务领奖校验、资源发放与称号解锁的领域管理器
    private QuestManager questManager;

    public static QuestService getIns() {
        return SingletonFactory.getInst(QuestService.class);
    }

    @Override
    public void onInit() {
        questManager = SingletonFactory.getInst(QuestManager.class);
    }

    /*
     功能：处理玩家领取已完成任务奖励请求。
     */
    public void handleQuestClaim(PlayerActor playerActor, QuestClaimReq questClaimReq) {
        questManager.handleQuestClaim(playerActor, questClaimReq);
    }
}
