package game.game.modules.transfer.manager;

import com.google.protobuf.ByteString;
import game.common.concurrent.VirtualExecutors;
import game.common.context.NodeContext;
import game.common.db.DbAccount;
import game.common.db.DbRole;
import game.common.modules.player.PlayerOnlineService;
import game.common.modules.rank.RankRedisService;
import game.common.mongo.Db;
import game.common.nacos.INodeChangeSubscriber;
import game.common.nacos.NacosServiceDiscovery;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import game.game.modules.map.MapService;
import game.game.modules.map.engine.SubLineRouteResult;
import game.game.modules.transfer.model.CrossOutRecord;
import game.game.modules.transfer.model.PendingTransfer;
import game.game.modules.transfer.model.RoleSnapshotCodec;
import game.game.modules.transfer.model.RoleTransferState;
import game.proto.ErrorCode;
import game.proto.LogoutReason;
import game.rpc.proto.CenterPlayerOfflineAsk;
import game.rpc.proto.GameAbortTransferOutAnswer;
import game.rpc.proto.GameAbortTransferOutAsk;
import game.rpc.proto.GameKickCrossPlayerAnswer;
import game.rpc.proto.GameKickCrossPlayerAsk;
import game.rpc.proto.GameSyncRoleSnapshotAnswer;
import game.rpc.proto.GameSyncRoleSnapshotAsk;
import game.rpc.proto.GameTransferBackAnswer;
import game.rpc.proto.GameTransferBackAsk;
import game.rpc.proto.GameTransferInAnswer;
import game.rpc.proto.GameTransferInAsk;
import game.rpc.proto.TransferBackType;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：带数据直连跨服主权状态机管理器（维护 transferEpoch、CrossOutRecord、PendingTransfer 30s TTL 清理、跨服定时落库校验、Nacos 宕机自动解锁与顶号回收）。
 */
