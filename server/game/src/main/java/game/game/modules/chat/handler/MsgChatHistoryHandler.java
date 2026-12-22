package game.game.modules.chat.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.chat.ChatService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.ChatHistoryReq;

/*
 功能：频道聊天历史查询请求处理器（Owner=PlayerActor）。
 */
public final class MsgChatHistoryHandler extends AbsPlayerRequestHandler<PlayerActor, ChatHistoryReq> {
    // 查询指定频道的近期历史消息
    private ChatService chatService;

    @Override
    public void onInit() {
        chatService = ChatService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, ChatHistoryReq chatHistoryReq) {
        chatService.handleChatHistory(playerActor, chatHistoryReq);
    }
}
