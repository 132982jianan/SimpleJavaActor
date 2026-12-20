package game.game.modules.gomoku.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuReplayPlayReq;

/*
 功能：处理客户端五子棋单局棋谱动作拉取请求（MsgGomokuReplayPlayReq）。
 */
public final class MsgGomokuReplayPlayHandler extends AbsPlayerRequestHandler<Player, GomokuReplayPlayReq> {
    private GomokuService gomokuService() {
        return SingletonFactory.getInst(GomokuService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuReplayPlayReq request) {
        gomokuService().handleGomokuReplayPlay(player, request);
    }
}
