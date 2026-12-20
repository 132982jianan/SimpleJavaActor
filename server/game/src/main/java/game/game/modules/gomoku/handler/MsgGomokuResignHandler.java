package game.game.modules.gomoku.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuResignReq;

/*
 功能：处理客户端五子棋认输请求（MsgGomokuResignReq）。
 */
public final class MsgGomokuResignHandler extends AbsPlayerRequestHandler<Player, GomokuResignReq> {
    // 将玩家认输操作转发至当前五子棋房间触发终局结算
    private GomokuService gomokuService;

    @Override
    public void onInit() {
        gomokuService = GomokuService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuResignReq request) {
        gomokuService.handleGomokuResign(player);
    }
}
