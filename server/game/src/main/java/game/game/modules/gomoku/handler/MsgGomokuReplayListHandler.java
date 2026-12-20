package game.game.modules.gomoku.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuReplayListReq;

/*
 功能：处理客户端五子棋 72 小时棋谱列表查询请求（MsgGomokuReplayListReq）。
 */
public final class MsgGomokuReplayListHandler extends AbsPlayerRequestHandler<Player, GomokuReplayListReq> {
    // 查询本人 72 逻辑小时内五子棋终局棋谱摘要列表并回包
    private GomokuService gomokuService;

    @Override
    public void onInit() {
        gomokuService = GomokuService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuReplayListReq request) {
        gomokuService.handleGomokuReplayList(player);
    }
}
