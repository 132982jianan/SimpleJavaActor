package game.game.modules.account.manager;

import com.google.protobuf.Message;
import com.mongodb.client.model.Filters;
import game.common.actor.ActorManagerService;
import game.common.constant.GameConstants;
import game.common.context.NodeContext;
import game.common.db.DbAccount;
import game.common.db.DbRole;
import game.common.db.model.BagItemDoc;
import game.common.db.model.MailDoc;
import game.common.db.model.QuestProgressDoc;
import game.common.db.model.QuickPotionDoc;
import game.common.log.MsgLog;
import game.common.modules.account.config.AccountConfigModule;
import game.common.modules.id.IdService;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.modules.legend.util.LegendTextUtil;
import game.common.modules.player.config.PlayerConfigModule;
import game.common.mongo.Db;
import game.common.nacos.NodeId;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.common.xls.HeroConfig;
import game.common.xls.QuestConfig;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.clientMessage.registry.PlayerRequestRegistry;
import game.game.modules.account.actor.AccountActor;
import game.game.modules.account.actor.AccountActorId;
import game.game.modules.account.actor.AccountActorState;
import game.game.modules.player.PlayerService;
import game.game.modules.session.SessionService;
import game.game.modules.transfer.TransferService;
import game.proto.AccountLoginResp;
import game.proto.ClientMsg;
import game.proto.ErrorCode;
import game.proto.LogoutReason;
import game.proto.PlayerLoginReq;
import game.proto.PlayerLoginResp;
import game.proto.RoleCreateReq;
import game.proto.RoleCreateResp;
import game.proto.RoleDeleteReq;
import game.proto.RoleDeleteResp;
import game.proto.RoleRandomNameReq;
import game.proto.RoleRandomNameResp;
import game.rpc.proto.AccountHeartbeatAsk;
import game.rpc.proto.AccountTransferLoginAnswer;
import game.rpc.proto.AccountTransferLoginAsk;
import game.rpc.proto.AccountTransferOutCloseAsk;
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
import game.rpc.proto.PlayerTransferLoginAnswer;
import game.rpc.proto.PlayerTransferLoginAsk;
import game.rpc.proto.SessionKickAsk;
import game.rpc.proto.SessionPushAsk;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：AccountActor 生命周期、全局账号跨服原子占位互踢、跨服顶号回收、直连切服免选角接管与本服多角色管理器。
 */
