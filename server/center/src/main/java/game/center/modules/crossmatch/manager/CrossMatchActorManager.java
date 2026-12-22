package game.center.modules.crossmatch.manager;

import game.center.modules.crossmatch.actor.CrossMatchActor;
import game.center.modules.crossmatch.actor.CrossMatchActorId;
import game.center.modules.crossmatch.actor.CrossMatchActorState;
import game.center.modules.crossmatch.model.MatchEntry;
import game.center.modules.player.CenterPlayerService;
import game.center.modules.team.TeamService;
import game.common.actor.ActorManagerService;
import game.common.concurrent.VirtualExecutors;
import game.common.modules.id.IdService;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.nacos.NacosServiceDiscovery;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.MapConfig;
import game.common.xls.MapDoorConfig;
import game.proto.ErrorCode;
import game.proto.TeamInfo;
import game.proto.TeamMemberInfo;
import game.rpc.proto.CenterCancelCopyMatchAnswer;
import game.rpc.proto.CenterCancelCopyMatchAsk;
import game.rpc.proto.CenterMatchTickAnswer;
import game.rpc.proto.CenterMatchTickAsk;
import game.rpc.proto.CenterQueryCrossLinesAnswer;
import game.rpc.proto.CenterQueryCrossLinesAsk;
import game.rpc.proto.CenterRouteCrossMapAnswer;
import game.rpc.proto.CenterRouteCrossMapAsk;
import game.rpc.proto.CenterStartCopyMatchAnswer;
import game.rpc.proto.CenterStartCopyMatchAsk;
import game.rpc.proto.CenterTeamActionAnswer;
import game.rpc.proto.CenterTeamActionAsk;
import game.rpc.proto.GameTeamOrMatchNotifyAsk;
import game.rpc.proto.MapCreateCopyAnswer;
import game.rpc.proto.MapCreateCopyAsk;
import game.rpc.proto.MapQueryLinesAnswer;
import game.rpc.proto.MapQueryLinesAsk;
import game.rpc.proto.MapRouteLineAnswer;
import game.rpc.proto.MapRouteLineAsk;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：跨服副本匹配与跨服公共大地图分线路由管理器（支持 1~5 服单人/整队匹配进魔龙巢穴，满员秒开、超时 6 秒自动开房）。
 */
