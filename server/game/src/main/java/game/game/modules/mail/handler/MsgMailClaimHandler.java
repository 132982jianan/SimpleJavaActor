package game.game.modules.mail.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.mail.MailService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MailClaimReq;

/*
 功能：接收系统邮件附件领取请求（单封或一键领取）。
 */
public final class MsgMailClaimHandler extends AbsPlayerRequestHandler<PlayerActor, MailClaimReq> {
    // 委托邮件领域服务执行附件领取与背包校验
    private MailService mailService;

    @Override
    public void onInit() {
        mailService = MailService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, MailClaimReq mailClaimReq) {
        mailService.handleMailClaim(playerActor, mailClaimReq);
    }
}
