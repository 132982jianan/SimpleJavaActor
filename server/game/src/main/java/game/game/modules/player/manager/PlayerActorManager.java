package game.game.modules.player.manager;

import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import game.common.actor.ActorManagerService;
import game.common.context.NodeContext;
import game.common.db.DbRole;
import game.common.db.model.BagItemDoc;
import game.common.db.model.MailDoc;
import game.common.db.model.QuestProgressDoc;
import game.common.modules.event.EventService;
import game.common.modules.id.IdService;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.modules.player.PlayerOnlineService;
import game.common.modules.player.config.PlayerConfigModule;
import game.common.mongo.Db;
import game.common.nacos.NodeId;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.HeroLvConfig;
import game.common.xls.ItemConfig;
import game.common.xls.MapConfig;
import game.common.xls.QuestConfig;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.clientMessage.registry.PlayerRequestRegistry;
import game.game.modules.account.AccountService;
import game.game.modules.event.model.PlayerMinuteHeartbeatEventData;
import game.game.modules.map.MapService;
import game.game.modules.map.engine.MapLineIdCodec;
import game.game.modules.map.engine.MapWorldEngine;
import game.game.modules.map.engine.SubLineRouteResult;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.actor.PlayerActorId;
import game.game.modules.player.actor.PlayerActorState;
import game.game.modules.player.model.Player;
import game.game.modules.session.SessionService;
import game.game.modules.transfer.TransferService;
import game.game.modules.transfer.model.CrossOutRecord;
import game.game.modules.transfer.model.RoleSnapshotCodec;
import game.proto.ClientMsg;
import game.proto.CrossTransferPush;
import game.proto.ErrorCode;
import game.proto.MailNewPush;
import game.proto.MapCopyMatchSuccessPush;
import game.proto.MapSwitchPush;
import game.proto.PlayerLoginFinishPush;
import game.proto.PlayerLoginResp;
import game.proto.QuestUpdatePush;
import game.proto.TransferLoginResp;
import game.rpc.proto.CenterPlayerOfflineAsk;
import game.rpc.proto.CenterPlayerOnlineAnswer;
import game.rpc.proto.CenterPlayerOnlineAsk;
import game.rpc.proto.CenterPlayerUpdateAsk;
import game.rpc.proto.CenterTeamLeaderLocAnswer;
import game.rpc.proto.CenterTeamLeaderLocAsk;
import game.rpc.proto.GameBroadcastAnswer;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameMapCallbackAnswer;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.GamePushPlayerAnswer;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.GameTeamOrMatchNotifyAnswer;
import game.rpc.proto.GameTeamOrMatchNotifyAsk;
import game.rpc.proto.GameTransferBackAnswer;
import game.rpc.proto.GameTransferBackAsk;
import game.rpc.proto.GameTransferInAnswer;
import game.rpc.proto.GameTransferInAsk;
import game.rpc.proto.MapActorLeaveAsk;
import game.rpc.proto.MapReleaseLineReserveAsk;
import game.rpc.proto.PlayerClientMsgAsk;
import game.rpc.proto.PlayerCrossKickAnswer;
import game.rpc.proto.PlayerCrossKickAsk;
import game.rpc.proto.PlayerLoginAnswer;
import game.rpc.proto.PlayerLoginAsk;
import game.rpc.proto.PlayerLogoutAsk;
import game.rpc.proto.PlayerTransferLoginAnswer;
import game.rpc.proto.PlayerTransferLoginAsk;
import game.rpc.proto.SessionKickAsk;
import game.rpc.proto.SessionTransferCloseAsk;
import game.rpc.proto.TransferBackType;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：PlayerActor 核心生命周期、上线/下线、带数据直连跨服迁入迁出、同进程地图回调结算、经验升级与背包/邮件/任务/称号管理器。
 */
