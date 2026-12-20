package game.game.modules.gomoku.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuMatchStartReq;

/*
 功能：处理客户端五子棋开始匹配请求（MsgGomokuMatchStartReq）。
 */
public final class MsgGomokuMatchStartHandler extends AbsPlayerRequestHandler<Player, GomokuMatchStartReq> {
    // 校验玩家状态、预扣入场费并加入五子棋快速匹配队列
    private GomokuService gomokuService;

    @Override
    public void onInit() {
        gomokuService = GomokuService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuMatchStartReq request) {
        gomokuService.handleGomokuMatchStart(player);
    }
}
