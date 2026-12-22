package game.game.modules.bag.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.bag.BagService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.BagDeleteItemReq;

/*
 功能：接收背包销毁指定物品请求。
 */
public final class MsgBagDeleteItemHandler extends AbsPlayerRequestHandler<PlayerActor, BagDeleteItemReq> {
    // 委托背包领域服务执行物品销毁
    private BagService bagService;

    @Override
    public void onInit() {
        bagService = BagService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, BagDeleteItemReq bagDeleteItemReq) {
        bagService.handleBagDeleteItem(playerActor, bagDeleteItemReq);
    }
}
