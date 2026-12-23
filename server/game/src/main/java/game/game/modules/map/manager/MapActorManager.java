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
import game.rpc.proto.MapActorGmCombatAnswer;
import game.rpc.proto.MapActorGmCombatAsk;
import game.rpc.proto.MapActorGmSpawnBossAnswer;
import game.rpc.proto.MapActorGmSpawnBossAsk;
import game.rpc.proto.MapActorInitAnswer;
import game.rpc.proto.MapActorInitAsk;
import game.rpc.proto.MapActorInspectAnswer;
import game.rpc.proto.MapActorInspectAsk;
import game.rpc.proto.MapActorInterruptSkillAnswer;
import game.rpc.proto.MapActorInterruptSkillAsk;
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
    // 场景战斗与 AI 高精度心跳周期（50ms = 20Hz）
    private static final int TICK_INTERVAL_MILLIS = 50;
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
            MapActorInitAnswer mapActorInitAnswer = actorManagerService.callProto(
                    new MapActorId(mapIndex),
                    MapActorInitAsk.newBuilder()
                            .setMapId(mapId)
                            .setMapIndex(mapIndex)
                            .setLineId(lineId)
                            .setIsCopy(false)
                            .setIsCross(crossMode)
                            .build()
            );
            return mapActorInitAnswer != null && mapActorInitAnswer.getOk();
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
            IMapTransport currentTransport = nodeTransport;
            if (currentTransport != null) {
                currentTransport.sendToPlayer(roleId, sectorId, clientPush);
            }
        }

        @Override
        public void broadcastMarquee(String text, String category, boolean crossAllServers) {
            IMapTransport currentTransport = nodeTransport;
            if (currentTransport != null) {
                currentTransport.broadcastMarquee(text, category, crossAllServers);
            }
        }

        @Override
        public void sendCallback(int targetSectorId, GameMapCallbackAsk gameMapCallbackAsk) {
            IMapTransport currentTransport = nodeTransport;
            if (currentTransport != null) {
                currentTransport.sendCallback(targetSectorId, gameMapCallbackAsk);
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
        ScheduledFuture<?> currentTickTask = tickTask;
        tickTask = null;
        if (currentTickTask != null) {
            currentTickTask.cancel(false);
        }

        // 2. 取消 10 秒空闲动态分线回收定时调度任务
        ScheduledFuture<?> currentCollectTask = subLineCollectTask;
        subLineCollectTask = null;
        if (currentCollectTask != null) {
            currentCollectTask.cancel(false);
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
        for (MapConfig mapConfig : LegendConfigModule.getAllMaps().values()) {
            if (mapConfig.isCross == expectedCross && mapConfig.isCopy == 0) {
                subLineRegistry.initBaseLines(mapConfig);
                logger.info("{}基础分线启动完成: mapId={}, name={}, initLines={}, maxLines={}",
                        modeName, mapConfig.id, mapConfig.name,
                        MapLineIdCodec.resolveInitLines(mapConfig), MapLineIdCodec.resolveMaxLines(mapConfig));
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
    public void callAllMapActorShutdown(String reason) {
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
    public MapRouteLineAnswer routeLine(MapRouteLineAsk mapRouteLineAsk) {
        // 1. 委托分线注册表执行选线、按需动态扩线与原子预占
        SubLineRouteResult routeResult = subLineRegistry.routeAndReserve(
                mapRouteLineAsk.getMapId(),
                mapRouteLineAsk.getPreferredLineId(),
                mapRouteLineAsk.getRequireExactLine(),
                mapRouteLineAsk.getIgnoreLoad()
        );

        // 2. 封装目标分线号、地图实例 ID 与预占令牌返回
        return MapRouteLineAnswer.newBuilder()
                .setCode(routeResult.code())
                .setLineId(routeResult.lineId())
                .setMapIndex(routeResult.mapIndex())
                .setReservationToken(routeResult.reservationToken())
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
    public MapQueryLinesAnswer queryLines(MapQueryLinesAsk mapQueryLinesAsk) {
        // 1. 校验地图配置存在且匹配当前节点模式下的非副本公共地图
        MapConfig mapConfig = LegendConfigModule.getMap(mapQueryLinesAsk.getMapId());
        int expectedCross = crossMode ? 1 : 0;
        if (mapConfig == null || mapConfig.isCross != expectedCross || mapConfig.isCopy != 0) {
            return MapQueryLinesAnswer.newBuilder().setCode(ErrorCode.MapLineNotSupported).build();
        }

        // 2. 读取活跃分线摘要列表并封装返回
        List<MapLineInfo> lines = subLineRegistry.queryActiveLines(mapQueryLinesAsk.getMapId());
        return MapQueryLinesAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMapId(mapQueryLinesAsk.getMapId())
                .setMaxLines(MapLineIdCodec.resolveMaxLines(mapConfig))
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
    public MapReleaseLineReserveAnswer releaseLineReservation(MapReleaseLineReserveAsk mapReleaseLineReserveAsk) {
        boolean ok = subLineRegistry.releaseReservation(
                mapReleaseLineReserveAsk.getMapId(),
                mapReleaseLineReserveAsk.getLineId(),
                mapReleaseLineReserveAsk.getReservationToken()
        );
        return MapReleaseLineReserveAnswer.newBuilder().setOk(ok).build();
    }

    /*
     功能：创建动态副本 MapActor 实例并绑定允许入图角色白名单。
     */
    public MapCreateCopyAnswer callMapActorCreateCopy(MapCreateCopyAsk mapCreateCopyAsk) {
        // 1. 通过 protoRequestSpawn 投递副本初始化请求并绑定允许入图角色白名单
        MapActorInitAnswer mapActorInitAnswer = actorManagerService.callProto(
                new MapActorId(mapCreateCopyAsk.getMapIndex()),
                MapActorInitAsk.newBuilder()
                        .setMapId(mapCreateCopyAsk.getMapId())
                        .setMapIndex(mapCreateCopyAsk.getMapIndex())
                        .setIsCopy(true)
                        .setIsCross(crossMode)
                        .addAllAllowedRoleIds(mapCreateCopyAsk.getAllowedRoleIdsList())
                        .build()
        );

        // 2. 汇总初始化结果返回副本创建响应
        return MapCreateCopyAnswer.newBuilder()
                .setOk(mapActorInitAnswer != null && mapActorInitAnswer.getOk())
                .build();
    }

    /*
     功能：同步向目标 MapActor 校验地图实例有效性与玩家准入权限。
     */
    public MapCheckValidAnswer callMapActorCheckValid(MapCheckValidAsk mapCheckValidAsk) {
        MapCheckValidAnswer mapCheckValidAnswer = actorManagerService.callProto(
                new MapActorId(mapCheckValidAsk.getMapIndex()),
                mapCheckValidAsk
        );
        return mapCheckValidAnswer != null
                ? mapCheckValidAnswer
                : MapCheckValidAnswer.newBuilder().setValid(false).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家入图请求。
     */
    public MapActorEnterAnswer callMapActorEnter(MapActorEnterAsk mapActorEnterAsk) {
        // 1. 同步调用目标 MapActor 执行入图逻辑
        MapActorEnterAnswer mapActorEnterAnswer = actorManagerService.callProto(
                new MapActorId(mapActorEnterAsk.getMapIndex()),
                mapActorEnterAsk
        );
        if (mapActorEnterAnswer != null) {
            return mapActorEnterAnswer;
        }

        // 2. 目标地图 Actor 不存在时返回地图未找到错误
        return MapActorEnterAnswer.newBuilder()
                .setResp(MapEnterResp.newBuilder().setCode(ErrorCode.MapNotFound).build())
                .build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家离图请求。
     */
    public MapActorLeaveAnswer callMapActorLeave(MapActorLeaveAsk mapActorLeaveAsk) {
        MapActorLeaveAnswer mapActorLeaveAnswer = actorManagerService.callProto(
                new MapActorId(mapActorLeaveAsk.getMapIndex()),
                mapActorLeaveAsk
        );
        return mapActorLeaveAnswer != null
                ? mapActorLeaveAnswer
                : MapActorLeaveAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家寻路移动请求。
     */
    public MapActorMoveAnswer callMapActorMove(MapActorMoveAsk mapActorMoveAsk) {
        MapActorMoveAnswer mapActorMoveAnswer = actorManagerService.callProto(
                new MapActorId(mapActorMoveAsk.getMapIndex()),
                mapActorMoveAsk
        );
        return mapActorMoveAnswer != null
                ? mapActorMoveAnswer
                : MapActorMoveAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家释放技能请求。
     */
    public MapActorUseSkillAnswer callMapActorUseSkill(MapActorUseSkillAsk mapActorUseSkillAsk) {
        MapActorUseSkillAnswer mapActorUseSkillAnswer = actorManagerService.callProto(
                new MapActorId(mapActorUseSkillAsk.getMapIndex()),
                mapActorUseSkillAsk
        );
        return mapActorUseSkillAnswer != null
                ? mapActorUseSkillAnswer
                : MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家拾取地面掉落请求。
     */
    public MapActorPickItemAnswer callMapActorPickItem(MapActorPickItemAsk mapActorPickItemAsk) {
        MapActorPickItemAnswer mapActorPickItemAnswer = actorManagerService.callProto(
                new MapActorId(mapActorPickItemAsk.getMapIndex()),
                mapActorPickItemAsk
        );
        return mapActorPickItemAnswer != null
                ? mapActorPickItemAnswer
                : MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家丢弃物品到地图地面请求。
     */
    public MapActorDropItemAnswer callMapActorDropItem(MapActorDropItemAsk mapActorDropItemAsk) {
        MapActorDropItemAnswer mapActorDropItemAnswer = actorManagerService.callProto(
                new MapActorId(mapActorDropItemAsk.getMapIndex()),
                mapActorDropItemAsk
        );
        return mapActorDropItemAnswer != null
                ? mapActorDropItemAnswer
                : MapActorDropItemAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：异步向目标 MapActor 投递玩家丢弃物品到地图地面请求。
     */
    public void postMapActorDropItem(MapActorDropItemAsk mapActorDropItemAsk) {
        actorManagerService.postProto(new MapActorId(mapActorDropItemAsk.getMapIndex()), mapActorDropItemAsk);
    }

    /*
     功能：同步向目标 MapActor 投递玩家快捷喝药请求。
     */
    public MapActorUsePotionAnswer callMapActorUsePotion(MapActorUsePotionAsk mapActorUsePotionAsk) {
        MapActorUsePotionAnswer mapActorUsePotionAnswer = actorManagerService.callProto(
                new MapActorId(mapActorUsePotionAsk.getMapIndex()),
                mapActorUsePotionAsk
        );
        return mapActorUsePotionAnswer != null
                ? mapActorUsePotionAnswer
                : MapActorUsePotionAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家最新属性与外观快照。
     */
    public MapActorSyncPlayerAnswer callMapActorSyncPlayer(MapActorSyncPlayerAsk mapActorSyncPlayerAsk) {
        MapActorSyncPlayerAnswer mapActorSyncPlayerAnswer = actorManagerService.callProto(
                new MapActorId(mapActorSyncPlayerAsk.getMapIndex()),
                mapActorSyncPlayerAsk
        );
        return mapActorSyncPlayerAnswer != null
                ? mapActorSyncPlayerAnswer
                : MapActorSyncPlayerAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：异步向目标 MapActor 投递角色属性、装备或称号变更快照。
     */
    public void postMapActorSyncPlayer(MapActorSyncPlayerAsk mapActorSyncPlayerAsk) {
        actorManagerService.postProto(new MapActorId(mapActorSyncPlayerAsk.getMapIndex()), mapActorSyncPlayerAsk);
    }

    /*
     功能：同步向目标 MapActor 投递查看目标玩家资料请求。
     */
    public MapActorInspectAnswer callMapActorInspectPlayer(MapActorInspectAsk mapActorInspectAsk) {
        // 1. 同步调用目标 MapActor 查询玩家详情
        MapActorInspectAnswer mapActorInspectAnswer = actorManagerService.callProto(
                new MapActorId(mapActorInspectAsk.getMapIndex()),
                mapActorInspectAsk
        );
        if (mapActorInspectAnswer != null) {
            return mapActorInspectAnswer;
        }

        // 2. 目标地图 Actor 不存在时返回地图未找到错误
        return MapActorInspectAnswer.newBuilder()
                .setResp(MapInspectPlayerResp.newBuilder().setCode(ErrorCode.MapNotFound).build())
                .build();
    }

    /*
     功能：同步向目标 MapActor 投递地图频道聊天广播请求。
     */
    public MapActorChatAnswer callMapActorChat(MapActorChatAsk mapActorChatAsk) {
        MapActorChatAnswer mapActorChatAnswer = actorManagerService.callProto(
                new MapActorId(mapActorChatAsk.getMapIndex()),
                mapActorChatAsk
        );
        return mapActorChatAnswer != null
                ? mapActorChatAnswer
                : MapActorChatAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家复活请求。
     */
    public MapActorRespawnAnswer callMapActorRespawn(MapActorRespawnAsk mapActorRespawnAsk) {
        MapActorRespawnAnswer mapActorRespawnAnswer = actorManagerService.callProto(
                new MapActorId(mapActorRespawnAsk.getMapIndex()),
                mapActorRespawnAsk
        );
        return mapActorRespawnAnswer != null
                ? mapActorRespawnAnswer
                : MapActorRespawnAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递玩家取消引导/前摇请求。
     */
    public MapActorInterruptSkillAnswer callMapActorInterruptSkill(MapActorInterruptSkillAsk ask) {
        MapActorInterruptSkillAnswer answer = actorManagerService.callProto(
                new MapActorId(ask.getMapIndex()),
                ask
        );
        return answer != null
                ? answer
                : MapActorInterruptSkillAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
    }

    /*
     功能：同步向目标 MapActor 投递 GM 战斗调试操作请求。
     */
    public MapActorGmCombatAnswer callMapActorGmCombat(MapActorGmCombatAsk ask) {
        MapActorGmCombatAnswer answer = actorManagerService.callProto(
                new MapActorId(ask.getMapIndex()),
                ask
        );
        return answer != null
                ? answer
                : MapActorGmCombatAnswer.newBuilder().setOk(false).setMessage("目标地图不存在").build();
    }

    /*
     功能：同步向目标 MapActor 投递 GM 立即召唤 Boss 请求。
     */
    public MapActorGmSpawnBossAnswer callMapActorGmSpawnBoss(MapActorGmSpawnBossAsk mapActorGmSpawnBossAsk) {
        MapActorGmSpawnBossAnswer mapActorGmSpawnBossAnswer = actorManagerService.callProto(
                new MapActorId(mapActorGmSpawnBossAsk.getMapIndex()),
                mapActorGmSpawnBossAsk
        );
        return mapActorGmSpawnBossAnswer != null
                ? mapActorGmSpawnBossAnswer
                : MapActorGmSpawnBossAnswer.newBuilder().setOk(false).setMessage("目标地图不存在").build();
    }

    // ==================== Actor 邮箱内串行处理方法 ====================

    /*
     功能：在 MapActor 邮箱内幂等初始化场景引擎并注册非副本分线关闭回调。
     */
    public MapActorInitAnswer handleMapInit(MapActor mapActor, MapActorInitAsk mapActorInitAsk, boolean spawning) {
        // 1. 幂等校验：非新建且状态已就绪时直接返回成功
        if (!spawning && mapActor.hasState()) {
            return MapActorInitAnswer.newBuilder().setOk(true).build();
        }

        // 2. 构建组件式 MapWorldEngine 场景引擎并绑定到 Actor 状态
        MapWorldEngine engine = new MapWorldEngine(
                mapActorInitAsk.getMapId(),
                mapActorInitAsk.getMapIndex(),
                mapActorInitAsk.getLineId(),
                mapActorInitAsk.getIsCopy(),
                mapActorInitAsk.getIsCross(),
                mapActorInitAsk.getAllowedRoleIdsList(),
                engineTransport
        );
        mapActor.setState(new MapActorState(engine));

        // 3. 非副本公共分线注册 Actor 关闭回调以同步清理分线注册表
        if (!mapActorInitAsk.getIsCopy() && mapActorInitAsk.getLineId() > 0) {
            int mapId = mapActorInitAsk.getMapId();
            int lineId = mapActorInitAsk.getLineId();
            mapActor.onClose(() -> subLineRegistry.onMapActorClosed(mapId, lineId));
        }
        return MapActorInitAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：在 MapActor 邮箱内校验地图 ID 匹配及角色准入资格。
     */
    public MapCheckValidAnswer handleMapCheckValid(MapActor mapActor, MapCheckValidAsk mapCheckValidAsk) {
        MapWorldEngine engine = mapActor.getState().getEngine();
        boolean valid = engine.getMapId() == mapCheckValidAsk.getMapId()
                && engine.isPlayerAllowed(mapCheckValidAsk.getRoleId());
        return MapCheckValidAnswer.newBuilder().setValid(valid).build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家入图并释放公共大地图分线预占令牌。
     */
    public MapActorEnterAnswer handleMapEnter(MapActor mapActor, MapActorEnterAsk mapActorEnterAsk) {
        // 1. 执行场景引擎入图并拉取首帧 AOI 快照
        MapWorldEngine engine = mapActor.getState().getEngine();
        MapEnterResp mapEnterResp = engine.enterPlayer(mapActorEnterAsk.getPlayer());

        // 2. 消费并释放公共大地图分线的入图预占令牌
        if (mapActorEnterAsk.getReservationToken() > 0L && !engine.isCopyMap() && engine.getLineId() > 0) {
            subLineRegistry.releaseReservation(
                    engine.getMapId(),
                    engine.getLineId(),
                    mapActorEnterAsk.getReservationToken()
            );
        }
        return MapActorEnterAnswer.newBuilder().setResp(mapEnterResp).build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家离图。
     */
    public MapActorLeaveAnswer handleMapLeave(MapActor mapActor, MapActorLeaveAsk mapActorLeaveAsk) {
        return MapActorLeaveAnswer.newBuilder()
                .setOk(mapActor.getState().getEngine().leavePlayer(mapActorLeaveAsk.getRoleId()))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家移动。
     */
    public MapActorMoveAnswer handleMapMove(MapActor mapActor, MapActorMoveAsk mapActorMoveAsk) {
        return MapActorMoveAnswer.newBuilder()
                .setCode(mapActor.getState().getEngine().movePlayer(mapActorMoveAsk))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家释放技能。
     */
    public MapActorUseSkillAnswer handleMapUseSkill(MapActor mapActor, MapActorUseSkillAsk mapActorUseSkillAsk) {
        return mapActor.getState().getEngine().useSkill(mapActorUseSkillAsk);
    }

    /*
     功能：在 MapActor 邮箱内处理玩家取消当前引导或前摇施法。
     */
    public MapActorInterruptSkillAnswer handleMapInterruptSkill(MapActor mapActor, MapActorInterruptSkillAsk ask) {
        return MapActorInterruptSkillAnswer.newBuilder()
                .setCode(mapActor.getState().getEngine().interruptSkill(ask.getRoleId()))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内处理战斗类 GM 指令操作。
     */
    public MapActorGmCombatAnswer handleMapGmCombat(MapActor mapActor, MapActorGmCombatAsk ask) {
        return mapActor.getState().getEngine().executeGmCombat(ask);
    }

    /*
     功能：在 MapActor 邮箱内处理玩家拾取地面掉落。
     */
    public MapActorPickItemAnswer handleMapPickItem(MapActor mapActor, MapActorPickItemAsk mapActorPickItemAsk) {
        return mapActor.getState().getEngine().pickItem(
                mapActorPickItemAsk.getRoleId(),
                mapActorPickItemAsk.getEntityId()
        );
    }

    /*
     功能：在 MapActor 邮箱内处理玩家丢弃物品到地图地面。
     */
    public MapActorDropItemAnswer handleMapDropItem(MapActor mapActor, MapActorDropItemAsk mapActorDropItemAsk) {
        return MapActorDropItemAnswer.newBuilder()
                .setOk(mapActor.getState().getEngine().dropItemFromPlayer(
                        mapActorDropItemAsk.getRoleId(),
                        mapActorDropItemAsk.getItemId(),
                        mapActorDropItemAsk.getNum()
                ))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家快捷喝药。
     */
    public MapActorUsePotionAnswer handleMapUsePotion(MapActor mapActor, MapActorUsePotionAsk mapActorUsePotionAsk) {
        return mapActor.getState().getEngine().usePotion(
                mapActorUsePotionAsk.getRoleId(),
                mapActorUsePotionAsk.getItemId()
        );
    }

    /*
     功能：在 MapActor 邮箱内同步玩家最新属性与外观快照。
     */
    public MapActorSyncPlayerAnswer handleMapSyncPlayer(MapActor mapActor, MapActorSyncPlayerAsk mapActorSyncPlayerAsk) {
        return MapActorSyncPlayerAnswer.newBuilder()
                .setOk(mapActor.getState().getEngine().syncPlayerSnapshot(mapActorSyncPlayerAsk.getPlayer()))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内查看目标玩家资料。
     */
    public MapActorInspectAnswer handleMapInspect(MapActor mapActor, MapActorInspectAsk mapActorInspectAsk) {
        return MapActorInspectAnswer.newBuilder()
                .setResp(mapActor.getState().getEngine().inspectPlayer(mapActorInspectAsk.getEntityId()))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内广播地图频道聊天。
     */
    public MapActorChatAnswer handleMapChat(MapActor mapActor, MapActorChatAsk mapActorChatAsk) {
        return MapActorChatAnswer.newBuilder()
                .setCode(mapActor.getState().getEngine().broadcastMapChat(mapActorChatAsk.getMsg()))
                .build();
    }

    /*
     功能：在 MapActor 邮箱内处理玩家复活。
     */
    public MapActorRespawnAnswer handleMapRespawn(MapActor mapActor, MapActorRespawnAsk mapActorRespawnAsk) {
        return mapActor.getState().getEngine().respawnPlayer(
                mapActorRespawnAsk.getRoleId(),
                mapActorRespawnAsk.getInPlace()
        );
    }

    /*
     功能：在 MapActor 邮箱内响应 GM 立即召唤 Boss。
     */
    public MapActorGmSpawnBossAnswer handleMapGmSpawnBoss(
            MapActor mapActor,
            MapActorGmSpawnBossAsk mapActorGmSpawnBossAsk
    ) {
        String message = mapActor.getState().getEngine().gmSpawnBoss();
        return MapActorGmSpawnBossAnswer.newBuilder().setOk(true).setMessage(message).build();
    }

    /*
     功能：在 MapActor 邮箱内执行 200ms 场景 Tick。
     */
    public MapActorTickAnswer handleMapTick(MapActor mapActor, MapActorTickAsk mapActorTickAsk) {
        if (mapActor.hasState()) {
            mapActor.getState().getEngine().tick(mapActorTickAsk.getNowMillis(), mapActorTickAsk.getDtMillis());
        }
        return MapActorTickAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：在 MapActor 邮箱内关闭当前地图 Actor。
     */
    public MapActorShutdownAnswer handleMapShutdown(MapActor mapActor, MapActorShutdownAsk mapActorShutdownAsk) {
        logger.info("地图 Actor 关闭: actorId={}, reason={}", mapActor.getActorId(), mapActorShutdownAsk.getReason());
        mapActor.close();
        return MapActorShutdownAnswer.newBuilder().setOk(true).build();
    }
}
