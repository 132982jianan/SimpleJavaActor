package game.game.modules.system.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.system.SystemGameplayService;
import game.proto.MailDeleteReq;

/*
 功能：删除邮件请求处理器（Owner=PlayerActor）。
 */
public final class MsgMailDeleteHandler extends AbsPlayerRequestHandler<PlayerActor, MailDeleteReq> {
    // 删除指定邮件记录
    private SystemGameplayService systemGameplayService;

    @Override
    public void onInit() {
        systemGameplayService = SystemGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, MailDeleteReq request) {
        systemGameplayService.handleMailDelete(actor, request);
    }
}
