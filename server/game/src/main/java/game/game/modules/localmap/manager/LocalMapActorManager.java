package game.game.modules.localmap.manager;

import com.google.protobuf.Message;
import game.common.actor.ActorManagerService;
import game.common.concurrent.VirtualExecutors;
import game.common.mapengine.IMapTransport;
import game.common.mapengine.ISubLineLifecycleCallback;
import game.common.mapengine.MapLineIdCodec;
import game.common.mapengine.MapWorldEngine;
import game.common.mapengine.SubLineRegistry;
import game.common.mapengine.SubLineRouteResult;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.proto.ClientMsgProtocol;
import game.common.service.IService;
import game.common.time.GameClock;
import game.common.xls.MapConfig;
import game.game.modules.localmap.actor.LocalMapActor;
import game.game.modules.localmap.actor.LocalMapActorId;
import game.game.modules.localmap.actor.LocalMapActorState;
import game.game.modules.player.PlayerService;
import game.proto.ErrorCode;
import game.proto.MapEnterResp;
import game.proto.MapInspectPlayerResp;
import game.proto.MapLineInfo;
import game.proto.MsgId;
import game.proto.SystemMarqueePush;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.MapActorChatAnswer;
import game.rpc.proto.MapActorChatAsk;
import game.rpc.proto.MapActorDropItemAnswer;
import game.rpc.proto.MapActorDropItemAsk;
import game.rpc.proto.MapActorEnterAnswer;
import game.rpc.proto.MapActorEnterAsk;
import game.rpc.proto.MapActorGmSpawnBossAnswer;
import game.rpc.proto.MapActorGmSpawnBossAsk;
import game.rpc.proto.MapActorInitAnswer;
import game.rpc.proto.MapActorInitAsk;
import game.rpc.proto.MapActorInspectAnswer;
import game.rpc.proto.MapActorInspectAsk;
import game.rpc.proto.MapActorLeaveAnswer;
import game.rpc.proto.MapActorLeaveAsk;
import game.rpc.proto.MapActorMoveAnswer;
import game.rpc.proto.MapActorMoveAsk;
import game.rpc.proto.MapActorPickItemAnswer;
import game.rpc.proto.MapActorPickItemAsk;
import game.rpc.proto.MapActorRespawnAnswer;
import game.rpc.proto.MapActorRespawnAsk;
import game.rpc.proto.MapActorShutdownAnswer;
import game.rpc.proto.MapActorShutdownAsk;
import game.rpc.proto.MapActorSyncPlayerAnswer;
import game.rpc.proto.MapActorSyncPlayerAsk;
import game.rpc.proto.MapActorTickAnswer;
import game.rpc.proto.MapActorTickAsk;
import game.rpc.proto.MapActorUsePotionAnswer;
import game.rpc.proto.MapActorUsePotionAsk;
import game.rpc.proto.MapActorUseSkillAnswer;
import game.rpc.proto.MapActorUseSkillAsk;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：本服常驻大世界地图（map1 比奇主城、map2 盟重荒野）Actor 生命周期与 200ms Tick 驱动管理器。
 */
