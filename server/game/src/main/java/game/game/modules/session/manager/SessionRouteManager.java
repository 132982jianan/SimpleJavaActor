package game.game.modules.session.manager;

import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import game.common.context.NodeContext;
import game.common.log.MsgLog;
import game.common.proto.ClientMsgProtocol;
import game.common.proto.ProtoHelper;
import game.common.service.IService;
import game.common.time.GameClock;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.clientMessage.registry.PlayerRequestRegistry;
import game.game.modules.account.AccountService;
import game.game.modules.account.actor.AccountActor;
import game.game.modules.player.PlayerService;
import game.game.modules.session.actor.SessionActor;
import game.game.modules.session.actor.SessionActorState;
import game.game.modules.transfer.TransferService;
import game.game.modules.transfer.model.PendingTransfer;
import game.proto.AccountFailPush;
import game.proto.AccountLoginReq;
import game.proto.AccountLogoutPush;
import game.proto.CrossTransferPush;
import game.proto.ErrorCode;
import game.proto.GameTimeSyncPush;
import game.proto.HeartBeatReq;
import game.proto.HeartBeatResp;
import game.proto.LoginType;
import game.proto.LogoutReason;
import game.proto.MsgId;
import game.proto.TransferLoginReq;
import game.proto.TransferLoginResp;
import game.rpc.proto.AccountTransferLoginAnswer;
import game.rpc.proto.AccountTransferLoginAsk;
import game.rpc.proto.GameAccountLoginAnswer;
import game.rpc.proto.GameAccountLoginAsk;
import game.rpc.proto.GameAccountLogoutAsk;
import game.rpc.proto.GameClientMsgAsk;
import game.rpc.proto.PlayerClientMsgAsk;
import game.rpc.proto.SessionClientMsgAsk;
import game.rpc.proto.SessionPushAsk;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：本地会话协议路由管理器，负责逻辑时钟心跳、账号登录校验、跨服令牌免选角接入、下行写出、切服重定向关闭与断连收尾。
 */
