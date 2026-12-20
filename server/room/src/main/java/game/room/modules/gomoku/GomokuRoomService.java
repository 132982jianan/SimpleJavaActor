package game.room.modules.gomoku;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.proto.ChatHistoryResp;
import game.proto.ChatSendReq;
import game.proto.ChatSendResp;
import game.proto.GomokuDrawOfferResp;
import game.proto.GomokuDrawRespondReq;
import game.proto.GomokuDrawRespondResp;
import game.proto.GomokuMoveReq;
import game.proto.GomokuMoveResp;
import game.proto.GomokuResignResp;
import game.room.modules.gomoku.actor.GomokuRoomActor;
import game.room.modules.gomoku.actor.GomokuRoomActorState;
import game.room.modules.gomoku.manager.GomokuRoomActorManager;
import game.room.modules.gomoku.manager.GomokuRoomGameManager;
import game.rpc.proto.GomokuRoomChatHistoryAnswer;
import game.rpc.proto.GomokuRoomChatHistoryAsk;
import game.rpc.proto.GomokuRoomChatSendAnswer;
import game.rpc.proto.GomokuRoomChatSendAsk;
import game.rpc.proto.GomokuRoomCreateAnswer;
import game.rpc.proto.GomokuRoomCreateAsk;
import game.rpc.proto.GomokuRoomDrawOfferAnswer;
import game.rpc.proto.GomokuRoomDrawOfferAsk;
import game.rpc.proto.GomokuRoomDrawRespondAnswer;
import game.rpc.proto.GomokuRoomDrawRespondAsk;
import game.rpc.proto.GomokuRoomMoveAnswer;
import game.rpc.proto.GomokuRoomMoveAsk;
import game.rpc.proto.GomokuRoomPlayerOfflineAnswer;
import game.rpc.proto.GomokuRoomPlayerOfflineAsk;
import game.rpc.proto.GomokuRoomPlayerReconnectAnswer;
import game.rpc.proto.GomokuRoomPlayerReconnectAsk;
import game.rpc.proto.GomokuRoomResignAnswer;
import game.rpc.proto.GomokuRoomResignAsk;

/*
 功能：Room 节点五子棋玩法领域服务唯一入口。
 */
public final class GomokuRoomService implements IService {
    // 向目标 GomokuRoomActor 路由投递 Protobuf 消息及停服优雅关闭
    private GomokuRoomActorManager gomokuRoomActorManager;
    // 执行五子棋 15x15 对局状态机、重连恢复、房内聊天、棋谱归档与结算回调
    private GomokuRoomGameManager gomokuRoomGameManager;

    public static GomokuRoomService getIns() {
        return SingletonFactory.getInst(GomokuRoomService.class);
    }

    @Override
    public void onInit() {
        gomokuRoomActorManager = SingletonFactory.getInst(GomokuRoomActorManager.class);
        gomokuRoomGameManager = SingletonFactory.getInst(GomokuRoomGameManager.class);
    }

    /*
     功能：停服优雅关闭全部五子棋房间 Actor。
     */
    public void callAllGomokuRoomActorShutdown() {
        gomokuRoomActorManager.callAllGomokuRoomActorShutdown();
    }

    /*
     功能：在房间邮箱内关闭单个五子棋房间 Actor。
     */
    public void handleGomokuRoomShutdown(GomokuRoomActor actor) {
        gomokuRoomActorManager.handleGomokuRoomShutdown(actor);
    }

    /*
     功能：在房间邮箱内初始化新建五子棋房间并下发首帧棋盘快照。
     */
    public GomokuRoomCreateAnswer handleGomokuRoomCreate(GomokuRoomActor actor, GomokuRoomCreateAsk req) {
        return gomokuRoomGameManager.handleCreate(actor, req);
    }

    /*
     功能：在房间邮箱内处理玩家断线重连并下发全量棋盘快照。
     */
    public GomokuRoomPlayerReconnectAnswer handleGomokuRoomPlayerReconnect(
            GomokuRoomActor actor,
            GomokuRoomPlayerReconnectAsk req
    ) {
        return gomokuRoomGameManager.handleReconnect(actor, req);
    }

    /*
     功能：在房间邮箱内标记玩家离线并通知对手状态变更。
     */
    public GomokuRoomPlayerOfflineAnswer handleGomokuRoomPlayerOffline(
            GomokuRoomActor actor,
            GomokuRoomPlayerOfflineAsk req
    ) {
        return gomokuRoomGameManager.handleOffline(actor, req);
    }

    /*
     功能：在房间邮箱内处理五子棋落子并判定胜负与和棋。
     */
    public GomokuMoveResp handleGomokuMove(GomokuRoomActor actor, long playerId, GomokuMoveReq request) {
        return gomokuRoomGameManager.handleGomokuMove(actor, playerId, request);
    }

