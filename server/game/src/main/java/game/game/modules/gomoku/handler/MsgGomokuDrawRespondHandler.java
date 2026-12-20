package game.game.modules.gomoku.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuDrawRespondReq;

/*
 功能：处理客户端五子棋回应求和请求（MsgGomokuDrawRespondReq）。
 */
public final class MsgGomokuDrawRespondHandler extends AbsPlayerRequestHandler<Player, GomokuDrawRespondReq> {
    // 将玩家同意或拒绝求和的回应转发至当前五子棋房间
    private GomokuService gomokuService;

    @Override
    public void onInit() {
        gomokuService = GomokuService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuDrawRespondReq request) {
        gomokuService.handleGomokuDrawRespond(player, request);
    }
}
