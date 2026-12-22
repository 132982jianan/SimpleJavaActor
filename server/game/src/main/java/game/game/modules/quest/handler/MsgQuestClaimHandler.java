package game.game.modules.quest.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.quest.QuestService;
import game.proto.QuestClaimReq;

/*
 功能：接收任务奖励领取请求。
 */
public final class MsgQuestClaimHandler extends AbsPlayerRequestHandler<PlayerActor, QuestClaimReq> {
    // 委托任务领域服务执行任务奖励领取
    private QuestService questService;

    @Override
    public void onInit() {
        questService = QuestService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, QuestClaimReq questClaimReq) {
        questService.handleQuestClaim(playerActor, questClaimReq);
    }
}
