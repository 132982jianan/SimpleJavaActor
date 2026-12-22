package game.game.modules.mail;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.mail.manager.MailManager;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MailClaimReq;
import game.proto.MailDeleteReq;
import game.proto.MailListReq;

/*
 功能：系统邮件领域的唯一对外服务入口（收件箱列表查询、单封/一键领附件与邮件删除）。
 */
public final class MailService implements IService {
    // 执行邮件列表、附件领取与删除的领域核心管理器
    private MailManager mailManager;

    public static MailService getIns() {
        return SingletonFactory.getInst(MailService.class);
    }

    @Override
    public void onInit() {
        mailManager = SingletonFactory.getInst(MailManager.class);
    }

    /*
     功能：处理系统邮件列表查询请求。
     */
    public void handleMailList(PlayerActor playerActor, MailListReq mailListReq) {
        mailManager.handleMailList(playerActor, mailListReq);
    }

    /*
     功能：处理系统邮件附件领取请求（支持单封与一键领取）。
     */
    public void handleMailClaim(PlayerActor playerActor, MailClaimReq mailClaimReq) {
        mailManager.handleMailClaim(playerActor, mailClaimReq);
    }

    /*
     功能：处理删除指定系统邮件请求。
     */
    public void handleMailDelete(PlayerActor playerActor, MailDeleteReq mailDeleteReq) {
        mailManager.handleMailDelete(playerActor, mailDeleteReq);
    }
}
