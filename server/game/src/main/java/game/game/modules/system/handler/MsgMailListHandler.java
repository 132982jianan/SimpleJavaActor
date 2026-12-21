package game.game.modules.system.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.system.SystemGameplayService;
import game.proto.MailListReq;

/*
 功能：查询邮件列表请求处理器（Owner=PlayerActor）。
 */
public final class MsgMailListHandler extends AbsPlayerRequestHandler<PlayerActor, MailListReq> {
    // 获取角色邮件列表
    private SystemGameplayService systemGameplayService;

    @Override
    public void onInit() {
        systemGameplayService = SystemGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, MailListReq request) {
        systemGameplayService.handleMailList(actor, request);
    }
}
