package game.game.modules.session.manager;

import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import game.common.log.MsgLog;
import game.common.proto.ClientMsgProtocol;
import game.common.proto.ProtoHelper;
import game.common.service.IService;
import game.common.time.GameClock;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.clientMessage.registry.PlayerRequestRegistry;
import game.game.modules.account.AccountService;
import game.game.modules.session.actor.SessionActor;
import game.game.modules.session.actor.SessionActorState;
import game.proto.AccountFailPush;
import game.proto.AccountLoginReq;
import game.proto.AccountLogoutPush;
import game.proto.ErrorCode;
import game.proto.GameTimeSyncPush;
import game.proto.HeartBeatReq;
import game.proto.HeartBeatResp;
import game.proto.LoginType;
import game.proto.LogoutReason;
import game.proto.MsgId;
import game.rpc.proto.GameAccountLoginAnswer;
import game.rpc.proto.GameAccountLoginAsk;
import game.rpc.proto.GameAccountLogoutAsk;
import game.rpc.proto.GameClientMsgAsk;
import game.rpc.proto.SessionClientMsgAsk;
import game.rpc.proto.SessionPushAsk;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：本地会话协议路由管理器，负责逻辑时钟心跳、账号登录校验、下行写出与断连收尾。
 */
public final class SessionRouteManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(SessionRouteManager.class);

    // 转发账号登录占位、已登录业务消息、心跳及断连释放账号请求至 AccountActor
    private AccountService accountService;
    // 按消息号查找 SessionActor 阶段可处理的客户端请求处理器（心跳与账号登录）
    private PlayerRequestRegistry playerRequestRegistry;

    @Override
    public void onInit() {
        accountService = AccountService.getIns();
        playerRequestRegistry = PlayerRequestRegistry.getIns();
    }

    /*
     功能：处理客户端上行业务消息（心跳/账号登录在 SessionActor 应答，已登录消息投递本机 AccountActor）。
     */
    public void handleClientMsg(SessionActor actor, SessionClientMsgAsk req) {
        SessionActorState state = actor.getState();
        MsgId msgId = req.getMsgId();

        // 1. 优先匹配 SessionActor 阶段处理器（心跳与账号登录）
        AbsPlayerRequestHandler<SessionActor, ?> handler = playerRequestRegistry.find(msgId, SessionActor.class);
        if (handler != null) {
            boolean dispatched = handler.dispatchPlayerRequest(
                    actor,
                    req.getBody(),
                    state.getAccountId(),
                    state.getPlayerId()
            );
            if (!dispatched) {
                sendAccountFail(actor, ErrorCode.LoginInvalidAccount, "登录请求格式非法");
            }
            return;
        }

        // 2. 拦截未完成账号登录的业务请求并提示客户端先登录
        String accountId = state.getAccountId();
        if (accountId == null) {
            MsgLog.logClientRecvBytes(null, null, msgId, req.getBody());
            logger.warn("未登录会话发送业务消息被忽略: {}, msgId={}", actor.getActorId(), msgId);
            sendAccountFail(actor, ErrorCode.ErrNotLoggedIn, "请先完成账号登录");
            return;
        }

        // 3. 将已登录会话的业务上行消息转发至对应 AccountActor 邮箱
        accountService.postAccountActorClientMsg(GameClientMsgAsk.newBuilder()
                .setAccountId(accountId)
                .setSessionId(actor.getActorId().sessionId())
                .setMsgId(msgId)
                .setBody(req.getBody())
                .build());
    }

    /*
     功能：处理客户端心跳请求，返回当前分布式逻辑时钟并在已登录时通知 AccountActor 驱动玩家分钟心跳。
     */
    public void handleHeartBeat(SessionActor actor, HeartBeatReq request) {
        SessionActorState state = actor.getState();
        writeClientMessage(
                state,
                HeartBeatResp.newBuilder().setServerTime(GameClock.nowMillis()).build(),
                false
        );
        if (state.getAccountId() != null) {
            accountService.postAccountActorHeartbeat(state.getAccountId(), actor.getActorId().sessionId());
        }
    }

    /*
     功能：向本会话推送当前分布式逻辑时间戳（GM 调时即时校时）。
     */
    public void pushGameTime(SessionActorState state) {
        writeClientMessage(
                state,
                GameTimeSyncPush.newBuilder().setServerTime(GameClock.nowMillis()).build(),
                false
        );
    }

    /*
     功能：处理来自账号或玩家 Actor 的下行推送，同步会话账号/角色标识并写出 WebSocket 消息。
     */
    public void handlePush(SessionActorState state, SessionPushAsk request) {
        if (!request.getAccountId().isBlank()) {
            state.setAccountId(request.getAccountId());
        }
        if (request.getPlayerId() > 0L) {
            state.setPlayerId(request.getPlayerId());
        }
        String effectiveAccountId = !request.getAccountId().isBlank() ? request.getAccountId() : state.getAccountId();
        Long effectivePlayerId = request.getPlayerId() > 0L
                ? Long.valueOf(request.getPlayerId())
                : state.getPlayerId();
        writeClientBytes(state, request.getMsgId(), request.getBody(), effectiveAccountId, effectivePlayerId);
    }

    /*
     功能：将强类型客户端响应或推送写入当前 WebSocket 连接并打印 [SEND] 日志。
     */
    public void writeClientMessage(SessionActorState state, Message message, boolean closeAfterWrite) {
        if (!state.getChannel().isActive()) {
            return;
        }
        MsgId msgId = ClientMsgProtocol.resolveOutboundMsgId(message);
        MsgLog.logClientSend(state.getAccountId(), state.getPlayerId(), msgId, message);
        ChannelFuture writeFuture = state.getChannel().writeAndFlush(ProtoHelper.wrap(message));
        if (closeAfterWrite) {
            writeFuture.addListener(ChannelFutureListener.CLOSE);
        }
    }

    /*
     功能：将已编码的客户端协议字节写入当前 WebSocket 连接并打印 [SEND] 日志。
     */
    public void writeClientBytes(
            SessionActorState state,
            MsgId msgId,
            ByteString body,
            String accountId,
            Long playerId
    ) {
        if (!state.getChannel().isActive()) {
            return;
        }
        MsgLog.logClientSendBytes(accountId, playerId, msgId, body);
        state.getChannel().writeAndFlush(ProtoHelper.wrap(msgId, body));
    }

    /*
     功能：执行踢出会话逻辑，下发登出原因并关闭底层 WebSocket 与 Actor。
     */
    public void handleKick(SessionActor actor, LogoutReason reason, String message) {
        SessionActorState state = actor.getState();
        state.setKicked(true);
        AccountLogoutPush push = AccountLogoutPush.newBuilder()
                .setReason(reason)
                .setMessage(message != null ? message : "")
                .build();
        writeClientMessage(state, push, true);
        actor.close();
    }

    /*
     功能：处理客户端连接断开事件，通知本机 AccountActor 执行账号下线并销毁 SessionActor。
     */
    public void handleDisconnected(SessionActor actor) {
        SessionActorState state = actor.getState();
        String accountId = state.getAccountId();
        if (!state.isKicked() && accountId != null) {
            accountService.callAccountActorLogout(GameAccountLogoutAsk.newBuilder()
                    .setAccountId(accountId)
                    .setSessionId(actor.getActorId().sessionId())
                    .setReason(LogoutReason.LogoutNormal)
                    .build());
        }
        actor.close();
        logger.debug("SessionActor 下线: {}, accountId={}", actor.getActorId(), accountId);
    }

    /*
     功能：校验账号登录请求并向 AccountActor 发起原子占位绑定。
     */
    public void handleAccountLogin(SessionActor actor, AccountLoginReq request) {
        // 1. 校验账号名长度、拼装全局账号 ID 并拦截重复登录
        SessionActorState state = actor.getState();
        String trimmedName = request.getLoginName().trim();
        if (trimmedName.isEmpty() || trimmedName.length() > 32) {
            sendAccountFail(actor, ErrorCode.LoginInvalidAccount, "账号名长度需在 1~32 个字符之间");
            return;
        }

        LoginType loginType = request.getLoginType() == LoginType.LoginUnknown
                ? LoginType.LoginDebug
                : request.getLoginType();
        String accountId = loginType.name() + "_" + trimmedName;

        if (state.getAccountId() != null) {
            sendAccountFail(actor, ErrorCode.LoginAlreadyLogin, "当前连接已登录");
            return;
        }

        // 2. 同步调用 AccountActor 执行全局原子占位与跨服互踢
        GameAccountLoginAnswer loginResp = accountService.callAccountActorLogin(GameAccountLoginAsk.newBuilder()
                .setAccountId(accountId)
                .setLoginName(trimmedName)
                .setSessionId(actor.getActorId().sessionId())
                .build());

        // 3. 根据占位结果向客户端推送失败原因或绑定当前会话账号 ID
        if (!loginResp.getOk()) {
            ErrorCode code = loginResp.getErrorCode() == ErrorCode.ErrOk
                    ? ErrorCode.ErrUnknown
                    : loginResp.getErrorCode();
            String msg = !loginResp.getMessage().isBlank() ? loginResp.getMessage() : "账号登录失败";
            sendAccountFail(actor, code, msg);
            return;
        }

        state.setAccountId(accountId);
        logger.info("Game 账号登录成功: {}, accountId={}", actor.getActorId(), accountId);
    }

    private void sendAccountFail(SessionActor actor, ErrorCode code, String message) {
        AccountFailPush push = AccountFailPush.newBuilder()
                .setCode(code)
                .setMessage(message)
                .build();
        writeClientMessage(actor.getState(), push, false);
    }
}
