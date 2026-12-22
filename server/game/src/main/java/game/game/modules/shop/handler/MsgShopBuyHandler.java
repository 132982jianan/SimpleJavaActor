package game.game.modules.shop.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.shop.ShopService;
import game.proto.ShopBuyReq;

/*
 功能：接收 NPC 商店商品购买请求。
 */
public final class MsgShopBuyHandler extends AbsPlayerRequestHandler<PlayerActor, ShopBuyReq> {
    // 委托商店领域服务执行商品购买
    private ShopService shopService;

    @Override
    public void onInit() {
        shopService = ShopService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, ShopBuyReq shopBuyReq) {
        shopService.handleShopBuy(playerActor, shopBuyReq);
    }
}
