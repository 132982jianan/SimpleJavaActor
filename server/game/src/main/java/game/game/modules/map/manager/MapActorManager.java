package game.game.modules.map.manager;

import com.google.protobuf.Message;
import game.common.actor.ActorManagerService;
import game.common.concurrent.VirtualExecutors;
import game.game.modules.map.engine.IMapTransport;
import game.game.modules.map.engine.ISubLineLifecycleCallback;
import game.game.modules.map.engine.MapLineIdCodec;
import game.game.modules.map.engine.MapWorldEngine;
import game.game.modules.map.engine.SubLineRegistry;
import game.game.modules.map.engine.SubLineRouteResult;
import game.common.modules.legend.config.LegendConfigModule;
import game.game.modules.map.actor.MapActor;
import game.game.modules.map.actor.MapActorId;
import game.game.modules.map.actor.MapActorState;
import game.common.service.IService;
import game.common.time.GameClock;
import game.common.xls.MapConfig;
import game.proto.ErrorCode;
import game.proto.MapEnterResp;
import game.proto.MapInspectPlayerResp;
import game.proto.MapLineInfo;
import game.rpc.proto.GameMapCallbackAsk;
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
import game.rpc.proto.MapQueryLinesAnswer;
import game.rpc.proto.MapQueryLinesAsk;
import game.rpc.proto.MapReleaseLineReserveAnswer;
import game.rpc.proto.MapReleaseLineReserveAsk;
import game.rpc.proto.MapRouteLineAnswer;
import game.rpc.proto.MapRouteLineAsk;
import java.util.List;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：统一地图 Actor 生命周期、静态分线调度、200ms Tick 驱动与邮箱消息处理管理器（本服 Game 与跨服 Map 节点共用，仅通过注入的 IMapTransport 区分通信方式）。
 */