public final class TransferManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(TransferManager.class);
    // 一次性切服令牌有效期（30 秒）
    public static final long TRANSFER_TOKEN_TTL_MILLIS = 30_000L;
    // 过期凭证巡检间隔（5 秒）
    private static final long CLEANUP_INTERVAL_SECONDS = 5L;

    // 释放超时未消费 PendingTransfer 占用的本节点分线预占名额，并为回服玩家路由本服目标地图分线
    private MapService mapService;
    // 跨服快照同步与回传落库后刷新本服 Redis 战力/等级/财富三榜
    private RankRedisService rankRedisService;
    // 跨服超时/登出/宕机解锁时清理 Redis 在线快照
    private PlayerOnlineService playerOnlineService;

    // 主权状态机串行锁（仅覆盖纯内存状态变更，绝不包裹阻塞 RPC/IO）
    private final ReentrantLock stateLock = new ReentrantLock();
    // 角色 ID -> 单调递增跨服代次
    private final ConcurrentHashMap<Long, AtomicLong> roleId2EpochMap = new ConcurrentHashMap<>();
    // 角色 ID -> 当前本服主权状态
    private final ConcurrentHashMap<Long, RoleTransferState> roleId2StateMap = new ConcurrentHashMap<>();
    // 角色 ID -> 跨服托管记录（仅 HomeGame 维护）
    private final ConcurrentHashMap<Long, CrossOutRecord> roleId2CrossOutMap = new ConcurrentHashMap<>();
    // 账号 ID -> 跨服托管记录（用于本服顶号登录快速识别跨服在线状态）
    private final ConcurrentHashMap<String, CrossOutRecord> accountId2CrossOutMap = new ConcurrentHashMap<>();
    // 一次性切服令牌 -> 待消费迁移上下文（目标服维护，30 秒 TTL）
    private final ConcurrentHashMap<String, PendingTransfer> token2PendingMap = new ConcurrentHashMap<>();
    // 已观测到的健康跨服节点 ID 集合（用于识别 Nacos 摘除事件）
    private final Set<Integer> observedCrossNodeIds = ConcurrentHashMap.newKeySet();

    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);
    private volatile ScheduledFuture<?> cleanupTask;
    private volatile INodeChangeSubscriber nodeChangeSubscriber;

    // 可替换基础设施钩子（默认对接真实 MongoDB / Redis / Nacos / Center，单元测试可替换为内存替身）
    private volatile Predicate<DbRole> rolePersister = role -> Db.dbRole != null && Db.dbRole.replace(role);
    private volatile Consumer<DbRole> rankSyncer = this::defaultSyncRankings;
    private volatile Consumer<String> accountOccupancyReleaser = this::defaultReleaseAccountOccupancy;
    private volatile Consumer<CrossOutRecord> offlineNotifier = this::defaultNotifyOffline;
    private volatile Function<Integer, SubLineRouteResult> localLineRouter = this::defaultRouteLocalLine;
    private volatile Consumer<PendingTransfer> reservationReleaser = this::defaultReleaseReservation;
    private volatile Consumer<PendingTransfer> remoteAbortNotifier = this::defaultNotifyRemoteAbort;

    @Override
    public void onInit() {
        mapService = SingletonFactory.findInst(MapService.class);
        rankRedisService = SingletonFactory.findInst(RankRedisService.class);
        playerOnlineService = SingletonFactory.findInst(PlayerOnlineService.class);
    }

    @Override
    public void onShutdown() {
        markShuttingDown();
        ScheduledFuture<?> currentCleanupTask = cleanupTask;
        cleanupTask = null;
        if (currentCleanupTask != null) {
            currentCleanupTask.cancel(false);
        }
        INodeChangeSubscriber currentSubscriber = nodeChangeSubscriber;
        nodeChangeSubscriber = null;
        if (currentSubscriber != null) {
            NacosServiceDiscovery.unsubscribe(NodeKind.game, currentSubscriber);
        }
    }

    /*
     功能：启动跨服迁移凭证 30 秒 TTL 巡检定时任务，并在普通服上订阅 Nacos 跨服节点下线自动解锁监听。
     */
    public void startWatchers(boolean isCrossNode) {
        // 1. 重置停服标记并启动 5 秒一次的 30s 过期切服令牌巡检任务
        shuttingDown.set(false);
        if (cleanupTask == null) {
            cleanupTask = VirtualExecutors.scheduler().scheduleAtFixedRate(
                    () -> sweepExpiredPendingTransfers(GameClock.nowMillis()),
                    CLEANUP_INTERVAL_SECONDS,
                    CLEANUP_INTERVAL_SECONDS,
                    TimeUnit.SECONDS
            );
        }

        // 2. 普通服订阅 Nacos game 节点变更，用于跨服宕机摘除时自动解锁本服托管角色
        if (!isCrossNode && nodeChangeSubscriber == null) {
            refreshObservedCrossNodes();
            INodeChangeSubscriber subscriber = ignored -> onGameNodesChanged();
            nodeChangeSubscriber = subscriber;
            NacosServiceDiscovery.subscribe(NodeKind.game, subscriber);
        }
    }

    /*
     功能：标记当前节点进入停服流程，拒绝受理新的 PrepareTransferIn 迁移请求。
     */
    public void markShuttingDown() {
        shuttingDown.set(true);
    }

    /*
     功能：查询本服视角下角色当前的写主权状态。
     */
    public RoleTransferState getRoleState(long roleId) {
        return roleId2StateMap.getOrDefault(roleId, RoleTransferState.LOCAL);
    }

    /*
     功能：按角色 ID 查询本服跨服托管记录。
     */
    public CrossOutRecord getCrossOutByRole(long roleId) {
        return roleId2CrossOutMap.get(roleId);
    }

    /*
     功能：按账号 ID 查询本服跨服托管记录。
     */
    public CrossOutRecord getCrossOutByAccount(String accountId) {
        return accountId != null ? accountId2CrossOutMap.get(accountId) : null;
    }

    /*
     功能：查询当前未消费的待接入迁移凭证（主要用于诊断与单元测试）。
     */
    public PendingTransfer peekPendingTransfer(String transferToken) {
        return transferToken != null ? token2PendingMap.get(transferToken) : null;
    }

    /*
     功能：在本服将角色状态从 LOCAL 原子切换为 TRANSFERRING_OUT 并分配严格递增的 transferEpoch（返回 <=0 表示当前已在传送中）。
     */
    public long beginTransferOut(long roleId) {
        stateLock.lock();
        try {
            RoleTransferState currentState = roleId2StateMap.getOrDefault(roleId, RoleTransferState.LOCAL);
            if (currentState != RoleTransferState.LOCAL) {
                return -1L;
            }
            roleId2StateMap.put(roleId, RoleTransferState.TRANSFERRING_OUT);
            return roleId2EpochMap.computeIfAbsent(roleId, ignored -> new AtomicLong(0L)).incrementAndGet();
        } finally {
            stateLock.unlock();
        }
    }

    /*
     功能：PrepareTransferIn 失败时将本服角色状态由 TRANSFERRING_OUT 回滚至 LOCAL。
     */
    public void rollbackTransferOut(long roleId, long transferEpoch) {
        stateLock.lock();
        try {
            AtomicLong currentEpoch = roleId2EpochMap.get(roleId);
            if (currentEpoch != null && currentEpoch.get() == transferEpoch
                    && roleId2StateMap.get(roleId) == RoleTransferState.TRANSFERRING_OUT) {
                roleId2StateMap.put(roleId, RoleTransferState.LOCAL);
            }
        } finally {
            stateLock.unlock();
        }
    }

    /*
     功能：PrepareTransferIn 成功后在本服正式登记 CrossOutRecord 并将状态切换为 IN_CROSS。
     */
    public void commitTransferOut(CrossOutRecord crossOutRecord) {
        stateLock.lock();
        try {
            roleId2StateMap.put(crossOutRecord.roleId(), RoleTransferState.IN_CROSS);
            roleId2CrossOutMap.put(crossOutRecord.roleId(), crossOutRecord);
            accountId2CrossOutMap.put(crossOutRecord.accountId(), crossOutRecord);
            observedCrossNodeIds.add(crossOutRecord.crossNodeId());
        } finally {
            stateLock.unlock();
        }
        logger.info("本服登记跨服迁出主权: roleId={}, accountId={}, crossNodeId={}, epoch={}",
                crossOutRecord.roleId(), crossOutRecord.accountId(), crossOutRecord.crossNodeId(), crossOutRecord.transferEpoch());
    }

    /*
     功能：目标服受理 PrepareTransferIn RPC，缓存 30 秒 TTL 迁移上下文并签发一次性 transferToken 与权威 WS 地址。
     */
    public GameTransferInAnswer handlePrepareTransferIn(GameTransferInAsk gameTransferInAsk) {
        // 1. 校验停服状态、基础参数合法性与本节点公网 WS 地址可用性
        if (shuttingDown.get()) {
            return GameTransferInAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }
        if (gameTransferInAsk.getRoleId() <= 0L
                || gameTransferInAsk.getAccountId().isBlank()
                || gameTransferInAsk.getRoleSnapshotJson().isEmpty()) {
            return GameTransferInAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
        }
        String wsUrl = resolveSelfPublicWsUrl();
        if (wsUrl.isBlank()) {
            return GameTransferInAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }

        // 2. 预校验 DbRole JSON 快照可完整反序列化，避免签发损坏凭证
        byte[] snapshotBytes = gameTransferInAsk.getRoleSnapshotJson().toByteArray();
        RoleSnapshotCodec.decode(snapshotBytes);

        // 3. 生成一次性 transferToken 并登记 30 秒 TTL 的 PendingTransfer 上下文后返回权威 WS 地址
        String transferToken = UUID.randomUUID().toString().replace("-", "");
        long expireAt = GameClock.nowMillis() + TRANSFER_TOKEN_TTL_MILLIS;
        PendingTransfer pendingTransfer = new PendingTransfer(
                transferToken,
                gameTransferInAsk.getRoleId(),
                gameTransferInAsk.getAccountId(),
                gameTransferInAsk.getLoginName(),
                gameTransferInAsk.getHomeSectorId(),
                gameTransferInAsk.getTransferEpoch(),
                snapshotBytes,
                gameTransferInAsk.getTeamId(),
                gameTransferInAsk.getTargetMapId(),
                gameTransferInAsk.getTargetMapIndex(),
                gameTransferInAsk.getTargetLineId(),
                gameTransferInAsk.getSpawnX(),
                gameTransferInAsk.getSpawnY(),
                gameTransferInAsk.getReservationToken(),
                true,
                expireAt
        );
        token2PendingMap.put(transferToken, pendingTransfer);
        logger.info("跨服预接入成功: roleId={}, homeSector={}服, mapId={}, lineId={}, epoch={}",
                gameTransferInAsk.getRoleId(),
                gameTransferInAsk.getHomeSectorId(),
                gameTransferInAsk.getTargetMapId(),
                gameTransferInAsk.getTargetLineId(),
                gameTransferInAsk.getTransferEpoch());
        return GameTransferInAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setTransferToken(transferToken)
                .setTargetWsUrl(wsUrl)
                .build();
    }

    /*
     功能：客户端凭 transferToken 直连目标服时原子消费待接入上下文，并同步更新本服回迁主权状态。
     */
    public PendingTransfer consumePendingTransfer(String transferToken, long roleId) {
        // 1. 原子移除令牌对应上下文，缺失或参数非法直接拒绝
        if (transferToken == null || transferToken.isBlank() || roleId <= 0L) {
            return null;
        }
        PendingTransfer pendingTransfer = token2PendingMap.remove(transferToken);
        if (pendingTransfer == null) {
            return null;
        }

        // 2. 校验有效期与角色 ID 一致性，失效时立即释放关联的分线预占令牌
        long nowMillis = GameClock.nowMillis();
        if (pendingTransfer.isExpired(nowMillis) || pendingTransfer.roleId() != roleId) {
            if (pendingTransfer.reservationToken() > 0L && pendingTransfer.targetLineId() > 0) {
                reservationReleaser.accept(pendingTransfer);
            }
            return null;
        }

        // 3. 若为回服令牌，将本服角色主权状态从 TRANSFERRING_BACK 恢复为 LOCAL
        if (!pendingTransfer.isCrossTarget()) {
            stateLock.lock();
            try {
                roleId2StateMap.put(roleId, RoleTransferState.LOCAL);
            } finally {
                stateLock.unlock();
            }
        }
        return pendingTransfer;
    }

    /*
     功能：跨服被顶号强踢时，顺带移除目标角色尚未消费的 PendingTransfer 并释放预占令牌。
     */
    public PendingTransfer cancelPendingTransferByRole(long roleId) {
        for (Map.Entry<String, PendingTransfer> entry : token2PendingMap.entrySet()) {
            PendingTransfer pendingTransfer = entry.getValue();
            if (pendingTransfer.roleId() == roleId && token2PendingMap.remove(entry.getKey(), pendingTransfer)) {
                if (pendingTransfer.reservationToken() > 0L && pendingTransfer.targetLineId() > 0) {
                    reservationReleaser.accept(pendingTransfer);
                }
                return pendingTransfer;
            }
        }
        return null;
    }

    /*
     功能：本服受理跨服定期/稀有掉落快照回写 RPC，严格校验 transferEpoch 与 crossNodeId 后落库并刷新三榜。
     */
    public GameSyncRoleSnapshotAnswer handleSyncCrossRoleSnapshot(GameSyncRoleSnapshotAsk gameSyncRoleSnapshotAsk) {
        // 1. 校验本服存在活跃 CrossOutRecord 且 crossNodeId 与 transferEpoch 严格匹配（防旧包覆盖）
        CrossOutRecord crossOutRecord = roleId2CrossOutMap.get(gameSyncRoleSnapshotAsk.getRoleId());
        if (crossOutRecord == null) {
            return GameSyncRoleSnapshotAnswer.newBuilder()
                    .setOk(false)
                    .setMessage("角色未处于跨服托管状态")
                    .build();
        }
        if (crossOutRecord.crossNodeId() != gameSyncRoleSnapshotAsk.getCrossNodeId()
                || crossOutRecord.transferEpoch() != gameSyncRoleSnapshotAsk.getTransferEpoch()) {
            logger.warn("拒绝过期的跨服快照同步: roleId={}, reqNode={}, reqEpoch={}, activeNode={}, activeEpoch={}",
                    gameSyncRoleSnapshotAsk.getRoleId(),
                    gameSyncRoleSnapshotAsk.getCrossNodeId(),
                    gameSyncRoleSnapshotAsk.getTransferEpoch(),
                    crossOutRecord.crossNodeId(),
                    crossOutRecord.transferEpoch());
            return GameSyncRoleSnapshotAnswer.newBuilder()
                    .setOk(false)
                    .setMessage("transferEpoch 或 crossNodeId 不匹配，拒绝旧包覆盖")
                    .build();
        }

        // 2. 反序列化最新 DbRole 落库至本服 MongoDB 并刷新本服 Redis 三榜
        DbRole role = RoleSnapshotCodec.decode(gameSyncRoleSnapshotAsk.getRoleSnapshotJson().toByteArray());
        if (!rolePersister.test(role)) {
            return GameSyncRoleSnapshotAnswer.newBuilder()
                    .setOk(false)
                    .setMessage("本服落库失败")
                    .build();
        }
        rankSyncer.accept(role);
        return GameSyncRoleSnapshotAnswer.newBuilder().setOk(true).setMessage("OK").build();
    }

    /*
     功能：本服受理跨服回传 RPC（主动回本服地图或跨服内登出），强校验 epoch 后落库、刷新三榜并按类型签发回服令牌或释放账号占位。
     */
    public GameTransferBackAnswer handleCommitTransferBack(GameTransferBackAsk gameTransferBackAsk) {
        // 1. 强校验角色跨服托管记录与 transferEpoch / crossNodeId 一致性
        CrossOutRecord crossOutRecord = roleId2CrossOutMap.get(gameTransferBackAsk.getRoleId());
        if (crossOutRecord == null
                || crossOutRecord.crossNodeId() != gameTransferBackAsk.getCrossNodeId()
                || crossOutRecord.transferEpoch() != gameTransferBackAsk.getTransferEpoch()) {
            logger.warn("拒绝非法或过期 CommitTransferBack: roleId={}, reqNode={}, reqEpoch={}, record={}",
                    gameTransferBackAsk.getRoleId(),
                    gameTransferBackAsk.getCrossNodeId(),
                    gameTransferBackAsk.getTransferEpoch(),
                    crossOutRecord);
            return GameTransferBackAnswer.newBuilder().setCode(ErrorCode.ErrTransferInvalid).build();
        }

        // 2. 反序列化最新 DbRole 强制落库至本服 mmo_sN 并刷新本服 Redis 三榜
        DbRole role = RoleSnapshotCodec.decode(gameTransferBackAsk.getRoleSnapshotJson().toByteArray());
        if (!rolePersister.test(role)) {
            return GameTransferBackAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }
        rankSyncer.accept(role);

        // 3. 根据回传类型执行主权状态流转
        if (gameTransferBackAsk.getBackType() == TransferBackType.TRANSFER_BACK_LOGOUT) {
            removeCrossOutRecord(crossOutRecord, RoleTransferState.LOCAL);
            accountOccupancyReleaser.accept(crossOutRecord.accountId());
            offlineNotifier.accept(crossOutRecord);
            logger.info("跨服下线回传落库完成并释放占位: roleId={}, accountId={}, epoch={}",
                    crossOutRecord.roleId(), crossOutRecord.accountId(), crossOutRecord.transferEpoch());
            return GameTransferBackAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
        }

        // 4. 主动切回本服地图：路由目标本服地图分线、登记回服 PendingTransfer(TTL=30s) 并签发一次性回服令牌
        int targetMapId = gameTransferBackAsk.getTargetMapId() > 0 ? gameTransferBackAsk.getTargetMapId() : 1;
        SubLineRouteResult lineRoute = localLineRouter.apply(targetMapId);
        int targetLineId = (lineRoute != null && lineRoute.isOk()) ? lineRoute.lineId() : 1;
        long targetMapIndex = (lineRoute != null && lineRoute.isOk())
                ? lineRoute.mapIndex()
                : game.game.modules.map.engine.MapLineIdCodec.encodeStaticMapIndex(targetMapId, targetLineId);
        long reservationToken = (lineRoute != null && lineRoute.isOk()) ? lineRoute.reservationToken() : 0L;

        role.setMapId(targetMapId);
        role.setLineId(targetLineId);
        if (gameTransferBackAsk.getSpawnX() > 0 || gameTransferBackAsk.getSpawnY() > 0) {
            role.setX(gameTransferBackAsk.getSpawnX());
            role.setY(gameTransferBackAsk.getSpawnY());
        }
        rolePersister.test(role);

        String homeWsUrl = resolveSelfPublicWsUrl();
        String transferToken = UUID.randomUUID().toString().replace("-", "");
        PendingTransfer backPendingTransfer = new PendingTransfer(
                transferToken,
                crossOutRecord.roleId(),
                crossOutRecord.accountId(),
                crossOutRecord.loginName(),
                role.getSectorId(),
                crossOutRecord.transferEpoch(),
                RoleSnapshotCodec.encode(role),
                gameTransferBackAsk.getTeamId(),
                targetMapId,
                targetMapIndex,
                targetLineId,
                role.getX(),
                role.getY(),
                reservationToken,
                false,
                GameClock.nowMillis() + TRANSFER_TOKEN_TTL_MILLIS
        );
        removeCrossOutRecord(crossOutRecord, RoleTransferState.TRANSFERRING_BACK);
        token2PendingMap.put(transferToken, backPendingTransfer);

        logger.info("跨服回城落库完成并签发回服令牌: roleId={}, targetMapId={}, lineId={}, epoch={}",
                crossOutRecord.roleId(), targetMapId, targetLineId, crossOutRecord.transferEpoch());
        return GameTransferBackAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setHomeWsUrl(homeWsUrl)
                .setTransferToken(transferToken)
                .setTargetMapId(targetMapId)
                .setTargetLineId(targetLineId)
                .build();
    }

    /*
     功能：本服受理跨服侧 30 秒未连上超时中止回调，清理跨服主权并释放全局账号占位。
     */
    public GameAbortTransferOutAnswer handleAbortTransferOut(GameAbortTransferOutAsk gameAbortTransferOutAsk) {
        // 1. 校验本服跨服托管记录与 epoch / crossNodeId 匹配
        CrossOutRecord crossOutRecord = roleId2CrossOutMap.get(gameAbortTransferOutAsk.getRoleId());
        if (crossOutRecord == null) {
            return GameAbortTransferOutAnswer.newBuilder().setOk(false).build();
        }
        if (gameAbortTransferOutAsk.getTransferEpoch() > 0L
                && crossOutRecord.transferEpoch() != gameAbortTransferOutAsk.getTransferEpoch()) {
            return GameAbortTransferOutAnswer.newBuilder().setOk(false).build();
        }
        if (gameAbortTransferOutAsk.getCrossNodeId() > 0
                && crossOutRecord.crossNodeId() != gameAbortTransferOutAsk.getCrossNodeId()) {
            return GameAbortTransferOutAnswer.newBuilder().setOk(false).build();
        }

        // 2. 移除跨服托管记录、恢复 LOCAL 主权并释放全局账号占位及通知 Center 离线
        removeCrossOutRecord(crossOutRecord, RoleTransferState.LOCAL);
        accountOccupancyReleaser.accept(crossOutRecord.accountId());
        offlineNotifier.accept(crossOutRecord);
        logger.warn("跨服连接超时中止，已清理本服跨服主权并释放账号占位: roleId={}, accountId={}, epoch={}, reason={}",
                crossOutRecord.roleId(),
                crossOutRecord.accountId(),
                crossOutRecord.transferEpoch(),
                gameAbortTransferOutAsk.getReason());
        return GameAbortTransferOutAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：本服检测到跨服在线账号被另一设备顶号时，同步通知跨服强踢并回收落库最新角色快照，随后解锁本服占位。
     */
    public boolean callCrossGameKickPlayerForRelogin(
            String accountId,
            Function<CrossOutRecord, GameKickCrossPlayerAnswer> remoteKickInvoker
    ) {
        // 1. 查找账号对应的跨服托管记录，不存在则直接返回
        CrossOutRecord crossOutRecord = accountId2CrossOutMap.get(accountId);
        if (crossOutRecord == null) {
            return false;
        }
        logger.info("本服顶号触发跨服强踢回收: accountId={}, roleId={}, crossNodeId={}, epoch={}",
                accountId, crossOutRecord.roleId(), crossOutRecord.crossNodeId(), crossOutRecord.transferEpoch());

        // 2. 同步调用目标 CrossGame 强踢旧连接并尝试回收最新 DbRole 快照（跨服不可达时容错继续解锁）
        GameKickCrossPlayerAnswer gameKickCrossPlayerAnswer = null;
        try {
            gameKickCrossPlayerAnswer = remoteKickInvoker.apply(crossOutRecord);
        } catch (Exception exception) {
            logger.warn("调用跨服 KickCrossPlayer 异常，直接解锁本地占位: accountId={}, crossNodeId={}",
                    accountId, crossOutRecord.crossNodeId(), exception);
        }
        if (gameKickCrossPlayerAnswer != null
                && gameKickCrossPlayerAnswer.getHasRoleSnapshot()
                && !gameKickCrossPlayerAnswer.getRoleSnapshotJson().isEmpty()) {
            try {
                DbRole latestRole = RoleSnapshotCodec.decode(gameKickCrossPlayerAnswer.getRoleSnapshotJson().toByteArray());
                rolePersister.test(latestRole);
                rankSyncer.accept(latestRole);
                logger.info("跨服顶号已回收并落库最新角色快照: roleId={}, level={}, gold={}",
                        latestRole.getId(), latestRole.getLevel(), latestRole.getGold());
            } catch (Exception exception) {
                logger.error("跨服顶号回收快照落库失败: roleId={}", crossOutRecord.roleId(), exception);
            }
        }

        // 3. 清理跨服托管记录、释放旧账号占位并通知 Center 旧会话离线
        removeCrossOutRecord(crossOutRecord, RoleTransferState.LOCAL);
        accountOccupancyReleaser.accept(crossOutRecord.accountId());
        offlineNotifier.accept(crossOutRecord);
        return true;
    }

    /*
     功能：默认通过 Cluster.callGame 调用目标 CrossGame 强踢跨服玩家并回收快照。
     */
    public boolean callCrossGameKickPlayerForRelogin(String accountId) {
        return callCrossGameKickPlayerForRelogin(accountId, crossOutRecord -> Cluster.callGame(
                new NodeId(crossOutRecord.crossNodeId()),
                stub -> stub.kickCrossPlayer(GameKickCrossPlayerAsk.newBuilder()
                        .setAccountId(crossOutRecord.accountId())
                        .setRoleId(crossOutRecord.roleId())
                        .setTransferEpoch(crossOutRecord.transferEpoch())
                        .setReason(LogoutReason.LogoutOtherLogin)
                        .setMessage("您的账号在其他设备登录，已被迫下线")
                        .build())
        ));
    }

    /*
     功能：定时巡检清理所有超过 30 秒未被消费的 PendingTransfer（释放分线预占并中止跨服状态或释放回服占位）。
     */
    public int sweepExpiredPendingTransfers(long nowMillis) {
        // 1. 扫描并原子移除全部已超过 30 秒 TTL 的待消费凭证
        List<PendingTransfer> expiredTransfers = new ArrayList<>();
        for (Map.Entry<String, PendingTransfer> entry : token2PendingMap.entrySet()) {
            PendingTransfer pendingTransfer = entry.getValue();
            if (pendingTransfer.isExpired(nowMillis) && token2PendingMap.remove(entry.getKey(), pendingTransfer)) {
                expiredTransfers.add(pendingTransfer);
            }
        }

        // 2. 逐一释放关联的分线预占令牌，并按跨服或回服分支回调中止或释放本服占位
        for (PendingTransfer expiredTransfer : expiredTransfers) {
            if (expiredTransfer.reservationToken() > 0L && expiredTransfer.targetLineId() > 0) {
                reservationReleaser.accept(expiredTransfer);
            }
            if (expiredTransfer.isCrossTarget()) {
                remoteAbortNotifier.accept(expiredTransfer);
            } else {
                stateLock.lock();
                try {
                    if (roleId2StateMap.get(expiredTransfer.roleId()) == RoleTransferState.TRANSFERRING_BACK) {
                        roleId2StateMap.put(expiredTransfer.roleId(), RoleTransferState.LOCAL);
                    }
                } finally {
                    stateLock.unlock();
                }
                accountOccupancyReleaser.accept(expiredTransfer.accountId());
                offlineNotifier.accept(new CrossOutRecord(
                        expiredTransfer.roleId(),
                        expiredTransfer.accountId(),
                        expiredTransfer.loginName(),
                        0,
                        expiredTransfer.transferEpoch(),
                        expiredTransfer.expireAtMillis()
                ));
                logger.warn("回服令牌 30 秒超时未消费，已释放账号占位: roleId={}, accountId={}",
                        expiredTransfer.roleId(), expiredTransfer.accountId());
            }
        }
        return expiredTransfers.size();
    }

    /*
     功能：当指定跨服节点从 Nacos 下线时，自动解锁归属该跨服节点的全部本服托管角色并释放占位。
     */
    public int unlockByDeadCrossNode(int deadCrossNodeId) {
        // 1. 加锁收集并原子移除归属宕机跨服节点的全部 CrossOutRecord，将主权恢复为 LOCAL
        List<CrossOutRecord> affectedRecords = new ArrayList<>();
        stateLock.lock();
        try {
            for (CrossOutRecord crossOutRecord : roleId2CrossOutMap.values()) {
                if (crossOutRecord.crossNodeId() == deadCrossNodeId) {
                    affectedRecords.add(crossOutRecord);
                }
            }
            for (CrossOutRecord crossOutRecord : affectedRecords) {
                roleId2CrossOutMap.remove(crossOutRecord.roleId(), crossOutRecord);
                accountId2CrossOutMap.remove(crossOutRecord.accountId(), crossOutRecord);
                roleId2StateMap.put(crossOutRecord.roleId(), RoleTransferState.LOCAL);
            }
        } finally {
            stateLock.unlock();
        }

        // 2. 锁外依次释放全局账号占位并通知 Center 离线，保证玩家重登本服立即恢复
        for (CrossOutRecord crossOutRecord : affectedRecords) {
            accountOccupancyReleaser.accept(crossOutRecord.accountId());
            offlineNotifier.accept(crossOutRecord);
            logger.warn("检测到跨服节点宕机，已自动解锁本服跨服主权并释放账号占位: deadCrossNodeId={}, roleId={}, accountId={}",
                    deadCrossNodeId, crossOutRecord.roleId(), crossOutRecord.accountId());
        }
        return affectedRecords.size();
    }

    /*
     功能：供单元测试注入无外部基础设施依赖的内存替身回调。
     */
    public void configureHooksForTest(
            Predicate<DbRole> rolePersister,
            Consumer<DbRole> rankSyncer,
            Consumer<String> accountOccupancyReleaser,
            Consumer<CrossOutRecord> offlineNotifier,
            Function<Integer, SubLineRouteResult> localLineRouter,
            Consumer<PendingTransfer> reservationReleaser,
            Consumer<PendingTransfer> remoteAbortNotifier
    ) {
        if (rolePersister != null) {
            this.rolePersister = rolePersister;
        }
        if (rankSyncer != null) {
            this.rankSyncer = rankSyncer;
        }
        if (accountOccupancyReleaser != null) {
            this.accountOccupancyReleaser = accountOccupancyReleaser;
        }
        if (offlineNotifier != null) {
            this.offlineNotifier = offlineNotifier;
        }
        if (localLineRouter != null) {
            this.localLineRouter = localLineRouter;
        }
        if (reservationReleaser != null) {
            this.reservationReleaser = reservationReleaser;
        }
        if (remoteAbortNotifier != null) {
            this.remoteAbortNotifier = remoteAbortNotifier;
        }
    }

    private void removeCrossOutRecord(CrossOutRecord crossOutRecord, RoleTransferState nextState) {
        stateLock.lock();
        try {
            roleId2CrossOutMap.remove(crossOutRecord.roleId(), crossOutRecord);
            accountId2CrossOutMap.remove(crossOutRecord.accountId(), crossOutRecord);
            roleId2StateMap.put(crossOutRecord.roleId(), nextState);
        } finally {
            stateLock.unlock();
        }
    }

    private void refreshObservedCrossNodes() {
        for (NodeId nodeId : NacosServiceDiscovery.getCrossGameNodes().keySet()) {
            observedCrossNodeIds.add(nodeId.id());
        }
    }

    private void onGameNodesChanged() {
        Map<NodeId, NodeInfo> healthyCrossNodes = NacosServiceDiscovery.getCrossGameNodes();
        Set<Integer> healthyNodeIds = new HashSet<>();
        for (NodeId nodeId : healthyCrossNodes.keySet()) {
            healthyNodeIds.add(nodeId.id());
            observedCrossNodeIds.add(nodeId.id());
        }
        List<Integer> deadNodeIds = new ArrayList<>();
        for (Integer observedNodeId : observedCrossNodeIds) {
            if (!healthyNodeIds.contains(observedNodeId)) {
                deadNodeIds.add(observedNodeId);
            }
        }
        for (Integer deadNodeId : deadNodeIds) {
            observedCrossNodeIds.remove(deadNodeId);
            unlockByDeadCrossNode(deadNodeId);
        }
    }

    private String resolveSelfPublicWsUrl() {
        if (NodeContext.isNodeInfoInitialized()) {
            return NodeContext.getSelfNodeInfo().publicWsUrl();
        }
        return "ws://127.0.0.1:20200/ws";
    }

    private void defaultSyncRankings(DbRole role) {
        if (rankRedisService == null || role == null) {
            return;
        }
        try {
            rankRedisService.syncRoleRankings(
                    role.getSectorId(),
                    role.getId(),
                    role.getNickname(),
                    role.getHeroId(),
                    role.getLevel(),
                    role.getPower(),
                    role.getGold(),
                    role.getEquippedTitleId()
            );
        } catch (Exception ignored) {
            // 无 Redis 环境忽略
        }
    }

    private void defaultReleaseAccountOccupancy(String accountId) {
        if (Db.dbAccount == null || accountId == null || accountId.isBlank()) {
            return;
        }
        try {
            DbAccount existingAccount = Db.dbAccount.findOne(accountId);
            if (existingAccount == null || existingAccount.getGameId() == null) {
                return;
            }
            int selfSectorId = NodeContext.isIdentityInitialized()
                    ? NodeContext.getNodeId().id()
                    : existingAccount.getGameId();
            if (existingAccount.getGameId() != selfSectorId) {
                return;
            }
            DbAccount clearedAccount = new DbAccount(
                    existingAccount.getId(),
                    existingAccount.getLoginName(),
                    null,
                    null,
                    existingAccount.getLastSectorId(),
                    existingAccount.getCreatedAt()
            );
            clearedAccount.setSector2LastRoleIdMap(existingAccount.getSector2LastRoleIdMap());
            Db.dbAccount.replaceOne(
                    "gameId",
                    existingAccount.getGameId(),
                    "loginInstant",
                    existingAccount.getLoginInstant(),
                    clearedAccount
            );
        } catch (Exception exception) {
            logger.warn("释放跨服账号全局占位失败: accountId={}", accountId, exception);
        }
    }

    private void defaultNotifyOffline(CrossOutRecord crossOutRecord) {
        if (playerOnlineService != null) {
            try {
                playerOnlineService.removePlayerOnline(crossOutRecord.roleId());
            } catch (Exception ignored) {
                // 无 Redis 环境忽略
            }
        }
        int sectorId = NodeContext.isIdentityInitialized() ? NodeContext.getNodeId().id() : 1;
        Cluster.postCenter(stub -> stub.playerOffline(CenterPlayerOfflineAsk.newBuilder()
                .setRoleId(crossOutRecord.roleId())
                .setSectorId(sectorId)
                .build()));
    }

    private SubLineRouteResult defaultRouteLocalLine(int mapId) {
        if (mapService == null) {
            return null;
        }
        return mapService.routeLine(mapId, 0, false, false);
    }

    private void defaultReleaseReservation(PendingTransfer pendingTransfer) {
        if (mapService != null) {
            mapService.releaseLineReservation(
                    pendingTransfer.targetMapId(),
                    pendingTransfer.targetLineId(),
                    pendingTransfer.reservationToken()
            );
        }
    }

    private void defaultNotifyRemoteAbort(PendingTransfer pendingTransfer) {
        int selfCrossNodeId = NodeContext.isIdentityInitialized() ? NodeContext.getNodeId().id() : 0;
        Cluster.postGame(new NodeId(pendingTransfer.homeSectorId()), stub -> stub.abortTransferOut(
                GameAbortTransferOutAsk.newBuilder()
                        .setRoleId(pendingTransfer.roleId())
                        .setAccountId(pendingTransfer.accountId())
                        .setCrossNodeId(selfCrossNodeId)
                        .setTransferEpoch(pendingTransfer.transferEpoch())
                        .setReason("跨服令牌 30 秒超时未消费")
                        .build()
        ));
    }
}
