package game.game.modules.chat.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.chat.ChatService;
import game.game.modules.player.model.Player;
import game.proto.ChatHistoryReq;

/*
 功能：处理客户端查询房间聊天历史请求（MsgChatHistoryReq）。
 */
public final class MsgChatHistoryHandler extends AbsPlayerRequestHandler<Player, ChatHistoryReq> {
    private ChatService chatService() {
        return SingletonFactory.getInst(ChatService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, ChatHistoryReq request) {
        chatService().handleChatHistory(player, request);
    }
}
