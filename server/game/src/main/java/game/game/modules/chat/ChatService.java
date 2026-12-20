package game.game.modules.chat;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.PlayerService;
import game.game.modules.player.model.Player;
import game.proto.ChatChannel;
import game.proto.ChatHistoryReq;
import game.proto.ChatHistoryResp;
import game.proto.ChatSendReq;
import game.proto.ChatSendResp;
import game.proto.ErrorCode;

/*
 功能：Game 聊天领域唯一对外入口（五子棋精简版仅保留房间内聊天 ChatRoom，直接路由至当前五子棋房间）。
 */
public final class ChatService implements IService {
    private GomokuService gomokuService() {
        return SingletonFactory.getInst(GomokuService.class);
    }

    private PlayerService playerService() {
        return SingletonFactory.getInst(PlayerService.class);
    }

    /*
     功能：处理客户端发送聊天消息请求（仅允许 ChatRoom 频道）。
     */
    public void handleChatSend(Player player, ChatSendReq request) {
        if (request.getChannel() != ChatChannel.ChatRoom) {
            playerService().postToClient(
                    player,
                    ChatSendResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build()
            );
            return;
        }
        gomokuService().handleGomokuRoomChatSend(player, request);
    }

    /*
     功能：处理客户端拉取聊天历史请求（仅允许 ChatRoom 频道）。
     */
    public void handleChatHistory(Player player, ChatHistoryReq request) {
        if (request.getChannel() != ChatChannel.ChatRoom) {
            playerService().postToClient(
                    player,
                    ChatHistoryResp.newBuilder()
                            .setCode(ErrorCode.ErrInvalidParam)
                            .setChannel(request.getChannel())
                            .build()
            );
            return;
        }
        gomokuService().handleGomokuRoomChatHistory(player);
    }
}
