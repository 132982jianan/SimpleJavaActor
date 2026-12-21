package game.game.modules.role.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.role.RoleGameplayService;
import game.proto.BagDeleteItemReq;

/*
 功能：背包销毁道具请求处理器（Owner=PlayerActor）。
 */
public final class MsgBagDeleteItemHandler extends AbsPlayerRequestHandler<PlayerActor, BagDeleteItemReq> {
    // 删除指定背包格位道具
    private RoleGameplayService roleGameplayService;

    @Override
    public void onInit() {
        roleGameplayService = RoleGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, BagDeleteItemReq request) {
        roleGameplayService.handleBagDeleteItem(actor, request);
    }
}