public final class CrossMatchActorManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(CrossMatchActorManager.class);

    // 投递 CrossMatchActor 串行处理匹配排队与周期开房
    private ActorManagerService actorManagerService;
    // 查询发起匹配者所在队伍成员（支持队长带整队跨服匹配）
    private TeamService teamService;
    // 解析匹配成员当前实际连接的 Game 节点 ID（本服或跨服）
    private CenterPlayerService centerPlayerService;
    // 分配全局唯一跨服副本实例 ID
    private IdService idService;

    private volatile ScheduledFuture<?> matchTickTask;

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
        teamService = TeamService.getIns();
        centerPlayerService = CenterPlayerService.getIns();
        idService = IdService.getIns();
    }

    @Override
    public void onShutdown() {
        stopMatchTicker();
    }

    /*
     功能：启动跨服副本匹配定时轮询任务（每秒驱动一次匹配开房检查）。
     */
    public void startMatchTicker() {
        stopMatchTicker();
        matchTickTask = VirtualExecutors.scheduler().scheduleAtFixedRate(
                () -> actorManagerService.postProto(
                        CrossMatchActorId.INSTANCE,
                        CenterMatchTickAsk.newBuilder().setNowMillis(GameClock.nowMillis()).build()
                ),
                1_000L,
                1_000L,
                TimeUnit.MILLISECONDS
        );
    }

    /*
     功能：停止跨服副本匹配定时轮询任务。
     */
    public void stopMatchTicker() {
        ScheduledFuture<?> current = matchTickTask;
        matchTickTask = null;
        if (current != null) {
            current.cancel(false);
        }
    }

    /*
     功能：向 CrossMatchActor 同步投递发起跨服副本匹配请求。
     */
    public CenterStartCopyMatchAnswer callCrossMatchActorStartCopyMatch(CenterStartCopyMatchAsk centerStartCopyMatchAsk) {
        CenterStartCopyMatchAnswer centerStartCopyMatchAnswer = actorManagerService.callProto(
                CrossMatchActorId.INSTANCE,
                centerStartCopyMatchAsk
        );
        return centerStartCopyMatchAnswer != null
                ? centerStartCopyMatchAnswer
                : CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
    }

    /*
     功能：向 CrossMatchActor 同步投递取消跨服副本匹配请求。
     */
    public CenterCancelCopyMatchAnswer callCrossMatchActorCancelCopyMatch(CenterCancelCopyMatchAsk centerCancelCopyMatchAsk) {
        CenterCancelCopyMatchAnswer centerCancelCopyMatchAnswer = actorManagerService.callProto(
                CrossMatchActorId.INSTANCE,
                centerCancelCopyMatchAsk
        );
        return centerCancelCopyMatchAnswer != null
                ? centerCancelCopyMatchAnswer
                : CenterCancelCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：同步调用目标 CrossGame 节点为玩家路由跨服公共大地图与分线并预占名额。
     */
    public CenterRouteCrossMapAnswer callCrossGameRoutePublicMap(CenterRouteCrossMapAsk centerRouteCrossMapAsk) {
        // 1. 校验目标地图为跨服公共大地图并选取健康 CrossGame 节点
        MapConfig mapConfig = LegendConfigModule.getMap(centerRouteCrossMapAsk.getMapId());
        if (mapConfig == null || mapConfig.isCross != 1 || mapConfig.isCopy != 0) {
            return CenterRouteCrossMapAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        NodeInfo crossGameNode = NacosServiceDiscovery.chooseSingleCrossGame();
        if (crossGameNode == null) {
            return CenterRouteCrossMapAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }

        // 2. 调用目标 CrossGame 节点完成选线、动态扩线与入图名额预占
        MapRouteLineAnswer mapRouteLineAnswer = Cluster.callGame(crossGameNode.nodeId(), stub -> stub.routeCrossLine(
                MapRouteLineAsk.newBuilder()
                        .setMapId(centerRouteCrossMapAsk.getMapId())
                        .setPreferredLineId(centerRouteCrossMapAsk.getPreferredLineId())
                        .setRequireExactLine(centerRouteCrossMapAsk.getRequireExactLine())
                        .setIgnoreLoad(centerRouteCrossMapAsk.getIgnoreLoad())
                        .setRoleId(centerRouteCrossMapAsk.getRoleId())
                        .build()
        ));
        if (mapRouteLineAnswer == null) {
            return CenterRouteCrossMapAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }

        // 3. 封装 CrossGame 节点 ID、WS 地址、分线号与预占令牌返回给调用方 Game 服
        return CenterRouteCrossMapAnswer.newBuilder()
                .setCode(mapRouteLineAnswer.getCode())
                .setMapNodeId(crossGameNode.nodeId().id())
                .setMapIndex(mapRouteLineAnswer.getMapIndex())
                .setLineId(mapRouteLineAnswer.getLineId())
                .setReservationToken(mapRouteLineAnswer.getReservationToken())
                .setCrossWsUrl(crossGameNode.publicWsUrl())
                .build();
    }

    /*
     功能：查询跨服公共大地图当前活跃分线与负载列表。
     */
    public CenterQueryCrossLinesAnswer callCrossGameQueryMapLines(CenterQueryCrossLinesAsk centerQueryCrossLinesAsk) {
        // 1. 校验目标地图支持跨服分线查询并定位可用 CrossGame 节点
        MapConfig mapConfig = LegendConfigModule.getMap(centerQueryCrossLinesAsk.getMapId());
        if (mapConfig == null || mapConfig.isCross != 1 || mapConfig.isCopy != 0) {
            return CenterQueryCrossLinesAnswer.newBuilder().setCode(ErrorCode.MapLineNotSupported).build();
        }
        NodeInfo crossGameNode = NacosServiceDiscovery.chooseSingleCrossGame();
        if (crossGameNode == null) {
            return CenterQueryCrossLinesAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }

        // 2. 透传查询跨服地图活跃分线列表并组装响应
        MapQueryLinesAnswer mapQueryLinesAnswer = Cluster.callGame(crossGameNode.nodeId(), stub -> stub.queryCrossLines(
                MapQueryLinesAsk.newBuilder().setMapId(centerQueryCrossLinesAsk.getMapId()).build()
        ));
        if (mapQueryLinesAnswer == null) {
            return CenterQueryCrossLinesAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }
        return CenterQueryCrossLinesAnswer.newBuilder()
                .setCode(mapQueryLinesAnswer.getCode())
                .setMapId(mapQueryLinesAnswer.getMapId())
                .setMaxLines(mapQueryLinesAnswer.getMaxLines())
                .addAllLines(mapQueryLinesAnswer.getLinesList())
                .build();
    }

    // ==================== CrossMatchActor 邮箱内串行处理 ====================

    /*
     功能：在 CrossMatchActor 邮箱内串行受理单人或整队副本匹配入队并尝试触发开房。
     */
    public CenterStartCopyMatchAnswer handleStartCopyMatch(
            CrossMatchActor crossMatchActor,
            CenterStartCopyMatchAsk centerStartCopyMatchAsk,
            boolean spawning
    ) {
        // 1. 初始化 Actor 状态并校验传送门与目标跨服副本配置
        ensureState(crossMatchActor, spawning);
        CrossMatchActorState crossMatchActorState = crossMatchActor.getState();

        MapDoorConfig mapDoorConfig = LegendConfigModule.getDoor(centerStartCopyMatchAsk.getDoorId());
        if (mapDoorConfig == null) {
            return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        MapConfig targetMapConfig = LegendConfigModule.getMap(mapDoorConfig.mapId2);
        if (targetMapConfig == null || targetMapConfig.isCopy != 1) {
            return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }

        // 2. 组装本次匹配成员列表（有队伍时校验队长身份并携带在线队员）并排查重复排队
        List<MatchEntry.MatchedMember> members = new ArrayList<>();
        if (centerStartCopyMatchAsk.getTeamId() > 0) {
            CenterTeamActionAnswer centerTeamActionAnswer = teamService.callTeamActorAction(CenterTeamActionAsk.newBuilder()
                    .setActionType(10)
                    .setRoleId(centerStartCopyMatchAsk.getRoleId())
                    .build());
            if (centerTeamActionAnswer.getCode() == ErrorCode.ErrOk && centerTeamActionAnswer.hasTeam()) {
                TeamInfo teamInfo = centerTeamActionAnswer.getTeam();
                if (teamInfo.getLeaderRoleId() != centerStartCopyMatchAsk.getRoleId()) {
                    return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.TeamNotLeader).build();
                }
                for (TeamMemberInfo teamMemberInfo : teamInfo.getMembersList()) {
                    if (teamMemberInfo.getOnline()) {
                        members.add(new MatchEntry.MatchedMember(teamMemberInfo.getRoleId(), teamMemberInfo.getSectorId()));
                    }
                }
            }
        }
        if (members.isEmpty()) {
            members.add(new MatchEntry.MatchedMember(
                    centerStartCopyMatchAsk.getRoleId(),
                    centerStartCopyMatchAsk.getSectorId()
            ));
        }
        for (MatchEntry.MatchedMember member : members) {
            if (crossMatchActorState.getRoleId2DoorIdMap().containsKey(member.roleId())) {
                return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.MapCopyAlreadyMatch).build();
            }
        }

        // 3. 写入目标传送门匹配队列并立即尝试凑齐开房
        long nowMillis = GameClock.nowMillis();
        MatchEntry matchEntry = new MatchEntry(
                mapDoorConfig.id,
                targetMapConfig.id,
                centerStartCopyMatchAsk.getRoleId(),
                List.copyOf(members),
                nowMillis
        );
        crossMatchActorState.getOrCreateQueue(mapDoorConfig.id).add(matchEntry);
        for (MatchEntry.MatchedMember member : members) {
            crossMatchActorState.getRoleId2DoorIdMap().put(member.roleId(), mapDoorConfig.id);
        }

        tryDispatchQueue(crossMatchActorState, mapDoorConfig, targetMapConfig, nowMillis);
        return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：在 CrossMatchActor 邮箱内串行移除角色及同组队伍的匹配排队记录。
     */
    public CenterCancelCopyMatchAnswer handleCancelCopyMatch(
            CrossMatchActor crossMatchActor,
            CenterCancelCopyMatchAsk centerCancelCopyMatchAsk,
            boolean spawning
    ) {
        // 1. 查询角色当前所在的副本匹配传送门，未在队列中则直接返回成功
        ensureState(crossMatchActor, spawning);
        CrossMatchActorState crossMatchActorState = crossMatchActor.getState();
        Integer doorId = crossMatchActorState.getRoleId2DoorIdMap().get(centerCancelCopyMatchAsk.getRoleId());
        if (doorId == null) {
            return CenterCancelCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
        }

        // 2. 从匹配队列移除包含该角色的条目并同步清理同组队员排队索引
        List<MatchEntry> queue = crossMatchActorState.getDoorId2QueueMap().get(doorId);
        if (queue != null) {
            Iterator<MatchEntry> iterator = queue.iterator();
            while (iterator.hasNext()) {
                MatchEntry matchEntry = iterator.next();
                boolean contains = matchEntry.members().stream()
                        .anyMatch(member -> member.roleId() == centerCancelCopyMatchAsk.getRoleId());
                if (contains) {
                    iterator.remove();
                    for (MatchEntry.MatchedMember matchedMember : matchEntry.members()) {
                        crossMatchActorState.getRoleId2DoorIdMap().remove(matchedMember.roleId());
                    }
                    break;
                }
            }
        }
        return CenterCancelCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：在 CrossMatchActor 邮箱内定时扫描各副本匹配队列并对满足人数或超时的批次开房。
     */
    public CenterMatchTickAnswer handleMatchTick(
            CrossMatchActor crossMatchActor,
            CenterMatchTickAsk centerMatchTickAsk,
            boolean spawning
    ) {
        // 1. 确保匹配状态已初始化并读取本次 Tick 逻辑时间
        ensureState(crossMatchActor, spawning);
        CrossMatchActorState crossMatchActorState = crossMatchActor.getState();
        long nowMillis = centerMatchTickAsk.getNowMillis();

        // 2. 遍历所有非空副本排队队列并检查人数满员或超时开房条件
        for (Map.Entry<Integer, List<MatchEntry>> queueEntry : crossMatchActorState.getDoorId2QueueMap().entrySet()) {
            if (queueEntry.getValue().isEmpty()) {
                continue;
            }
            MapDoorConfig mapDoorConfig = LegendConfigModule.getDoor(queueEntry.getKey());
            if (mapDoorConfig == null) {
                continue;
            }
            MapConfig targetMapConfig = LegendConfigModule.getMap(mapDoorConfig.mapId2);
            if (targetMapConfig != null) {
                tryDispatchQueue(crossMatchActorState, mapDoorConfig, targetMapConfig, nowMillis);
            }
        }
        return CenterMatchTickAnswer.newBuilder().setOk(true).build();
    }

    private void tryDispatchQueue(
            CrossMatchActorState crossMatchActorState,
            MapDoorConfig mapDoorConfig,
            MapConfig targetMapConfig,
            long nowMillis
    ) {
        // 1. 获取目标传送门排队队列并计算开房所需人数与超时阈值
        List<MatchEntry> queue = crossMatchActorState.getOrCreateQueue(mapDoorConfig.id);
        if (queue.isEmpty()) {
            return;
        }
        int needPlayers = Math.max(1, targetMapConfig.copyNum);
        GlobalConfig globalConfig = LegendConfigModule.getGlobal();
        long timeoutMillis = Math.max(2, globalConfig.copyMatchTimeoutSec) * 1000L;

        // 2. 循环校验满员或队首等待超时条件，按批出队并开启跨服副本实例
        while (!queue.isEmpty()) {
            int totalPlayers = 0;
            for (MatchEntry matchEntry : queue) {
                totalPlayers += matchEntry.members().size();
            }
            boolean enoughPlayers = totalPlayers >= needPlayers;
            boolean timedOut = (nowMillis - queue.getFirst().enqueuedAtMillis()) >= timeoutMillis;
            if (!enoughPlayers && !timedOut) {
                break;
            }

            List<MatchEntry.MatchedMember> batch = new ArrayList<>();
            Iterator<MatchEntry> iterator = queue.iterator();
            while (iterator.hasNext()) {
                MatchEntry matchEntry = iterator.next();
                if (!batch.isEmpty() && batch.size() + matchEntry.members().size() > Math.max(needPlayers, 4)) {
                    break;
                }
                batch.addAll(matchEntry.members());
                iterator.remove();
                for (MatchEntry.MatchedMember matchedMember : matchEntry.members()) {
                    crossMatchActorState.getRoleId2DoorIdMap().remove(matchedMember.roleId());
                }
                if (batch.size() >= needPlayers) {
                    break;
                }
            }
            if (!batch.isEmpty()) {
                openCrossCopyMap(mapDoorConfig, targetMapConfig, batch);
            }
        }
    }

    private void openCrossCopyMap(
            MapDoorConfig mapDoorConfig,
            MapConfig targetMapConfig,
            List<MatchEntry.MatchedMember> members
    ) {
        // 1. 轮询选取可用跨服 CrossGame 节点并分配全局唯一副本实例 ID
        NodeInfo crossGameNode = NacosServiceDiscovery.chooseCrossGame();
        if (crossGameNode == null) {
            logger.warn("暂无可用跨服 CrossGame 节点，无法开启跨服副本: mapId={}", targetMapConfig.id);
            return;
        }
        long mapIndex = idService.newCrossMapIndex();

        // 2. 调用目标 CrossGame 节点创建带白名单的跨服副本实例
        List<Long> allowedRoleIds = members.stream().map(MatchEntry.MatchedMember::roleId).toList();
        MapCreateCopyAnswer mapCreateCopyAnswer = Cluster.callGame(
                crossGameNode.nodeId(),
                stub -> stub.createCopyMap(MapCreateCopyAsk.newBuilder()
                        .setMapId(targetMapConfig.id)
                        .setMapIndex(mapIndex)
                        .addAllAllowedRoleIds(allowedRoleIds)
                        .build())
        );
        if (mapCreateCopyAnswer == null || !mapCreateCopyAnswer.getOk()) {
            logger.warn("在 CrossGame 节点创建跨服副本失败: crossNode={}, mapIndex={}", crossGameNode.nodeId(), mapIndex);
            return;
        }

        // 3. 副本创建成功后逐一通知各成员当前实际连接的 Game 服传送入图
        int spawnX = LegendConfigModule.doorCellCenter(mapDoorConfig.x2);
        int spawnY = LegendConfigModule.doorCellCenter(mapDoorConfig.y2);
        for (MatchEntry.MatchedMember member : members) {
            int currentNodeId = centerPlayerService.resolveCurrentNodeId(member.roleId(), member.sectorId());
            GameTeamOrMatchNotifyAsk gameTeamOrMatchNotifyAsk = GameTeamOrMatchNotifyAsk.newBuilder()
                    .setRoleId(member.roleId())
                    .setNotifyType(2)
                    .setDoorId(mapDoorConfig.id)
                    .setMapId(targetMapConfig.id)
                    .setMapIndex(mapIndex)
                    .setMapNodeId(crossGameNode.nodeId().id())
                    .setSpawnX(spawnX)
                    .setSpawnY(spawnY)
                    .build();
            Cluster.postGame(new NodeId(currentNodeId), stub -> stub.notifyTeamOrMatch(gameTeamOrMatchNotifyAsk));
        }
        logger.info("跨服副本匹配开房成功: mapId={}, mapIndex={}, crossNode={}, players={}",
                targetMapConfig.id, mapIndex, crossGameNode.nodeId().id(), allowedRoleIds);
    }

    private static void ensureState(CrossMatchActor crossMatchActor, boolean spawning) {
        if (spawning || crossMatchActor.getState() == null) {
            crossMatchActor.setState(new CrossMatchActorState());
        }
    }
}