public final class AccountActorManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(AccountActorManager.class);

    // 向客户端会话推送登录与角色管理响应，并在重入互踢或登出时踢下旧连接
    private SessionService sessionService;
    // 查找 AccountActor 阶段可处理的客户端协议处理器（创角/删角/随机昵称/选角登录）
    private PlayerRequestRegistry playerRequestRegistry;
    // 向 AccountActor 邮箱投递登录、切服登录、静默迁出关闭、登出、心跳、消息转发与停服关闭指令
    private ActorManagerService actorManagerService;
    // 分配本服全局唯一角色 ID 与新手欢迎邮件 ID
    private IdService idService;
    // 触发选定角色上线/切服上线/下线以及将已登录角色的上行业务消息和心跳转发至 PlayerActor
    private PlayerService playerService;
    // 识别跨服游玩中的账号并触发跨服强踢回收最新快照后放行本服顶号登录
    private TransferService transferService;

    @Override
    public void onInit() {
        sessionService = SessionService.getIns();
        playerRequestRegistry = PlayerRequestRegistry.getIns();
        actorManagerService = ActorManagerService.getIns();
        idService = IdService.getIns();
        playerService = PlayerService.getIns();
        transferService = TransferService.getIns();
    }

    /*
     功能：同步向目标 AccountActor 投递账号登录请求并等待结果。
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
     功能：同步向目标 AccountActor 投递跨服或回服令牌免选角登录请求。
     */
    public AccountTransferLoginAnswer callAccountActorTransferLogin(AccountTransferLoginAsk request) {
        AccountTransferLoginAnswer answer = actorManagerService.callProto(
                new AccountActorId(request.getAccountId()),
                request
        );
        if (answer != null) {
            return answer;
        }
        return AccountTransferLoginAnswer.newBuilder()
                .setOk(false)
                .setErrorCode(ErrorCode.ErrServerBusy)
                .build();
    }

    /*
     功能：玩家切服迁出后异步静默关闭旧进程 AccountActor（不释放全局账号占位）。
     */
    public void postAccountActorTransferOutClose(String accountId, long sessionId) {
        actorManagerService.postProto(
                new AccountActorId(accountId),
                AccountTransferOutCloseAsk.newBuilder()
                        .setAccountId(accountId)
                        .setSessionId(sessionId)
                        .build()
        );
    }

    /*
     功能：同步向目标 AccountActor 投递账号登出请求并等待完成。
     */
    public GameAccountLogoutAnswer callAccountActorLogout(GameAccountLogoutAsk request) {
        GameAccountLogoutAnswer answer = actorManagerService.callProto(
                new AccountActorId(request.getAccountId()),
                request
        );
        return answer != null ? answer : GameAccountLogoutAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：异步向目标 AccountActor 投递客户端业务上行消息。
     */
    public GameClientMsgAnswer postAccountActorClientMsg(GameClientMsgAsk request) {
        boolean ok = actorManagerService.postProto(new AccountActorId(request.getAccountId()), request);
        return GameClientMsgAnswer.newBuilder().setOk(ok).build();
    }

    /*
     功能：同步向目标 AccountActor 投递踢出下线请求。
     */
    public GameKickAccountAnswer callAccountActorKick(GameKickAccountAsk request) {
        GameKickAccountAnswer answer = actorManagerService.callProto(
                new AccountActorId(request.getAccountId()),
                request
        );
        return answer != null ? answer : GameKickAccountAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：异步向目标 AccountActor 投递会话心跳消息。
     */
    public void postAccountActorHeartbeat(String accountId, long sessionId) {
        actorManagerService.postProto(
                new AccountActorId(accountId),
                AccountHeartbeatAsk.newBuilder().setSessionId(sessionId).build()
        );
    }

    /*
     功能：优雅停服时广播通知所有在线 AccountActor 踢出下线并清理资源。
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
     功能：校验账号并争取全局 MongoDB 原子占位，支持跨服在线顶号强踢回收并放行，成功后拉取本服角色列表返回客户端。
     */
    public GameAccountLoginAnswer handleLogin(AccountActor actor, GameAccountLoginAsk req, boolean spawning) {
        String accountId = actor.getActorId().accountId();

        // 1. 若同服已有在线 AccountActor，执行重入互踢并提示客户端重试
        if (!spawning) {
            logger.info("同服账号重入互踢: accountId={}", accountId);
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

        // 2. 若该账号正在跨服节点游玩，先同步强踢跨服连接并回收落库最新角色快照，释放旧占位后放行新设备登录
        if (transferService.getCrossOutByAccount(accountId) != null) {
            transferService.kickCrossPlayerForRelogin(accountId);
        }

        // 3. 尝试在全局账号表中原子占位，不存在则首次建档插入
        int selfSectorId = NodeContext.getNodeId().id();
        long physicalNow = GameClock.systemNowMillis();
        Instant physicalInstant = Instant.ofEpochMilli(physicalNow);
        DbAccount dbAccount = Db.dbAccount.findOneNullAndUpdate(
                accountId,
                "gameId",
                selfSectorId,
                selfSectorId,
                "loginInstant",
                physicalInstant
        );

        if (dbAccount == null) {
            DbAccount newAccount = new DbAccount(
                    accountId,
                    req.getLoginName(),
                    selfSectorId,
                    physicalInstant,
                    selfSectorId,
                    GameClock.now()
            );
            if (Db.dbAccount.insert(newAccount)) {
                dbAccount = newAccount;
            }
        }

        // 4. 占位失败说明账号在其他区服在线，触发跨服踢人或清理超时占位后关闭当前 Actor
        if (dbAccount == null) {
            kickRemoteOrClearStale(accountId, selfSectorId, physicalNow);
            actor.close();
            return GameAccountLoginAnswer.newBuilder()
                    .setOk(false)
                    .setErrorCode(ErrorCode.LoginAlreadyLogin)
                    .setMessage("账号已在其他区服在线，已触发踢出，请重新登录")
                    .build();
        }

        // 5. 绑定账号状态并查询本服角色列表，下发 AccountLoginResp
        actor.setState(new AccountActorState(dbAccount, req.getSessionId(), false));

        List<DbRole> roles = loadAccountRoles(accountId);
        AccountLoginResp.Builder respBuilder = AccountLoginResp.newBuilder()
                .setAccountId(accountId)
                .setSectorId(selfSectorId)
                .setSectorName(AccountConfigModule.formatSectorName(selfSectorId))
                .setLastRoleId(dbAccount.getLastRoleId(selfSectorId));
        for (DbRole role : roles) {
            respBuilder.addRoles(role.toSummary());
        }
        postToClient(req.getSessionId(), accountId, null, respBuilder.build());
        logger.info("AccountActor 登录占位成功: accountId={}, sector={}服, roleCount={}",
                accountId, selfSectorId, roles.size());
        return GameAccountLoginAnswer.newBuilder()
                .setOk(true)
                .setErrorCode(ErrorCode.ErrOk)
                .setMessage("")
                .build();
    }

    /*
     功能：处理跨服或回服直连令牌免选角接入，派生临时/本服 AccountActor 并启动目标进程 PlayerActor。
     */
    public AccountTransferLoginAnswer handleTransferLogin(
            AccountActor actor,
            AccountTransferLoginAsk req,
            boolean spawning
    ) {
        String accountId = req.getAccountId();
        boolean isCrossTarget = req.getIsCrossTarget();

        // 1. 构造或读取账号文档并绑定 AccountActorState
        DbAccount dbAccount;
        if (isCrossTarget) {
            dbAccount = new DbAccount(
                    accountId,
                    req.getLoginName(),
                    req.getHomeSectorId(),
                    Instant.ofEpochMilli(GameClock.systemNowMillis()),
                    req.getHomeSectorId(),
                    GameClock.now()
            );
        } else {
            int selfSectorId = NodeContext.getNodeId().id();
            dbAccount = Db.dbAccount != null ? Db.dbAccount.findOne(accountId) : null;
            if (dbAccount == null) {
                dbAccount = new DbAccount(
                        accountId,
                        req.getLoginName(),
                        selfSectorId,
                        Instant.ofEpochMilli(GameClock.systemNowMillis()),
                        selfSectorId,
                        GameClock.now()
                );
            } else if (dbAccount.getGameId() == null) {
                Instant physicalInstant = Instant.ofEpochMilli(GameClock.systemNowMillis());
                DbAccount occupied = Db.dbAccount.findOneNullAndUpdate(
                        accountId,
                        "gameId",
                        selfSectorId,
                        selfSectorId,
                        "loginInstant",
                        physicalInstant
                );
                if (occupied != null) {
                    dbAccount = occupied;
                }
            }
        }
        actor.setState(new AccountActorState(dbAccount, req.getSessionId(), isCrossTarget));

        // 2. 启动目标进程的 PlayerActor
        PlayerTransferLoginAnswer playerAns = playerService.callPlayerActorTransferLogin(
                req.getRoleId(),
                PlayerTransferLoginAsk.newBuilder()
                        .setAccountId(accountId)
                        .setLoginName(req.getLoginName())
                        .setSessionId(req.getSessionId())
                        .setRoleId(req.getRoleId())
                        .setHomeSectorId(req.getHomeSectorId())
                        .setTransferEpoch(req.getTransferEpoch())
                        .setRoleSnapshotJson(req.getRoleSnapshotJson())
                        .setTeamId(req.getTeamId())
                        .setTargetMapId(req.getTargetMapId())
                        .setTargetMapIndex(req.getTargetMapIndex())
                        .setTargetLineId(req.getTargetLineId())
                        .setSpawnX(req.getSpawnX())
                        .setSpawnY(req.getSpawnY())
                        .setReservationToken(req.getReservationToken())
                        .setIsCrossServer(isCrossTarget)
                        .build()
        );
        if (!playerAns.getOk()) {
            actor.close();
            return AccountTransferLoginAnswer.newBuilder()
                    .setOk(false)
                    .setErrorCode(ErrorCode.ErrTransferInvalid)
                    .build();
        }
        actor.getState().setPlayerId(req.getRoleId());
        return AccountTransferLoginAnswer.newBuilder()
                .setOk(true)
                .setErrorCode(ErrorCode.ErrOk)
                .build();
    }

    /*
     功能：玩家切服迁出后静默关闭旧进程 AccountActor（不释放全局账号占位、不发 Center.Offline）。
     */
    public void handleTransferOutClose(AccountActor actor, AccountTransferOutCloseAsk req) {
        if (!actor.hasState()) {
            actor.close();
            return;
        }
        AccountActorState state = actor.getState();
        if (req.getSessionId() > 0L && state.getSessionId() != req.getSessionId()) {
            return;
        }
        state.setPlayerId(null);
        actor.close();
        logger.info("AccountActor 切服迁出静默关闭（保留全局占位）: accountId={}", actor.getActorId().accountId());
    }

    private void kickRemoteOrClearStale(String accountId, int selfGameId, long physicalNow) {
        // 1. 查询当前 MongoDB 占位归属服，若为空或已在本服则直接返回
        DbAccount existingAccount = Db.dbAccount.findOne(accountId);
        if (existingAccount == null || existingAccount.getGameId() == null) {
            return;
        }
        int oldGameId = existingAccount.getGameId();
        if (oldGameId == selfGameId) {
            return;
        }

        // 2. 向旧归属服发起跨服顶号踢人 RPC，目标服失联且占位超时则原子清理僵尸占位
        GameKickAccountAnswer kickResp = Cluster.callGame(new NodeId(oldGameId), stub -> stub.kickAccount(
                GameKickAccountAsk.newBuilder()
                        .setAccountId(accountId)
                        .setReason(LogoutReason.LogoutOtherLogin)
                        .setMessage("您的账号在其他区服/设备登录，已被迫下线")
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
            logger.warn("目标区服失联且占位超 1 分钟，已原子清理过期占位: accountId={}, oldGameId={}", accountId, oldGameId);
        }
    }

    /*
     功能：在 AccountActor 邮箱内校验会话匹配并执行账号登出流程。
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
     功能：执行账号登出收尾，依次下线角色、本服节点原子释放 MongoDB 占位并按需踢断客户端会话。
     */
    public void performAccountLogout(AccountActor actor, LogoutReason reason, String message, boolean kickClient) {
        if (!actor.hasState()) {
            actor.close();
            return;
        }
        AccountActorState state = actor.getState();

        // 1. 若已进入角色，同步通知 PlayerActor 完成下线清理与存盘/跨服回传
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

        // 2. 非跨服临时账号才释放本服全局 MongoDB 占位（跨服登出由 HomeGame.CommitTransferBack 统一释放）
        if (!state.isCrossTempAccount() && Db.dbAccount != null) {
            DbAccount previous = state.getDbAccount();
            DbAccount cleared = new DbAccount(
                    previous.getId(),
                    previous.getLoginName(),
                    null,
                    null,
                    previous.getLastSectorId(),
                    previous.getCreatedAt()
            );
            cleared.setSector2LastRoleIdMap(previous.getSector2LastRoleIdMap());
            Db.dbAccount.replaceOne(
                    "gameId",
                    previous.getGameId(),
                    "loginInstant",
                    previous.getLoginInstant(),
                    cleared
            );
        }

        // 3. 按需踢断客户端会话并关闭当前 AccountActor
        if (kickClient) {
            sessionService.postSessionActorKick(SessionKickAsk.newBuilder()
                    .setSessionId(state.getSessionId())
                    .setReason(reason)
                    .setMessage(message)
                    .build());
        }
        actor.close();
        logger.info("AccountActor 已登出: accountId={}, crossTemp={}, reason={}",
                actor.getActorId().accountId(), state.isCrossTempAccount(), reason);
    }

    /*
     功能：在 AccountActor 邮箱内校验会话并将心跳转发至当前在线 PlayerActor。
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
     功能：在 AccountActor 邮箱内分发角色管理协议或将已登录角色消息转发至 PlayerActor。
     */
    public void handleClientMsg(AccountActor actor, GameClientMsgAsk req) {
        // 1. 校验 Actor 状态与当前绑定会话一致性
        if (!actor.hasState()) {
            return;
        }
        AccountActorState state = actor.getState();
        if (state.getSessionId() != req.getSessionId()) {
            return;
        }

        // 2. 优先匹配并分发 AccountActor 阶段协议（跨服临时账号或跨服节点拒绝大厅协议）
        AbsPlayerRequestHandler<AccountActor, ?> handler =
                playerRequestRegistry.find(req.getMsgId(), AccountActor.class);
        if (handler != null) {
            if (state.isCrossTempAccount() || !handler.allowInCrossServer() && NodeContext.isIdentityInitialized() && NodeContext.isCrossGame()) {
                ClientMsg reply = ClientMsgProtocol.buildInvalidRequestReply(req.getMsgId());
                sessionService.postSessionActorPush(SessionPushAsk.newBuilder()
                        .setSessionId(state.getSessionId())
                        .setMsgId(reply.getMsgId())
                        .setBody(reply.getBody())
                        .setAccountId(actor.getActorId().accountId())
                        .setPlayerId(state.getPlayerId() != null ? state.getPlayerId() : 0L)
                        .build());
                return;
            }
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

        // 3. 校验已选定角色并将业务上行消息转发至 PlayerActor
        Long playerId = state.getPlayerId();
        if (playerId == null) {
            MsgLog.logClientRecvBytes(actor.getActorId().accountId(), null, req.getMsgId(), req.getBody());
            logger.warn("玩家尚未选择角色进入游戏，忽略消息: accountId={}, msgId={}",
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
     功能：处理本服创建传奇角色（战法道三选一、最多 3 角色、昵称合法性与敏感词校验、赠送新手药水与欢迎邮件）。
     */
    public void handleRoleCreate(AccountActor actor, RoleCreateReq request) {
        // 1. 校验职业配置与角色昵称长度及敏感词
        AccountActorState state = actor.getState();
        String accountId = state.getDbAccount().getId();
        int sectorId = NodeContext.getNodeId().id();

        HeroConfig heroCfg = LegendConfigModule.getHero(request.getHeroId());
        if (heroCfg == null) {
            postToClient(state.getSessionId(), accountId, null,
                    RoleCreateResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        String nickname = request.getNickname() != null ? request.getNickname().trim() : "";
        if (nickname.length() < 2 || nickname.length() > 12 || LegendTextUtil.containsSensitiveWord(nickname)) {
            postToClient(state.getSessionId(), accountId, null,
                    RoleCreateResp.newBuilder().setCode(ErrorCode.RoleNameInvalid).build());
            return;
        }

        // 2. 校验本服角色数量上限与全服昵称唯一性
        List<DbRole> existingRoles = loadAccountRoles(accountId);
        if (existingRoles.size() >= AccountConfigModule.getMaxRolesPerAccount()) {
            postToClient(state.getSessionId(), accountId, null,
                    RoleCreateResp.newBuilder().setCode(ErrorCode.RoleLimitReached).build());
            return;
        }
        DbRole duplicateName = Db.dbRole.findFirst(Filters.and(
                Filters.eq("nickname", nickname),
                Filters.eq("deleted", false)
        ));
        if (duplicateName != null) {
            postToClient(state.getSessionId(), accountId, null,
                    RoleCreateResp.newBuilder().setCode(ErrorCode.RoleNameDuplicate).build());
            return;
        }

        // 3. 分配角色 ID 并初始化出生属性、新手背包、任务与迎新邮件
        long newRoleId = idService.newRoleId(sectorId).value();
        DbRole role = new DbRole();
        role.setId(newRoleId);
        role.setAccountId(accountId);
        role.setSectorId(sectorId);
        role.setNickname(nickname);
        role.setHeroId(heroCfg.id);
        role.setLevel(1);
        role.setExp(0);
        role.setGold(PlayerConfigModule.getInitGold());
        role.setMapId(1);
        role.setX(heroCfg.bornX);
        role.setY(heroCfg.bornY);
        role.getLearnedSkills().add(heroCfg.initSkill);
        role.setSkillSlots(List.of(heroCfg.initSkill, 0, 0, 0));
        role.getBag().add(new BagItemDoc(0, 1101, 1));
        role.getBag().add(new BagItemDoc(1, 1601, 5));
        role.getBag().add(new BagItemDoc(2, 1701, 5));
        role.setHpSlot(new QuickPotionDoc(1601, 3));
        role.setMpSlot(new QuickPotionDoc(1701, 3));
        for (QuestConfig q : LegendConfigModule.getOrderedQuests()) {
            role.getQuests().add(new QuestProgressDoc(q.id, 0, 0));
        }
        role.getMails().add(new MailDoc(
                idService.newMailId(),
                "玛法城主迎新礼",
                "欢迎踏入【" + AccountConfigModule.formatSectorName(sectorId) + "】比奇主城！城主特赐金币与雪霜补给，祝您早日执掌屠龙！",
                188L,
                1602,
                3,
                false,
                GameClock.nowMillis()
        ));
        role.setCreatedAt(GameClock.now());
        role.setLastLoginAt(GameClock.now());

        // 4. 计算初始满血满蓝与战力，落库并回包角色摘要
        LegendConfigModule.ComputedRoleStats stats = LegendConfigModule.computeRoleStats(role);
        role.setHp(stats.hpMax());
        role.setMp(stats.mpMax());
        role.setPower(stats.power());

        Db.dbRole.insert(role);
        postToClient(state.getSessionId(), accountId, null, RoleCreateResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRole(role.toSummary())
                .build());
    }

    /*
     功能：软删除当前账号在本服的指定角色。
     */
    public void handleRoleDelete(AccountActor actor, RoleDeleteReq request) {
        // 1. 禁止删除当前正处于登录在线状态的角色
        AccountActorState state = actor.getState();
        String accountId = state.getDbAccount().getId();
        if (state.getPlayerId() != null && state.getPlayerId() == request.getRoleId()) {
            postToClient(state.getSessionId(), accountId, state.getPlayerId(),
                    RoleDeleteResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }

        // 2. 查询目标角色并校验存在性与账号归属
        DbRole role = Db.dbRole.findOne(request.getRoleId());
        if (role == null || role.isDeleted() || !accountId.equals(role.getAccountId())) {
            postToClient(state.getSessionId(), accountId, null,
                    RoleDeleteResp.newBuilder().setCode(ErrorCode.RoleNotFound).build());
            return;
        }

        // 3. 标记软删除落库并回包确认
        role.setDeleted(true);
        Db.dbRole.replace(role);
        postToClient(state.getSessionId(), accountId, null, RoleDeleteResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRoleId(request.getRoleId())
                .build());
    }

    /*
     功能：生成传奇风格随机角色昵称。
     */
    public void handleRoleRandomName(AccountActor actor, RoleRandomNameReq request) {
        AccountActorState state = actor.getState();
        postToClient(state.getSessionId(), state.getDbAccount().getId(), state.getPlayerId(),
                RoleRandomNameResp.newBuilder()
                        .setNickname(LegendTextUtil.randomNickname(request.getHeroId()))
                        .build());
    }

    /*
     功能：选定本服某个角色并触发 PlayerActor 上线初始化。
     */
    public void handlePlayerLogin(AccountActor actor, PlayerLoginReq request) {
        // 1. 校验目标角色存在且归属当前账号
        AccountActorState state = actor.getState();
        String accountId = state.getDbAccount().getId();
        int selfSectorId = NodeContext.getNodeId().id();

        long targetRoleId = request.getRoleId();
        DbRole role = Db.dbRole.findOne(targetRoleId);
        if (role == null || role.isDeleted() || !accountId.equals(role.getAccountId())) {
            postToClient(state.getSessionId(), accountId, null,
                    PlayerLoginResp.newBuilder().setCode(ErrorCode.RoleNotFound).build());
            return;
        }

        // 2. 若此前已登录另一角色，先同步触发旧角色下线
        if (state.getPlayerId() != null && state.getPlayerId() != targetRoleId) {
            playerService.callPlayerActorLogout(
                    state.getPlayerId(),
                    PlayerLogoutAsk.newBuilder()
                            .setSessionId(state.getSessionId())
                            .setReason(LogoutReason.LogoutNormal)
                            .build()
            );
            state.setPlayerId(null);
        }

        // 3. 记录本服最近登录角色并持久化至全局账号表
        state.getDbAccount().setLastSectorId(selfSectorId);
        state.getDbAccount().putLastRoleId(selfSectorId, targetRoleId);
        Db.dbAccount.replace(state.getDbAccount());

        // 4. 同步调用 PlayerActor 完成角色上线初始化，异常时回滚下线并通知客户端
        try {
            PlayerLoginAnswer login = playerService.callPlayerActorLogin(
                    targetRoleId,
                    PlayerLoginAsk.newBuilder()
                            .setAccountId(accountId)
                            .setLoginName(state.getDbAccount().getLoginName())
                            .setSessionId(state.getSessionId())
                            .setSectorId(selfSectorId)
                            .setRoleId(targetRoleId)
                            .build()
            );
            if (!login.getOk()) {
                throw new IllegalStateException("角色登录未完成：roleId=" + targetRoleId);
            }
            state.setPlayerId(targetRoleId);
        } catch (Exception failure) {
            logger.error("角色登录初始化失败：roleId={}", targetRoleId, failure);
            playerService.callPlayerActorLogout(
                    targetRoleId,
                    PlayerLogoutAsk.newBuilder().setSessionId(state.getSessionId()).build()
            );
            state.setPlayerId(null);
            postToClient(state.getSessionId(), accountId, null,
                    PlayerLoginResp.newBuilder().setCode(ErrorCode.ErrServerBusy).build());
        }
    }

    private List<DbRole> loadAccountRoles(String accountId) {
        return Db.dbRole.findMany(Filters.and(
                Filters.eq("accountId", accountId),
                Filters.eq("deleted", false)
        ));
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
