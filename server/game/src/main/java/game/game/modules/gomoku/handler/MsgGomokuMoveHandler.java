package game.game.modules.gomoku.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuMoveReq;

/*
 功能：处理客户端五子棋落子请求（MsgGomokuMoveReq）。
 */
public final class MsgGomokuMoveHandler extends AbsPlayerRequestHandler<Player, GomokuMoveReq> {
    // 将玩家落子坐标转发至当前所在五子棋房间执行走子与胜负判定
    private GomokuService gomokuService;

    @Override
    public void onInit() {
        gomokuService = GomokuService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuMoveReq request) {
        gomokuService.handleGomokuMove(player, request);
    }
}
