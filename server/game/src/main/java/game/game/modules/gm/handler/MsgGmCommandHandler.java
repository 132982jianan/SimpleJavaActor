package game.game.modules.gm.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gm.GmService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.GmCommandReq;

/*
 功能：接收调试 GM 指令请求。
 */
public final class MsgGmCommandHandler extends AbsPlayerRequestHandler<PlayerActor, GmCommandReq> {
    // 委托 GM 领域服务执行调试指令
    private GmService gmService;

    @Override
    public void onInit() {
        gmService = GmService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, GmCommandReq gmCommandReq) {
        gmService.handleGmCommand(playerActor, gmCommandReq);
    }
}