public final class LocalMapActorManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(LocalMapActorManager.class);
    private static final int TICK_INTERVAL_MILLIS = 200;
    private static final long SUBLINE_COLLECT_INTERVAL_SECONDS = 10L;

    // 投递与广播本服 LocalMapActor 协议消息
    private ActorManagerService actorManagerService;
    // 同进程直投场景推送、世界公告与战斗结算回调至 PlayerActor
    private PlayerService playerService;

    private volatile ScheduledFuture<?> tickTask;
    private volatile ScheduledFuture<?> subLineCollectTask;
    private final SubLineRegistry subLineRegistry = new SubLineRegistry(new ISubLineLifecycleCallback() {
        @Override
        public boolean ensureMapActorStarted(int mapId, int lineId, long mapIndex) {
            MapActorInitAnswer ans = actorManagerService.callProto(
                    new LocalMapActorId(mapIndex),
                    MapActorInitAsk.newBuilder()
                            .setMapId(mapId)
                            .setMapIndex(mapIndex)
                            .setLineId(lineId)
                            .setIsCopy(false)
                            .setIsCross(false)
                            .build()
            );
            return ans != null && ans.getOk();
        }

        @Override
        public void shutdownMapActor(int mapId, int lineId, long mapIndex, String reason) {
            actorManagerService.postProto(
                    new LocalMapActorId(mapIndex),
                    MapActorShutdownAsk.newBuilder().setReason(reason).build()
            );
        }
    });
    private final IMapTransport localTransport = new IMapTransport() {
        @Override
        public void sendToPlayer(long roleId, int sectorId, Message clientPush) {
            MsgId msgId = ClientMsgProtocol.resolveOutboundMsgId(clientPush);
            playerService.postPlayerActorPush(GamePushPlayerAsk.newBuilder()
                    .setRoleId(roleId)
                    .setMsgId(msgId)
                    .setBody(clientPush.toByteString())
                    .build());
        }

        @Override
        public void broadcastMarquee(String text, String category, boolean crossAllServers) {
            SystemMarqueePush marquee = SystemMarqueePush.newBuilder()
                    .setText(text)
                    .setCategory(category)
                    .build();
            playerService.broadcastOnlinePlayers(GameBroadcastAsk.newBuilder()
                    .setMsgId(MsgId.MsgSystemMarqueePush)
                    .setBody(marquee.toByteString())
                    .build());
        }

        @Override
        public void sendCallback(int targetSectorId, GameMapCallbackAsk callback) {
            playerService.postPlayerActorMapCallback(callback);
        }

        @Override
        public void onCopyMapExpiredOrEmpty(long mapIndex) {
            // 本服常驻大地图由 SubLineRegistry 统一管理动态分线回收
        }

        @Override
        public void onLineRuntimeStateChanged(
                int mapId,
                int lineId,
                int onlineCount,
                boolean hasBoss,
                boolean bossAlive,
                String bossName,
                long bossRespawnAtMillis
        ) {
            subLineRegistry.updateRuntimeState(mapId, lineId, onlineCount, hasBoss, bossAlive, bossName, bossRespawnAtMillis);
        }
    };

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
        playerService = PlayerService.getIns();
    }

    @Override
    public void onShutdown() {
        ScheduledFuture<?> current = tickTask;
        tickTask = null;
        if (current != null) {
            current.cancel(false);
        }
        ScheduledFuture<?> collect = subLineCollectTask;
        subLineCollectTask = null;
        if (collect != null) {
            collect.cancel(false);
        }
    }

    public void startLocalMapsAndTicker() {
        for (MapConfig cfg : LegendConfigModule.getAllMaps().values()) {
            if (cfg.isCross == 0 && cfg.isCopy == 0) {
                subLineRegistry.initBaseLines(cfg);
                logger.info("本服大世界地图基础分线启动完成: mapId={}, name={}, initLines={}, maxLines={}",
                        cfg.id, cfg.name, MapLineIdCodec.resolveInitLines(cfg), MapLineIdCodec.resolveMaxLines(cfg));
            }
        }
        tickTask = VirtualExecutors.scheduler().scheduleAtFixedRate(
                () -> actorManagerService.broadcastProto(
                        LocalMapActorId.class,
                        MapActorTickAsk.newBuilder()
                                .setNowMillis(GameClock.nowMillis())
                                .setDtMillis(TICK_INTERVAL_MILLIS)
                                .build()
                ),
                TICK_INTERVAL_MILLIS,
                TICK_INTERVAL_MILLIS,
                TimeUnit.MILLISECONDS
        );
        subLineCollectTask = VirtualExecutors.scheduler().scheduleAtFixedRate(
                () -> subLineRegistry.collectIdleDynamicLines(GameClock.nowMillis()),
                SUBLINE_COLLECT_INTERVAL_SECONDS,
                SUBLINE_COLLECT_INTERVAL_SECONDS,
                TimeUnit.SECONDS
        );
    }

    public SubLineRouteResult routeLocalLine(
            int mapId,
            int preferredLineId,
            boolean requireExactLine,
            boolean ignoreLoad
    ) {
        return subLineRegistry.routeAndReserve(mapId, preferredLineId, requireExactLine, ignoreLoad);
    }

    public List<MapLineInfo> queryLocalLines(int mapId) {
        return subLineRegistry.queryActiveLines(mapId);
    }

    public boolean releaseLineReservation(int mapId, int lineId, long reservationToken) {
        return subLineRegistry.releaseReservation(mapId, lineId, reservationToken);
    }

    public void shutdownAllLocalMaps(String reason) {
        onShutdown();
        actorManagerService.finalizeProto(
                LocalMapActorId.class,
                MapActorShutdownAsk.newBuilder().setReason(reason).build()
        );
    }

    public MapActorEnterAnswer enterMap(MapActorEnterAsk ask) {
        MapActorEnterAnswer ans = actorManagerService.callProto(new LocalMapActorId(ask.getMapIndex()), ask);
        if (ans != null) {
            return ans;
        }
        return MapActorEnterAnswer.newBuilder()
                .setResp(MapEnterResp.newBuilder().setCode(ErrorCode.MapNotFound).build())
                .build();
    }

    public MapActorLeaveAnswer leaveMap(MapActorLeaveAsk ask) {
        MapActorLeaveAnswer ans = actorManagerService.callProto(new LocalMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorLeaveAnswer.newBuilder().setOk(false).build();
    }

    public MapActorMoveAnswer move(MapActorMoveAsk ask) {
        MapActorMoveAnswer ans = actorManagerService.callProto(new LocalMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorMoveAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public MapActorUseSkillAnswer useSkill(MapActorUseSkillAsk ask) {
        MapActorUseSkillAnswer ans = actorManagerService.callProto(new LocalMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public MapActorPickItemAnswer pickItem(MapActorPickItemAsk ask) {
        MapActorPickItemAnswer ans = actorManagerService.callProto(new LocalMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public void postDropItem(MapActorDropItemAsk ask) {
        actorManagerService.postProto(new LocalMapActorId(ask.getMapIndex()), ask);
    }

    public MapActorUsePotionAnswer usePotion(MapActorUsePotionAsk ask) {
        MapActorUsePotionAnswer ans = actorManagerService.callProto(new LocalMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorUsePotionAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public void postSyncPlayer(MapActorSyncPlayerAsk ask) {
        actorManagerService.postProto(new LocalMapActorId(ask.getMapIndex()), ask);
    }

    public MapActorInspectAnswer inspectPlayer(MapActorInspectAsk ask) {
        MapActorInspectAnswer ans = actorManagerService.callProto(new LocalMapActorId(ask.getMapIndex()), ask);
        if (ans != null) {
            return ans;
        }
        return MapActorInspectAnswer.newBuilder()
                .setResp(MapInspectPlayerResp.newBuilder().setCode(ErrorCode.MapNotFound).build())
                .build();
    }

    public MapActorChatAnswer mapChat(MapActorChatAsk ask) {
        MapActorChatAnswer ans = actorManagerService.callProto(new LocalMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorChatAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public MapActorRespawnAnswer respawn(MapActorRespawnAsk ask) {
        MapActorRespawnAnswer ans = actorManagerService.callProto(new LocalMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorRespawnAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public MapActorGmSpawnBossAnswer gmSpawnBoss(MapActorGmSpawnBossAsk ask) {
        MapActorGmSpawnBossAnswer ans = actorManagerService.callProto(new LocalMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorGmSpawnBossAnswer.newBuilder().setOk(false).setMessage("目标地图不存在").build();
    }

    // ==================== Actor 邮箱内处理 ====================

    public MapActorInitAnswer handleMapInit(LocalMapActor actor, MapActorInitAsk ask, boolean spawning) {
        if (!spawning && actor.hasState()) {
            return MapActorInitAnswer.newBuilder().setOk(true).build();
        }
        MapWorldEngine engine = new MapWorldEngine(
                ask.getMapId(),
                ask.getMapIndex(),
                ask.getLineId(),
                false,
                false,
                ask.getAllowedRoleIdsList(),
                localTransport
        );
        actor.setState(new LocalMapActorState(engine));
        if (ask.getLineId() > 0) {
            int mapId = ask.getMapId();
            int lineId = ask.getLineId();
            actor.onClose(() -> subLineRegistry.onMapActorClosed(mapId, lineId));
        }
        return MapActorInitAnswer.newBuilder().setOk(true).build();
    }

    public MapActorEnterAnswer handleMapEnter(LocalMapActor actor, MapActorEnterAsk ask) {
        MapWorldEngine engine = actor.getState().getEngine();
        MapEnterResp resp = engine.enterPlayer(ask.getPlayer());
        if (ask.getReservationToken() > 0L && engine.getLineId() > 0) {
            subLineRegistry.releaseReservation(engine.getMapId(), engine.getLineId(), ask.getReservationToken());
        }
        return MapActorEnterAnswer.newBuilder().setResp(resp).build();
    }

    public MapActorLeaveAnswer handleMapLeave(LocalMapActor actor, MapActorLeaveAsk ask) {
        return MapActorLeaveAnswer.newBuilder().setOk(actor.getState().getEngine().leavePlayer(ask.getRoleId())).build();
    }

    public MapActorMoveAnswer handleMapMove(LocalMapActor actor, MapActorMoveAsk ask) {
        return MapActorMoveAnswer.newBuilder().setCode(actor.getState().getEngine().movePlayer(ask)).build();
    }

    public MapActorUseSkillAnswer handleMapUseSkill(LocalMapActor actor, MapActorUseSkillAsk ask) {
        return actor.getState().getEngine().useSkill(ask);
    }

    public MapActorPickItemAnswer handleMapPickItem(LocalMapActor actor, MapActorPickItemAsk ask) {
        return actor.getState().getEngine().pickItem(ask.getRoleId(), ask.getEntityId());
    }

    public MapActorDropItemAnswer handleMapDropItem(LocalMapActor actor, MapActorDropItemAsk ask) {
        return MapActorDropItemAnswer.newBuilder()
                .setOk(actor.getState().getEngine().dropItemFromPlayer(ask.getRoleId(), ask.getItemId(), ask.getNum()))
                .build();
    }

    public MapActorUsePotionAnswer handleMapUsePotion(LocalMapActor actor, MapActorUsePotionAsk ask) {
        return actor.getState().getEngine().usePotion(ask.getRoleId(), ask.getItemId());
    }

    public MapActorSyncPlayerAnswer handleMapSyncPlayer(LocalMapActor actor, MapActorSyncPlayerAsk ask) {
        return MapActorSyncPlayerAnswer.newBuilder()
                .setOk(actor.getState().getEngine().syncPlayerSnapshot(ask.getPlayer()))
                .build();
    }

    public MapActorInspectAnswer handleMapInspect(LocalMapActor actor, MapActorInspectAsk ask) {
        return MapActorInspectAnswer.newBuilder().setResp(actor.getState().getEngine().inspectPlayer(ask.getEntityId())).build();
    }

    public MapActorChatAnswer handleMapChat(LocalMapActor actor, MapActorChatAsk ask) {
        return MapActorChatAnswer.newBuilder().setCode(actor.getState().getEngine().broadcastMapChat(ask.getMsg())).build();
    }

    public MapActorRespawnAnswer handleMapRespawn(LocalMapActor actor, MapActorRespawnAsk ask) {
        return actor.getState().getEngine().respawnPlayer(ask.getRoleId(), ask.getInPlace());
    }

    public MapActorGmSpawnBossAnswer handleMapGmSpawnBoss(LocalMapActor actor, MapActorGmSpawnBossAsk ask) {
        String msg = actor.getState().getEngine().gmSpawnBoss();
        return MapActorGmSpawnBossAnswer.newBuilder().setOk(true).setMessage(msg).build();
    }

    public MapActorTickAnswer handleMapTick(LocalMapActor actor, MapActorTickAsk ask) {
        actor.getState().getEngine().tick(ask.getNowMillis(), ask.getDtMillis());
        return MapActorTickAnswer.newBuilder().setOk(true).build();
    }

    public MapActorShutdownAnswer handleMapShutdown(LocalMapActor actor, MapActorShutdownAsk ask) {
        actor.close();
        return MapActorShutdownAnswer.newBuilder().setOk(true).build();
    }
}
