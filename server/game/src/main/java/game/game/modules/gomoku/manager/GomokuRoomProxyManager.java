package game.game.modules.gomoku.manager;

import game.common.nacos.NodeId;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.game.modules.player.PlayerService;
import game.game.modules.player.model.Player;
import game.proto.ChatChannel;
import game.proto.ChatHistoryResp;
import game.proto.ChatSendReq;
import game.proto.ChatSendResp;
import game.proto.ErrorCode;
import game.proto.GameType;
import game.proto.GomokuDrawOfferResp;
import game.proto.GomokuDrawRespondReq;
import game.proto.GomokuDrawRespondResp;
import game.proto.GomokuMoveReq;
import game.proto.GomokuMoveResp;
import game.proto.GomokuResignResp;
import game.rpc.proto.GomokuRoomChatHistoryAnswer;
import game.rpc.proto.GomokuRoomChatHistoryAsk;
import game.rpc.proto.GomokuRoomChatSendAnswer;
import game.rpc.proto.GomokuRoomChatSendAsk;
import game.rpc.proto.GomokuRoomDrawOfferAnswer;
import game.rpc.proto.GomokuRoomDrawOfferAsk;
import game.rpc.proto.GomokuRoomDrawRespondAnswer;
import game.rpc.proto.GomokuRoomDrawRespondAsk;
import game.rpc.proto.GomokuRoomMoveAnswer;
import game.rpc.proto.GomokuRoomMoveAsk;
import game.rpc.proto.GomokuRoomResignAnswer;
import game.rpc.proto.GomokuRoomResignAsk;
import game.rpc.proto.GomokuRoomRpcServiceGrpc;
import java.util.function.BiFunction;

/*
 功能：Game 侧五子棋对局操作与房间聊天转发管理器。
 */
public final class GomokuRoomProxyManager implements IService {
    // 将 Room 返回的对局操作或房内聊天结果回包给当前玩家客户端
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    private <R> R callCurrentGomokuRoom(
            Player player,
            BiFunction<GomokuRoomRpcServiceGrpc.GomokuRoomRpcServiceBlockingStub, Long, R> call
    ) {
        if (player.getActiveGameType() != GameType.GameGomoku) {
            return null;
        }
        Long roomId = player.getRoomId();
        NodeId nodeId = player.getRoomNodeId();
        if (roomId == null || nodeId == null) {
            return null;
        }
        return Cluster.callGomokuRoom(nodeId, stub -> call.apply(stub, roomId));
    }

    /*
     功能：转发读取当前五子棋房间聊天历史请求。
     */
    public void handleGomokuRoomChatHistory(Player player) {
        GomokuRoomChatHistoryAnswer answer = callCurrentGomokuRoom(
                player,
                (stub, roomId) -> stub.gomokuRoomChatHistory(
                        GomokuRoomChatHistoryAsk.newBuilder()
                                .setPlayerId(player.getPlayerId())
                                .setRoomId(roomId)
                                .build()
                )
        );
        ChatHistoryResp response = answer != null
                ? answer.getResponse()
                : ChatHistoryResp.newBuilder()
                        .setCode(ErrorCode.ChatNotInRoom)
                        .setChannel(ChatChannel.ChatRoom)
                        .build();
        playerService.postToClient(player, response);
    }

    /*
     功能：转发发送当前五子棋房间聊天消息请求。
     */
    public void handleGomokuRoomChatSend(Player player, ChatSendReq request) {
        GomokuRoomChatSendAnswer answer = callCurrentGomokuRoom(
                player,
                (stub, roomId) -> stub.gomokuRoomChatSend(
                        GomokuRoomChatSendAsk.newBuilder()
                                .setPlayerId(player.getPlayerId())
                                .setRoomId(roomId)
                                .setRequest(request)
                                .build()
                )
        );
        ChatSendResp response = answer != null
                ? answer.getResponse()
                : ChatSendResp.newBuilder().setCode(ErrorCode.ChatNotInRoom).build();
        playerService.postToClient(player, response);
    }

    /*
     功能：转发五子棋发起求和请求至所在房间。
     */
    public void handleGomokuDrawOffer(Player player) {
        GomokuRoomDrawOfferAnswer answer = callCurrentGomokuRoom(
                player,
                (stub, roomId) -> stub.gomokuDrawOffer(
                        GomokuRoomDrawOfferAsk.newBuilder()
                                .setPlayerId(player.getPlayerId())
                                .setRoomId(roomId)
                                .build()
                )
        );
        GomokuDrawOfferResp response = answer != null
                ? answer.getResponse()
                : GomokuDrawOfferResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build();
        playerService.postToClient(player, response);
    }

    /*
     功能：转发五子棋回应求和请求至所在房间。
     */
    public void handleGomokuDrawRespond(Player player, GomokuDrawRespondReq request) {
        GomokuRoomDrawRespondAnswer answer = callCurrentGomokuRoom(
                player,
                (stub, roomId) -> stub.gomokuDrawRespond(
                        GomokuRoomDrawRespondAsk.newBuilder()
                                .setPlayerId(player.getPlayerId())
                                .setRoomId(roomId)
                                .setRequest(request)
                                .build()
                )
        );
        GomokuDrawRespondResp response = answer != null
                ? answer.getResponse()
                : GomokuDrawRespondResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build();
        playerService.postToClient(player, response);
    }

    /*
     功能：转发五子棋落子请求至所在房间。
     */
    public void handleGomokuMove(Player player, GomokuMoveReq request) {
        GomokuRoomMoveAnswer answer = callCurrentGomokuRoom(
                player,
                (stub, roomId) -> stub.gomokuMove(
                        GomokuRoomMoveAsk.newBuilder()
                                .setPlayerId(player.getPlayerId())
                                .setRoomId(roomId)
                                .setRequest(request)
                                .build()
                )
        );
        GomokuMoveResp response = answer != null
                ? answer.getResponse()
                : GomokuMoveResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build();
        playerService.postToClient(player, response);
    }

    /*
     功能：转发五子棋认输请求至所在房间。
     */
    public void handleGomokuResign(Player player) {
        GomokuRoomResignAnswer answer = callCurrentGomokuRoom(
                player,
                (stub, roomId) -> stub.gomokuResign(
                        GomokuRoomResignAsk.newBuilder()
                                .setPlayerId(player.getPlayerId())
                                .setRoomId(roomId)
                                .build()
                )
        );
        GomokuResignResp response = answer != null
                ? answer.getResponse()
                : GomokuResignResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build();
        playerService.postToClient(player, response);
    }
}
