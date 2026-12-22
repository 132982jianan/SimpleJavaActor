package game.game.modules.chat.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.chat.ChatService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.ChatSendReq;

/*
 功能：多频道聊天发送请求处理器（Owner=PlayerActor）。
 */
public final class MsgChatSendHandler extends AbsPlayerRequestHandler<PlayerActor, ChatSendReq> {
    // 校验发言并广播至世界、地图或跨服队伍频道
    private ChatService chatService;

    @Override
    public void onInit() {
        chatService = ChatService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, ChatSendReq chatSendReq) {
        chatService.handleChatSend(playerActor, chatSendReq);
    }
}
