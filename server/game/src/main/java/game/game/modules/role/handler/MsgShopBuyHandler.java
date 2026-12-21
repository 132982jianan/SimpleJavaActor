package game.game.modules.role.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.role.RoleGameplayService;
import game.proto.ShopBuyReq;

/*
 功能：NPC 商店购买物品请求处理器（Owner=PlayerActor）。
 */
public final class MsgShopBuyHandler extends AbsPlayerRequestHandler<PlayerActor, ShopBuyReq> {
    // 校验地图商店并扣金币发放道具
    private RoleGameplayService roleGameplayService;

    @Override
    public void onInit() {
        roleGameplayService = RoleGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, ShopBuyReq request) {
        roleGameplayService.handleShopBuy(actor, request);
    }
}
