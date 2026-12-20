package game.game.modules.chat.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.chat.ChatService;
import game.game.modules.player.model.Player;
import game.proto.ChatHistoryReq;

/*
 功能：处理客户端查询房间聊天历史请求（MsgChatHistoryReq）。
 */
public final class MsgChatHistoryHandler extends AbsPlayerRequestHandler<Player, ChatHistoryReq> {
    // 校验 ChatRoom 频道并拉取当前五子棋房间的近期聊天历史
    private ChatService chatService;

    @Override
    public void onInit() {
        chatService = ChatService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, ChatHistoryReq request) {
        chatService.handleChatHistory(player, request);
    }
}
