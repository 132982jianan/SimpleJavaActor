package game.game.modules.chat.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.chat.ChatService;
import game.game.modules.player.model.Player;
import game.proto.ChatSendReq;

/*
 功能：处理客户端发送房间聊天消息请求（MsgChatSendReq）。
 */
public final class MsgChatSendHandler extends AbsPlayerRequestHandler<Player, ChatSendReq> {
    private ChatService chatService() {
        return SingletonFactory.getInst(ChatService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, ChatSendReq request) {
        chatService().handleChatSend(player, request);
    }
}
