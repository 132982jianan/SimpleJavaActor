package game.game.modules.gomoku.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuResignReq;

/*
 功能：处理客户端五子棋认输请求（MsgGomokuResignReq）。
 */
public final class MsgGomokuResignHandler extends AbsPlayerRequestHandler<Player, GomokuResignReq> {
    private GomokuService gomokuService() {
        return SingletonFactory.getInst(GomokuService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuResignReq request) {
        gomokuService().handleGomokuResign(player);
    }
}
