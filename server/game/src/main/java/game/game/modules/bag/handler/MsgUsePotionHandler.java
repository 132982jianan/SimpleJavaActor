package game.game.modules.bag.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.bag.BagService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.UsePotionReq;

/*
 功能：接收快捷喝红蓝药水请求。
 */
public final class MsgUsePotionHandler extends AbsPlayerRequestHandler<PlayerActor, UsePotionReq> {
    // 委托背包领域服务执行快捷喝药结算
    private BagService bagService;

    @Override
    public void onInit() {
        bagService = BagService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, UsePotionReq usePotionReq) {
        bagService.handleUsePotion(playerActor, usePotionReq);
    }
}
