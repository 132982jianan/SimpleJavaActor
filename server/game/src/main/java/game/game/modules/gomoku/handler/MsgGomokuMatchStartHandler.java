package game.game.modules.gomoku.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuMatchStartReq;

/*
 功能：处理客户端五子棋开始匹配请求（MsgGomokuMatchStartReq）。
 */
public final class MsgGomokuMatchStartHandler extends AbsPlayerRequestHandler<Player, GomokuMatchStartReq> {
    private GomokuService gomokuService() {
        return SingletonFactory.getInst(GomokuService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuMatchStartReq request) {
        gomokuService().handleGomokuMatchStart(player);
    }
}
