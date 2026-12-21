package game.game.modules.map.manager;

import game.common.mapengine.MapGrid;
import game.common.mapengine.MapLineIdCodec;
import game.common.mapengine.SubLineRouteResult;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.nacos.NodeId;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.MapConfig;
import game.common.xls.MapDoorConfig;
import game.game.modules.localmap.LocalMapService;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.MapChangeMapReq;
import game.proto.MapChangeMapResp;
import game.proto.MapCopyMatchCancelReq;
import game.proto.MapCopyMatchCancelResp;
import game.proto.MapCopyMatchStartReq;
import game.proto.MapCopyMatchStartResp;
import game.proto.MapEnterReq;
import game.proto.MapEnterResp;
import game.proto.MapInspectPlayerReq;
import game.proto.MapInspectPlayerResp;
import game.proto.MapLineInfo;
import game.proto.MapLineListReq;
import game.proto.MapLineListResp;
import game.proto.MapLineLoad;
import game.proto.MapMoveReq;
import game.proto.MapMoveResp;
import game.proto.MapPickItemReq;
import game.proto.MapPickItemResp;
import game.proto.MapRespawnReq;
import game.proto.MapRespawnResp;
import game.proto.MapSwitchLineReq;
import game.proto.MapSwitchLineResp;
import game.proto.MapSwitchPush;
import game.proto.MapUseSkillReq;
import game.proto.MapUseSkillResp;
import game.rpc.proto.CenterCancelCopyMatchAnswer;
import game.rpc.proto.CenterCancelCopyMatchAsk;
import game.rpc.proto.CenterQueryCrossLinesAnswer;
import game.rpc.proto.CenterQueryCrossLinesAsk;
import game.rpc.proto.CenterRouteCrossMapAnswer;
import game.rpc.proto.CenterRouteCrossMapAsk;
import game.rpc.proto.CenterStartCopyMatchAnswer;
import game.rpc.proto.CenterStartCopyMatchAsk;
import game.rpc.proto.CenterTeamLeaderLocAnswer;
import game.rpc.proto.CenterTeamLeaderLocAsk;
import game.rpc.proto.MapActorEnterAnswer;
import game.rpc.proto.MapActorEnterAsk;
import game.rpc.proto.MapActorInspectAnswer;
import game.rpc.proto.MapActorInspectAsk;
import game.rpc.proto.MapActorMoveAnswer;
import game.rpc.proto.MapActorMoveAsk;
import game.rpc.proto.MapActorPickItemAnswer;
import game.rpc.proto.MapActorPickItemAsk;
import game.rpc.proto.MapActorRespawnAnswer;
import game.rpc.proto.MapActorRespawnAsk;
import game.rpc.proto.MapActorUseSkillAnswer;
import game.rpc.proto.MapActorUseSkillAsk;
import game.rpc.proto.MapReleaseLineReserveAsk;
import java.util.List;

/*
 功能：场景地图代理管理器，根据玩家当前所在地图自动路由至本服 LocalMapService 或跨服 Map 节点（Cluster.callMap）。
 */
