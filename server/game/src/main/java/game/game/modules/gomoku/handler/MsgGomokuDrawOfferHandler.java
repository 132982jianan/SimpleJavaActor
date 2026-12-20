package game.game.modules.gomoku.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuDrawOfferReq;

/*
 功能：处理客户端五子棋发起求和请求（MsgGomokuDrawOfferReq）。
 */
public final class MsgGomokuDrawOfferHandler extends AbsPlayerRequestHandler<Player, GomokuDrawOfferReq> {
    private GomokuService gomokuService() {
        return SingletonFactory.getInst(GomokuService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuDrawOfferReq request) {
        gomokuService().handleGomokuDrawOffer(player);
    }
}
