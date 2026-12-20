package game.game.modules.gomoku.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuMoveReq;

/*
 功能：处理客户端五子棋落子请求（MsgGomokuMoveReq）。
 */
public final class MsgGomokuMoveHandler extends AbsPlayerRequestHandler<Player, GomokuMoveReq> {
    private GomokuService gomokuService() {
        return SingletonFactory.getInst(GomokuService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuMoveReq request) {
        gomokuService().handleGomokuMove(player, request);
    }
}
