package game.center.modules.crossmatch.manager;

import game.center.modules.crossmatch.actor.CrossMatchActor;
import game.center.modules.crossmatch.actor.CrossMatchActorId;
import game.center.modules.crossmatch.actor.CrossMatchActorState;
import game.center.modules.crossmatch.model.MatchEntry;
import game.center.modules.team.TeamService;
import game.common.actor.ActorManagerService;
import game.common.concurrent.VirtualExecutors;
import game.common.mapengine.MapGrid;
import game.common.modules.id.IdService;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.nacos.NacosServiceDiscovery;
import game.common.nacos.NodeId;
import game.common.nacos.NodeInfo;
import game.common.nacos.NodeKind;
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
    // 分配全局唯一跨服副本实例 ID
    private IdService idService;

    private volatile ScheduledFuture<?> matchTickTask;

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
        teamService = TeamService.getIns();
        idService = IdService.getIns();
    }

    @Override
    public void onShutdown() {
        stopMatchTicker();
    }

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

    public void stopMatchTicker() {
        ScheduledFuture<?> current = matchTickTask;
        matchTickTask = null;
        if (current != null) {
            current.cancel(false);
        }
    }

    public CenterStartCopyMatchAnswer startCopyMatch(CenterStartCopyMatchAsk ask) {
        CenterStartCopyMatchAnswer ans = actorManagerService.callProto(CrossMatchActorId.INSTANCE, ask);
        return ans != null ? ans : CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
    }

    public CenterCancelCopyMatchAnswer cancelCopyMatch(CenterCancelCopyMatchAsk ask) {
        CenterCancelCopyMatchAnswer ans = actorManagerService.callProto(CrossMatchActorId.INSTANCE, ask);
        return ans != null ? ans : CenterCancelCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    public CenterRouteCrossMapAnswer routeCrossPublicMap(CenterRouteCrossMapAsk ask) {
        MapConfig cfg = LegendConfigModule.getMap(ask.getMapId());
        if (cfg == null || cfg.isCross != 1 || cfg.isCopy != 0) {
            return CenterRouteCrossMapAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        NodeInfo mapNode = NacosServiceDiscovery.chooseSingle(NodeKind.map);
        if (mapNode == null) {
            return CenterRouteCrossMapAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }
        MapRouteLineAnswer lineAns = Cluster.callMap(mapNode.nodeId(), stub -> stub.routeCrossLine(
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
        return CenterRouteCrossMapAnswer.newBuilder()
                .setCode(lineAns.getCode())
                .setMapNodeId(mapNode.nodeId().id())
                .setMapIndex(lineAns.getMapIndex())
                .setLineId(lineAns.getLineId())
                .setReservationToken(lineAns.getReservationToken())
                .build();
    }

    public CenterQueryCrossLinesAnswer queryCrossMapLines(CenterQueryCrossLinesAsk ask) {
        MapConfig cfg = LegendConfigModule.getMap(ask.getMapId());
        if (cfg == null || cfg.isCross != 1 || cfg.isCopy != 0) {
            return CenterQueryCrossLinesAnswer.newBuilder().setCode(ErrorCode.MapLineNotSupported).build();
        }
        NodeInfo mapNode = NacosServiceDiscovery.chooseSingle(NodeKind.map);
        if (mapNode == null) {
            return CenterQueryCrossLinesAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }
        MapQueryLinesAnswer ans = Cluster.callMap(mapNode.nodeId(), stub -> stub.queryCrossLines(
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

    public CenterStartCopyMatchAnswer handleStartCopyMatch(
            CrossMatchActor actor,
            CenterStartCopyMatchAsk ask,
            boolean spawning
    ) {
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

        long nowMillis = GameClock.nowMillis();
        MatchEntry entry = new MatchEntry(doorCfg.id, targetMap.id, ask.getRoleId(), List.copyOf(members), nowMillis);
        state.getOrCreateQueue(doorCfg.id).add(entry);
        for (MatchEntry.MatchedMember member : members) {
            state.getRoleId2DoorIdMap().put(member.roleId(), doorCfg.id);
        }

        tryDispatchQueue(state, doorCfg, targetMap, nowMillis);
        return CenterStartCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    public CenterCancelCopyMatchAnswer handleCancelCopyMatch(
            CrossMatchActor actor,
            CenterCancelCopyMatchAsk ask,
            boolean spawning
    ) {
        ensureState(actor, spawning);
        CrossMatchActorState state = actor.getState();
        Integer doorId = state.getRoleId2DoorIdMap().get(ask.getRoleId());
        if (doorId == null) {
            return CenterCancelCopyMatchAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
        }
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

    public CenterMatchTickAnswer handleMatchTick(
            CrossMatchActor actor,
            CenterMatchTickAsk ask,
            boolean spawning
    ) {
        ensureState(actor, spawning);
        CrossMatchActorState state = actor.getState();
        long nowMillis = ask.getNowMillis();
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
        List<MatchEntry> queue = state.getOrCreateQueue(doorCfg.id);
        if (queue.isEmpty()) {
            return;
        }
        int needPlayers = Math.max(1, targetMap.copyNum);
        GlobalConfig global = LegendConfigModule.getGlobal();
        long timeoutMillis = Math.max(2, global.copyMatchTimeoutSec) * 1000L;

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
        NodeInfo mapNode = NacosServiceDiscovery.chooseRoundRobin(NodeKind.map);
        if (mapNode == null) {
            logger.warn("暂无可用跨服 Map 节点，无法开启跨服副本: mapId={}", targetMap.id);
            return;
        }
        long mapIndex = idService.newCrossMapIndex();
        List<Long> allowedRoleIds = members.stream().map(MatchEntry.MatchedMember::roleId).toList();
        MapCreateCopyAnswer createAns = Cluster.callMap(
                mapNode.nodeId(),
                stub -> stub.createCopyMap(MapCreateCopyAsk.newBuilder()
                        .setMapId(targetMap.id)
                        .setMapIndex(mapIndex)
                        .addAllAllowedRoleIds(allowedRoleIds)
                        .build())
        );
        if (createAns == null || !createAns.getOk()) {
            logger.warn("在 Map 节点创建跨服副本失败: mapNode={}, mapIndex={}", mapNode.nodeId(), mapIndex);
            return;
        }
        int spawnX = MapGrid.doorCellCenter(doorCfg.x2);
        int spawnY = MapGrid.doorCellCenter(doorCfg.y2);
        for (MatchEntry.MatchedMember member : members) {
            GameTeamOrMatchNotifyAsk notify = GameTeamOrMatchNotifyAsk.newBuilder()
                    .setRoleId(member.roleId())
                    .setNotifyType(2)
                    .setDoorId(doorCfg.id)
                    .setMapId(targetMap.id)
                    .setMapIndex(mapIndex)
                    .setMapNodeId(mapNode.nodeId().id())
                    .setSpawnX(spawnX)
                    .setSpawnY(spawnY)
                    .build();
            Cluster.postGame(new NodeId(member.sectorId()), stub -> stub.notifyTeamOrMatch(notify));
        }
        logger.info("跨服副本匹配开房成功: mapId={}, mapIndex={}, mapNode={}, players={}",
                targetMap.id, mapIndex, mapNode.nodeId().id(), allowedRoleIds);
    }

    private static void ensureState(CrossMatchActor actor, boolean spawning) {
        if (spawning || actor.getState() == null) {
            actor.setState(new CrossMatchActorState());
        }
    }
}
