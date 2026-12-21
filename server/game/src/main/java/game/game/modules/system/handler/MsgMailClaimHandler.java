package game.game.modules.system.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.system.SystemGameplayService;
import game.proto.MailClaimReq;

/*
 功能：领取邮件附件请求处理器（Owner=PlayerActor）。
 */
public final class MsgMailClaimHandler extends AbsPlayerRequestHandler<PlayerActor, MailClaimReq> {
    // 领取单封或一键领取全部邮件附件
    private SystemGameplayService systemGameplayService;

    @Override
    public void onInit() {
        systemGameplayService = SystemGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, MailClaimReq request) {
        systemGameplayService.handleMailClaim(actor, request);
    }
}
