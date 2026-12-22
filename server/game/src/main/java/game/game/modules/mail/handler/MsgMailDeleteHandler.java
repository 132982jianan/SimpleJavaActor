package game.game.modules.mail.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.mail.MailService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MailDeleteReq;

/*
 功能：接收删除系统邮件请求。
 */
public final class MsgMailDeleteHandler extends AbsPlayerRequestHandler<PlayerActor, MailDeleteReq> {
    // 委托邮件领域服务执行指定邮件删除
    private MailService mailService;

    @Override
    public void onInit() {
        mailService = MailService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, MailDeleteReq mailDeleteReq) {
        mailService.handleMailDelete(playerActor, mailDeleteReq);
    }
}
