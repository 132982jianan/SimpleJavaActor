package game.game.modules.gomoku.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuMatchCancelReq;

/*
 功能：处理客户端五子棋取消匹配请求（MsgGomokuMatchCancelReq）。
 */
public final class MsgGomokuMatchCancelHandler extends AbsPlayerRequestHandler<Player, GomokuMatchCancelReq> {
    // 申请取消五子棋匹配队列并在确认退队后全额退还入场豆
    private GomokuService gomokuService;

    @Override
    public void onInit() {
        gomokuService = GomokuService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuMatchCancelReq request) {
        gomokuService.handleGomokuMatchCancel(player);
    }
}