public final class MapProxyManager implements IService {
    // 读取与更新角色状态、下发响应、构建地图战斗快照与安全离图
    private PlayerService playerService;
    // 路由本服常驻大地图（map1 比奇主城 / map2 盟重荒野）
    private LocalMapService localMapService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
        localMapService = LocalMapService.getIns();
    }

    public void handleMapEnter(PlayerActor actor, MapEnterReq req) {
        Player player = actor.getState().getPlayer();
        long reservationToken = player.consumePendingLineReservationToken();
        int enteringMapId = player.getDbRole().getMapId();
        int enteringLineId = player.getCurrentLineId();
        boolean enteringCross = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0;
        int enteringNodeId = player.getCurrentMapNodeId();

        MapActorEnterAsk ask = MapActorEnterAsk.newBuilder()
                .setMapId(enteringMapId)
                .setMapIndex(player.getCurrentMapIndex())
                .setPlayer(playerService.buildMapPlayerInit(player))
                .setReservationToken(reservationToken)
                .build();
        MapActorEnterAnswer ans = enteringCross
                ? Cluster.callMap(new NodeId(enteringNodeId), stub -> stub.enterMap(ask))
                : localMapService.enterMap(ask);

        // 若目标分线或跨服副本进图失败，释放预占令牌并按需回迁至安全区可用分线
        if (ans == null || ans.getResp().getCode() != ErrorCode.ErrOk) {
            if (reservationToken > 0L && enteringLineId > 0) {
                if (enteringCross) {
                    Cluster.postMap(new NodeId(enteringNodeId), stub -> stub.releaseLineReservation(
                            MapReleaseLineReserveAsk.newBuilder()
                                    .setMapId(enteringMapId)
                                    .setLineId(enteringLineId)
                                    .setReservationToken(reservationToken)
                                    .build()
                    ));
                } else {
                    localMapService.releaseLineReservation(enteringMapId, enteringLineId, reservationToken);
                }
            }
            if (enteringCross) {
                GlobalConfig global = LegendConfigModule.getGlobal();
                SubLineRouteResult fallbackRoute = localMapService.routeLocalLine(global.safeZoneMapId, 0, false, false);
                if (fallbackRoute.isOk()) {
                    player.bindLocalMap(
                            global.safeZoneMapId,
                            fallbackRoute.lineId(),
                            fallbackRoute.mapIndex(),
                            global.safeZoneCenterX,
                            global.safeZoneCenterY,
                            fallbackRoute.reservationToken()
                    );
                } else {
                    player.bindLocalMap(global.safeZoneMapId, global.safeZoneCenterX, global.safeZoneCenterY);
                }
                long fallbackToken = player.consumePendingLineReservationToken();
                MapActorEnterAsk fallbackAsk = MapActorEnterAsk.newBuilder()
                        .setMapId(global.safeZoneMapId)
                        .setMapIndex(player.getCurrentMapIndex())
                        .setPlayer(playerService.buildMapPlayerInit(player))
                        .setReservationToken(fallbackToken)
                        .build();
                ans = localMapService.enterMap(fallbackAsk);
            }
        }
        MapEnterResp resp = ans != null ? ans.getResp() : MapEnterResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        if (resp.getCode() == ErrorCode.ErrOk) {
            player.setEnteredMap(true);
            player.setCurrentLineId(resp.getLineId());
            if (resp.getLineId() > 0) {
                player.getDbRole().setLineId(resp.getLineId());
            }
            playerService.syncFullPlayerState(player, false);
        }
        playerService.postToClient(player, resp);
    }

    public void handleMapMove(PlayerActor actor, MapMoveReq req) {
        Player player = actor.getState().getPlayer();
        MapActorMoveAsk ask = MapActorMoveAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setX(req.getX())
                .setY(req.getY())
                .addAllPath(req.getPathList())
                .build();
        MapActorMoveAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.move(ask))
                : localMapService.move(ask);
        ErrorCode code = ans != null ? ans.getCode() : ErrorCode.MapNotFound;
        playerService.postToClient(player, MapMoveResp.newBuilder().setCode(code).build());
    }

    public void handleMapUseSkill(PlayerActor actor, MapUseSkillReq req) {
        Player player = actor.getState().getPlayer();
        MapActorUseSkillAsk ask = MapActorUseSkillAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setSkillId(req.getSkillId())
                .setTargetEntityId(req.getTargetEntityId())
                .setX(req.getX())
                .setY(req.getY())
                .build();
        MapActorUseSkillAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.useSkill(ask))
                : localMapService.useSkill(ask);
        MapUseSkillResp resp = ans != null
                ? MapUseSkillResp.newBuilder().setCode(ans.getCode()).setCdEndMillis(ans.getCdEndMillis()).build()
                : MapUseSkillResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        playerService.postToClient(player, resp);
    }

    public void handleMapChangeMap(PlayerActor actor, MapChangeMapReq req) {
        Player player = actor.getState().getPlayer();
        MapDoorConfig door = LegendConfigModule.getDoor(req.getDoorId());
        if (door == null || door.mapId != player.getDbRole().getMapId()) {
            playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(ErrorCode.MapNotFound).build());
            return;
        }
        MapConfig targetMap = LegendConfigModule.getMap(door.mapId2);
        if (targetMap == null || targetMap.isCopy == 1) {
            playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }

        int spawnX = MapGrid.doorCellCenter(door.x2);
        int spawnY = MapGrid.doorCellCenter(door.y2);

        // 进图优先跟随队长所在分线（参考 rj LogicSceneManager.gotoScene + ignoreLoad）
        int preferredLineId = 0;
        boolean ignoreLoad = false;
        if (player.getTeamId() > 0L) {
            CenterTeamLeaderLocAnswer leaderLoc = queryLeaderLocation(player);
            if (leaderLoc != null && leaderLoc.getHasLeader() && leaderLoc.getOnline()
                    && leaderLoc.getMapId() == targetMap.id && leaderLoc.getLineId() > 0) {
                boolean sameScope = targetMap.isCross == 1 || leaderLoc.getLeaderSectorId() == player.getSectorId();
                if (sameScope) {
                    preferredLineId = leaderLoc.getLineId();
                    ignoreLoad = true;
                }
            }
        }

        if (targetMap.isCross == 1) {
            int finalPreferredLine = preferredLineId;
            boolean finalIgnoreLoad = ignoreLoad;
            CenterRouteCrossMapAnswer route = Cluster.callCenter(stub -> stub.routeCrossPublicMap(
                    CenterRouteCrossMapAsk.newBuilder()
                            .setMapId(targetMap.id)
                            .setPreferredLineId(finalPreferredLine)
                            .setRequireExactLine(false)
                            .setIgnoreLoad(finalIgnoreLoad)
                            .setRoleId(player.getPlayerId())
                            .build()
            ));
            if (route == null || route.getCode() != ErrorCode.ErrOk) {
                ErrorCode err = route != null ? route.getCode() : ErrorCode.ErrServerBusy;
                playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(err).build());
                return;
            }
            playerService.leaveCurrentMap(player);
            player.bindCrossMap(
                    targetMap.id,
                    route.getLineId(),
                    route.getMapIndex(),
                    route.getMapNodeId(),
                    spawnX,
                    spawnY,
                    route.getReservationToken()
            );
        } else {
            SubLineRouteResult route = localMapService.routeLocalLine(targetMap.id, preferredLineId, false, ignoreLoad);
            if (!route.isOk()) {
                playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(route.code()).build());
                return;
            }
            playerService.leaveCurrentMap(player);
            player.bindLocalMap(
                    targetMap.id,
                    route.lineId(),
                    route.mapIndex(),
                    spawnX,
                    spawnY,
                    route.reservationToken()
            );
        }

        String lineLabel = player.getCurrentLineId() > 0 ? (" " + player.getCurrentLineId() + "线") : "";
        playerService.postToClient(player, MapChangeMapResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMapId(targetMap.id)
                .setIsCross(targetMap.isCross == 1)
                .setLineId(player.getCurrentLineId())
                .build());
        playerService.postToClient(player, MapSwitchPush.newBuilder()
                .setMapId(targetMap.id)
                .setMapIndex(player.getCurrentMapIndex())
                .setIsCross(targetMap.isCross == 1)
                .setLineId(player.getCurrentLineId())
                .setReason("已传送至【" + targetMap.name + lineLabel + "】")
                .build());
        playerService.syncFullPlayerState(player, false);
    }

    public void handleMapPickItem(PlayerActor actor, MapPickItemReq req) {
        Player player = actor.getState().getPlayer();
        MapActorPickItemAsk ask = MapActorPickItemAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setEntityId(req.getEntityId())
                .build();
        MapActorPickItemAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.pickItem(ask))
                : localMapService.pickItem(ask);
        MapPickItemResp resp = ans != null
                ? MapPickItemResp.newBuilder().setCode(ans.getCode()).setItemId(ans.getItemId()).setNum(ans.getNum()).build()
                : MapPickItemResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        playerService.postToClient(player, resp);
    }

    public void handleMapInspectPlayer(PlayerActor actor, MapInspectPlayerReq req) {
        Player player = actor.getState().getPlayer();
        MapActorInspectAsk ask = MapActorInspectAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setEntityId(req.getEntityId())
                .build();
        MapActorInspectAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.inspectPlayer(ask))
                : localMapService.inspectPlayer(ask);
        MapInspectPlayerResp resp = ans != null
                ? ans.getResp()
                : MapInspectPlayerResp.newBuilder().setCode(ErrorCode.RoleNotFound).build();
        playerService.postToClient(player, resp);
    }

    public void handleCopyMatchStart(PlayerActor actor, MapCopyMatchStartReq req) {
        Player player = actor.getState().getPlayer();
        int doorId = req.getDoorId() > 0 ? req.getDoorId() : 2;
        CenterStartCopyMatchAnswer ans = Cluster.callCenter(stub -> stub.startCopyMatch(
                CenterStartCopyMatchAsk.newBuilder()
                        .setRoleId(player.getPlayerId())
                        .setSectorId(player.getSectorId())
                        .setDoorId(doorId)
                        .setTeamId(player.getTeamId())
                        .build()
        ));
        ErrorCode code = ans != null ? ans.getCode() : ErrorCode.ErrServerBusy;
        if (code == ErrorCode.ErrOk) {
            player.setMatchingCopyDoorId(doorId);
        }
        playerService.postToClient(player, MapCopyMatchStartResp.newBuilder()
                .setCode(code)
                .setDoorId(doorId)
                .build());
    }

    public void handleCopyMatchCancel(PlayerActor actor, MapCopyMatchCancelReq req) {
        Player player = actor.getState().getPlayer();
        CenterCancelCopyMatchAnswer ans = Cluster.callCenter(stub -> stub.cancelCopyMatch(
                CenterCancelCopyMatchAsk.newBuilder()
                        .setRoleId(player.getPlayerId())
                        .setSectorId(player.getSectorId())
                        .build()
        ));
        player.setMatchingCopyDoorId(0);
        ErrorCode code = ans != null ? ans.getCode() : ErrorCode.ErrOk;
        playerService.postToClient(player, MapCopyMatchCancelResp.newBuilder().setCode(code).build());
    }

    public void handleMapRespawn(PlayerActor actor, MapRespawnReq req) {
        Player player = actor.getState().getPlayer();
        GlobalConfig global = LegendConfigModule.getGlobal();
        if (req.getInPlace()) {
            if (player.getDbRole().getGold() < global.respawnInPlaceGold) {
                playerService.postToClient(player, MapRespawnResp.newBuilder().setCode(ErrorCode.GoldNotEnough).build());
                return;
            }
        }

        MapActorRespawnAsk ask = MapActorRespawnAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setInPlace(req.getInPlace())
                .build();
        MapActorRespawnAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.respawn(ask))
                : localMapService.respawn(ask);

        if (ans == null || ans.getCode() != ErrorCode.ErrOk) {
            ErrorCode err = ans != null ? ans.getCode() : ErrorCode.MapNotFound;
            playerService.postToClient(player, MapRespawnResp.newBuilder().setCode(err).build());
            return;
        }

        if (req.getInPlace()) {
            player.getDbRole().setGold(player.getDbRole().getGold() - global.respawnInPlaceGold);
            player.getDbRole().setHp(ans.getHp());
            player.getDbRole().setMp(ans.getMp());
            playerService.postToClient(player, MapRespawnResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(player.getDbRole().getMapId())
                    .setX(ans.getX())
                    .setY(ans.getY())
                    .setHp(ans.getHp())
                    .setMp(ans.getMp())
                    .build());
            playerService.syncFullPlayerState(player, false);
            return;
        }

        // 免费安全区回城复活
        boolean needSwitchMap = player.isCurrentCrossMap() || player.getDbRole().getMapId() != global.safeZoneMapId;
        player.getDbRole().setHp(ans.getHp());
        player.getDbRole().setMp(ans.getMp());
        if (needSwitchMap) {
            SubLineRouteResult route = localMapService.routeLocalLine(global.safeZoneMapId, 0, false, false);
            if (route.isOk()) {
                player.bindLocalMap(
                        global.safeZoneMapId,
                        route.lineId(),
                        route.mapIndex(),
                        global.safeZoneCenterX,
                        global.safeZoneCenterY,
                        route.reservationToken()
                );
            } else {
                player.bindLocalMap(global.safeZoneMapId, global.safeZoneCenterX, global.safeZoneCenterY);
            }
            playerService.postToClient(player, MapRespawnResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(global.safeZoneMapId)
                    .setX(global.safeZoneCenterX)
                    .setY(global.safeZoneCenterY)
                    .setHp(ans.getHp())
                    .setMp(ans.getMp())
                    .build());
            playerService.postToClient(player, MapSwitchPush.newBuilder()
                    .setMapId(global.safeZoneMapId)
                    .setMapIndex(player.getCurrentMapIndex())
                    .setIsCross(false)
                    .setLineId(player.getCurrentLineId())
                    .setReason("已在比奇安全区满血复活")
                    .build());
        } else {
            player.getDbRole().setX(ans.getX());
            player.getDbRole().setY(ans.getY());
            playerService.postToClient(player, MapRespawnResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(global.safeZoneMapId)
                    .setX(ans.getX())
                    .setY(ans.getY())
                    .setHp(ans.getHp())
                    .setMp(ans.getMp())
                    .build());
        }
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：只读查询指定或当前静态地图的活跃分线列表（含负载色标、人数与 Boss 存活状态）。
     */
    public void handleMapLineList(PlayerActor actor, MapLineListReq req) {
        Player player = actor.getState().getPlayer();
        int targetMapId = req.getMapId() > 0 ? req.getMapId() : player.getDbRole().getMapId();
        MapConfig mapCfg = LegendConfigModule.getMap(targetMapId);
        if (mapCfg == null || !MapLineIdCodec.supportsSubLine(mapCfg)) {
            playerService.postToClient(player, MapLineListResp.newBuilder()
                    .setCode(ErrorCode.MapLineNotSupported)
                    .setMapId(targetMapId)
                    .build());
            return;
        }
        int currentLineId = player.getDbRole().getMapId() == targetMapId ? player.getCurrentLineId() : 0;
        if (mapCfg.isCross == 1) {
            CenterQueryCrossLinesAnswer ans = Cluster.callCenter(stub -> stub.queryCrossMapLines(
                    CenterQueryCrossLinesAsk.newBuilder().setMapId(targetMapId).build()
            ));
            if (ans == null || ans.getCode() != ErrorCode.ErrOk) {
                ErrorCode err = ans != null ? ans.getCode() : ErrorCode.ErrServerBusy;
                playerService.postToClient(player, MapLineListResp.newBuilder()
                        .setCode(err)
                        .setMapId(targetMapId)
                        .build());
                return;
            }
            playerService.postToClient(player, MapLineListResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(targetMapId)
                    .setCurrentLineId(currentLineId)
                    .setMaxLines(ans.getMaxLines())
                    .addAllLines(ans.getLinesList())
                    .build());
            return;
        }

        List<MapLineInfo> lines = localMapService.queryLocalLines(targetMapId);
        playerService.postToClient(player, MapLineListResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMapId(targetMapId)
                .setCurrentLineId(currentLineId)
                .setMaxLines(MapLineIdCodec.resolveMaxLines(mapCfg))
                .addAllLines(lines)
                .build());
    }

    /*
     功能：处理玩家手动切换分线或一键跟随队长分线（原地保留坐标，死亡禁切，带冷却校验）。
     */
    public void handleMapSwitchLine(PlayerActor actor, MapSwitchLineReq req) {
        Player player = actor.getState().getPlayer();
        MapSwitchLineResp resp = doSwitchLine(player, req.getTargetLineId(), req.getFollowTeamLeader(), false);
        playerService.postToClient(player, resp);
    }

    /*
     功能：GM 调试切线（忽略切线冷却与软人数上限）。
     */
    public String executeGmSwitchLine(PlayerActor actor, int targetLineId) {
        Player player = actor.getState().getPlayer();
        MapSwitchLineResp resp = doSwitchLine(player, targetLineId, false, true);
        if (resp.getCode() == ErrorCode.ErrOk) {
            return "GM 已原地切换至【" + resp.getLineId() + "线】(mapIndex=" + resp.getMapIndex() + ")";
        }
        return "GM 切线失败: code=" + resp.getCode().name();
    }

    /*
     功能：GM 调试输出当前地图分线总览文本。
     */
    public String formatGmSubLineSummary(PlayerActor actor) {
        Player player = actor.getState().getPlayer();
        int mapId = player.getDbRole().getMapId();
        MapConfig mapCfg = LegendConfigModule.getMap(mapId);
        if (mapCfg == null || !MapLineIdCodec.supportsSubLine(mapCfg)) {
            return "当前地图（mapId=" + mapId + "）不支持分线";
        }
        List<MapLineInfo> lines;
        if (mapCfg.isCross == 1) {
            CenterQueryCrossLinesAnswer ans = Cluster.callCenter(stub -> stub.queryCrossMapLines(
                    CenterQueryCrossLinesAsk.newBuilder().setMapId(mapId).build()
            ));
            lines = ans != null ? ans.getLinesList() : List.of();
        } else {
            lines = localMapService.queryLocalLines(mapId);
        }
        StringBuilder sb = new StringBuilder();
        sb.append(mapCfg.name).append("（当前 ").append(player.getCurrentLineId())
                .append("线，上限 ").append(MapLineIdCodec.resolveMaxLines(mapCfg)).append("线）：");
        for (MapLineInfo info : lines) {
            String loadText = switch (info.getLoad()) {
                case LineLoadFull -> "爆满";
                case LineLoadHeavy -> "繁忙";
                default -> "流畅";
            };
            sb.append(" [").append(info.getLineId()).append("线 ")
                    .append(info.getPlayerCount()).append("/").append(info.getMaxPlayers())
                    .append(" ").append(loadText);
            if (info.getHasBoss()) {
                sb.append(info.getBossAlive() ? " Boss存活" : " Boss冷却中");
            }
            sb.append("]");
        }
        return sb.toString();
    }

    private MapSwitchLineResp doSwitchLine(
            Player player,
            int requestedLineId,
            boolean followTeamLeader,
            boolean gmBypass
    ) {
        int mapId = player.getDbRole().getMapId();
        MapConfig mapCfg = LegendConfigModule.getMap(mapId);
        if (mapCfg == null || !MapLineIdCodec.supportsSubLine(mapCfg) || (!gmBypass && mapCfg.allowSwitchLine != 1)) {
            return MapSwitchLineResp.newBuilder().setCode(ErrorCode.MapLineNotSupported).setMapId(mapId).build();
        }
        if (player.getDbRole().getHp() <= 0) {
            return MapSwitchLineResp.newBuilder().setCode(ErrorCode.MapRoleDead).setMapId(mapId).build();
        }

        GlobalConfig global = LegendConfigModule.getGlobal();
        long nowMillis = GameClock.nowMillis();
        long cdMillis = Math.max(1, global.switchLineCdSec) * 1000L;
        if (!gmBypass && player.getLastSwitchLineMillis() > 0L) {
            long cdEnd = player.getLastSwitchLineMillis() + cdMillis;
            if (nowMillis < cdEnd) {
                return MapSwitchLineResp.newBuilder()
                        .setCode(ErrorCode.MapLineCooldown)
                        .setMapId(mapId)
                        .setLineId(player.getCurrentLineId())
                        .setCdEndMillis(cdEnd)
                        .build();
            }
        }

        int targetLineId = requestedLineId;
        boolean ignoreLoad = gmBypass;
        if (followTeamLeader) {
            if (player.getTeamId() <= 0L) {
                return MapSwitchLineResp.newBuilder().setCode(ErrorCode.TeamNotIn).setMapId(mapId).build();
            }
            CenterTeamLeaderLocAnswer leaderLoc = queryLeaderLocation(player);
            if (leaderLoc == null || !leaderLoc.getHasLeader() || !leaderLoc.getOnline()) {
                return MapSwitchLineResp.newBuilder().setCode(ErrorCode.MapLineNotFound).setMapId(mapId).build();
            }
            boolean sameScope = mapCfg.isCross == 1 || leaderLoc.getLeaderSectorId() == player.getSectorId();
            if (!sameScope || leaderLoc.getMapId() != mapId || leaderLoc.getLineId() <= 0) {
                return MapSwitchLineResp.newBuilder().setCode(ErrorCode.MapLineNotFound).setMapId(mapId).build();
            }
            targetLineId = leaderLoc.getLineId();
            ignoreLoad = true;
        }

        if (targetLineId <= 0) {
            return MapSwitchLineResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).setMapId(mapId).build();
        }
        if (targetLineId == player.getCurrentLineId()) {
            return MapSwitchLineResp.newBuilder()
                    .setCode(ErrorCode.MapLineSame)
                    .setMapId(mapId)
                    .setLineId(targetLineId)
                    .setMapIndex(player.getCurrentMapIndex())
                    .build();
        }

        int keepX = player.getDbRole().getX();
        int keepY = player.getDbRole().getY();
        if (mapCfg.isCross == 1) {
            int finalTargetLineId = targetLineId;
            boolean finalIgnoreLoad = ignoreLoad;
            CenterRouteCrossMapAnswer route = Cluster.callCenter(stub -> stub.routeCrossPublicMap(
                    CenterRouteCrossMapAsk.newBuilder()
                            .setMapId(mapId)
                            .setPreferredLineId(finalTargetLineId)
                            .setRequireExactLine(true)
                            .setIgnoreLoad(finalIgnoreLoad)
                            .setRoleId(player.getPlayerId())
                            .build()
            ));
            if (route == null || route.getCode() != ErrorCode.ErrOk) {
                ErrorCode err = route != null ? route.getCode() : ErrorCode.ErrServerBusy;
                return MapSwitchLineResp.newBuilder().setCode(err).setMapId(mapId).build();
            }
            playerService.leaveCurrentMap(player);
            player.bindCrossMap(
                    mapId,
                    route.getLineId(),
                    route.getMapIndex(),
                    route.getMapNodeId(),
                    keepX,
                    keepY,
                    route.getReservationToken()
            );
        } else {
            SubLineRouteResult route = localMapService.routeLocalLine(mapId, targetLineId, true, ignoreLoad);
            if (!route.isOk()) {
                return MapSwitchLineResp.newBuilder().setCode(route.code()).setMapId(mapId).build();
            }
            playerService.leaveCurrentMap(player);
            player.bindLocalMap(
                    mapId,
                    route.lineId(),
                    route.mapIndex(),
                    keepX,
                    keepY,
                    route.reservationToken()
            );
        }

        if (!gmBypass) {
            player.setLastSwitchLineMillis(nowMillis);
        }
        long cdEndMillis = nowMillis + cdMillis;
        playerService.postToClient(player, MapSwitchPush.newBuilder()
                .setMapId(mapId)
                .setMapIndex(player.getCurrentMapIndex())
                .setIsCross(mapCfg.isCross == 1)
                .setLineId(player.getCurrentLineId())
                .setReason((followTeamLeader ? "已跟随队长切换至【" : "已切换至【")
                        + mapCfg.name + " " + player.getCurrentLineId() + "线】")
                .build());
        playerService.syncFullPlayerState(player, false);
        return MapSwitchLineResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMapId(mapId)
                .setLineId(player.getCurrentLineId())
                .setMapIndex(player.getCurrentMapIndex())
                .setCdEndMillis(cdEndMillis)
                .build();
    }

    private CenterTeamLeaderLocAnswer queryLeaderLocation(Player player) {
        return Cluster.callCenter(stub -> stub.queryTeamLeaderLocation(
                CenterTeamLeaderLocAsk.newBuilder()
                        .setRoleId(player.getPlayerId())
                        .setTeamId(player.getTeamId())
                        .build()
        ));
    }
}
