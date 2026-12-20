package game.game.modules.gomoku.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuDrawRespondReq;

/*
 功能：处理客户端五子棋回应求和请求（MsgGomokuDrawRespondReq）。
 */
public final class MsgGomokuDrawRespondHandler extends AbsPlayerRequestHandler<Player, GomokuDrawRespondReq> {
    private GomokuService gomokuService() {
        return SingletonFactory.getInst(GomokuService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuDrawRespondReq request) {
        gomokuService().handleGomokuDrawRespond(player, request);
    }
}
