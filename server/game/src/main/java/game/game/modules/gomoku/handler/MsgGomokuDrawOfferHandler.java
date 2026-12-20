package game.game.modules.gomoku.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuDrawOfferReq;

/*
 功能：处理客户端五子棋发起求和请求（MsgGomokuDrawOfferReq）。
 */
public final class MsgGomokuDrawOfferHandler extends AbsPlayerRequestHandler<Player, GomokuDrawOfferReq> {
    // 将玩家发起求和请求转发至当前所在五子棋房间
    private GomokuService gomokuService;

    @Override
    public void onInit() {
        gomokuService = GomokuService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuDrawOfferReq request) {
        gomokuService.handleGomokuDrawOffer(player);
    }
}
