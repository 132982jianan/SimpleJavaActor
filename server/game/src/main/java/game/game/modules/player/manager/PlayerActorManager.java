package game.game.modules.player.manager;

import game.common.actor.ActorManagerService;
import game.common.db.DbRole;
import game.common.db.model.BagItemDoc;
import game.common.db.model.MailDoc;
import game.common.db.model.QuestProgressDoc;
import game.common.mapengine.MapLineIdCodec;
import game.common.mapengine.MapWorldEngine;
import game.common.mapengine.SubLineRouteResult;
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
import game.game.modules.event.model.PlayerMinuteHeartbeatEventData;
import game.game.modules.localmap.LocalMapService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.actor.PlayerActorId;
import game.game.modules.player.actor.PlayerActorState;
import game.game.modules.player.model.Player;
import game.proto.ClientMsg;
import game.proto.ErrorCode;
import game.proto.MailNewPush;
import game.proto.MapCopyMatchSuccessPush;
import game.proto.MapSwitchPush;
import game.proto.PlayerLoginFinishPush;
import game.proto.PlayerLoginResp;
import game.proto.QuestUpdatePush;
import game.rpc.proto.CenterPlayerOfflineAsk;
import game.rpc.proto.CenterPlayerOnlineAnswer;
import game.rpc.proto.CenterPlayerOnlineAsk;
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
import game.rpc.proto.MapActorLeaveAsk;
import game.rpc.proto.MapReleaseLineReserveAsk;
import game.rpc.proto.PlayerClientMsgAsk;
import game.rpc.proto.PlayerLoginAnswer;
import game.rpc.proto.PlayerLoginAsk;
import game.rpc.proto.PlayerLogoutAsk;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：PlayerActor 核心生命周期、上线/下线、地图回调结算、经验升级、背包/邮件/任务/称号共通变更与跨服通知管理器。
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
    // 离图清理本服地图上的玩家实体
    private LocalMapService localMapService;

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
        localMapService = LocalMapService.getIns();
    }

    public PlayerLoginAnswer callPlayerActorLogin(long roleId, PlayerLoginAsk ask) {
        PlayerLoginAnswer answer = actorManagerService.callProto(new PlayerActorId(roleId), ask);
        return answer != null ? answer : PlayerLoginAnswer.newBuilder().setOk(false).build();
    }

    public void callPlayerActorLogout(long roleId, PlayerLogoutAsk ask) {
        actorManagerService.callProto(new PlayerActorId(roleId), ask);
    }

    public void postPlayerActorClientMsg(long roleId, PlayerClientMsgAsk ask) {
        actorManagerService.postProto(new PlayerActorId(roleId), ask);
    }

    public void postPlayerActorHeartbeat(long roleId) {
        actorManagerService.postProto(new PlayerActorId(roleId), game.rpc.proto.PlayerHeartbeatAsk.getDefaultInstance());
    }

    public GamePushPlayerAnswer postPlayerActorPush(GamePushPlayerAsk ask) {
        boolean ok = actorManagerService.postProto(new PlayerActorId(ask.getRoleId()), ask);
        return GamePushPlayerAnswer.newBuilder().setOk(ok).build();
    }

    public GameBroadcastAnswer broadcastOnlinePlayers(GameBroadcastAsk ask) {
        int delivered = actorManagerService.broadcastProto(PlayerActorId.class, ask);
        return GameBroadcastAnswer.newBuilder().setDeliveredCount(delivered).build();
    }

    public GameMapCallbackAnswer postPlayerActorMapCallback(GameMapCallbackAsk ask) {
        boolean ok = actorManagerService.postProto(new PlayerActorId(ask.getRoleId()), ask);
        return GameMapCallbackAnswer.newBuilder().setOk(ok).build();
    }

    public GameTeamOrMatchNotifyAnswer postPlayerActorTeamOrMatchNotify(GameTeamOrMatchNotifyAsk ask) {
        boolean ok = actorManagerService.postProto(new PlayerActorId(ask.getRoleId()), ask);
        return GameTeamOrMatchNotifyAnswer.newBuilder().setOk(ok).build();
    }

    // ==================== PlayerActor 邮箱内串行处理 ====================

    public PlayerLoginAnswer handleLogin(PlayerActor actor, PlayerLoginAsk ask) {
        long roleId = ask.getRoleId();
        DbRole dbRole = Db.dbRole.findOne(roleId);
        if (dbRole == null || dbRole.isDeleted()) {
            actor.close();
            return PlayerLoginAnswer.newBuilder().setOk(false).build();
        }
        // 确保配置表中新增任务已补齐到老角色存档
        ensureAllQuestsInitialized(dbRole);

        // 若上次停留在动态副本或跨服图，安全回迁至比奇主城安全区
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

        Player player = new Player(dbRole, ask.getSessionId(), dbRole);
        actor.setState(new PlayerActorState(player));
        playerSaveManager.scheduleProfileSave(actor);

        // 登记 Redis 在线与 Center 全区服索引（自动恢复队伍归属）
        playerOnlineService.setPlayerOnline(roleId, ask.getSectorId());
        int initialOnlineLineId = Math.max(MapLineIdCodec.LINE_START, savedLineId);
        CenterPlayerOnlineAnswer centerOnline = Cluster.callCenter(stub -> stub.playerOnline(
                CenterPlayerOnlineAsk.newBuilder()
                        .setRoleId(roleId)
                        .setSectorId(ask.getSectorId())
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

        // 重登分线恢复（参考 rj redirectScene）：优先回原分线 -> 原线不可用则优先跟队长分线 -> 自动分配最小未满分线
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

        // 执行登录跨天同步
        playerDailyResetManager.synchronize(player, true);
        playerSaveManager.saveChangedProfile(player);

        // 同步排行榜并推送 PlayerLoginResp -> PlayerLoginFinishPush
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

        logger.info("传奇角色上线成功: roleId={}, nickname={}, sector={}服, mapId={}, lineId={}",
                roleId, dbRole.getNickname(), ask.getSectorId(), dbRole.getMapId(), player.getCurrentLineId());
        return PlayerLoginAnswer.newBuilder().setOk(true).build();
    }

    public void handleLogout(PlayerActor actor, PlayerLogoutAsk ask) {
        if (!actor.hasState()) {
            actor.close();
            return;
        }
        Player player = actor.getState().getPlayer();
        if (ask.getSessionId() > 0 && player.getSessionId() != ask.getSessionId()) {
            return;
        }
        // 1. 离开当前所在地图（本服或跨服 Map 节点）
        leaveCurrentMap(player);
        // 2. 通知 Center 下线与清理 Redis 在线快照
        Cluster.postCenter(stub -> stub.playerOffline(CenterPlayerOfflineAsk.newBuilder()
                .setRoleId(player.getPlayerId())
                .setSectorId(player.getSectorId())
                .build()));
        playerOnlineService.removePlayerOnline(player.getPlayerId());
        // 3. 强制重试存盘
        playerSaveManager.saveProfileOnLogout(player);
        actor.close();
    }

    public void handleClientMsg(PlayerActor actor, PlayerClientMsgAsk ask) {
        if (!actor.hasState()) {
            return;
        }
        Player player = actor.getState().getPlayer();
        if (player.getSessionId() != ask.getSessionId()) {
            return;
        }
        AbsPlayerRequestHandler<PlayerActor, ?> handler = playerRequestRegistry.find(ask.getMsgId(), PlayerActor.class);
        if (handler == null) {
            logger.warn("未找到 PlayerActor 客户端协议处理器: roleId={}, msgId={}", player.getPlayerId(), ask.getMsgId());
            return;
        }
        boolean ok = handler.dispatchPlayerRequest(actor, ask.getBody(), player.getAccountId(), player.getPlayerId());
        if (!ok) {
            ClientMsg invalidReply = ClientMsgProtocol.buildInvalidRequestReply(ask.getMsgId());
            playerSyncManager.postBytesToClient(player, invalidReply.getMsgId(), invalidReply.getBody());
        }
    }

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

    public void handleCheckDay(PlayerActor actor) {
        if (actor.hasState()) {
            playerDailyResetManager.synchronize(actor.getState().getPlayer(), false);
        }
    }

    public void handleSaveProfile(PlayerActor actor) {
        if (actor.hasState()) {
            playerSaveManager.saveChangedProfile(actor.getState().getPlayer());
        }
    }

    public void handlePushToPlayer(PlayerActor actor, GamePushPlayerAsk ask) {
        if (actor.hasState()) {
            playerSyncManager.postBytesToClient(actor.getState().getPlayer(), ask.getMsgId(), ask.getBody());
        }
    }

    public void handleBroadcastOnline(PlayerActor actor, GameBroadcastAsk ask) {
        if (actor.hasState()) {
            playerSyncManager.postBytesToClient(actor.getState().getPlayer(), ask.getMsgId(), ask.getBody());
        }
    }

    /*
     功能：在 PlayerActor 邮箱内串行处理来自本服或跨服 MapActor 的战斗结算回调。
     */
    public void handleMapCallback(PlayerActor actor, GameMapCallbackAsk ask) {
        if (!actor.hasState()) {
            return;
        }
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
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
                }
                playerSyncManager.syncFullPlayerState(player, leveledUp);
            }
            case MapWorldEngine.CALLBACK_PICK_ITEM -> {
                addItemOrDeliverMail(player, ask.getItemId(), ask.getItemNum(), "背包已满掉落补发");
                playerSyncManager.syncFullPlayerState(player, false);
            }
            case MapWorldEngine.CALLBACK_CLEAR_EQUIP -> {
                role.getEquip().setByType(ask.getEquipTypeToClear(), 0);
                playerSyncManager.syncFullPlayerState(player, true);
            }
            case MapWorldEngine.CALLBACK_BOSS_REWARD_MAIL -> {
                deliverMail(player, ask.getMailTitle(), ask.getMailContent(),
                        ask.getMailGold(), ask.getItemId(), ask.getItemNum());
                recordQuestProgress(player, 6, ask.getMonsterId(), 1);
                playerSyncManager.syncFullPlayerState(player, false);
            }
            default -> {
            }
        }
    }

    /*
     功能：处理来自 Center 的队伍变更或跨服副本匹配成功通知。
     */
    public void handleTeamOrMatchNotify(PlayerActor actor, GameTeamOrMatchNotifyAsk ask) {
        if (!actor.hasState()) {
            return;
        }
        Player player = actor.getState().getPlayer();
        if (ask.getNotifyType() == 1) {
            player.setTeamId(ask.getTeamId());
            playerSyncManager.syncFullPlayerState(player, true);
        } else if (ask.getNotifyType() == 2) {
            leaveCurrentMap(player);
            player.setMatchingCopyDoorId(0);
            player.bindCrossMap(ask.getMapId(), ask.getMapIndex(), ask.getMapNodeId(), ask.getSpawnX(), ask.getSpawnY());
            recordQuestProgress(player, 5, ask.getMapId(), 1);
            playerSyncManager.postToClient(player, MapCopyMatchSuccessPush.newBuilder()
                    .setDoorId(ask.getDoorId())
                    .setMapId(ask.getMapId())
                    .setMapIndex(ask.getMapIndex())
                    .build());
            playerSyncManager.postToClient(player, MapSwitchPush.newBuilder()
                    .setMapId(ask.getMapId())
                    .setMapIndex(ask.getMapIndex())
                    .setIsCross(true)
                    .setLineId(0)
                    .setReason("跨服副本匹配成功，传送进入【魔龙巢穴】！")
                    .build());
            playerSyncManager.syncFullPlayerState(player, false);
        }
    }

    // ==================== 供同进程各领域 Service 复用的角色核心变更原语 ====================

    public void leaveCurrentMap(Player player) {
        long pendingToken = player.consumePendingLineReservationToken();
        if (pendingToken > 0L && player.getCurrentLineId() > 0) {
            if (player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0) {
                Cluster.postMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.releaseLineReservation(
                        MapReleaseLineReserveAsk.newBuilder()
                                .setMapId(player.getDbRole().getMapId())
                                .setLineId(player.getCurrentLineId())
                                .setReservationToken(pendingToken)
                                .build()
                ));
            } else if (localMapService != null) {
                localMapService.releaseLineReservation(
                        player.getDbRole().getMapId(),
                        player.getCurrentLineId(),
                        pendingToken
                );
            }
        }
        if (!player.isEnteredMap()) {
            return;
        }
        MapActorLeaveAsk leaveAsk = MapActorLeaveAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .build();
        if (player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0) {
            Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.leaveMap(leaveAsk));
        } else {
            localMapService.leaveMap(leaveAsk);
        }
        player.setEnteredMap(false);
    }

    private SubLineRouteResult resolveLoginLocalLine(Player player, int mapId, int savedLineId) {
        if (localMapService == null) {
            return null;
        }
        // 1. 优先恢复上次下线所在分线（若有效且未满）
        if (savedLineId > 0) {
            SubLineRouteResult exact = localMapService.routeLocalLine(mapId, savedLineId, true, false);
            if (exact != null && exact.isOk()) {
                return exact;
            }
        }
        // 2. 原分线不可用/满员时，若在队伍中且队长在同一服同一张图，优先跟随队长分线（忽略软上限）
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
                SubLineRouteResult follow = localMapService.routeLocalLine(mapId, leaderLoc.getLineId(), false, true);
                if (follow != null && follow.isOk()) {
                    return follow;
                }
            }
        }
        // 3. 兜底自动选择最小编号未满分线（满载自动扩线）
        return localMapService.routeLocalLine(mapId, 0, false, false);
    }

    public boolean addExp(Player player, int delta) {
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
        boolean leveledUp = role.getLevel() > oldLv;
        if (leveledUp) {
            LegendConfigModule.ComputedRoleStats stats = LegendConfigModule.computeRoleStats(role);
            role.setHp(stats.hpMax());
            role.setMp(stats.mpMax());
            recordQuestProgress(player, 2, 0, role.getLevel());
        }
        return leveledUp;
    }

    public boolean addItemOrDeliverMail(Player player, int itemId, int num, String mailFallbackReason) {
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

    public MailDoc deliverMail(Player player, String title, String content, long gold, int itemId, int itemNum) {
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
        playerSyncManager.postToClient(player, MailNewPush.newBuilder().setMail(mail.toProto()).build());
        return mail;
    }

    public void recordQuestProgress(Player player, int goalType, int targetId, int amountOrLevel) {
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
        if (changed) {
            QuestUpdatePush.Builder push = QuestUpdatePush.newBuilder();
            for (QuestProgressDoc q : role.getQuests()) {
                push.addQuests(q.toProto());
            }
            playerSyncManager.postToClient(player, push.build());
        }
    }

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
