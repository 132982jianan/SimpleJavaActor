package game.game.modules.chat.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.chat.ChatService;
import game.game.modules.player.model.Player;
import game.proto.ChatSendReq;

/*
 功能：处理客户端发送房间聊天消息请求（MsgChatSendReq）。
 */
public final class MsgChatSendHandler extends AbsPlayerRequestHandler<Player, ChatSendReq> {
    // 校验 ChatRoom 频道并向当前五子棋房间发送聊天消息
    private ChatService chatService;

    @Override
    public void onInit() {
        chatService = ChatService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, ChatSendReq request) {
        chatService.handleChatSend(player, request);
    }
}
