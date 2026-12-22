package game.game.modules.bag.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.bag.BagService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.BagEquipItemReq;

/*
 功能：接收穿戴装备或装配快捷药水请求。
 */
public final class MsgBagEquipItemHandler extends AbsPlayerRequestHandler<PlayerActor, BagEquipItemReq> {
    // 委托背包领域服务执行装备穿戴或药水装配
    private BagService bagService;

    @Override
    public void onInit() {
        bagService = BagService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, BagEquipItemReq bagEquipItemReq) {
        bagService.handleBagEquipItem(playerActor, bagEquipItemReq);
    }
}