public final class SessionRouteManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(SessionRouteManager.class);

    // 转发账号登录占位、切服免选角登录、选角阶段业务消息、心跳兜底及断连释放账号请求至 AccountActor
    private AccountService accountService;
    // 角色已登录后直接将玩法上行消息与心跳投递至 PlayerActor，绕过 AccountActor 中转
    private PlayerService playerService;
    // 按消息号查找 SessionActor / AccountActor 阶段可处理的客户端请求处理器
    private PlayerRequestRegistry playerRequestRegistry;
    // 消费目标服签发的一次性切服令牌以完成直连免选角接入
    private TransferService transferService;

    @Override
    public void onInit() {
        accountService = AccountService.getIns();
        playerService = PlayerService.getIns();
        playerRequestRegistry = PlayerRequestRegistry.getIns();
        transferService = TransferService.getIns();
    }

    /*
     功能：处理客户端上行业务消息（心跳/账号登录/令牌登录在 SessionActor 应答；选角协议转 AccountActor；已登录角色的玩法协议直投 PlayerActor）。
     */
    public void handleClientMsg(SessionActor actor, SessionClientMsgAsk req) {
        SessionActorState state = actor.getState();
        MsgId msgId = req.getMsgId();

        // 1. 优先匹配 SessionActor 阶段处理器（心跳、账号登录、跨服令牌登录）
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

        // 3. 账号选角阶段协议（创角/删角/随机昵称/选角登录）投递至 AccountActor 串行处理
        if (playerRequestRegistry.find(msgId, AccountActor.class) != null) {
            if (msgId == MsgId.MsgPlayerLoginReq) {
                state.setPlayerId(null);
            }
            accountService.postAccountActorClientMsg(GameClientMsgAsk.newBuilder()
                    .setAccountId(accountId)
                    .setSessionId(actor.getActorId().sessionId())
                    .setMsgId(msgId)
                    .setBody(req.getBody())
                    .build());
            return;
        }

        // 4. 已登录角色的玩法上行消息直接投递 PlayerActor（避免每条高频玩法包经过 AccountActor 中转）
        Long playerId = state.getPlayerId();
        if (playerId != null) {
            playerService.postPlayerActorClientMsg(
                    playerId,
                    PlayerClientMsgAsk.newBuilder()
                            .setSessionId(actor.getActorId().sessionId())
                            .setMsgId(msgId)
                            .setBody(req.getBody())
                            .build()
            );
            return;
        }

        // 5. 选角登录响应尚未回传 SessionActor 时的极短并发窗口兜底经 AccountActor 排队保序
        accountService.postAccountActorClientMsg(GameClientMsgAsk.newBuilder()
                .setAccountId(accountId)
                .setSessionId(actor.getActorId().sessionId())
                .setMsgId(msgId)
                .setBody(req.getBody())
                .build());
    }

    /*
     功能：处理客户端心跳请求，返回当前分布式逻辑时钟并在已进入角色时直投 PlayerActor 驱动分钟心跳。
     */
    public void handleHeartBeat(SessionActor actor, HeartBeatReq request) {
        // 1. 立即回包当前分布式逻辑时间戳
        SessionActorState state = actor.getState();
        writeClientMessage(
                state,
                HeartBeatResp.newBuilder().setServerTime(GameClock.nowMillis()).build(),
                false
        );

        // 2. 已进入角色时直接投递 PlayerActor 心跳，未选角前兜底转发至 AccountActor
        if (state.getPlayerId() != null) {
            playerService.postPlayerActorHeartbeat(state.getPlayerId());
        } else if (state.getAccountId() != null) {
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
     功能：执行跨服迁移重定向关闭：推送 CrossTransferPush 并在写出后静默关闭旧连接（不触发普通登出清理）。
     */
    public void handleTransferClose(SessionActor actor, CrossTransferPush push) {
        SessionActorState state = actor.getState();
        state.setKicked(true);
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
     功能：校验账号登录请求并向 AccountActor 发起原子占位绑定（跨服节点直接拒绝账号登录）。
     */
    public void handleAccountLogin(SessionActor actor, AccountLoginReq request) {
        // 1. 跨服节点禁止账号大厅登录，直接拒绝并返回 ErrCrossNotSupported
        if (NodeContext.isIdentityInitialized() && NodeContext.isCrossGame()) {
            sendAccountFail(actor, ErrorCode.ErrCrossNotSupported, "跨服节点不支持账号大厅登录，请从区服入口登录");
            return;
        }

        // 2. 校验账号名长度、拼装全局账号 ID 并拦截重复登录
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

        // 3. 同步调用本机 AccountActor 执行全局原子占位与互踢，按结果绑定会话账号或推送失败原因
        GameAccountLoginAnswer loginResp = accountService.callAccountActorLogin(GameAccountLoginAsk.newBuilder()
                .setAccountId(accountId)
                .setLoginName(trimmedName)
                .setSessionId(actor.getActorId().sessionId())
                .build());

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

    /*
     功能：处理客户端直连跨服或回服后的免选角一次性令牌登录请求（TransferLoginReq）。
     */
    public void handleTransferLogin(SessionActor actor, TransferLoginReq request) {
        // 1. 拦截已登录会话并原子消费一次性切服令牌
        SessionActorState state = actor.getState();
        if (state.getAccountId() != null) {
            writeClientMessage(state, TransferLoginResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build(), false);
            return;
        }

        PendingTransfer pending = transferService.consumePendingTransfer(request.getTransferToken(), request.getRoleId());
        if (pending == null) {
            writeClientMessage(state, TransferLoginResp.newBuilder().setCode(ErrorCode.ErrTransferInvalid).build(), false);
            return;
        }

        // 2. 预绑定会话账号与角色 ID，同步调用 AccountActor 派生目标进程账号与角色上下文
        state.setAccountId(pending.accountId());
        state.setPlayerId(pending.roleId());

        AccountTransferLoginAnswer ans = accountService.callAccountActorTransferLogin(AccountTransferLoginAsk.newBuilder()
                .setAccountId(pending.accountId())
                .setLoginName(pending.loginName())
                .setSessionId(actor.getActorId().sessionId())
                .setRoleId(pending.roleId())
                .setHomeSectorId(pending.homeSectorId())
                .setTransferEpoch(pending.transferEpoch())
                .setRoleSnapshotJson(ByteString.copyFrom(pending.roleSnapshotJson()))
                .setTeamId(pending.teamId())
                .setTargetMapId(pending.targetMapId())
                .setTargetMapIndex(pending.targetMapIndex())
                .setTargetLineId(pending.targetLineId())
                .setSpawnX(pending.spawnX())
                .setSpawnY(pending.spawnY())
                .setReservationToken(pending.reservationToken())
                .setIsCrossTarget(pending.isCrossTarget())
                .build());

        // 3. 失败时回滚会话绑定并回包错误码，成功则记录接入日志
        if (!ans.getOk()) {
            state.setAccountId(null);
            state.setPlayerId(null);
            ErrorCode code = ans.getErrorCode() != ErrorCode.ErrOk ? ans.getErrorCode() : ErrorCode.ErrTransferInvalid;
            writeClientMessage(state, TransferLoginResp.newBuilder().setCode(code).build(), false);
            return;
        }
        logger.info("直连切服免选角登录成功: {}, accountId={}, roleId={}, isCross={}",
                actor.getActorId(), pending.accountId(), pending.roleId(), pending.isCrossTarget());
    }

    private void sendAccountFail(SessionActor actor, ErrorCode code, String message) {
        AccountFailPush push = AccountFailPush.newBuilder()
                .setCode(code)
                .setMessage(message)
                .build();
        writeClientMessage(actor.getState(), push, false);
    }
}
