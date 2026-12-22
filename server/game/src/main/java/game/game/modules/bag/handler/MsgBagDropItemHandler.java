package game.game.modules.bag.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.bag.BagService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.BagDropItemReq;

/*
 功能：接收背包丢弃物品到地图地面请求。
 */
public final class MsgBagDropItemHandler extends AbsPlayerRequestHandler<PlayerActor, BagDropItemReq> {
    // 委托背包领域服务执行物品丢弃
    private BagService bagService;

    @Override
    public void onInit() {
        bagService = BagService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, BagDropItemReq bagDropItemReq) {
        bagService.handleBagDropItem(playerActor, bagDropItemReq);
    }
}
