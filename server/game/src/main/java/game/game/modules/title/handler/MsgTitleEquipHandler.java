package game.game.modules.title.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.title.TitleService;
import game.proto.TitleEquipReq;

/*
 功能：接收佩戴或卸下称号请求。
 */
public final class MsgTitleEquipHandler extends AbsPlayerRequestHandler<PlayerActor, TitleEquipReq> {
    // 委托称号领域服务执行称号佩戴与外观同步
    private TitleService titleService;

    @Override
    public void onInit() {
        titleService = TitleService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, TitleEquipReq titleEquipReq) {
        titleService.handleTitleEquip(playerActor, titleEquipReq);
    }
}
