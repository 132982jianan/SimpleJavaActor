package game.map.modules.crossmap.manager;

import com.google.protobuf.Message;
import game.common.actor.ActorManagerService;
import game.common.concurrent.VirtualExecutors;
import game.common.mapengine.IMapTransport;
import game.common.mapengine.MapWorldEngine;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.nacos.NodeId;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.common.xls.MapConfig;
import game.map.modules.crossmap.actor.CrossMapActor;
import game.map.modules.crossmap.actor.CrossMapActorId;
import game.map.modules.crossmap.actor.CrossMapActorState;
import game.proto.ErrorCode;
import game.proto.MapEnterResp;
import game.proto.MapInspectPlayerResp;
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
import game.rpc.proto.MapCheckValidAnswer;
import game.rpc.proto.MapCheckValidAsk;
import game.rpc.proto.MapCreateCopyAnswer;
import game.rpc.proto.MapCreateCopyAsk;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：跨服地图 Actor 调度、生命周期、gRPC 回传传输与 200ms 心跳驱动管理器。
 */
public final class CrossMapActorManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(CrossMapActorManager.class);
    private static final int TICK_INTERVAL_MILLIS = 200;

    // 投递与广播跨服地图 Actor 协议消息
    private ActorManagerService actorManagerService;

    private volatile ScheduledFuture<?> tickTask;
    private final IMapTransport crossTransport = new IMapTransport() {
        @Override
        public void sendToPlayer(long roleId, int sectorId, Message clientPush) {
            MsgId msgId = ClientMsgProtocol.resolveOutboundMsgId(clientPush);
            GamePushPlayerAsk pushAsk = GamePushPlayerAsk.newBuilder()
                    .setRoleId(roleId)
                    .setMsgId(msgId)
                    .setBody(clientPush.toByteString())
                    .build();
            Cluster.postGame(new NodeId(sectorId), stub -> stub.pushToPlayer(pushAsk));
        }

        @Override
        public void broadcastMarquee(String text, String category, boolean crossAllServers) {
            SystemMarqueePush marquee = SystemMarqueePush.newBuilder()
                    .setText(text)
                    .setCategory(category)
                    .build();
            GameBroadcastAsk broadcastAsk = GameBroadcastAsk.newBuilder()
                    .setMsgId(MsgId.MsgSystemMarqueePush)
                    .setBody(marquee.toByteString())
                    .build();
            Cluster.postAllGame(stub -> stub.broadcastOnline(broadcastAsk));
        }

        @Override
        public void sendCallback(int targetSectorId, GameMapCallbackAsk callback) {
            Cluster.postGame(new NodeId(targetSectorId), stub -> stub.applyMapCallback(callback));
        }

        @Override
        public void onCopyMapExpiredOrEmpty(long mapIndex) {
            actorManagerService.postProto(
                    new CrossMapActorId(mapIndex),
                    MapActorShutdownAsk.newBuilder().setReason("跨服副本无人自动销毁").build()
            );
        }
    };

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
    }

    @Override
    public void onShutdown() {
        ScheduledFuture<?> current = tickTask;
        tickTask = null;
        if (current != null) {
            current.cancel(false);
        }
    }

    /*
     功能：启动本节点配置的跨服公共大地图（map4 沙巴克跨服秘境）并开启 200ms 场景 Tick 广播。
     */
    public void startPublicCrossMapsAndTicker() {
        for (MapConfig cfg : LegendConfigModule.getAllMaps().values()) {
            if (cfg.isCross == 1 && cfg.isCopy == 0) {
                MapActorInitAnswer ans = actorManagerService.callProto(
                        new CrossMapActorId(cfg.id),
                        MapActorInitAsk.newBuilder()
                                .setMapId(cfg.id)
                                .setMapIndex(cfg.id)
                                .setIsCopy(false)
                                .setIsCross(true)
                                .build()
                );
                logger.info("跨服公共大地图初始化完成: mapId={}, name={}, ok={}",
                        cfg.id, cfg.name, ans != null && ans.getOk());
            }
        }
        tickTask = VirtualExecutors.scheduler().scheduleAtFixedRate(
                () -> actorManagerService.broadcastProto(
                        CrossMapActorId.class,
                        MapActorTickAsk.newBuilder()
                                .setNowMillis(GameClock.nowMillis())
                                .setDtMillis(TICK_INTERVAL_MILLIS)
                                .build()
                ),
                TICK_INTERVAL_MILLIS,
                TICK_INTERVAL_MILLIS,
                TimeUnit.MILLISECONDS
        );
    }

    /*
     功能：创建动态跨服副本实例（map3 魔龙巢穴）。
     */
    public MapCreateCopyAnswer createCopyMap(MapCreateCopyAsk ask) {
        MapActorInitAnswer initAns = actorManagerService.callProto(
                new CrossMapActorId(ask.getMapIndex()),
                MapActorInitAsk.newBuilder()
                        .setMapId(ask.getMapId())
                        .setMapIndex(ask.getMapIndex())
                        .setIsCopy(true)
                        .setIsCross(true)
                        .addAllAllowedRoleIds(ask.getAllowedRoleIdsList())
                        .build()
        );
        return MapCreateCopyAnswer.newBuilder()
                .setOk(initAns != null && initAns.getOk())
                .build();
    }

    public MapCheckValidAnswer checkMapValid(MapCheckValidAsk ask) {
        MapCheckValidAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapCheckValidAnswer.newBuilder().setValid(false).build();
    }

    public MapActorEnterAnswer enterMap(MapActorEnterAsk ask) {
        MapActorEnterAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        if (ans != null) {
            return ans;
        }
        return MapActorEnterAnswer.newBuilder()
                .setResp(MapEnterResp.newBuilder().setCode(ErrorCode.MapNotFound).build())
                .build();
    }

    public MapActorLeaveAnswer leaveMap(MapActorLeaveAsk ask) {
        MapActorLeaveAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorLeaveAnswer.newBuilder().setOk(false).build();
    }

    public MapActorMoveAnswer move(MapActorMoveAsk ask) {
        MapActorMoveAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorMoveAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public MapActorUseSkillAnswer useSkill(MapActorUseSkillAsk ask) {
        MapActorUseSkillAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public MapActorPickItemAnswer pickItem(MapActorPickItemAsk ask) {
        MapActorPickItemAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public MapActorDropItemAnswer dropItem(MapActorDropItemAsk ask) {
        MapActorDropItemAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorDropItemAnswer.newBuilder().setOk(false).build();
    }

    public MapActorUsePotionAnswer usePotion(MapActorUsePotionAsk ask) {
        MapActorUsePotionAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorUsePotionAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public MapActorSyncPlayerAnswer syncPlayer(MapActorSyncPlayerAsk ask) {
        MapActorSyncPlayerAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorSyncPlayerAnswer.newBuilder().setOk(false).build();
    }

    public MapActorInspectAnswer inspectPlayer(MapActorInspectAsk ask) {
        MapActorInspectAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        if (ans != null) {
            return ans;
        }
        return MapActorInspectAnswer.newBuilder()
                .setResp(MapInspectPlayerResp.newBuilder().setCode(ErrorCode.MapNotFound).build())
                .build();
    }

    public MapActorChatAnswer mapChat(MapActorChatAsk ask) {
        MapActorChatAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorChatAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public MapActorRespawnAnswer respawn(MapActorRespawnAsk ask) {
        MapActorRespawnAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorRespawnAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    public MapActorGmSpawnBossAnswer gmSpawnBoss(MapActorGmSpawnBossAsk ask) {
        MapActorGmSpawnBossAnswer ans = actorManagerService.callProto(new CrossMapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorGmSpawnBossAnswer.newBuilder().setOk(false).setMessage("目标跨服地图不存在").build();
    }

    public void shutdownAllMaps(String reason) {
        onShutdown();
        actorManagerService.finalizeProto(
                CrossMapActorId.class,
                MapActorShutdownAsk.newBuilder().setReason(reason).build()
        );
    }

    // ==================== Actor 邮箱内串行处理方法 ====================

    public MapActorInitAnswer handleMapInit(CrossMapActor actor, MapActorInitAsk ask) {
        MapWorldEngine engine = new MapWorldEngine(
                ask.getMapId(),
                ask.getMapIndex(),
                ask.getIsCopy(),
                ask.getIsCross(),
                ask.getAllowedRoleIdsList(),
                crossTransport
        );
        actor.setState(new CrossMapActorState(engine));
        return MapActorInitAnswer.newBuilder().setOk(true).build();
    }

    public MapCheckValidAnswer handleMapCheckValid(CrossMapActor actor, MapCheckValidAsk ask) {
        MapWorldEngine engine = actor.getState().getEngine();
        boolean valid = engine.getMapId() == ask.getMapId() && engine.isPlayerAllowed(ask.getRoleId());
        return MapCheckValidAnswer.newBuilder().setValid(valid).build();
    }

    public MapActorEnterAnswer handleMapEnter(CrossMapActor actor, MapActorEnterAsk ask) {
        return MapActorEnterAnswer.newBuilder()
                .setResp(actor.getState().getEngine().enterPlayer(ask.getPlayer()))
                .build();
    }

    public MapActorLeaveAnswer handleMapLeave(CrossMapActor actor, MapActorLeaveAsk ask) {
        return MapActorLeaveAnswer.newBuilder()
                .setOk(actor.getState().getEngine().leavePlayer(ask.getRoleId()))
                .build();
    }

    public MapActorMoveAnswer handleMapMove(CrossMapActor actor, MapActorMoveAsk ask) {
        return MapActorMoveAnswer.newBuilder()
                .setCode(actor.getState().getEngine().movePlayer(ask))
                .build();
    }

    public MapActorUseSkillAnswer handleMapUseSkill(CrossMapActor actor, MapActorUseSkillAsk ask) {
        return actor.getState().getEngine().useSkill(ask);
    }

    public MapActorPickItemAnswer handleMapPickItem(CrossMapActor actor, MapActorPickItemAsk ask) {
        return actor.getState().getEngine().pickItem(ask.getRoleId(), ask.getEntityId());
    }

    public MapActorDropItemAnswer handleMapDropItem(CrossMapActor actor, MapActorDropItemAsk ask) {
        return MapActorDropItemAnswer.newBuilder()
                .setOk(actor.getState().getEngine().dropItemFromPlayer(ask.getRoleId(), ask.getItemId(), ask.getNum()))
                .build();
    }

    public MapActorUsePotionAnswer handleMapUsePotion(CrossMapActor actor, MapActorUsePotionAsk ask) {
        return actor.getState().getEngine().usePotion(ask.getRoleId(), ask.getItemId());
    }

    public MapActorSyncPlayerAnswer handleMapSyncPlayer(CrossMapActor actor, MapActorSyncPlayerAsk ask) {
        return MapActorSyncPlayerAnswer.newBuilder()
                .setOk(actor.getState().getEngine().syncPlayerSnapshot(ask.getPlayer()))
                .build();
    }

    public MapActorInspectAnswer handleMapInspect(CrossMapActor actor, MapActorInspectAsk ask) {
        return MapActorInspectAnswer.newBuilder()
                .setResp(actor.getState().getEngine().inspectPlayer(ask.getEntityId()))
                .build();
    }

    public MapActorChatAnswer handleMapChat(CrossMapActor actor, MapActorChatAsk ask) {
        return MapActorChatAnswer.newBuilder()
                .setCode(actor.getState().getEngine().broadcastMapChat(ask.getMsg()))
                .build();
    }

    public MapActorRespawnAnswer handleMapRespawn(CrossMapActor actor, MapActorRespawnAsk ask) {
        return actor.getState().getEngine().respawnPlayer(ask.getRoleId(), ask.getInPlace());
    }

    public MapActorGmSpawnBossAnswer handleMapGmSpawnBoss(CrossMapActor actor, MapActorGmSpawnBossAsk ask) {
        String msg = actor.getState().getEngine().gmSpawnBoss();
        return MapActorGmSpawnBossAnswer.newBuilder().setOk(true).setMessage(msg).build();
    }

    public MapActorTickAnswer handleMapTick(CrossMapActor actor, MapActorTickAsk ask) {
        actor.getState().getEngine().tick(ask.getNowMillis(), ask.getDtMillis());
        return MapActorTickAnswer.newBuilder().setOk(true).build();
    }

    public MapActorShutdownAnswer handleMapShutdown(CrossMapActor actor, MapActorShutdownAsk ask) {
        logger.info("关闭跨服地图 Actor: mapIndex={}, reason={}", actor.getActorId().mapIndex(), ask.getReason());
        actor.close();
        return MapActorShutdownAnswer.newBuilder().setOk(true).build();
    }
}
