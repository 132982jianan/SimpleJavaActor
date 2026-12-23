package game.game.modules.gm.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gm.GmService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.GmListReq;

/*
 功能：客户端拉取分类 GM 命令列表请求处理器。
 */
public final class MsgGmListHandler extends AbsPlayerRequestHandler<PlayerActor, GmListReq> {
    // 委托 GmService 返回按分类排序的全部 GM 命令列表
    private GmService gmService;

    @Override
    public void onInit() {
        gmService = GmService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor owner, GmListReq request) {
        gmService.handleGmList(owner, request);
    }
}
