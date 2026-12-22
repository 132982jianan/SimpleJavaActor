package game.game.modules.mail.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.mail.MailService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MailListReq;

/*
 功能：接收系统邮件列表查询请求。
 */
public final class MsgMailListHandler extends AbsPlayerRequestHandler<PlayerActor, MailListReq> {
    // 委托邮件领域服务下发收件箱列表
    private MailService mailService;

    @Override
    public void onInit() {
        mailService = MailService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, MailListReq mailListReq) {
        mailService.handleMailList(playerActor, mailListReq);
    }
}
