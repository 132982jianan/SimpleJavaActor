package game.game.modules.account.manager;

import com.google.protobuf.Message;
import game.common.actor.ActorManagerService;
import game.common.constant.GameConstants;
import game.common.context.NodeContext;
import game.common.db.DbAccount;
import game.common.db.DbPlayer;
import game.common.log.MsgLog;
import game.common.modules.account.config.AccountConfigModule;
import game.common.modules.id.IdService;
import game.common.mongo.Db;
import game.common.nacos.NodeId;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.clientMessage.registry.PlayerRequestRegistry;
import game.game.modules.account.actor.AccountActor;
import game.game.modules.account.actor.AccountActorId;
import game.game.modules.account.actor.AccountActorState;
import game.game.modules.player.PlayerService;
import game.game.modules.session.SessionService;
import game.proto.AccountLoginResp;
import game.proto.ClientMsg;
import game.proto.ErrorCode;
import game.proto.LogoutReason;
import game.proto.PlayerLoginReq;
import game.proto.PlayerLoginResp;
import game.proto.SectorInfo;
import game.proto.SectorListResp;
import game.rpc.proto.AccountHeartbeatAsk;
import game.rpc.proto.GameAccountLoginAnswer;
import game.rpc.proto.GameAccountLoginAsk;
import game.rpc.proto.GameAccountLogoutAnswer;
import game.rpc.proto.GameAccountLogoutAsk;
import game.rpc.proto.GameClientMsgAnswer;
import game.rpc.proto.GameClientMsgAsk;
import game.rpc.proto.GameKickAccountAnswer;
import game.rpc.proto.GameKickAccountAsk;
import game.rpc.proto.PlayerClientMsgAsk;
import game.rpc.proto.PlayerLoginAnswer;
import game.rpc.proto.PlayerLoginAsk;
import game.rpc.proto.PlayerLogoutAsk;
import game.rpc.proto.SessionKickAsk;
import game.rpc.proto.SessionPushAsk;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：AccountActor 生命周期、MongoDB 原子占位互踢、固定 1 服选服与全 Protobuf 邮箱投递管理器。
 */
