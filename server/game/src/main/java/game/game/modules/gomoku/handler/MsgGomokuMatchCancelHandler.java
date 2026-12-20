package game.game.modules.gomoku.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuMatchCancelReq;

/*
 功能：处理客户端五子棋取消匹配请求（MsgGomokuMatchCancelReq）。
 */
public final class MsgGomokuMatchCancelHandler extends AbsPlayerRequestHandler<Player, GomokuMatchCancelReq> {
    private GomokuService gomokuService() {
        return SingletonFactory.getInst(GomokuService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuMatchCancelReq request) {
        gomokuService().handleGomokuMatchCancel(player);
    }
}
