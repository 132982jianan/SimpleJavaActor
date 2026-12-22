package game.game.modules.chat;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.chat.manager.ChatChannelManager;
import game.game.modules.player.actor.PlayerActor;
import game.proto.ChatHistoryReq;
import game.proto.ChatSendReq;

/*
 功能：多频道聊天领域服务唯一入口（世界频道 / 本服与跨服地图频道 / 跨服队伍频道）。
 */
public final class ChatService implements IService {
    // 托管多频道聊天发送、敏感词过滤、历史缓存与路由广播
    private ChatChannelManager chatChannelManager;

    public static ChatService getIns() {
        return SingletonFactory.getInst(ChatService.class);
    }

    @Override
    public void onInit() {
        chatChannelManager = SingletonFactory.getInst(ChatChannelManager.class);
    }

    /*
     功能：处理玩家发送聊天消息。
     */
    public void handleChatSend(PlayerActor playerActor, ChatSendReq chatSendReq) {
        chatChannelManager.handleChatSend(playerActor, chatSendReq);
    }

    /*
     功能：处理玩家拉取频道历史记录。
     */
    public void handleChatHistory(PlayerActor playerActor, ChatHistoryReq chatHistoryReq) {
        chatChannelManager.handleChatHistory(playerActor, chatHistoryReq);
    }
}