    /*
     功能：在房间邮箱内处理五子棋认输并触发终局结算。
     */
    public GomokuResignResp handleGomokuResign(GomokuRoomActor actor, long playerId) {
        return gomokuRoomGameManager.handleGomokuResign(actor, playerId);
    }

    /*
     功能：在房间邮箱内处理五子棋发起求和。
     */
    public GomokuDrawOfferResp handleGomokuDrawOffer(GomokuRoomActorState state, long playerId) {
        return gomokuRoomGameManager.handleGomokuDrawOffer(state, playerId);
    }

    /*
     功能：在房间邮箱内处理五子棋回应求和。
     */
    public GomokuDrawRespondResp handleGomokuDrawRespond(
            GomokuRoomActor actor,
            long playerId,
            GomokuDrawRespondReq request
    ) {
        return gomokuRoomGameManager.handleGomokuDrawRespond(actor, playerId, request);
    }

    /*
     功能：在房间邮箱内发送房间聊天消息并推送双方。
     */
    public ChatSendResp handleGomokuRoomChatSend(GomokuRoomActorState state, long playerId, ChatSendReq request) {
        return gomokuRoomGameManager.handleGomokuRoomChatSend(state, playerId, request);
    }

    /*
     功能：在房间邮箱内读取房间近期聊天记录。
     */
    public ChatHistoryResp handleGomokuRoomChatHistory(GomokuRoomActorState state) {
        return gomokuRoomGameManager.handleGomokuRoomChatHistory(state);
    }

    /*
     功能：外部 RPC 调用入口——投递建房消息至目标 GomokuRoomActor。
     */
    public GomokuRoomCreateAnswer callGomokuRoomActorCreate(GomokuRoomCreateAsk request) {
        return gomokuRoomActorManager.callGomokuRoomActorCreate(request);
    }

    /*
     功能：外部 RPC 调用入口——投递玩家重连消息至目标 GomokuRoomActor。
     */
    public GomokuRoomPlayerReconnectAnswer callGomokuRoomActorPlayerReconnect(GomokuRoomPlayerReconnectAsk request) {
        return gomokuRoomActorManager.callGomokuRoomActorPlayerReconnect(request);
    }

    /*
     功能：外部 RPC 调用入口——投递玩家离线消息至目标 GomokuRoomActor。
     */
    public GomokuRoomPlayerOfflineAnswer callGomokuRoomActorPlayerOffline(GomokuRoomPlayerOfflineAsk request) {
        return gomokuRoomActorManager.callGomokuRoomActorPlayerOffline(request);
    }

    /*
     功能：外部 RPC 调用入口——投递落子请求至目标 GomokuRoomActor。
     */
    public GomokuRoomMoveAnswer callGomokuRoomActorMove(GomokuRoomMoveAsk request) {
        return gomokuRoomActorManager.callGomokuRoomActorMove(request);
    }

    /*
     功能：外部 RPC 调用入口——投递认输请求至目标 GomokuRoomActor。
     */
    public GomokuRoomResignAnswer callGomokuRoomActorResign(GomokuRoomResignAsk request) {
        return gomokuRoomActorManager.callGomokuRoomActorResign(request);
    }

    /*
     功能：外部 RPC 调用入口——投递发起求和请求至目标 GomokuRoomActor。
     */
    public GomokuRoomDrawOfferAnswer callGomokuRoomActorDrawOffer(GomokuRoomDrawOfferAsk request) {
        return gomokuRoomActorManager.callGomokuRoomActorDrawOffer(request);
    }

    /*
     功能：外部 RPC 调用入口——投递回应求和请求至目标 GomokuRoomActor。
     */
    public GomokuRoomDrawRespondAnswer callGomokuRoomActorDrawRespond(GomokuRoomDrawRespondAsk request) {
        return gomokuRoomActorManager.callGomokuRoomActorDrawRespond(request);
    }

    /*
     功能：外部 RPC 调用入口——投递房间聊天历史查询至目标 GomokuRoomActor。
     */
    public GomokuRoomChatHistoryAnswer callGomokuRoomActorChatHistory(GomokuRoomChatHistoryAsk request) {
        return gomokuRoomActorManager.callGomokuRoomActorChatHistory(request);
    }

    /*
     功能：外部 RPC 调用入口——投递房间聊天发送请求至目标 GomokuRoomActor。
     */
    public GomokuRoomChatSendAnswer callGomokuRoomActorChatSend(GomokuRoomChatSendAsk request) {
        return gomokuRoomActorManager.callGomokuRoomActorChatSend(request);
    }
}
