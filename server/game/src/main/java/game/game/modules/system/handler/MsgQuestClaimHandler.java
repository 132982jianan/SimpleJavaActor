package game.game.modules.system.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.system.SystemGameplayService;
import game.proto.QuestClaimReq;

/*
 功能：领取任务奖励请求处理器（Owner=PlayerActor）。
 */
public final class MsgQuestClaimHandler extends AbsPlayerRequestHandler<PlayerActor, QuestClaimReq> {
    // 领取已完成主线/日常任务奖励
    private SystemGameplayService systemGameplayService;

    @Override
    public void onInit() {
        systemGameplayService = SystemGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, QuestClaimReq request) {
        systemGameplayService.handleQuestClaim(actor, request);
    }
}