public final class AccountActorManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(AccountActorManager.class);

    // 向客户端会话推送登录/区服响应并在重入互踢或登出时踢下旧连接
    private SessionService sessionService;
    // 查找 AccountActor 阶段可处理的客户端协议处理器（如选服与角色登录）
    private PlayerRequestRegistry playerRequestRegistry;
    // 向 AccountActor 邮箱投递登录、登出、心跳、消息转发与停服关闭指令
    private ActorManagerService actorManagerService;
    // 首次建角时分配全局唯一的玩家 ID
    private IdService idService;
    // 触发玩家角色上线/下线以及将已登录角色的上行业务消息和心跳转发至 PlayerActor
    private PlayerService playerService;

    @Override
    public void onInit() {
        sessionService = SessionService.getIns();
        playerRequestRegistry = PlayerRequestRegistry.getIns();
        actorManagerService = ActorManagerService.getIns();
        idService = IdService.getIns();
        playerService = PlayerService.getIns();
    }

    /*
     功能：直接透传 GameAccountLoginAsk Protobuf 执行账号登录原子占位。
     */
    public GameAccountLoginAnswer callAccountActorLogin(GameAccountLoginAsk request) {
        GameAccountLoginAnswer answer = actorManagerService.callProto(
                new AccountActorId(request.getAccountId()),
                request
        );
        if (answer != null) {
            return answer;
        }
        return GameAccountLoginAnswer.newBuilder()
                .setOk(false)
                .setErrorCode(ErrorCode.ErrServerBusy)
                .setMessage("账号服务暂不可用")
                .build();
    }

    /*
     功能：直接透传 GameAccountLogoutAsk Protobuf 执行账号登出清理。
     */
    public GameAccountLogoutAnswer callAccountActorLogout(GameAccountLogoutAsk request) {
        GameAccountLogoutAnswer answer = actorManagerService.callProto(
                new AccountActorId(request.getAccountId()),
                request
        );
        return answer != null ? answer : GameAccountLogoutAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：直接透传 GameClientMsgAsk Protobuf 异步投递客户端上行消息。
     */
    public GameClientMsgAnswer postAccountActorClientMsg(GameClientMsgAsk request) {
        boolean ok = actorManagerService.postProto(new AccountActorId(request.getAccountId()), request);
        return GameClientMsgAnswer.newBuilder().setOk(ok).build();
    }

    /*
     功能：直接透传 GameKickAccountAsk Protobuf 踢出旧连接。
     */
    public GameKickAccountAnswer callAccountActorKick(GameKickAccountAsk request) {
        GameKickAccountAnswer answer = actorManagerService.callProto(
                new AccountActorId(request.getAccountId()),
                request
        );
        return answer != null ? answer : GameKickAccountAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：将已登录会话的心跳异步投递到本机 AccountActor。
     */
    public void postAccountActorHeartbeat(String accountId, long sessionId) {
        actorManagerService.postProto(
                new AccountActorId(accountId),
                AccountHeartbeatAsk.newBuilder().setSessionId(sessionId).build()
        );
    }

    /*
     功能：停服时通过 Protobuf 广播踢出本节点全部在线账号并等待优雅落库完成。
     */
    public void callAllAccountActorShutdown() {
        actorManagerService.finalizeProto(
                AccountActorId.class,
                GameKickAccountAsk.newBuilder()
                        .setReason(LogoutReason.LogoutServerShutdown)
                        .setMessage("游戏服务器正在关闭维护")
                        .build()
        );
    }

    /*
     功能：校验账号并争取本节点 MongoDB 原子登录占位，发现旧会话时触发同服或跨服互踢。
     */
    public GameAccountLoginAnswer handleLogin(AccountActor actor, GameAccountLoginAsk req, boolean spawning) {
        String accountId = actor.getActorId().accountId();

        if (!spawning) {
            logger.info("同 Game 账号重入互踢: accountId={}", accountId);
            performAccountLogout(
                    actor,
                    LogoutReason.LogoutOtherLogin,
                    "您的账号在其他设备登录，已被迫下线",
                    true
            );
            return GameAccountLoginAnswer.newBuilder()
                    .setOk(false)
                    .setErrorCode(ErrorCode.LoginAlreadyLogin)
                    .setMessage("账号已在线，已将旧连接踢下线，请重新登录")
                    .build();
        }

        int selfGameId = NodeContext.getNodeId().id();
        long physicalNow = GameClock.systemNowMillis();
        Instant physicalInstant = Instant.ofEpochMilli(physicalNow);
        DbAccount dbAccount = Db.dbAccount.findOneNullAndUpdate(
                accountId,
                "gameId",
                selfGameId,
                selfGameId,
                "loginInstant",
                physicalInstant
        );

        if (dbAccount == null) {
            DbAccount newAccount = new DbAccount(
                    accountId,
                    req.getLoginName(),
                    selfGameId,
                    physicalInstant,
                    idService.newPlayerId().value(),
                    AccountConfigModule.getDefaultSector().getSectorId(),
                    GameClock.now()
            );
            if (Db.dbAccount.insert(newAccount)) {
                dbAccount = newAccount;
            }
        }

        if (dbAccount == null) {
            kickRemoteOrClearStale(accountId, selfGameId, physicalNow);
            actor.close();
            return GameAccountLoginAnswer.newBuilder()
                    .setOk(false)
                    .setErrorCode(ErrorCode.LoginAlreadyLogin)
                    .setMessage("账号正在其他大厅在线，已触发踢出，请重新登录")
                    .build();
        }

        actor.setState(new AccountActorState(dbAccount, req.getSessionId()));

        SectorInfo defaultSector = resolveDefaultSectorInfo(dbAccount);
        AccountLoginResp accountLoginResponse = AccountLoginResp.newBuilder()
                .setAccountId(accountId)
                .setDefaultSector(defaultSector)
                .build();
        postToClient(req.getSessionId(), accountId, null, accountLoginResponse);
        logger.info("AccountActor 登录占位成功: accountId={}, gameId={}", accountId, selfGameId);
        return GameAccountLoginAnswer.newBuilder()
                .setOk(true)
                .setErrorCode(ErrorCode.ErrOk)
                .setMessage("")
                .build();
    }

    private void kickRemoteOrClearStale(String accountId, int selfGameId, long physicalNow) {
        DbAccount existingAccount = Db.dbAccount.findOne(accountId);
        if (existingAccount == null || existingAccount.getGameId() == null) {
            return;
        }
        int oldGameId = existingAccount.getGameId();
        if (oldGameId == selfGameId) {
            return;
        }

        GameKickAccountAnswer kickResp = Cluster.callGame(new NodeId(oldGameId), stub -> stub.kickAccount(
                GameKickAccountAsk.newBuilder()
                        .setAccountId(accountId)
                        .setReason(LogoutReason.LogoutOtherLogin)
                        .setMessage("您的账号在其他设备登录，已被迫下线")
                        .build()
        ));

        boolean kicked = kickResp != null;
        long lastLogin = existingAccount.getLoginInstant() != null
                ? existingAccount.getLoginInstant().toEpochMilli()
                : 0L;
        if (!kicked && lastLogin + GameConstants.ACCOUNT_STALE_OCCUPANCY_MS < physicalNow) {
            Db.dbAccount.findOneAndUpdate(
                    accountId,
                    "gameId",
                    existingAccount.getGameId(),
                    null,
                    "loginInstant",
                    existingAccount.getLoginInstant(),
                    null
            );
            logger.warn("目标 Game 失联且占位超 1 分钟，已原子清理过期占位: accountId={}, oldGameId={}", accountId, oldGameId);
        }
    }

    /*
     功能：检查断线会话是否仍属于该账号，再释放账号占位。
     */
    public void handleLogout(AccountActor actor, GameAccountLogoutAsk req) {
        if (!actor.hasState()) {
            actor.close();
            return;
        }
        if (actor.getState().getSessionId() != req.getSessionId()) {
            return;
        }
        performAccountLogout(actor, req.getReason(), "连接断开", false);
    }

    /*
     功能：等待玩家下线保存，释放账号占位并按退出原因踢出或关闭连接。
     */
    public void performAccountLogout(AccountActor actor, LogoutReason reason, String message, boolean kickClient) {
        if (!actor.hasState()) {
            actor.close();
            return;
        }
        AccountActorState state = actor.getState();
        Long playerId = state.getPlayerId();
        if (playerId != null) {
            playerService.callPlayerActorLogout(
                    playerId,
                    PlayerLogoutAsk.newBuilder()
                            .setSessionId(state.getSessionId())
                            .setReason(reason)
                            .build()
            );
            state.setPlayerId(null);
        }

        DbAccount previous = state.getDbAccount();
        DbAccount cleared = new DbAccount(
                previous.getId(),
                previous.getLoginName(),
                null,
                null,
                previous.getPlayerId(),
                previous.getSectorId(),
                previous.getCreatedAt()
        );
        Db.dbAccount.replaceOne(
                "gameId",
                previous.getGameId(),
                "loginInstant",
                previous.getLoginInstant(),
                cleared
        );

        if (kickClient) {
            sessionService.postSessionActorKick(SessionKickAsk.newBuilder()
                    .setSessionId(state.getSessionId())
                    .setReason(reason)
                    .setMessage(message)
                    .build());
        }
        actor.close();
        logger.info("AccountActor 已登出并释放占位: accountId={}, reason={}",
                actor.getActorId().accountId(), reason);
    }

    /*
     功能：核对当前账号会话并将心跳转发至在线 PlayerActor。
     */
    public void handleHeartbeat(AccountActor actor, AccountHeartbeatAsk req) {
        if (!actor.hasState()) {
            return;
        }
        AccountActorState state = actor.getState();
        if (state.getSessionId() != req.getSessionId()) {
            return;
        }
        Long playerId = state.getPlayerId();
        if (playerId != null) {
            playerService.postPlayerActorHeartbeat(playerId);
        }
    }

    /*
     功能：校验当前账号会话并将协议投递给账号或玩家处理器。
     */
    public void handleClientMsg(AccountActor actor, GameClientMsgAsk req) {
        if (!actor.hasState()) {
            return;
        }
        AccountActorState state = actor.getState();
        if (state.getSessionId() != req.getSessionId()) {
            return;
        }

        AbsPlayerRequestHandler<AccountActor, ?> handler =
                playerRequestRegistry.find(req.getMsgId(), AccountActor.class);
        if (handler != null) {
            boolean dispatched = handler.dispatchPlayerRequest(
                    actor,
                    req.getBody(),
                    actor.getActorId().accountId(),
                    state.getPlayerId()
            );
            if (!dispatched) {
                ClientMsg reply = ClientMsgProtocol.buildInvalidRequestReply(req.getMsgId());
                sessionService.postSessionActorPush(SessionPushAsk.newBuilder()
                        .setSessionId(state.getSessionId())
                        .setMsgId(reply.getMsgId())
                        .setBody(reply.getBody())
                        .setAccountId(actor.getActorId().accountId())
                        .setPlayerId(state.getPlayerId() != null ? state.getPlayerId() : 0L)
                        .build());
            }
            return;
        }

        Long playerId = state.getPlayerId();
        if (playerId == null) {
            MsgLog.logClientRecvBytes(actor.getActorId().accountId(), null, req.getMsgId(), req.getBody());
            logger.warn("玩家尚未进入 1 服，忽略消息: accountId={}, msgId={}",
                    actor.getActorId().accountId(), req.getMsgId());
            return;
        }
        playerService.postPlayerActorClientMsg(
                playerId,
                PlayerClientMsgAsk.newBuilder()
                        .setSessionId(state.getSessionId())
                        .setMsgId(req.getMsgId())
                        .setBody(req.getBody())
                        .build()
        );
    }

    /*
     功能：返回固定 1 服区服列表（来自 AccountConfigModule）。
     */
    public void handleSectorList(AccountActorState state) {
        SectorInfo sectorInfo = resolveDefaultSectorInfo(state.getDbAccount());
        SectorListResp response = SectorListResp.newBuilder()
                .addSectors(sectorInfo)
                .build();
        postToClient(state.getSessionId(), state.getDbAccount().getId(), state.getPlayerId(), response);
    }

    /*
     功能：校验固定 1 服选服请求并触发 PlayerActor 初始化角色登录。
     */
    public void handlePlayerLogin(AccountActor actor, PlayerLoginReq request) {
        AccountActorState state = actor.getState();
        SectorInfo defaultSector = AccountConfigModule.getDefaultSector();
        int requestedSectorId = request.getSectorId() > 0 ? request.getSectorId() : defaultSector.getSectorId();
        if (requestedSectorId != defaultSector.getSectorId()) {
            postToClient(
                    state.getSessionId(),
                    state.getDbAccount().getId(),
                    state.getPlayerId(),
                    PlayerLoginResp.newBuilder().setCode(ErrorCode.LoginSectorNotFound).build()
            );
            return;
        }

        long playerId = state.getDbAccount().getPlayerId();
        try {
            PlayerLoginAnswer login = playerService.callPlayerActorLogin(
                    playerId,
                    PlayerLoginAsk.newBuilder()
                            .setAccountId(state.getDbAccount().getId())
                            .setLoginName(state.getDbAccount().getLoginName())
                            .setSessionId(state.getSessionId())
                            .setSectorId(requestedSectorId)
                            .build()
            );
            if (!login.getOk()) {
                throw new IllegalStateException("玩家登录未完成：playerId=" + playerId);
            }
            state.setPlayerId(playerId);
        } catch (Exception failure) {
            logger.error("玩家登录初始化失败：playerId={}", playerId, failure);
            playerService.callPlayerActorLogout(
                    playerId,
                    PlayerLogoutAsk.newBuilder().setSessionId(state.getSessionId()).build()
            );
            state.setPlayerId(null);
            postToClient(
                    state.getSessionId(),
                    state.getDbAccount().getId(),
                    null,
                    PlayerLoginResp.newBuilder().setCode(ErrorCode.ErrServerBusy).build()
            );
        }
    }

    private SectorInfo resolveDefaultSectorInfo(DbAccount dbAccount) {
        SectorInfo baseSector = AccountConfigModule.getDefaultSector();
        DbPlayer existingPlayer = Db.dbPlayer.findOne(dbAccount.getPlayerId());
        SectorInfo.Builder builder = baseSector.toBuilder().setHasRole(existingPlayer != null);
        if (existingPlayer != null) {
            builder.setRoleNickname(existingPlayer.getNickname());
        }
        return builder.build();
    }

    private void postToClient(long sessionId, String accountId, Long playerId, Message message) {
        sessionService.postSessionActorPush(SessionPushAsk.newBuilder()
                .setSessionId(sessionId)
                .setMsgId(ClientMsgProtocol.resolveOutboundMsgId(message))
                .setBody(message.toByteString())
                .setAccountId(accountId)
                .setPlayerId(playerId != null ? playerId : 0L)
                .build());
    }
}
