package game.game.modules.map.manager;

import game.common.mapengine.MapGrid;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.nacos.NodeId;
import game.common.rpc.Cluster;
import game.common.service.IService;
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
import game.proto.MapMoveReq;
import game.proto.MapMoveResp;
import game.proto.MapPickItemReq;
import game.proto.MapPickItemResp;
import game.proto.MapRespawnReq;
import game.proto.MapRespawnResp;
import game.proto.MapSwitchPush;
import game.proto.MapUseSkillReq;
import game.proto.MapUseSkillResp;
import game.rpc.proto.CenterCancelCopyMatchAnswer;
import game.rpc.proto.CenterCancelCopyMatchAsk;
import game.rpc.proto.CenterRouteCrossMapAnswer;
import game.rpc.proto.CenterRouteCrossMapAsk;
import game.rpc.proto.CenterStartCopyMatchAnswer;
import game.rpc.proto.CenterStartCopyMatchAsk;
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
        MapActorEnterAsk ask = MapActorEnterAsk.newBuilder()
                .setMapId(player.getDbRole().getMapId())
                .setMapIndex(player.getCurrentMapIndex())
                .setPlayer(playerService.buildMapPlayerInit(player))
                .build();
        MapActorEnterAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.enterMap(ask))
                : localMapService.enterMap(ask);

        // 若跨服副本已失效，自动回迁至比奇主城安全区
        if (ans == null || ans.getResp().getCode() != ErrorCode.ErrOk) {
            if (player.isCurrentCrossMap()) {
                GlobalConfig global = LegendConfigModule.getGlobal();
                player.bindLocalMap(global.safeZoneMapId, global.safeZoneCenterX, global.safeZoneCenterY);
                MapActorEnterAsk fallbackAsk = MapActorEnterAsk.newBuilder()
                        .setMapId(global.safeZoneMapId)
                        .setMapIndex(global.safeZoneMapId)
                        .setPlayer(playerService.buildMapPlayerInit(player))
                        .build();
                ans = localMapService.enterMap(fallbackAsk);
            }
        }
        MapEnterResp resp = ans != null ? ans.getResp() : MapEnterResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        if (resp.getCode() == ErrorCode.ErrOk) {
            player.setEnteredMap(true);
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

        if (targetMap.isCross == 1) {
            CenterRouteCrossMapAnswer route = Cluster.callCenter(stub -> stub.routeCrossPublicMap(
                    CenterRouteCrossMapAsk.newBuilder().setMapId(targetMap.id).build()
            ));
            if (route == null || route.getCode() != ErrorCode.ErrOk) {
                playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(ErrorCode.ErrServerBusy).build());
                return;
            }
            playerService.leaveCurrentMap(player);
            player.bindCrossMap(targetMap.id, route.getMapIndex(), route.getMapNodeId(), spawnX, spawnY);
        } else {
            playerService.leaveCurrentMap(player);
            player.bindLocalMap(targetMap.id, spawnX, spawnY);
        }

        playerService.postToClient(player, MapChangeMapResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMapId(targetMap.id)
                .setIsCross(targetMap.isCross == 1)
                .build());
        playerService.postToClient(player, MapSwitchPush.newBuilder()
                .setMapId(targetMap.id)
                .setMapIndex(player.getCurrentMapIndex())
                .setIsCross(targetMap.isCross == 1)
                .setReason("已传送至【" + targetMap.name + "】")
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
            player.bindLocalMap(global.safeZoneMapId, global.safeZoneCenterX, global.safeZoneCenterY);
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
                    .setMapIndex(global.safeZoneMapId)
                    .setIsCross(false)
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
}