public final class PlayerActorManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(PlayerActorManager.class);
    private static final long MINUTE_HEARTBEAT_INTERVAL_MILLIS = 60_000L;

    // 投递与广播 PlayerActor 邮箱消息
    private ActorManagerService actorManagerService;
    // 查找并分发角色阶段客户端上行协议处理器
    private PlayerRequestRegistry playerRequestRegistry;
    // 发布分钟心跳领域事件
    private EventService eventService;
    // 读写在线玩家 Redis 快照
    private PlayerOnlineService playerOnlineService;
    // 分配邮件唯一 ID
    private IdService idService;
    // 组装角色协议快照
    private PlayerProtoManager playerProtoManager;
    // 调度与执行 5 分钟脏存盘及下线重试存盘
    private PlayerSaveManager playerSaveManager;
    // 执行登录/跨天三阶段同步
    private PlayerDailyResetManager playerDailyResetManager;
    // 推送客户端档案变动、刷新排行榜与同步场景实体
    private PlayerSyncManager playerSyncManager;
    // 同进程离图、分线预占释放与本服重登分线路由
    private MapService mapService;
    // 跨服迁出/迁回主权状态登记与回滚
    private TransferService transferService;
    // 切服迁出后静默关闭旧进程 AccountActor（保留全局占位）
    private AccountService accountService;
    // 切服迁出后向旧 SessionActor 投递重定向推送与静默关闭指令，以及跨服顶号踢断旧连接
    private SessionService sessionService;

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
        playerRequestRegistry = PlayerRequestRegistry.getIns();
        eventService = EventService.getIns();
        playerOnlineService = PlayerOnlineService.getIns();
        idService = IdService.getIns();
        playerProtoManager = SingletonFactory.getInst(PlayerProtoManager.class);
        playerSaveManager = SingletonFactory.getInst(PlayerSaveManager.class);
        playerDailyResetManager = SingletonFactory.getInst(PlayerDailyResetManager.class);
        playerSyncManager = SingletonFactory.getInst(PlayerSyncManager.class);
        mapService = SingletonFactory.findInst(MapService.class);
        transferService = SingletonFactory.findInst(TransferService.class);
        accountService = SingletonFactory.findInst(AccountService.class);
        sessionService = SingletonFactory.findInst(SessionService.class);
    }

    /*
     功能：同步向目标 PlayerActor 投递本服角色上线初始化请求。
     */
    public PlayerLoginAnswer callPlayerActorLogin(long roleId, PlayerLoginAsk ask) {
        PlayerLoginAnswer answer = actorManagerService.callProto(new PlayerActorId(roleId), ask);
        return answer != null ? answer : PlayerLoginAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：同步向目标 PlayerActor 投递跨服或回服直连令牌接入请求。
     */
    public PlayerTransferLoginAnswer callPlayerActorTransferLogin(long roleId, PlayerTransferLoginAsk ask) {
        PlayerTransferLoginAnswer answer = actorManagerService.callProto(new PlayerActorId(roleId), ask);
        return answer != null ? answer : PlayerTransferLoginAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：跨服中被本服顶号时同步调用 PlayerActor 离图、踢连接并回收最新 DbRole 快照。
     */
    public PlayerCrossKickAnswer callPlayerActorCrossKick(long roleId, PlayerCrossKickAsk ask) {
        PlayerCrossKickAnswer answer = actorManagerService.callProto(new PlayerActorId(roleId), ask);
        return answer != null ? answer : PlayerCrossKickAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：同步向目标 PlayerActor 投递角色下线清理与存盘/回传请求。
     */
    public void callPlayerActorLogout(long roleId, PlayerLogoutAsk ask) {
        actorManagerService.callProto(new PlayerActorId(roleId), ask);
    }

    /*
     功能：异步向目标 PlayerActor 投递客户端业务协议消息。
     */
    public void postPlayerActorClientMsg(long roleId, PlayerClientMsgAsk ask) {
        actorManagerService.postProto(new PlayerActorId(roleId), ask);
    }

    /*
     功能：异步向目标 PlayerActor 投递客户端心跳消息。
     */
    public void postPlayerActorHeartbeat(long roleId) {
        actorManagerService.postProto(new PlayerActorId(roleId), game.rpc.proto.PlayerHeartbeatAsk.getDefaultInstance());
    }

    /*
     功能：异步向目标 PlayerActor 投递下行协议推送消息。
     */
    public GamePushPlayerAnswer postPlayerActorPush(GamePushPlayerAsk ask) {
        boolean ok = actorManagerService.postProto(new PlayerActorId(ask.getRoleId()), ask);
        return GamePushPlayerAnswer.newBuilder().setOk(ok).build();
    }

    /*
     功能：向本节点全部在线 PlayerActor 广播下行协议消息。
     */
    public GameBroadcastAnswer broadcastOnlinePlayers(GameBroadcastAsk ask) {
        int delivered = actorManagerService.broadcastProto(PlayerActorId.class, ask);
        return GameBroadcastAnswer.newBuilder().setDeliveredCount(delivered).build();
    }

    /*
     功能：异步向目标 PlayerActor 投递同进程地图战斗与掉落结算回调消息。
     */
    public GameMapCallbackAnswer postPlayerActorMapCallback(GameMapCallbackAsk ask) {
        boolean ok = actorManagerService.postProto(new PlayerActorId(ask.getRoleId()), ask);
        return GameMapCallbackAnswer.newBuilder().setOk(ok).build();
    }

    /*
     功能：异步向目标 PlayerActor 投递来自 Center 的队伍或副本匹配通知。
     */
    public GameTeamOrMatchNotifyAnswer postPlayerActorTeamOrMatchNotify(GameTeamOrMatchNotifyAsk ask) {
        boolean ok = actorManagerService.postProto(new PlayerActorId(ask.getRoleId()), ask);
        return GameTeamOrMatchNotifyAnswer.newBuilder().setOk(ok).build();
    }

    // ==================== PlayerActor 邮箱内串行处理 ====================

    /*
     功能：在 PlayerActor 邮箱内完成本服角色加载、在线登记、分线恢复、登录跨天同步与初始档案推送。
     */
    public PlayerLoginAnswer handleLogin(PlayerActor actor, PlayerLoginAsk ask) {
        // 1. 加载角色存档并补齐新增任务与安全区/满血修正
        long roleId = ask.getRoleId();
        DbRole dbRole = Db.dbRole.findOne(roleId);
        if (dbRole == null || dbRole.isDeleted()) {
            actor.close();
            return PlayerLoginAnswer.newBuilder().setOk(false).build();
        }
        ensureAllQuestsInitialized(dbRole);

        int savedLineId = dbRole.getLineId();
        MapConfig savedMapCfg = LegendConfigModule.getMap(dbRole.getMapId());
        if (savedMapCfg == null || savedMapCfg.isCopy == 1 || savedMapCfg.isCross == 1) {
            GlobalConfig global = LegendConfigModule.getGlobal();
            dbRole.setMapId(global.safeZoneMapId);
            dbRole.setX(global.safeZoneCenterX);
            dbRole.setY(global.safeZoneCenterY);
            savedLineId = 0;
        }
        if (dbRole.getHp() <= 0) {
            LegendConfigModule.ComputedRoleStats stats = LegendConfigModule.computeRoleStats(dbRole);
            dbRole.setHp(stats.hpMax());
            dbRole.setMp(stats.mpMax());
        }
        dbRole.setLastLoginAt(GameClock.now());

        // 2. 初始化 PlayerActor 状态并注册 5 分钟周期脏存盘调度
        Player player = new Player(dbRole, ask.getSessionId(), dbRole);
        player.setLoginName(ask.getLoginName());
        player.setCrossServer(false);
        actor.setState(new PlayerActorState(player));
        playerSaveManager.scheduleProfileSave(actor);

        // 3. 登记 Redis 在线快照与 Center 全区服索引（自动恢复队伍归属）
        int selfNodeId = NodeContext.isIdentityInitialized() ? NodeContext.getNodeId().id() : ask.getSectorId();
        playerOnlineService.setPlayerOnline(roleId, selfNodeId);
        int initialOnlineLineId = Math.max(MapLineIdCodec.LINE_START, savedLineId);
        CenterPlayerOnlineAnswer centerOnline = Cluster.callCenter(stub -> stub.playerOnline(
                CenterPlayerOnlineAsk.newBuilder()
                        .setRoleId(roleId)
                        .setSectorId(ask.getSectorId())
                        .setCurrentNodeId(selfNodeId)
                        .setNickname(dbRole.getNickname())
                        .setHeroId(dbRole.getHeroId())
                        .setLevel(dbRole.getLevel())
                        .setPower(dbRole.getPower())
                        .setMapId(dbRole.getMapId())
                        .setLineId(initialOnlineLineId)
                        .build()
        ));
        if (centerOnline != null && centerOnline.getTeamId() > 0) {
            player.setTeamId(centerOnline.getTeamId());
        }

        // 4. 重登分线恢复（优先原线 -> 跟随队长 -> 自动分配最小未满分线）
        SubLineRouteResult route = resolveLoginLocalLine(player, dbRole.getMapId(), savedLineId);
        if (route != null && route.isOk()) {
            player.bindLocalMap(
                    dbRole.getMapId(),
                    route.lineId(),
                    route.mapIndex(),
                    dbRole.getX(),
                    dbRole.getY(),
                    route.reservationToken()
            );
        } else {
            player.bindLocalMap(dbRole.getMapId(), dbRole.getX(), dbRole.getY());
        }

        // 5. 执行登录跨天同步并落库脏字段
        playerDailyResetManager.synchronize(player, true);
        playerSaveManager.saveChangedProfile(player);

        // 6. 下发 PlayerLoginResp 与 PlayerLoginFinishPush 并刷新排行榜及在线状态
        var detail = playerProtoManager.buildPlayerDetail(player);
        playerSyncManager.postToClient(player, PlayerLoginResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setPlayer(detail)
                .setSectorId(ask.getSectorId())
                .setServerTime(GameClock.nowMillis())
                .build());
        playerSyncManager.postToClient(player, PlayerLoginFinishPush.newBuilder()
                .setRoleId(roleId)
                .setMapId(dbRole.getMapId())
                .setMapIndex(player.getCurrentMapIndex())
                .setIsCrossMap(player.isCurrentCrossMap())
                .setLineId(player.getCurrentLineId())
                .build());
        playerSyncManager.syncFullPlayerState(player, false);

        logger.info("传奇角色本服上线成功: roleId={}, nickname={}, sector={}服, mapId={}, lineId={}",
                roleId, dbRole.getNickname(), ask.getSectorId(), dbRole.getMapId(), player.getCurrentLineId());
        return PlayerLoginAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：在 PlayerActor 邮箱内完成跨服或回服直连令牌接入初始化（免选角恢复 DbRole 快照、刷新 Center currentNodeId 并下发 TransferLoginResp + PlayerLoginFinishPush）。
     */
    public PlayerTransferLoginAnswer handleTransferLogin(PlayerActor actor, PlayerTransferLoginAsk ask) {
        // 1. 反序列化 DbRole 完整快照并补齐任务与满血兜底校验
        DbRole dbRole = RoleSnapshotCodec.decode(ask.getRoleSnapshotJson().toByteArray());
        ensureAllQuestsInitialized(dbRole);
        if (dbRole.getHp() <= 0) {
            LegendConfigModule.ComputedRoleStats stats = LegendConfigModule.computeRoleStats(dbRole);
            dbRole.setHp(stats.hpMax());
            dbRole.setMp(stats.mpMax());
        }

        // 2. 初始化 PlayerActor 运行时状态、绑定目标地图分线与跨服代次并开启 5 分钟脏存盘
        Player player = new Player(dbRole, ask.getSessionId(), dbRole);
        player.setLoginName(ask.getLoginName());
        player.setCrossServer(ask.getIsCrossServer());
        player.setTransferEpoch(ask.getTransferEpoch());
        player.setTeamId(ask.getTeamId());
        player.bindMapInCurrentProcess(
                ask.getTargetMapId(),
                ask.getTargetLineId(),
                ask.getTargetMapIndex(),
                ask.getIsCrossServer(),
                ask.getSpawnX(),
                ask.getSpawnY(),
                ask.getReservationToken()
        );
        actor.setState(new PlayerActorState(player));
        playerSaveManager.scheduleProfileSave(actor);

        // 3. 更新 Redis 在线节点与 Center currentNodeId，确保跨服期间组队与匹配推送精准直达
        int selfNodeId = NodeContext.isIdentityInitialized() ? NodeContext.getNodeId().id() : ask.getHomeSectorId();
        playerOnlineService.setPlayerOnline(player.getPlayerId(), selfNodeId);

        Cluster.postCenter(stub -> stub.playerUpdate(CenterPlayerUpdateAsk.newBuilder()
                .setRoleId(player.getPlayerId())
                .setSectorId(ask.getHomeSectorId())
                .setLevel(dbRole.getLevel())
                .setPower(dbRole.getPower())
                .setMapId(dbRole.getMapId())
                .setLineId(player.getCurrentLineId())
                .setCurrentNodeId(selfNodeId)
                .build()));

        // 4. 执行跨天检查并向客户端下发 TransferLoginResp + PlayerLoginFinishPush
        playerDailyResetManager.synchronize(player, true);

        var detail = playerProtoManager.buildPlayerDetail(player);
        playerSyncManager.postToClient(player, TransferLoginResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setPlayer(detail)
                .setSectorId(ask.getHomeSectorId())
                .setServerTime(GameClock.nowMillis())
                .setIsCrossServer(ask.getIsCrossServer())
                .build());
        playerSyncManager.postToClient(player, PlayerLoginFinishPush.newBuilder()
                .setRoleId(player.getPlayerId())
                .setMapId(dbRole.getMapId())
                .setMapIndex(player.getCurrentMapIndex())
                .setIsCrossMap(player.isCurrentCrossMap())
                .setLineId(player.getCurrentLineId())
                .build());
        playerSyncManager.syncFullPlayerState(player, false);

        logger.info("角色直连切服接入成功: roleId={}, homeSector={}服, currentNode={}, isCross={}, mapId={}, lineId={}, epoch={}",
                player.getPlayerId(), ask.getHomeSectorId(), selfNodeId, ask.getIsCrossServer(),
                dbRole.getMapId(), player.getCurrentLineId(), ask.getTransferEpoch());
        return PlayerTransferLoginAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：跨服中被另一设备本服顶号时强踢当前跨服 PlayerActor，离图并同步带出最新 DbRole JSON 快照。
     */
    public PlayerCrossKickAnswer handleCrossKick(PlayerActor actor, PlayerCrossKickAsk ask) {
        // 1. 校验 Actor 状态与 transferEpoch 一致性
        if (!actor.hasState()) {
            actor.close();
            return PlayerCrossKickAnswer.newBuilder().setOk(false).build();
        }
        Player player = actor.getState().getPlayer();
        if (ask.getTransferEpoch() > 0L && player.getTransferEpoch() != ask.getTransferEpoch()) {
            return PlayerCrossKickAnswer.newBuilder().setOk(false).build();
        }

        // 2. 离开当前跨服地图、标记迁出并编码最新 DbRole 快照
        leaveCurrentMap(player);
        player.setTransferredOut(true);
        byte[] latestJson = RoleSnapshotCodec.encode(player.getDbRole());

        // 3. 踢断跨服旧 WS、静默关闭跨服临时 AccountActor 并返回最新角色快照
        if (sessionService != null) {
            sessionService.postSessionActorKick(SessionKickAsk.newBuilder()
                    .setSessionId(player.getSessionId())
                    .setReason(ask.getReason())
                    .setMessage(ask.getMessage())
                    .build());
        }
        if (accountService != null) {
            accountService.postAccountActorTransferOutClose(player.getAccountId(), player.getSessionId());
        }
        actor.close();
        logger.info("CrossGame 顶号强踢完成并回收快照: roleId={}, epoch={}", player.getPlayerId(), player.getTransferEpoch());
        return PlayerCrossKickAnswer.newBuilder()
                .setOk(true)
                .setHasRoleSnapshot(true)
                .setRoleSnapshotJson(ByteString.copyFrom(latestJson))
                .build();
    }

    /*
     功能：在 PlayerActor 邮箱内执行角色下线（已迁出静默销毁；跨服下线同步 CommitTransferBack 回本服落库；普通服直写 MongoDB）。
     */
    public void handleLogout(PlayerActor actor, PlayerLogoutAsk ask) {
        if (!actor.hasState()) {
            actor.close();
            return;
        }
        Player player = actor.getState().getPlayer();
        if (ask.getSessionId() > 0 && player.getSessionId() != ask.getSessionId()) {
            return;
        }
        // 已在切服迁出/迁回流程中完成处理，静默退出（禁止写库或发 Center.Offline）
        if (player.isTransferredOut()) {
            actor.close();
            return;
        }

        // 1. 离开当前同进程地图
        leaveCurrentMap(player);

        // 2. 跨服节点下线/停服：同步调用 HomeGame.CommitTransferBack(LOGOUT) 落库并释放全局占位
        if (player.isCrossServer()) {
            int selfCrossNodeId = NodeContext.isIdentityInitialized() ? NodeContext.getNodeId().id() : 0;
            byte[] latestJson = RoleSnapshotCodec.encode(player.getDbRole());
            GameTransferBackAnswer backAns = Cluster.callGame(
                    new NodeId(player.getSectorId()),
                    stub -> stub.commitTransferBack(GameTransferBackAsk.newBuilder()
                            .setBackType(TransferBackType.TRANSFER_BACK_LOGOUT)
                            .setRoleId(player.getPlayerId())
                            .setAccountId(player.getAccountId())
                            .setLoginName(player.getLoginName())
                            .setCrossNodeId(selfCrossNodeId)
                            .setTransferEpoch(player.getTransferEpoch())
                            .setRoleSnapshotJson(ByteString.copyFrom(latestJson))
                            .setTeamId(player.getTeamId())
                            .build())
            );
            if (backAns == null || backAns.getCode() != ErrorCode.ErrOk) {
                logger.error("跨服登出回传 HomeGame 失败: roleId={}, homeSector={}服, code={}",
                        player.getPlayerId(), player.getSectorId(), backAns != null ? backAns.getCode() : null);
            }
            actor.close();
            return;
        }

        // 3. 普通服正常下线：通知 Center 下线、清理 Redis 在线快照并强制重试落库
        Cluster.postCenter(stub -> stub.playerOffline(CenterPlayerOfflineAsk.newBuilder()
                .setRoleId(player.getPlayerId())
                .setSectorId(player.getSectorId())
                .build()));
        playerOnlineService.removePlayerOnline(player.getPlayerId());
        playerSaveManager.saveProfileOnLogout(player);
        actor.close();
    }

    /*
     功能：发起带数据直连切入目标跨服 Game 节点（支持本服->跨服流程 A 与跨服同节点/跨节点流程 C）。
     */
    public ErrorCode initiateTransferToCross(
            PlayerActor actor,
            int crossNodeId,
            int targetMapId,
            long targetMapIndex,
            int targetLineId,
            int spawnX,
            int spawnY,
            long reservationToken,
            Message preResponse
    ) {
        Player player = actor.getState().getPlayer();
        if (player.isTransferredOut()) {
            return ErrorCode.ErrTransferInProgress;
        }
        int selfNodeId = NodeContext.isIdentityInitialized() ? NodeContext.getNodeId().id() : player.getSectorId();

        // 流程 C（同跨服节点内互跳）：无需切 WS，直接本进程切图
        if (player.isCrossServer() && crossNodeId == selfNodeId) {
            leaveCurrentMap(player);
            player.bindMapInCurrentProcess(targetMapId, targetLineId, targetMapIndex, true, spawnX, spawnY, reservationToken);
            if (preResponse != null) {
                playerSyncManager.postToClient(player, preResponse);
            }
            MapConfig targetCfg = LegendConfigModule.getMap(targetMapId);
            String mapName = targetCfg != null ? targetCfg.name : ("地图" + targetMapId);
            playerSyncManager.postToClient(player, MapSwitchPush.newBuilder()
                    .setMapId(targetMapId)
                    .setMapIndex(targetMapIndex)
                    .setIsCross(true)
                    .setLineId(targetLineId)
                    .setReason("已传送进入【" + mapName + "】！")
                    .build());
            playerSyncManager.syncFullPlayerState(player, false);
            return ErrorCode.ErrOk;
        }

        // 流程 C（跨两台不同 CrossGame 节点）：先同步快照回 HomeGame 刷新落库
        if (player.isCrossServer()) {
            leaveCurrentMap(player);
            playerSaveManager.saveChangedProfile(player);
            releaseRemoteReservationIfNeeded(crossNodeId, targetMapId, targetLineId, reservationToken);
            return ErrorCode.ErrServerBusy;
        }

        // 流程 A（本服 HomeGame -> CrossGame）：
        // 1. 原子抢占 TRANSFERRING_OUT 状态并分配递增 transferEpoch
        long epoch = transferService.beginTransferOut(player.getPlayerId());
        if (epoch <= 0L) {
            releaseRemoteReservationIfNeeded(crossNodeId, targetMapId, targetLineId, reservationToken);
            return ErrorCode.ErrTransferInProgress;
        }

        // 2. 离开当前本服地图并强制存盘至本服 MongoDB
        leaveCurrentMap(player);
        boolean saved = playerSaveManager.saveProfileOnLogout(player);
        if (!saved) {
            transferService.rollbackTransferOut(player.getPlayerId(), epoch);
            releaseRemoteReservationIfNeeded(crossNodeId, targetMapId, targetLineId, reservationToken);
            return ErrorCode.ErrServerBusy;
        }

        // 3. 调用目标 CrossGame.PrepareTransferIn 携带完整 DbRole JSON 快照与目标地图上下文
        byte[] snapshotBytes = RoleSnapshotCodec.encode(player.getDbRole());
        GameTransferInAnswer inAns = Cluster.callGame(
                new NodeId(crossNodeId),
                stub -> stub.prepareTransferIn(GameTransferInAsk.newBuilder()
                        .setRoleId(player.getPlayerId())
                        .setAccountId(player.getAccountId())
                        .setLoginName(player.getLoginName())
                        .setHomeSectorId(player.getSectorId())
                        .setTransferEpoch(epoch)
                        .setRoleSnapshotJson(ByteString.copyFrom(snapshotBytes))
                        .setTeamId(player.getTeamId())
                        .setTargetMapId(targetMapId)
                        .setTargetMapIndex(targetMapIndex)
                        .setTargetLineId(targetLineId)
                        .setSpawnX(spawnX)
                        .setSpawnY(spawnY)
                        .setReservationToken(reservationToken)
                        .build())
        );

        if (inAns == null || inAns.getCode() != ErrorCode.ErrOk || inAns.getTransferToken().isBlank()) {
            transferService.rollbackTransferOut(player.getPlayerId(), epoch);
            releaseRemoteReservationIfNeeded(crossNodeId, targetMapId, targetLineId, reservationToken);
            return inAns != null && inAns.getCode() != ErrorCode.ErrOk ? inAns.getCode() : ErrorCode.ErrServerBusy;
        }

        // 4. 正式登记 IN_CROSS 主权记录，推送前置响应 + CrossTransferPush 并优雅断开旧 WS（不发 Center.Offline，不释放账号占位）
        transferService.commitTransferOut(new CrossOutRecord(
                player.getPlayerId(),
                player.getAccountId(),
                player.getLoginName(),
                crossNodeId,
                epoch,
                GameClock.nowMillis()
        ));
        if (preResponse != null) {
            playerSyncManager.postToClient(player, preResponse);
        }
        player.setTransferredOut(true);

        CrossTransferPush transferPush = CrossTransferPush.newBuilder()
                .setTargetWsUrl(inAns.getTargetWsUrl())
                .setTransferToken(inAns.getTransferToken())
                .setRoleId(player.getPlayerId())
                .setTargetNodeId(crossNodeId)
                .setTargetMapId(targetMapId)
                .setTargetLineId(targetLineId)
                .setIsCross(true)
                .build();
        sessionService.postSessionActorTransferClose(SessionTransferCloseAsk.newBuilder()
                .setSessionId(player.getSessionId())
                .setPush(transferPush)
                .build());
        accountService.postAccountActorTransferOutClose(player.getAccountId(), player.getSessionId());
        actor.close();
        logger.info("本服迁出跨服已下发重定向: roleId={}, targetCrossNode={}, mapId={}, lineId={}, epoch={}",
                player.getPlayerId(), crossNodeId, targetMapId, targetLineId, epoch);
        return ErrorCode.ErrOk;
    }

    /*
     功能：发起带数据直连切回归属本服 Game 节点（流程 B）。
     */
    public ErrorCode initiateTransferBackToHome(
            PlayerActor actor,
            int targetMapId,
            int preferredLineId,
            int spawnX,
            int spawnY,
            Message preResponse
    ) {
        Player player = actor.getState().getPlayer();
        if (!player.isCrossServer() || player.isTransferredOut()) {
            return ErrorCode.ErrTransferInProgress;
        }

        // 1. 离开当前跨服地图并更新回服目标地图与出生坐标
        leaveCurrentMap(player);
        DbRole role = player.getDbRole();
        role.setMapId(targetMapId);
        role.setX(spawnX);
        role.setY(spawnY);

        // 2. 同步调用 HomeGame.CommitTransferBack(RETURN_TO_HOME_MAP) 落库并获取回服 Token
        int selfCrossNodeId = NodeContext.isIdentityInitialized() ? NodeContext.getNodeId().id() : 0;
        byte[] latestJson = RoleSnapshotCodec.encode(role);
        GameTransferBackAnswer backAns = Cluster.callGame(
                new NodeId(player.getSectorId()),
                stub -> stub.commitTransferBack(GameTransferBackAsk.newBuilder()
                        .setBackType(TransferBackType.TRANSFER_BACK_RETURN_TO_HOME_MAP)
                        .setRoleId(player.getPlayerId())
                        .setAccountId(player.getAccountId())
                        .setLoginName(player.getLoginName())
                        .setCrossNodeId(selfCrossNodeId)
                        .setTransferEpoch(player.getTransferEpoch())
                        .setRoleSnapshotJson(ByteString.copyFrom(latestJson))
                        .setTeamId(player.getTeamId())
                        .setTargetMapId(targetMapId)
                        .setPreferredLineId(preferredLineId)
                        .setSpawnX(spawnX)
                        .setSpawnY(spawnY)
                        .build())
        );

        if (backAns == null || backAns.getCode() != ErrorCode.ErrOk || backAns.getTransferToken().isBlank()) {
            return backAns != null && backAns.getCode() != ErrorCode.ErrOk ? backAns.getCode() : ErrorCode.ErrServerBusy;
        }

        // 3. 推送前置响应与 CrossTransferPush(isCross=false)，销毁跨服临时 PlayerActor/AccountActor/SessionActor
        if (preResponse != null) {
            playerSyncManager.postToClient(player, preResponse);
        }
        player.setTransferredOut(true);

        CrossTransferPush transferPush = CrossTransferPush.newBuilder()
                .setTargetWsUrl(backAns.getHomeWsUrl())
                .setTransferToken(backAns.getTransferToken())
                .setRoleId(player.getPlayerId())
                .setTargetNodeId(player.getSectorId())
                .setTargetMapId(backAns.getTargetMapId())
                .setTargetLineId(backAns.getTargetLineId())
                .setIsCross(false)
                .build();
        sessionService.postSessionActorTransferClose(SessionTransferCloseAsk.newBuilder()
                .setSessionId(player.getSessionId())
                .setPush(transferPush)
                .build());
        accountService.postAccountActorTransferOutClose(player.getAccountId(), player.getSessionId());
        actor.close();
        logger.info("跨服回城迁回本服已下发重定向: roleId={}, homeSector={}服, mapId={}, lineId={}, epoch={}",
                player.getPlayerId(), player.getSectorId(), backAns.getTargetMapId(), backAns.getTargetLineId(),
                player.getTransferEpoch());
        return ErrorCode.ErrOk;
    }

    /*
     功能：在 PlayerActor 邮箱内校验会话并分发角色阶段客户端上行协议。
     */
    public void handleClientMsg(PlayerActor actor, PlayerClientMsgAsk ask) {
        // 1. 校验 Actor 状态、当前会话一致性与未处于迁出状态
        if (!actor.hasState()) {
            return;
        }
        Player player = actor.getState().getPlayer();
        if (player.getSessionId() != ask.getSessionId() || player.isTransferredOut()) {
            return;
        }

        // 2. 查找角色阶段协议处理器并校验跨服允许策略
        AbsPlayerRequestHandler<PlayerActor, ?> handler = playerRequestRegistry.find(ask.getMsgId(), PlayerActor.class);
        if (handler == null) {
            logger.warn("未找到 PlayerActor 客户端协议处理器: roleId={}, msgId={}", player.getPlayerId(), ask.getMsgId());
            return;
        }
        if (player.isCrossServer() && !handler.allowInCrossServer()) {
            ClientMsg invalidReply = ClientMsgProtocol.buildInvalidRequestReply(ask.getMsgId());
            playerSyncManager.postBytesToClient(player, invalidReply.getMsgId(), invalidReply.getBody());
            return;
        }

        // 3. 执行协议分发，反序列化失败时下发配对错误回包
        boolean ok = handler.dispatchPlayerRequest(actor, ask.getBody(), player.getAccountId(), player.getPlayerId());
        if (!ok) {
            ClientMsg invalidReply = ClientMsgProtocol.buildInvalidRequestReply(ask.getMsgId());
            playerSyncManager.postBytesToClient(player, invalidReply.getMsgId(), invalidReply.getBody());
        }
    }

    /*
     功能：在 PlayerActor 邮箱内处理心跳并按分钟节流发布分钟心跳领域事件。
     */
    public void handleHeartbeat(PlayerActor actor) {
        if (!actor.hasState()) {
            return;
        }
        Player player = actor.getState().getPlayer();
        long now = GameClock.nowMillis();
        if (now - player.getLastMinuteHeartbeatMillis() >= MINUTE_HEARTBEAT_INTERVAL_MILLIS) {
            player.setLastMinuteHeartbeatMillis(now);
            eventService.sendEventData(new PlayerMinuteHeartbeatEventData(player, now));
        }
    }

    /*
     功能：在 PlayerActor 邮箱内执行在线跨天检查与每日模块同步。
     */
    public void handleCheckDay(PlayerActor actor) {
        if (actor.hasState()) {
            playerDailyResetManager.synchronize(actor.getState().getPlayer(), false);
        }
    }

    /*
     功能：在 PlayerActor 邮箱内触发定时脏数据存盘（跨服节点同步回写 HomeGame）。
     */
    public void handleSaveProfile(PlayerActor actor) {
        if (actor.hasState() && !actor.getState().getPlayer().isTransferredOut()) {
            playerSaveManager.saveChangedProfile(actor.getState().getPlayer());
        }
    }

    /*
     功能：在 PlayerActor 邮箱内将定向下行协议字节写出至客户端。
     */
    public void handlePushToPlayer(PlayerActor actor, GamePushPlayerAsk ask) {
        if (actor.hasState()) {
            playerSyncManager.postBytesToClient(actor.getState().getPlayer(), ask.getMsgId(), ask.getBody());
        }
    }

    /*
     功能：在 PlayerActor 邮箱内将全服广播下行协议字节写出至客户端。
     */
    public void handleBroadcastOnline(PlayerActor actor, GameBroadcastAsk ask) {
        if (actor.hasState()) {
            playerSyncManager.postBytesToClient(actor.getState().getPlayer(), ask.getMsgId(), ask.getBody());
        }
    }

    /*
     功能：在 PlayerActor 邮箱内串行处理来自同进程 MapActor 的战斗结算回调（跨服击杀 Boss / 获得稀有奖励时立即同步快照回本服）。
     */
    public void handleMapCallback(PlayerActor actor, GameMapCallbackAsk ask) {
        // 1. 校验 Actor 状态并提取当前角色档案引用
        if (!actor.hasState()) {
            return;
        }
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();

        // 2. 按回调类型执行位置血蓝同步、经验升级、拾取、死亡爆装或 Boss 邮件结算
        switch (ask.getCallbackType()) {
            case MapWorldEngine.CALLBACK_SYNC_STATE -> {
                if (role.getMapId() == ask.getMapId()
                        && (ask.getMapIndex() <= 0L || player.getCurrentMapIndex() == ask.getMapIndex())) {
                    role.setX(ask.getX());
                    role.setY(ask.getY());
                    role.setHp(ask.getHp());
                    role.setMp(ask.getMp());
                }
            }
            case MapWorldEngine.CALLBACK_EXP_AND_KILL -> {
                boolean leveledUp = addExp(player, ask.getExpDelta());
                recordQuestProgress(player, 1, ask.getMonsterId(), 1);
                if (ask.getIsBossKill()) {
                    recordQuestProgress(player, 6, ask.getMonsterId(), 1);
                    if (player.isCrossServer()) {
                        playerSaveManager.saveChangedProfile(player);
                    }
                }
                playerSyncManager.syncFullPlayerState(player, leveledUp);
            }
            case MapWorldEngine.CALLBACK_PICK_ITEM -> {
                addItemOrDeliverMail(player, ask.getItemId(), ask.getItemNum(), "背包已满掉落补发");
                if (player.isCrossServer() && ask.getItemId() == LegendConfigModule.getGlobal().dropWeaponOnDeathItemId) {
                    playerSaveManager.saveChangedProfile(player);
                }
                playerSyncManager.syncFullPlayerState(player, false);
            }
            case MapWorldEngine.CALLBACK_CLEAR_EQUIP -> {
                role.getEquip().setByType(ask.getEquipTypeToClear(), 0);
                if (player.isCrossServer()) {
                    playerSaveManager.saveChangedProfile(player);
                }
                playerSyncManager.syncFullPlayerState(player, true);
            }
            case MapWorldEngine.CALLBACK_BOSS_REWARD_MAIL -> {
                deliverMail(player, ask.getMailTitle(), ask.getMailContent(),
                        ask.getMailGold(), ask.getItemId(), ask.getItemNum());
                recordQuestProgress(player, 6, ask.getMonsterId(), 1);
                if (player.isCrossServer()) {
                    playerSaveManager.saveChangedProfile(player);
                }
                playerSyncManager.syncFullPlayerState(player, false);
            }
            default -> {
            }
        }
    }

    /*
     功能：处理来自 Center 的队伍变更或跨服副本匹配成功通知（本服则带数据直连切入目标 CrossGame，已在目标 CrossGame 则同进程秒切入副本）。
     */
    public void handleTeamOrMatchNotify(PlayerActor actor, GameTeamOrMatchNotifyAsk ask) {
        // 1. 校验 Actor 状态并获取角色对象
        if (!actor.hasState()) {
            return;
        }
        Player player = actor.getState().getPlayer();

        // 2. 队伍变更通知：刷新本地 teamId 并同步场景实体
        if (ask.getNotifyType() == 1) {
            player.setTeamId(ask.getTeamId());
            playerSyncManager.syncFullPlayerState(player, true);
            return;
        }

        // 3. 跨服副本匹配成功通知：推进副本任务并触发同进程切图或带数据直连切入目标 CrossGame
        if (ask.getNotifyType() == 2) {
            player.setMatchingCopyDoorId(0);
            recordQuestProgress(player, 5, ask.getMapId(), 1);
            MapCopyMatchSuccessPush matchPush = MapCopyMatchSuccessPush.newBuilder()
                    .setDoorId(ask.getDoorId())
                    .setMapId(ask.getMapId())
                    .setMapIndex(ask.getMapIndex())
                    .build();
            ErrorCode err = initiateTransferToCross(
                    actor,
                    ask.getMapNodeId(),
                    ask.getMapId(),
                    ask.getMapIndex(),
                    0,
                    ask.getSpawnX(),
                    ask.getSpawnY(),
                    0L,
                    matchPush
            );
            if (err != ErrorCode.ErrOk) {
                logger.warn("跨服副本匹配成功后传送失败: roleId={}, targetCrossNode={}, err={}",
                        player.getPlayerId(), ask.getMapNodeId(), err);
            }
        }
    }

    // ==================== 供同进程各领域 Service 复用的角色核心变更原语 ====================

    /*
     功能：释放未消费的分线预占令牌并通知同进程 MapActor 移除玩家实体。
     */
    public void leaveCurrentMap(Player player) {
        // 1. 释放尚未消费的公共地图分线预占令牌
        long pendingToken = player.consumePendingLineReservationToken();
        if (pendingToken > 0L && player.getCurrentLineId() > 0 && mapService != null) {
            mapService.releaseLineReservation(
                    player.getDbRole().getMapId(),
                    player.getCurrentLineId(),
                    pendingToken
            );
        }

        // 2. 若玩家已在图内，通知同进程 MapActor 移除玩家实体并重置在图标记
        if (!player.isEnteredMap()) {
            return;
        }
        if (mapService != null) {
            mapService.leaveMap(MapActorLeaveAsk.newBuilder()
                    .setMapIndex(player.getCurrentMapIndex())
                    .setRoleId(player.getPlayerId())
                    .build());
        }
        player.setEnteredMap(false);
    }

    private void releaseRemoteReservationIfNeeded(int crossNodeId, int mapId, int lineId, long reservationToken) {
        if (reservationToken <= 0L || lineId <= 0 || crossNodeId <= 0) {
            return;
        }
        Cluster.postGame(new NodeId(crossNodeId), stub -> stub.releaseLineReservation(
                MapReleaseLineReserveAsk.newBuilder()
                        .setMapId(mapId)
                        .setLineId(lineId)
                        .setReservationToken(reservationToken)
                        .build()
        ));
    }

    private SubLineRouteResult resolveLoginLocalLine(Player player, int mapId, int savedLineId) {
        if (mapService == null) {
            return null;
        }

        // 1. 优先尝试回到上次离线前所在原分线
        if (savedLineId > 0) {
            SubLineRouteResult exact = mapService.routeLine(mapId, savedLineId, true, false);
            if (exact != null && exact.isOk()) {
                return exact;
            }
        }

        // 2. 其次若已入队，尝试跟随本服同图队长所在分线
        if (player.getTeamId() > 0L) {
            CenterTeamLeaderLocAnswer leaderLoc = Cluster.callCenter(stub -> stub.queryTeamLeaderLocation(
                    CenterTeamLeaderLocAsk.newBuilder()
                            .setRoleId(player.getPlayerId())
                            .setTeamId(player.getTeamId())
                            .build()
            ));
            if (leaderLoc != null
                    && leaderLoc.getHasLeader()
                    && leaderLoc.getOnline()
                    && leaderLoc.getLeaderSectorId() == player.getSectorId()
                    && leaderLoc.getMapId() == mapId
                    && leaderLoc.getLineId() > 0) {
                SubLineRouteResult follow = mapService.routeLine(mapId, leaderLoc.getLineId(), false, true);
                if (follow != null && follow.isOk()) {
                    return follow;
                }
            }
        }

        // 3. 兜底自动分配最小未满分线
        return mapService.routeLine(mapId, 0, false, false);
    }

    /*
     功能：为角色增加经验值并循环结算升级、满血满蓝及等级任务进度，返回是否发生升级。
     */
    public boolean addExp(Player player, int delta) {
        // 1. 校验经验增量并按等级表循环扣减结算升级
        if (delta <= 0) {
            return false;
        }
        DbRole role = player.getDbRole();
        int oldLv = role.getLevel();
        int remaining = delta;
        while (remaining > 0) {
            HeroLvConfig lvCfg = LegendConfigModule.getHeroLv(role.getHeroId(), role.getLevel());
            if (lvCfg == null || lvCfg.exp <= 0) {
                break;
            }
            if (role.getExp() + remaining >= lvCfg.exp) {
                remaining -= (lvCfg.exp - role.getExp());
                role.setLevel(role.getLevel() + 1);
                role.setExp(0);
            } else {
                role.setExp(role.getExp() + remaining);
                remaining = 0;
            }
        }

        // 2. 若发生升级则重算满血满蓝并推进等级任务进度
        boolean leveledUp = role.getLevel() > oldLv;
        if (leveledUp) {
            LegendConfigModule.ComputedRoleStats stats = LegendConfigModule.computeRoleStats(role);
            role.setHp(stats.hpMax());
            role.setMp(stats.mpMax());
            recordQuestProgress(player, 2, 0, role.getLevel());
        }
        return leveledUp;
    }

    /*
     功能：向角色背包发放道具或金币，背包空间不足时自动转为邮件补发。
     */
    public boolean addItemOrDeliverMail(Player player, int itemId, int num, String mailFallbackReason) {
        // 1. 校验道具配置，金币类型直接累加余额
        if (itemId <= 0 || num <= 0) {
            return false;
        }
        ItemConfig cfg = LegendConfigModule.getItem(itemId);
        if (cfg == null) {
            return false;
        }
        DbRole role = player.getDbRole();
        if (cfg.type == 0) {
            role.setGold(role.getGold() + (long) num * cfg.num);
            return true;
        }

        // 2. 优先尝试堆叠到已有背包槽位或放入首个空闲槽位
        for (BagItemDoc slot : role.getBag()) {
            if (slot.getItemId() == itemId) {
                slot.setNum(slot.getNum() + num);
                return true;
            }
        }
        int freeIndex = findFreeBagIndex(role);
        if (freeIndex >= 0) {
            role.getBag().add(new BagItemDoc(freeIndex, itemId, num));
            return true;
        }

        // 3. 背包已满时自动转为系统邮件补发
        deliverMail(
                player,
                mailFallbackReason != null ? mailFallbackReason : "背包已满补发",
                "因背包空间不足，道具【" + cfg.name + "】x" + num + " 已通过邮件为您保留，请清理背包后领取。",
                0L,
                itemId,
                num
        );
        return false;
    }

    /*
     功能：查找角色背包首个空闲槽位索引，背包已满时返回 -1。
     */
    public int findFreeBagIndex(DbRole role) {
        int cap = PlayerConfigModule.getBagCapacity();
        for (int i = 0; i < cap; i++) {
            boolean used = false;
            for (BagItemDoc slot : role.getBag()) {
                if (slot.getIndex() == i) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return i;
            }
        }
        return -1;
    }

    /*
     功能：为角色投递系统邮件（上限保留 50 封）并实时推送新邮件通知。
     */
    public MailDoc deliverMail(Player player, String title, String content, long gold, int itemId, int itemNum) {
        // 1. 构造新邮件并插入邮箱头部，超出 50 封上限时淘汰最旧邮件
        DbRole role = player.getDbRole();
        MailDoc mail = new MailDoc(
                idService.newMailId(),
                title,
                content,
                Math.max(0L, gold),
                itemId,
                itemNum,
                false,
                GameClock.nowMillis()
        );
        role.getMails().add(0, mail);
        if (role.getMails().size() > 50) {
            role.getMails().remove(role.getMails().size() - 1);
        }

        // 2. 实时向客户端推送新邮件红点通知
        playerSyncManager.postToClient(player, MailNewPush.newBuilder().setMail(mail.toProto()).build());
        return mail;
    }

    /*
     功能：按任务目标类型累加或刷新进行中任务进度，达成时标记可领奖并推送任务更新。
     */
    public void recordQuestProgress(Player player, int goalType, int targetId, int amountOrLevel) {
        // 1. 遍历进行中任务并累加匹配目标的完成进度
        DbRole role = player.getDbRole();
        boolean changed = false;
        for (QuestProgressDoc progress : role.getQuests()) {
            if (progress.getState() != 0) {
                continue;
            }
            QuestConfig cfg = LegendConfigModule.getQuest(progress.getQuestId());
            if (cfg == null || cfg.goalType != goalType) {
                continue;
            }
            if (cfg.targetId != 0 && cfg.targetId != targetId) {
                continue;
            }
            int updatedVal = (goalType == 2)
                    ? Math.max(progress.getProgress(), amountOrLevel)
                    : (progress.getProgress() + amountOrLevel);
            if (updatedVal >= cfg.targetCount) {
                progress.setProgress(cfg.targetCount);
                progress.setState(1);
            } else {
                progress.setProgress(updatedVal);
            }
            changed = true;
        }

        // 2. 进度发生变化时向客户端全量推送最新任务列表
        if (changed) {
            QuestUpdatePush.Builder push = QuestUpdatePush.newBuilder();
            for (QuestProgressDoc q : role.getQuests()) {
                push.addQuests(q.toProto());
            }
            playerSyncManager.postToClient(player, push.build());
        }
    }

    /*
     功能：为角色解锁指定称号，若当前未佩戴任何称号则自动佩戴。
     */
    public void unlockTitle(Player player, int titleId) {
        if (titleId <= 0 || LegendConfigModule.getTitle(titleId) == null) {
            return;
        }
        DbRole role = player.getDbRole();
        if (!role.getUnlockedTitles().contains(titleId)) {
            role.getUnlockedTitles().add(titleId);
            if (role.getEquippedTitleId() == 0) {
                role.setEquippedTitleId(titleId);
            }
        }
    }

    private void ensureAllQuestsInitialized(DbRole role) {
        List<Integer> existingIds = new ArrayList<>();
        for (QuestProgressDoc q : role.getQuests()) {
            existingIds.add(q.getQuestId());
        }
        for (QuestConfig cfg : LegendConfigModule.getOrderedQuests()) {
            if (!existingIds.contains(cfg.id)) {
                role.getQuests().add(new QuestProgressDoc(cfg.id, 0, 0));
            }
        }
    }
}
