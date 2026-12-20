package game.game.modules.gomoku.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.model.Player;
import game.proto.GomokuReplayPlayReq;

/*
 功能：处理客户端五子棋单局棋谱动作拉取请求（MsgGomokuReplayPlayReq）。
 */
public final class MsgGomokuReplayPlayHandler extends AbsPlayerRequestHandler<Player, GomokuReplayPlayReq> {
    // 按棋谱 ID 校验参与者权限并下发单局完整五子棋动作序列
    private GomokuService gomokuService;

    @Override
    public void onInit() {
        gomokuService = GomokuService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuReplayPlayReq request) {
        gomokuService.handleGomokuReplayPlay(player, request);
    }
}
