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
    public CenterStartCopyMatchAnswer startCopyMatch(CenterStartCopyMatchAsk ask) {
        CenterStartCopyMatchAnswer ans = actorManagerService.callProto(CrossMatchActorId.INSTANCE, ask);
        return ans != null ? ans : CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
    }

    /*
     功能：向 CrossMatchActor 同步投递取消跨服副本匹配请求。
     */
    public CenterCancelCopyMatchAnswer cancelCopyMatch(CenterCancelCopyMatchAsk ask) {
        CenterCancelCopyMatchAnswer ans = actorManagerService.callProto(CrossMatchActorId.INSTANCE, ask);
        return ans != null ? ans : CenterCancelCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：为玩家路由跨服公共大地图目标节点与分线并预占名额。
     */
    public CenterRouteCrossMapAnswer routeCrossPublicMap(CenterRouteCrossMapAsk ask) {
        // 1. 校验目标地图为跨服公共大地图并选取健康 CrossGame 节点
        MapConfig cfg = LegendConfigModule.getMap(ask.getMapId());
        if (cfg == null || cfg.isCross != 1 || cfg.isCopy != 0) {
            return CenterRouteCrossMapAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        NodeInfo crossGameNode = NacosServiceDiscovery.chooseSingleCrossGame();
        if (crossGameNode == null) {
            return CenterRouteCrossMapAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }

        // 2. 调用目标 CrossGame 节点完成选线、动态扩线与入图名额预占
        MapRouteLineAnswer lineAns = Cluster.callGame(crossGameNode.nodeId(), stub -> stub.routeCrossLine(
                MapRouteLineAsk.newBuilder()
                        .setMapId(ask.getMapId())
                        .setPreferredLineId(ask.getPreferredLineId())
                        .setRequireExactLine(ask.getRequireExactLine())
                        .setIgnoreLoad(ask.getIgnoreLoad())
                        .setRoleId(ask.getRoleId())
                        .build()
        ));
        if (lineAns == null) {
            return CenterRouteCrossMapAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }

        // 3. 封装 CrossGame 节点 ID、WS 地址、分线号与预占令牌返回给调用方 Game 服
        return CenterRouteCrossMapAnswer.newBuilder()
                .setCode(lineAns.getCode())
                .setMapNodeId(crossGameNode.nodeId().id())
                .setMapIndex(lineAns.getMapIndex())
                .setLineId(lineAns.getLineId())
                .setReservationToken(lineAns.getReservationToken())
                .setCrossWsUrl(crossGameNode.publicWsUrl())
                .build();
    }

    /*
     功能：查询跨服公共大地图当前活跃分线与负载列表。
     */
    public CenterQueryCrossLinesAnswer queryCrossMapLines(CenterQueryCrossLinesAsk ask) {
        // 1. 校验目标地图支持跨服分线查询并定位可用 CrossGame 节点
        MapConfig cfg = LegendConfigModule.getMap(ask.getMapId());
        if (cfg == null || cfg.isCross != 1 || cfg.isCopy != 0) {
            return CenterQueryCrossLinesAnswer.newBuilder().setCode(ErrorCode.MapLineNotSupported).build();
        }
        NodeInfo crossGameNode = NacosServiceDiscovery.chooseSingleCrossGame();
        if (crossGameNode == null) {
            return CenterQueryCrossLinesAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }

        // 2. 透传查询跨服地图活跃分线列表并组装响应
        MapQueryLinesAnswer ans = Cluster.callGame(crossGameNode.nodeId(), stub -> stub.queryCrossLines(
                MapQueryLinesAsk.newBuilder().setMapId(ask.getMapId()).build()
        ));
        if (ans == null) {
            return CenterQueryCrossLinesAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }
        return CenterQueryCrossLinesAnswer.newBuilder()
                .setCode(ans.getCode())
                .setMapId(ans.getMapId())
                .setMaxLines(ans.getMaxLines())
                .addAllLines(ans.getLinesList())
                .build();
    }

    // ==================== CrossMatchActor 邮箱内串行处理 ====================

    /*
     功能：在 CrossMatchActor 邮箱内串行受理单人或整队副本匹配入队并尝试触发开房。
     */
    public CenterStartCopyMatchAnswer handleStartCopyMatch(
            CrossMatchActor actor,
            CenterStartCopyMatchAsk ask,
            boolean spawning
    ) {
        // 1. 初始化 Actor 状态并校验传送门与目标跨服副本配置
        ensureState(actor, spawning);
        CrossMatchActorState state = actor.getState();

        MapDoorConfig doorCfg = LegendConfigModule.getDoor(ask.getDoorId());
        if (doorCfg == null) {
            return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        MapConfig targetMap = LegendConfigModule.getMap(doorCfg.mapId2);
        if (targetMap == null || targetMap.isCopy != 1) {
            return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }

        // 2. 组装本次匹配成员列表（有队伍时校验队长身份并携带在线队员）并排查重复排队
        List<MatchEntry.MatchedMember> members = new ArrayList<>();
        if (ask.getTeamId() > 0) {
            CenterTeamActionAnswer teamAns = teamService.teamAction(CenterTeamActionAsk.newBuilder()
                    .setActionType(10)
                    .setRoleId(ask.getRoleId())
                    .build());
            if (teamAns.getCode() == ErrorCode.ErrOk && teamAns.hasTeam()) {
                TeamInfo team = teamAns.getTeam();
                if (team.getLeaderRoleId() != ask.getRoleId()) {
                    return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.TeamNotLeader).build();
                }
                for (TeamMemberInfo m : team.getMembersList()) {
                    if (m.getOnline()) {
                        members.add(new MatchEntry.MatchedMember(m.getRoleId(), m.getSectorId()));
                    }
                }
            }
        }
        if (members.isEmpty()) {
            members.add(new MatchEntry.MatchedMember(ask.getRoleId(), ask.getSectorId()));
        }
        for (MatchEntry.MatchedMember member : members) {
            if (state.getRoleId2DoorIdMap().containsKey(member.roleId())) {
                return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.MapCopyAlreadyMatch).build();
            }
        }

        // 3. 写入目标传送门匹配队列并立即尝试凑齐开房
        long nowMillis = GameClock.nowMillis();
        MatchEntry entry = new MatchEntry(doorCfg.id, targetMap.id, ask.getRoleId(), List.copyOf(members), nowMillis);
        state.getOrCreateQueue(doorCfg.id).add(entry);
        for (MatchEntry.MatchedMember member : members) {
            state.getRoleId2DoorIdMap().put(member.roleId(), doorCfg.id);
        }

        tryDispatchQueue(state, doorCfg, targetMap, nowMillis);
        return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：在 CrossMatchActor 邮箱内串行移除角色及同组队伍的匹配排队记录。
     */
    public CenterCancelCopyMatchAnswer handleCancelCopyMatch(
            CrossMatchActor actor,
            CenterCancelCopyMatchAsk ask,
            boolean spawning
    ) {
        // 1. 查询角色当前所在的副本匹配传送门，未在队列中则直接返回成功
        ensureState(actor, spawning);
        CrossMatchActorState state = actor.getState();
        Integer doorId = state.getRoleId2DoorIdMap().get(ask.getRoleId());
        if (doorId == null) {
            return CenterCancelCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
        }

        // 2. 从匹配队列移除包含该角色的条目并同步清理同组队员排队索引
        List<MatchEntry> queue = state.getDoorId2QueueMap().get(doorId);
        if (queue != null) {
            Iterator<MatchEntry> it = queue.iterator();
            while (it.hasNext()) {
                MatchEntry entry = it.next();
                boolean contains = entry.members().stream().anyMatch(m -> m.roleId() == ask.getRoleId());
                if (contains) {
                    it.remove();
                    for (MatchEntry.MatchedMember m : entry.members()) {
                        state.getRoleId2DoorIdMap().remove(m.roleId());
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
            CrossMatchActor actor,
            CenterMatchTickAsk ask,
            boolean spawning
    ) {
        // 1. 确保匹配状态已初始化并读取本次 Tick 逻辑时间
        ensureState(actor, spawning);
        CrossMatchActorState state = actor.getState();
        long nowMillis = ask.getNowMillis();

        // 2. 遍历所有非空副本排队队列并检查人数满员或超时开房条件
        for (Map.Entry<Integer, List<MatchEntry>> entry : state.getDoorId2QueueMap().entrySet()) {
            if (entry.getValue().isEmpty()) {
                continue;
            }
            MapDoorConfig doorCfg = LegendConfigModule.getDoor(entry.getKey());
            if (doorCfg == null) {
                continue;
            }
            MapConfig targetMap = LegendConfigModule.getMap(doorCfg.mapId2);
            if (targetMap != null) {
                tryDispatchQueue(state, doorCfg, targetMap, nowMillis);
            }
        }
        return CenterMatchTickAnswer.newBuilder().setOk(true).build();
    }

    private void tryDispatchQueue(
            CrossMatchActorState state,
            MapDoorConfig doorCfg,
            MapConfig targetMap,
            long nowMillis
    ) {
        // 1. 获取目标传送门排队队列并计算开房所需人数与超时阈值
        List<MatchEntry> queue = state.getOrCreateQueue(doorCfg.id);
        if (queue.isEmpty()) {
            return;
        }
        int needPlayers = Math.max(1, targetMap.copyNum);
        GlobalConfig global = LegendConfigModule.getGlobal();
        long timeoutMillis = Math.max(2, global.copyMatchTimeoutSec) * 1000L;

        // 2. 循环校验满员或队首等待超时条件，按批出队并开启跨服副本实例
        while (!queue.isEmpty()) {
            int totalPlayers = 0;
            for (MatchEntry e : queue) {
                totalPlayers += e.members().size();
            }
            boolean enoughPlayers = totalPlayers >= needPlayers;
            boolean timedOut = (nowMillis - queue.getFirst().enqueuedAtMillis()) >= timeoutMillis;
            if (!enoughPlayers && !timedOut) {
                break;
            }

            List<MatchEntry.MatchedMember> batch = new ArrayList<>();
            Iterator<MatchEntry> it = queue.iterator();
            while (it.hasNext()) {
                MatchEntry entry = it.next();
                if (!batch.isEmpty() && batch.size() + entry.members().size() > Math.max(needPlayers, 4)) {
                    break;
                }
                batch.addAll(entry.members());
                it.remove();
                for (MatchEntry.MatchedMember m : entry.members()) {
                    state.getRoleId2DoorIdMap().remove(m.roleId());
                }
                if (batch.size() >= needPlayers) {
                    break;
                }
            }
            if (!batch.isEmpty()) {
                openCrossCopyMap(doorCfg, targetMap, batch);
            }
        }
    }

    private void openCrossCopyMap(
            MapDoorConfig doorCfg,
            MapConfig targetMap,
            List<MatchEntry.MatchedMember> members
    ) {
        // 1. 轮询选取可用跨服 CrossGame 节点并分配全局唯一副本实例 ID
        NodeInfo crossGameNode = NacosServiceDiscovery.chooseCrossGame();
        if (crossGameNode == null) {
            logger.warn("暂无可用跨服 CrossGame 节点，无法开启跨服副本: mapId={}", targetMap.id);
            return;
        }
        long mapIndex = idService.newCrossMapIndex();

        // 2. 调用目标 CrossGame 节点创建带白名单的跨服副本实例
        List<Long> allowedRoleIds = members.stream().map(MatchEntry.MatchedMember::roleId).toList();
        MapCreateCopyAnswer createAns = Cluster.callGame(
                crossGameNode.nodeId(),
                stub -> stub.createCopyMap(MapCreateCopyAsk.newBuilder()
                        .setMapId(targetMap.id)
                        .setMapIndex(mapIndex)
                        .addAllAllowedRoleIds(allowedRoleIds)
                        .build())
        );
        if (createAns == null || !createAns.getOk()) {
            logger.warn("在 CrossGame 节点创建跨服副本失败: crossNode={}, mapIndex={}", crossGameNode.nodeId(), mapIndex);
            return;
        }

        // 3. 副本创建成功后逐一通知各成员当前实际连接的 Game 服传送入图
        int spawnX = LegendConfigModule.doorCellCenter(doorCfg.x2);
        int spawnY = LegendConfigModule.doorCellCenter(doorCfg.y2);
        for (MatchEntry.MatchedMember member : members) {
            int currentNodeId = centerPlayerService.resolveCurrentNodeId(member.roleId(), member.sectorId());
            GameTeamOrMatchNotifyAsk notify = GameTeamOrMatchNotifyAsk.newBuilder()
                    .setRoleId(member.roleId())
                    .setNotifyType(2)
                    .setDoorId(doorCfg.id)
                    .setMapId(targetMap.id)
                    .setMapIndex(mapIndex)
                    .setMapNodeId(crossGameNode.nodeId().id())
                    .setSpawnX(spawnX)
                    .setSpawnY(spawnY)
                    .build();
            Cluster.postGame(new NodeId(currentNodeId), stub -> stub.notifyTeamOrMatch(notify));
        }
        logger.info("跨服副本匹配开房成功: mapId={}, mapIndex={}, crossNode={}, players={}",
                targetMap.id, mapIndex, crossGameNode.nodeId().id(), allowedRoleIds);
    }

    private static void ensureState(CrossMatchActor actor, boolean spawning) {
        if (spawning || actor.getState() == null) {
            actor.setState(new CrossMatchActorState());
        }
    }
}
