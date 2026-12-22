package game.game.modules.map.manager;

import com.google.protobuf.Message;
import game.common.mapengine.IMapTransport;
import game.common.mapengine.MapGrid;
import game.common.mapengine.MapLineIdCodec;
import game.common.mapengine.SubLineRouteResult;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.modules.map.MapService;
import game.common.nacos.NodeId;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.MapConfig;
import game.common.xls.MapDoorConfig;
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
import game.proto.MsgId;
import game.proto.SystemMarqueePush;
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
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.GamePushPlayerAsk;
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
 功能：场景地图代理管理器，根据玩家当前所在地图自动路由至本服 MapService 或跨服 Map 节点（Cluster.callMap）。
 */
public final class MapProxyManager implements IService {
    // 读取与更新角色状态、下发响应、构建地图战斗快照与安全离图
    private PlayerService playerService;
    // 路由本服常驻大地图（map1 比奇主城 / map2 盟重荒野）的统一 MapActor 服务
    private MapService mapService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
        mapService = MapService.getIns();
    }

    /*
     功能：向统一 MapService 注入本服同进程直投传输通道，并启动本服常驻公共大地图基础分线与 200ms Tick。
     */
    public void startLocalMapsAndTicker() {
        // 1. 构建基于本服 PlayerService 同进程直投的地图传输通道
        IMapTransport localTransport = new IMapTransport() {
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
                // 由 MapActorManager 内部统一触发副本关闭
            }
        };
        // 2. 启动本服常驻公共大地图基础分线与 200ms 场景 Tick
        mapService.startPublicMapsAndTicker(false, localTransport);
    }

    /*
     功能：处理玩家进入当前绑定地图（本服或跨服），入图失败时释放分线预占并按需回迁安全区。
     */
    public void handleMapEnter(PlayerActor actor, MapEnterReq req) {
        // 1. 提取当前绑定地图信息、消费分线预占令牌并组装入图请求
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
        // 2. 按跨服或本服路由调用对应地图节点入图
        MapActorEnterAnswer ans = enteringCross
                ? Cluster.callMap(new NodeId(enteringNodeId), stub -> stub.enterMap(ask))
                : mapService.enterMap(ask);

        // 3. 若目标分线或跨服副本进图失败，释放预占令牌并按需回迁至安全区可用分线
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
                    mapService.releaseLineReservation(enteringMapId, enteringLineId, reservationToken);
                }
            }
            if (enteringCross) {
                GlobalConfig global = LegendConfigModule.getGlobal();
                SubLineRouteResult fallbackRoute = mapService.routeLine(global.safeZoneMapId, 0, false, false);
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
                ans = mapService.enterMap(fallbackAsk);
            }
        }
        // 4. 更新角色在图标记与分线号，同步全量状态并下发入图响应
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

    /*
     功能：将玩家寻路移动请求转发至当前所在本服或跨服地图。
     */
    public void handleMapMove(PlayerActor actor, MapMoveReq req) {
        // 1. 构造移动请求并按跨服或本服路由转发至目标地图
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
                : mapService.move(ask);
        // 2. 回包移动结果码至客户端
        ErrorCode code = ans != null ? ans.getCode() : ErrorCode.MapNotFound;
        playerService.postToClient(player, MapMoveResp.newBuilder().setCode(code).build());
    }

    /*
     功能：将玩家释放技能请求转发至当前所在本服或跨服地图并返回冷却结果。
     */
    public void handleMapUseSkill(PlayerActor actor, MapUseSkillReq req) {
        // 1. 组装施法参数并路由转发至当前本服或跨服地图节点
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
                : mapService.useSkill(ask);
        // 2. 封装施法错误码与冷却截止时间回包客户端
        MapUseSkillResp resp = ans != null
                ? MapUseSkillResp.newBuilder().setCode(ans.getCode()).setCdEndMillis(ans.getCdEndMillis()).build()
                : MapUseSkillResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        playerService.postToClient(player, resp);
    }

    /*
     功能：处理玩家经传送门切换公共地图，支持优先跟随队长分线及本服/跨服选线绑定。
     */
    public void handleMapChangeMap(PlayerActor actor, MapChangeMapReq req) {
        // 1. 校验传送门归属与目标公共地图配置有效性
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

        // 2. 若在队伍中则优先查询并跟随队长所在分线（忽略软人数上限）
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

        // 3. 按跨服或本服路由目标分线，离图后绑定新地图坐标与预占令牌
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
            SubLineRouteResult route = mapService.routeLine(targetMap.id, preferredLineId, false, ignoreLoad);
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

        // 4. 下发切图响应、切图通知推送并同步全量角色状态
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

    /*
     功能：将玩家拾取地面掉落请求转发至当前所在本服或跨服地图。
     */
    public void handleMapPickItem(PlayerActor actor, MapPickItemReq req) {
        // 1. 构造拾取掉落请求并转发至当前所在本服或跨服地图
        Player player = actor.getState().getPlayer();
        MapActorPickItemAsk ask = MapActorPickItemAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setEntityId(req.getEntityId())
                .build();
        MapActorPickItemAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.pickItem(ask))
                : mapService.pickItem(ask);
        // 2. 组装拾取结果并回包客户端
        MapPickItemResp resp = ans != null
                ? MapPickItemResp.newBuilder().setCode(ans.getCode()).setItemId(ans.getItemId()).setNum(ans.getNum()).build()
                : MapPickItemResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        playerService.postToClient(player, resp);
    }

    /*
     功能：将玩家查看目标玩家资料请求转发至当前所在本服或跨服地图。
     */
    public void handleMapInspectPlayer(PlayerActor actor, MapInspectPlayerReq req) {
        // 1. 构造资料查询请求并路由至当前本服或跨服地图节点
        Player player = actor.getState().getPlayer();
        MapActorInspectAsk ask = MapActorInspectAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setEntityId(req.getEntityId())
                .build();
        MapActorInspectAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.inspectPlayer(ask))
                : mapService.inspectPlayer(ask);
        // 2. 回包目标玩家资料或未找到错误码
        MapInspectPlayerResp resp = ans != null
                ? ans.getResp()
                : MapInspectPlayerResp.newBuilder().setCode(ErrorCode.RoleNotFound).build();
        playerService.postToClient(player, resp);
    }

    /*
     功能：向 Center 发起跨服副本匹配并记录当前匹配传送门 ID。
     */
    public void handleCopyMatchStart(PlayerActor actor, MapCopyMatchStartReq req) {
        // 1. 确定副本传送门 ID 并向 Center 发起跨服副本匹配请求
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
        // 2. 匹配受理成功时记录本地匹配状态并回包客户端
        ErrorCode code = ans != null ? ans.getCode() : ErrorCode.ErrServerBusy;
        if (code == ErrorCode.ErrOk) {
            player.setMatchingCopyDoorId(doorId);
        }
        playerService.postToClient(player, MapCopyMatchStartResp.newBuilder()
                .setCode(code)
                .setDoorId(doorId)
                .build());
    }

    /*
     功能：向 Center 取消跨服副本匹配并清空本地匹配状态。
     */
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

    /*
     功能：处理玩家原地金币复活或免费回比奇安全区满血复活。
     */
    public void handleMapRespawn(PlayerActor actor, MapRespawnReq req) {
        // 1. 若选择原地复活则先校验金币是否充足
        Player player = actor.getState().getPlayer();
        GlobalConfig global = LegendConfigModule.getGlobal();
        if (req.getInPlace()) {
            if (player.getDbRole().getGold() < global.respawnInPlaceGold) {
                playerService.postToClient(player, MapRespawnResp.newBuilder().setCode(ErrorCode.GoldNotEnough).build());
                return;
            }
        }

        // 2. 向当前所在本服或跨服地图节点请求复活结算
        MapActorRespawnAsk ask = MapActorRespawnAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setInPlace(req.getInPlace())
                .build();
        MapActorRespawnAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.respawn(ask))
                : mapService.respawn(ask);

        if (ans == null || ans.getCode() != ErrorCode.ErrOk) {
            ErrorCode err = ans != null ? ans.getCode() : ErrorCode.MapNotFound;
            playerService.postToClient(player, MapRespawnResp.newBuilder().setCode(err).build());
            return;
        }

        // 3. 原地复活分支：扣除金币、恢复血蓝并同步全量状态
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

        // 4. 免费安全区回城复活分支：按需路由至比奇安全区分线或同图复位并同步状态
        boolean needSwitchMap = player.isCurrentCrossMap() || player.getDbRole().getMapId() != global.safeZoneMapId;
        player.getDbRole().setHp(ans.getHp());
        player.getDbRole().setMp(ans.getMp());
        if (needSwitchMap) {
            SubLineRouteResult route = mapService.routeLine(global.safeZoneMapId, 0, false, false);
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
        // 1. 解析目标地图 ID 并校验该地图是否支持分线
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

        // 2. 跨服公共地图向 Center 查询分线状态并回包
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

        // 3. 本服公共地图直接读取本地分线注册表并回包
        List<MapLineInfo> lines = mapService.queryLines(targetMapId);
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
        // 1. 校验玩家当前所在地图是否支持分线
        Player player = actor.getState().getPlayer();
        int mapId = player.getDbRole().getMapId();
        MapConfig mapCfg = LegendConfigModule.getMap(mapId);
        if (mapCfg == null || !MapLineIdCodec.supportsSubLine(mapCfg)) {
            return "当前地图（mapId=" + mapId + "）不支持分线";
        }
        // 2. 按跨服或本服拉取当前所有活跃分线列表
        List<MapLineInfo> lines;
        if (mapCfg.isCross == 1) {
            CenterQueryCrossLinesAnswer ans = Cluster.callCenter(stub -> stub.queryCrossMapLines(
                    CenterQueryCrossLinesAsk.newBuilder().setMapId(mapId).build()
            ));
            lines = ans != null ? ans.getLinesList() : List.of();
        } else {
            lines = mapService.queryLines(mapId);
        }
        // 3. 格式化拼接各分线人数、负载与 Boss 存活状态摘要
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
        // 1. 校验地图支持切线、角色存活以及非 GM 切线冷却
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

        // 2. 确定目标分线号（若跟随队长则查询队长同图分线并忽略负载上限）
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

        // 3. 按跨服或本服校验并预占目标分线，离图后原地保留坐标绑定新分线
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
            SubLineRouteResult route = mapService.routeLine(mapId, targetLineId, true, ignoreLoad);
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

        // 4. 更新切线冷却、推送切图通知与同步状态后返回切线响应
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
