package game.game.modules.bag.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.bag.BagService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.BagSwapPosReq;

/*
 功能：接收背包槽位互换请求。
 */
public final class MsgBagSwapPosHandler extends AbsPlayerRequestHandler<PlayerActor, BagSwapPosReq> {
    // 委托背包领域服务执行槽位互换
    private BagService bagService;

    @Override
    public void onInit() {
        bagService = BagService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, BagSwapPosReq bagSwapPosReq) {
        bagService.handleBagSwapPos(playerActor, bagSwapPosReq);
    }
}