public final class MapActorManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(MapActorManager.class);
    // 场景战斗与 AI 心跳周期（毫秒）
    private static final int TICK_INTERVAL_MILLIS = 200;
    // 空闲动态分线巡检回收周期（秒）
    private static final long SUBLINE_COLLECT_INTERVAL_SECONDS = 10L;

    // 投递与广播统一 MapActor 协议消息
    private ActorManagerService actorManagerService;

    // 当前节点是否为跨服地图模式（Game 节点为 false，Map 节点为 true）
    private volatile boolean crossMode;
    // 节点启动时注入的地图下行推送与结算回调传输实现（本服直投或跨服 gRPC）
    private volatile IMapTransport nodeTransport;
    // 200ms 场景 Tick 定时调度句柄
    private volatile ScheduledFuture<?> tickTask;
    // 10 秒空闲动态分线回收定时调度句柄
    private volatile ScheduledFuture<?> subLineCollectTask;

    // 静态公共大地图分线注册表（负责选线、扩线、原子预占与空闲回收）
    private final SubLineRegistry subLineRegistry = new SubLineRegistry(new ISubLineLifecycleCallback() {
        @Override
        public boolean ensureMapActorStarted(int mapId, int lineId, long mapIndex) {
            // 1. 通过 protoRequestSpawn 幂等启动指定分线的 MapActor
            MapActorInitAnswer ans = actorManagerService.callProto(
                    new MapActorId(mapIndex),
                    MapActorInitAsk.newBuilder()
                            .setMapId(mapId)
                            .setMapIndex(mapIndex)
                            .setLineId(lineId)
                            .setIsCopy(false)
                            .setIsCross(crossMode)
                            .build()
            );
            return ans != null && ans.getOk();
        }

        @Override
        public void shutdownMapActor(int mapId, int lineId, long mapIndex, String reason) {
            // 2. 向待回收空闲分线的 MapActor 异步投递关闭指令
            actorManagerService.postProto(
                    new MapActorId(mapIndex),
                    MapActorShutdownAsk.newBuilder().setReason(reason).build()
            );
        }
    });

    // 封装给 MapWorldEngine 使用的统一传输适配层（收口副本空房销毁与分线负载上报）
    private final IMapTransport engineTransport = new IMapTransport() {
        // 1. 转发单播、跑马灯与结算回调至当前节点注入的 IMapTransport 实现
        @Override
        public void sendToPlayer(long roleId, int sectorId, Message clientPush) {
            IMapTransport current = nodeTransport;
            if (current != null) {
                current.sendToPlayer(roleId, sectorId, clientPush);
            }
        }

        @Override
        public void broadcastMarquee(String text, String category, boolean crossAllServers) {
            IMapTransport current = nodeTransport;
            if (current != null) {
                current.broadcastMarquee(text, category, crossAllServers);
            }
        }

        @Override
        public void sendCallback(int targetSectorId, GameMapCallbackAsk callback) {
            IMapTransport current = nodeTransport;
            if (current != null) {
                current.sendCallback(targetSectorId, callback);
            }
        }

        // 2. 统一收口动态副本无人销毁与静态分线负载状态上报
        @Override
        public void onCopyMapExpiredOrEmpty(long mapIndex) {
            actorManagerService.postProto(
                    new MapActorId(mapIndex),
                    MapActorShutdownAsk.newBuilder().setReason("动态副本无人自动销毁").build()
            );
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
    }

    @Override
    public void onShutdown() {
        // 1. 取消 200ms 场景 Tick 定时调度任务
        ScheduledFuture<?> current = tickTask;
        tickTask = null;
        if (current != null) {
            current.cancel(false);
        }

        // 2. 取消 10 秒空闲动态分线回收定时调度任务
        ScheduledFuture<?> collect = subLineCollectTask;
        subLineCollectTask = null;
        if (collect != null) {
            collect.cancel(false);
        }
    }

    /*
     功能：按本服或跨服模式启动本节点负责的常驻公共大地图基础分线，并开启 200ms 场景 Tick 与动态分线回收调度。
     */
    public void startPublicMapsAndTicker(boolean crossMode, IMapTransport transport) {
        // 1. 记录节点地图模式与传输通道实现
        this.crossMode = crossMode;
        this.nodeTransport = transport;

        // 2. 遍历配置表初始化归属本节点的常驻公共大地图基础分线
        int expectedCross = crossMode ? 1 : 0;
        String modeName = crossMode ? "跨服公共大地图" : "本服大世界地图";
        for (MapConfig cfg : LegendConfigModule.getAllMaps().values()) {
            if (cfg.isCross == expectedCross && cfg.isCopy == 0) {
                subLineRegistry.initBaseLines(cfg);
                logger.info("{}基础分线启动完成: mapId={}, name={}, initLines={}, maxLines={}",
                        modeName, cfg.id, cfg.name, MapLineIdCodec.resolveInitLines(cfg), MapLineIdCodec.resolveMaxLines(cfg));
            }
        }

        // 3. 启动 200ms 固定频率场景心跳广播与 10 秒空闲动态分线回收定时任务
        tickTask = VirtualExecutors.scheduler().scheduleAtFixedRate(
                () -> actorManagerService.broadcastProto(
                        MapActorId.class,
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

    /*
     功能：停止调度任务并优雅关闭本节点全部 MapActor。
     */
    public void shutdownAllMaps(String reason) {
        onShutdown();
        actorManagerService.finalizeProto(
                MapActorId.class,
                MapActorShutdownAsk.newBuilder().setReason(reason).build()
        );
    }

    /*
     功能：为公共大地图选择目标分线、按需动态扩线并原子预占名额。
     */
    public SubLineRouteResult routeLine(
            int mapId,
            int preferredLineId,
            boolean requireExactLine,
            boolean ignoreLoad
    ) {
        return subLineRegistry.routeAndReserve(mapId, preferredLineId, requireExactLine, ignoreLoad);
    }

    /*
     功能：受理跨进程分线路由 RPC 请求并返回选线结果与预占令牌。
     */
    public MapRouteLineAnswer routeLine(MapRouteLineAsk ask) {
        // 1. 委托分线注册表执行选线、按需动态扩线与原子预占
        SubLineRouteResult result = subLineRegistry.routeAndReserve(
                ask.getMapId(),
                ask.getPreferredLineId(),
                ask.getRequireExactLine(),
                ask.getIgnoreLoad()
        );

        // 2. 封装目标分线号、地图实例 ID 与预占令牌返回
        return MapRouteLineAnswer.newBuilder()
                .setCode(result.code())
                .setLineId(result.lineId())
                .setMapIndex(result.mapIndex())
                .setReservationToken(result.reservationToken())
                .build();
    }

    /*
     功能：只读查询指定公共大地图当前活跃分线及负载与 Boss 状态列表。
     */
    public List<MapLineInfo> queryLines(int mapId) {
        return subLineRegistry.queryActiveLines(mapId);
    }

    /*
     功能：受理跨进程分线列表查询 RPC 请求并返回活跃分线摘要。
     */
    public MapQueryLinesAnswer queryLines(MapQueryLinesAsk ask) {
        // 1. 校验地图配置存在且匹配当前节点模式下的非副本公共地图
        MapConfig cfg = LegendConfigModule.getMap(ask.getMapId());
        int expectedCross = crossMode ? 1 : 0;
        if (cfg == null || cfg.isCross != expectedCross || cfg.isCopy != 0) {
            return MapQueryLinesAnswer.newBuilder().setCode(ErrorCode.MapLineNotSupported).build();
        }

        // 2. 读取活跃分线摘要列表并封装返回
        List<MapLineInfo> lines = subLineRegistry.queryActiveLines(ask.getMapId());
        return MapQueryLinesAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMapId(ask.getMapId())
                .setMaxLines(MapLineIdCodec.resolveMaxLines(cfg))
                .addAllLines(lines)
                .build();
    }

    /*
     功能：释放指定分线的入图预占令牌。
     */
    public boolean releaseLineReservation(int mapId, int lineId, long reservationToken) {
        return subLineRegistry.releaseReservation(mapId, lineId, reservationToken);
    }

    /*
     功能：受理跨进程分线预占释放 RPC 请求。
     */
    public MapReleaseLineReserveAnswer releaseLineReservation(MapReleaseLineReserveAsk ask) {
        boolean ok = subLineRegistry.releaseReservation(ask.getMapId(), ask.getLineId(), ask.getReservationToken());
        return MapReleaseLineReserveAnswer.newBuilder().setOk(ok).build();
    }

    /*
     功能：创建动态副本 MapActor 实例并绑定允许入图角色白名单。
     */
    public MapCreateCopyAnswer createCopyMap(MapCreateCopyAsk ask) {
        // 1. 通过 protoRequestSpawn 投递副本初始化请求并绑定允许入图角色白名单
        MapActorInitAnswer initAns = actorManagerService.callProto(
                new MapActorId(ask.getMapIndex()),
                MapActorInitAsk.newBuilder()
                        .setMapId(ask.getMapId())
                        .setMapIndex(ask.getMapIndex())
                        .setIsCopy(true)
                        .setIsCross(crossMode)
                        .addAllAllowedRoleIds(ask.getAllowedRoleIdsList())
                        .build()
        );

        // 2. 汇总初始化结果返回副本创建响应
        return MapCreateCopyAnswer.newBuilder()
                .setOk(initAns != null && initAns.getOk())
                .build();
    }

    /*
     功能：同步向目标 MapActor 校验地图实例有效性与玩家准入权限。
     */
    public MapCheckValidAnswer checkMapValid(MapCheckValidAsk ask) {
        MapCheckValidAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapCheckValidAnswer.newBuilder().setValid(false).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家入图请求。
     */
    public MapActorEnterAnswer enterMap(MapActorEnterAsk ask) {
        // 1. 同步调用目标 MapActor 执行入图逻辑
        MapActorEnterAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        if (ans != null) {
            return ans;
        }

        // 2. 目标地图 Actor 不存在时返回地图未找到错误
        return MapActorEnterAnswer.newBuilder()
                .setResp(MapEnterResp.newBuilder().setCode(ErrorCode.MapNotFound).build())
                .build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家离图请求。
     */
    public MapActorLeaveAnswer leaveMap(MapActorLeaveAsk ask) {
        MapActorLeaveAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorLeaveAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家寻路移动请求。
     */
    public MapActorMoveAnswer move(MapActorMoveAsk ask) {
        MapActorMoveAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorMoveAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家释放技能请求。
     */
    public MapActorUseSkillAnswer useSkill(MapActorUseSkillAsk ask) {
        MapActorUseSkillAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家拾取地面掉落请求。
     */
    public MapActorPickItemAnswer pickItem(MapActorPickItemAsk ask) {
        MapActorPickItemAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家丢弃物品到地图地面请求。
     */
    public MapActorDropItemAnswer dropItem(MapActorDropItemAsk ask) {
        MapActorDropItemAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorDropItemAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：异步向目标 MapActor 投递玩家丢弃物品到地图地面请求。
     */
    public void postDropItem(MapActorDropItemAsk ask) {
        actorManagerService.postProto(new MapActorId(ask.getMapIndex()), ask);
    }

    /*
     功能：同步向目标 MapActor 投递玩家快捷喝药请求。
     */
    public MapActorUsePotionAnswer usePotion(MapActorUsePotionAsk ask) {
        MapActorUsePotionAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorUsePotionAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家最新属性与外观快照。
     */
    public MapActorSyncPlayerAnswer syncPlayer(MapActorSyncPlayerAsk ask) {
        MapActorSyncPlayerAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorSyncPlayerAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：异步向目标 MapActor 投递角色属性、装备或称号变更快照。
     */
    public void postSyncPlayer(MapActorSyncPlayerAsk ask) {
        actorManagerService.postProto(new MapActorId(ask.getMapIndex()), ask);
    }

    /*
     功能：同步向目标 MapActor 投递查看目标玩家资料请求。
     */
    public MapActorInspectAnswer inspectPlayer(MapActorInspectAsk ask) {
        // 1. 同步调用目标 MapActor 查询玩家详情
        MapActorInspectAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        if (ans != null) {
            return ans;
        }

        // 2. 目标地图 Actor 不存在时返回地图未找到错误
        return MapActorInspectAnswer.newBuilder()
                .setResp(MapInspectPlayerResp.newBuilder().setCode(ErrorCode.MapNotFound).build())
                .build();
    }

    /*
     功能：同步向目标 MapActor 投递地图频道聊天广播请求。
     */
    public MapActorChatAnswer mapChat(MapActorChatAsk ask) {
        MapActorChatAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorChatAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家复活请求。
     */
    public MapActorRespawnAnswer respawn(MapActorRespawnAsk ask) {
        MapActorRespawnAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorRespawnAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递 GM 立即召唤 Boss 请求。
     */
    public MapActorGmSpawnBossAnswer gmSpawnBoss(MapActorGmSpawnBossAsk ask) {
        MapActorGmSpawnBossAnswer ans = actorManagerService.callProto(new MapActorId(ask.getMapIndex()), ask);
        return ans != null ? ans : MapActorGmSpawnBossAnswer.newBuilder().setOk(false).setMessage("目标地图不存在").build();
    }

    // ==================== Actor 邮箱内串行处理方法 ====================

    /*
     功能：在 MapActor 邮箱内幂等初始化场景引擎并注册非副本分线关闭回调。
     */
    public MapActorInitAnswer handleMapInit(MapActor actor, MapActorInitAsk ask, boolean spawning) {
        // 1. 幂等校验：非新建且状态已就绪时直接返回成功
        if (!spawning && actor.hasState()) {
            return MapActorInitAnswer.newBuilder().setOk(true).build();
        }

        // 2. 构建组件式 MapWorldEngine 场景引擎并绑定到 Actor 状态
        MapWorldEngine engine = new MapWorldEngine(
                ask.getMapId(),
                ask.getMapIndex(),
                ask.getLineId(),
                ask.getIsCopy(),
                ask.getIsCross(),
                ask.getAllowedRoleIdsList(),
                engineTransport
        );
        actor.setState(new MapActorState(engine));

        // 3. 非副本公共分线注册 Actor 关闭回调以同步清理分线注册表
        if (!ask.getIsCopy() && ask.getLineId() > 0) {
            int mapId = ask.getMapId();
            int lineId = ask.getLineId();
            actor.onClose(() -> subLineRegistry.onMapActorClosed(mapId, lineId));
        }
        return MapActorInitAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：在 MapActor 邮箱内校验地图 ID 匹配及角色准入资格。
     */
    public MapCheckValidAnswer handleMapCheckValid(MapActor actor, MapCheckValidAsk ask) {
        MapWorldEngine engine = actor.getState().getEngine();
        boolean valid = engine.getMapId() == ask.getMapId() && engine.isPlayerAllowed(ask.getRoleId());
        return MapCheckValidAnswer.newBuilder().setValid(valid).build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家入图并释放公共大地图分线预占令牌。
     */
    public MapActorEnterAnswer handleMapEnter(MapActor actor, MapActorEnterAsk ask) {
        // 1. 执行场景引擎入图并拉取首帧 AOI 快照
        MapWorldEngine engine = actor.getState().getEngine();
        MapEnterResp resp = engine.enterPlayer(ask.getPlayer());

        // 2. 消费并释放公共大地图分线的入图预占令牌
        if (ask.getReservationToken() > 0L && !engine.isCopyMap() && engine.getLineId() > 0) {
            subLineRegistry.releaseReservation(engine.getMapId(), engine.getLineId(), ask.getReservationToken());
        }
        return MapActorEnterAnswer.newBuilder().setResp(resp).build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家离图。
     */
    public MapActorLeaveAnswer handleMapLeave(MapActor actor, MapActorLeaveAsk ask) {
        return MapActorLeaveAnswer.newBuilder()
                .setOk(actor.getState().getEngine().leavePlayer(ask.getRoleId()))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家移动。
     */
    public MapActorMoveAnswer handleMapMove(MapActor actor, MapActorMoveAsk ask) {
        return MapActorMoveAnswer.newBuilder()
                .setCode(actor.getState().getEngine().movePlayer(ask))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家释放技能。
     */
    public MapActorUseSkillAnswer handleMapUseSkill(MapActor actor, MapActorUseSkillAsk ask) {
        return actor.getState().getEngine().useSkill(ask);
    }

    /*
     功能：在 MapActor 邮箱内处理玩家拾取地面掉落。
     */
    public MapActorPickItemAnswer handleMapPickItem(MapActor actor, MapActorPickItemAsk ask) {
        return actor.getState().getEngine().pickItem(ask.getRoleId(), ask.getEntityId());
    }

    /*
     功能：在 MapActor 邮箱内处理玩家丢弃物品到地图地面。
     */
    public MapActorDropItemAnswer handleMapDropItem(MapActor actor, MapActorDropItemAsk ask) {
        return MapActorDropItemAnswer.newBuilder()
                .setOk(actor.getState().getEngine().dropItemFromPlayer(ask.getRoleId(), ask.getItemId(), ask.getNum()))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家快捷喝药。
     */
    public MapActorUsePotionAnswer handleMapUsePotion(MapActor actor, MapActorUsePotionAsk ask) {
        return actor.getState().getEngine().usePotion(ask.getRoleId(), ask.getItemId());
    }

    /*
     功能：在 MapActor 邮箱内同步玩家最新属性与外观快照。
     */
    public MapActorSyncPlayerAnswer handleMapSyncPlayer(MapActor actor, MapActorSyncPlayerAsk ask) {
        return MapActorSyncPlayerAnswer.newBuilder()
                .setOk(actor.getState().getEngine().syncPlayerSnapshot(ask.getPlayer()))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内查看目标玩家资料。
     */
    public MapActorInspectAnswer handleMapInspect(MapActor actor, MapActorInspectAsk ask) {
        return MapActorInspectAnswer.newBuilder()
                .setResp(actor.getState().getEngine().inspectPlayer(ask.getEntityId()))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内广播地图频道聊天。
     */
    public MapActorChatAnswer handleMapChat(MapActor actor, MapActorChatAsk ask) {
        return MapActorChatAnswer.newBuilder()
                .setCode(actor.getState().getEngine().broadcastMapChat(ask.getMsg()))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家复活。
     */
    public MapActorRespawnAnswer handleMapRespawn(MapActor actor, MapActorRespawnAsk ask) {
        return actor.getState().getEngine().respawnPlayer(ask.getRoleId(), ask.getInPlace());
    }

    /*
     功能：在 MapActor 邮箱内响应 GM 立即召唤 Boss。
     */
    public MapActorGmSpawnBossAnswer handleMapGmSpawnBoss(MapActor actor, MapActorGmSpawnBossAsk ask) {
        String msg = actor.getState().getEngine().gmSpawnBoss();
        return MapActorGmSpawnBossAnswer.newBuilder().setOk(true).setMessage(msg).build();
    }

    /*
     功能：在 MapActor 邮箱内执行 200ms 场景 Tick。
     */
    public MapActorTickAnswer handleMapTick(MapActor actor, MapActorTickAsk ask) {
        if (actor.hasState()) {
            actor.getState().getEngine().tick(ask.getNowMillis(), ask.getDtMillis());
        }
        return MapActorTickAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：在 MapActor 邮箱内关闭当前地图 Actor。
     */
    public MapActorShutdownAnswer handleMapShutdown(MapActor actor, MapActorShutdownAsk ask) {
        logger.info("地图 Actor 关闭: actorId={}, reason={}", actor.getActorId(), ask.getReason());
        actor.close();
        return MapActorShutdownAnswer.newBuilder().setOk(true).build();
    }
}
