package game.game.modules.shop;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.shop.manager.ShopManager;
import game.proto.ShopBuyReq;

/*
 功能：NPC 商店领域的唯一对外服务入口（同图商店商品购买与扣费发货）。
 */
public final class ShopService implements IService {
    // 执行商店校验、金币扣减与发货的领域管理器
    private ShopManager shopManager;

    public static ShopService getIns() {
        return SingletonFactory.getInst(ShopService.class);
    }

    @Override
    public void onInit() {
        shopManager = SingletonFactory.getInst(ShopManager.class);
    }

    /*
     功能：处理玩家在当前地图 NPC 商店购买商品请求。
     */
    public void handleShopBuy(PlayerActor playerActor, ShopBuyReq shopBuyReq) {
        shopManager.handleShopBuy(playerActor, shopBuyReq);
    }
}
