package game.game.modules.map.manager;

import com.google.protobuf.Message;
import game.common.context.NodeContext;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.MapConfig;
import game.common.xls.MapDoorConfig;
import game.game.modules.map.engine.IMapTransport;
import game.game.modules.map.engine.MapGrid;
import game.game.modules.map.engine.MapLineIdCodec;
import game.game.modules.map.engine.SubLineRouteResult;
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
import game.proto.MapInterruptSkillReq;
import game.proto.MapInterruptSkillResp;
import game.proto.MapLineInfo;
import game.proto.MapLineListReq;
import game.proto.MapLineListResp;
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
import game.rpc.proto.MapActorGmCombatAnswer;
import game.rpc.proto.MapActorGmCombatAsk;
import game.rpc.proto.MapActorInspectAnswer;
import game.rpc.proto.MapActorInspectAsk;
import game.rpc.proto.MapActorInterruptSkillAnswer;
import game.rpc.proto.MapActorInterruptSkillAsk;
import game.rpc.proto.MapActorMoveAnswer;
import game.rpc.proto.MapActorMoveAsk;
import game.rpc.proto.MapActorPickItemAnswer;
import game.rpc.proto.MapActorPickItemAsk;
import game.rpc.proto.MapActorRespawnAnswer;
import game.rpc.proto.MapActorRespawnAsk;
import game.rpc.proto.MapActorUseSkillAnswer;
import game.rpc.proto.MapActorUseSkillAsk;
import java.util.List;

/*
 功能：场景地图玩法管理器（同进程直调 MapActorManager，跨本服/跨服边界切图时通过 PlayerService 触发带数据直连切服）。
 */
public final class MapGameplayManager implements IService {
    // 读取与更新角色状态、下发响应、构建地图战斗快照、离图以及触发带数据直连切服
    private PlayerService playerService;
    // 同进程 MapActor 生命周期、静态分线路由与场景战斗动作调度
    private MapActorManager mapActorManager;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
        mapActorManager = SingletonFactory.getInst(MapActorManager.class);
    }

    /*
     功能：向同进程 MapActorManager 注入统一内存直投传输通道，并按本服或跨服模式启动常驻公共大地图与 200ms Tick。
     */
    public void startMapsAndTicker(boolean crossMode) {
        // 1. 构建同进程直投的统一 IMapTransport 传输通道（单播与回调直投本地 PlayerActor，跨服跑马灯全服广播）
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
                SystemMarqueePush systemMarqueePush = SystemMarqueePush.newBuilder()
                        .setText(text)
                        .setCategory(category)
                        .build();
                GameBroadcastAsk gameBroadcastAsk = GameBroadcastAsk.newBuilder()
                        .setMsgId(MsgId.MsgSystemMarqueePush)
                        .setBody(systemMarqueePush.toByteString())
                        .build();
                if (crossAllServers) {
                    Cluster.postAllGame(stub -> stub.broadcastOnline(gameBroadcastAsk));
                } else {
                    playerService.broadcastOnlinePlayers(gameBroadcastAsk);
                }
            }

            @Override
            public void sendCallback(int targetSectorId, GameMapCallbackAsk gameMapCallbackAsk) {
                playerService.postPlayerActorMapCallback(gameMapCallbackAsk);
            }

            @Override
            public void onCopyMapExpiredOrEmpty(long mapIndex) {
                // 由 MapActorManager 内部统一触发副本关闭
            }
        };

        // 2. 启动本节点归属的常驻公共大地图基础分线与 200ms 场景 Tick
        mapActorManager.startPublicMapsAndTicker(crossMode, localTransport);
    }

    /*
     功能：处理玩家进入当前进程绑定的地图，入图失败时释放分线预占并按需回迁安全区或回服。
     */
    public void handleMapEnter(PlayerActor playerActor, MapEnterReq mapEnterReq) {
        // 1. 消费分线预占令牌并向同进程 MapActor 发起入图请求
        Player player = playerActor.getState().getPlayer();
        long reservationToken = player.consumePendingLineReservationToken();
        int enteringMapId = player.getDbRole().getMapId();
        int enteringLineId = player.getCurrentLineId();

        MapActorEnterAsk mapActorEnterAsk = MapActorEnterAsk.newBuilder()
                .setMapId(enteringMapId)
                .setMapIndex(player.getCurrentMapIndex())
                .setPlayer(playerService.buildMapPlayerInit(player))
                .setReservationToken(reservationToken)
                .build();
        MapActorEnterAnswer mapActorEnterAnswer = mapActorManager.callMapActorEnter(mapActorEnterAsk);

        // 2. 入图失败时释放分线预占令牌并兜底回迁本服比奇安全区
        if (mapActorEnterAnswer == null || mapActorEnterAnswer.getResp().getCode() != ErrorCode.ErrOk) {
            if (reservationToken > 0L && enteringLineId > 0) {
                mapActorManager.releaseLineReservation(enteringMapId, enteringLineId, reservationToken);
            }
            GlobalConfig globalConfig = LegendConfigModule.getGlobal();
            if (player.isCrossServer()) {
                ErrorCode transferBackError = playerService.callHomeGameInitiateTransferBack(
                        playerActor,
                        globalConfig.safeZoneMapId,
                        0,
                        globalConfig.safeZoneCenterX,
                        globalConfig.safeZoneCenterY,
                        null
                );
                if (transferBackError == ErrorCode.ErrOk) {
                    return;
                }
            } else {
                SubLineRouteResult fallbackRoute = mapActorManager.routeLine(globalConfig.safeZoneMapId, 0, false, false);
                if (fallbackRoute.isOk()) {
                    player.bindLocalMap(
                            globalConfig.safeZoneMapId,
                            fallbackRoute.lineId(),
                            fallbackRoute.mapIndex(),
                            globalConfig.safeZoneCenterX,
                            globalConfig.safeZoneCenterY,
                            fallbackRoute.reservationToken()
                    );
                } else {
                    player.bindLocalMap(globalConfig.safeZoneMapId, globalConfig.safeZoneCenterX, globalConfig.safeZoneCenterY);
                }
                long fallbackToken = player.consumePendingLineReservationToken();
                MapActorEnterAsk fallbackEnterAsk = MapActorEnterAsk.newBuilder()
                        .setMapId(globalConfig.safeZoneMapId)
                        .setMapIndex(player.getCurrentMapIndex())
                        .setPlayer(playerService.buildMapPlayerInit(player))
                        .setReservationToken(fallbackToken)
                        .build();
                mapActorEnterAnswer = mapActorManager.callMapActorEnter(fallbackEnterAsk);
            }
        }

        // 3. 更新角色在图状态与分线号、同步全量档案并回发入图快照响应
        MapEnterResp mapEnterResp = mapActorEnterAnswer != null
                ? mapActorEnterAnswer.getResp()
                : MapEnterResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        if (mapEnterResp.getCode() == ErrorCode.ErrOk) {
            player.setEnteredMap(true);
            player.setCurrentLineId(mapEnterResp.getLineId());
            if (mapEnterResp.getLineId() > 0) {
                player.getDbRole().setLineId(mapEnterResp.getLineId());
            }
            playerService.syncFullPlayerState(player, false);
        }
        playerService.postToClient(player, mapEnterResp);
    }

    /*
     功能：处理玩家在同进程地图内寻路移动。
     */
    public void handleMapMove(PlayerActor playerActor, MapMoveReq mapMoveReq) {
        // 1. 构造移动请求并同进程直调当前 MapActor 执行寻路校验与广播
        Player player = playerActor.getState().getPlayer();
        MapActorMoveAsk mapActorMoveAsk = MapActorMoveAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setX(mapMoveReq.getX())
                .setY(mapMoveReq.getY())
                .addAllPath(mapMoveReq.getPathList())
                .build();
        MapActorMoveAnswer mapActorMoveAnswer = mapActorManager.callMapActorMove(mapActorMoveAsk);

        // 2. 回包移动结果码给客户端
        ErrorCode errorCode = mapActorMoveAnswer != null ? mapActorMoveAnswer.getCode() : ErrorCode.MapNotFound;
        playerService.postToClient(player, MapMoveResp.newBuilder().setCode(errorCode).build());
    }

    /*
     功能：处理玩家在同进程地图内释放技能。
     */
    public void handleMapUseSkill(PlayerActor playerActor, MapUseSkillReq mapUseSkillReq) {
        // 1. 构造施法请求并同进程直调当前 MapActor 执行战斗结算
        Player player = playerActor.getState().getPlayer();
        MapActorUseSkillAsk mapActorUseSkillAsk = MapActorUseSkillAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setSkillId(mapUseSkillReq.getSkillId())
                .setTargetEntityId(mapUseSkillReq.getTargetEntityId())
                .setX(mapUseSkillReq.getX())
                .setY(mapUseSkillReq.getY())
                .build();
        MapActorUseSkillAnswer mapActorUseSkillAnswer = mapActorManager.callMapActorUseSkill(mapActorUseSkillAsk);

        // 2. 封装施法错误码、冷却、充能与连招窗口回包客户端
        MapUseSkillResp mapUseSkillResp = mapActorUseSkillAnswer != null
                ? MapUseSkillResp.newBuilder()
                        .setCode(mapActorUseSkillAnswer.getCode())
                        .setCdEndMillis(mapActorUseSkillAnswer.getCdEndMillis())
                        .setChargesLeft(mapActorUseSkillAnswer.getChargesLeft())
                        .setChargeRecoverEndMillis(mapActorUseSkillAnswer.getChargeRecoverEndMillis())
                        .setComboNextSkillId(mapActorUseSkillAnswer.getComboNextSkillId())
                        .setComboExpireAtMillis(mapActorUseSkillAnswer.getComboExpireAtMillis())
                        .setSkillId(mapUseSkillReq.getSkillId())
                        .setCastSkillId(mapActorUseSkillAnswer.getCastSkillId())
                        .build()
                : MapUseSkillResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        playerService.postToClient(player, mapUseSkillResp);
    }

    /*
     功能：处理玩家主动取消当前引导或前摇施法。
     */
    public void handleMapInterruptSkill(PlayerActor playerActor, MapInterruptSkillReq mapInterruptSkillReq) {
        Player player = playerActor.getState().getPlayer();
        MapActorInterruptSkillAnswer answer = mapActorManager.callMapActorInterruptSkill(
                MapActorInterruptSkillAsk.newBuilder()
                        .setMapIndex(player.getCurrentMapIndex())
                        .setRoleId(player.getPlayerId())
                        .build()
        );
        ErrorCode code = answer != null ? answer.getCode() : ErrorCode.MapNotFound;
        playerService.postToClient(player, MapInterruptSkillResp.newBuilder().setCode(code).build());
    }

    /*
     功能：供战斗 GM 命令在玩家所在地图虚拟线程内串行执行调试操作。
     */
    public MapActorGmCombatAnswer executeGmCombat(PlayerActor playerActor, String op, List<String> args) {
        Player player = playerActor.getState().getPlayer();
        return mapActorManager.callMapActorGmCombat(MapActorGmCombatAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setOp(op)
                .addAllArgs(args != null ? args : List.of())
                .build());
    }

    /*
     功能：处理玩家经传送门切换公共地图（同服同进程直接切图，跨本服/跨服边界触发带数据直连切服）。
     */
    public void handleMapChangeMap(PlayerActor playerActor, MapChangeMapReq mapChangeMapReq) {
        // 1. 校验传送门归属与目标公共地图配置有效性
        Player player = playerActor.getState().getPlayer();
        MapDoorConfig mapDoorConfig = LegendConfigModule.getDoor(mapChangeMapReq.getDoorId());
        if (mapDoorConfig == null || mapDoorConfig.mapId != player.getDbRole().getMapId()) {
            playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(ErrorCode.MapNotFound).build());
            return;
        }
        MapConfig targetMapConfig = LegendConfigModule.getMap(mapDoorConfig.mapId2);
        if (targetMapConfig == null || targetMapConfig.isCopy == 1) {
            playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }

        int spawnX = MapGrid.doorCellCenter(mapDoorConfig.x2);
        int spawnY = MapGrid.doorCellCenter(mapDoorConfig.y2);

        // 2. 若在队伍中则优先查询并跟随队长所在分线（忽略软人数上限）
        int preferredLineId = 0;
        boolean ignoreLoad = false;
        if (player.getTeamId() > 0L) {
            CenterTeamLeaderLocAnswer centerTeamLeaderLocAnswer = queryLeaderLocation(player);
            if (centerTeamLeaderLocAnswer != null && centerTeamLeaderLocAnswer.getHasLeader()
                    && centerTeamLeaderLocAnswer.getOnline()
                    && centerTeamLeaderLocAnswer.getMapId() == targetMapConfig.id
                    && centerTeamLeaderLocAnswer.getLineId() > 0) {
                boolean sameScope = targetMapConfig.isCross == 1
                        || centerTeamLeaderLocAnswer.getLeaderSectorId() == player.getSectorId();
                if (sameScope) {
                    preferredLineId = centerTeamLeaderLocAnswer.getLineId();
                    ignoreLoad = true;
                }
            }
        }

        boolean inCrossProcess = player.isCrossServer();
        boolean targetIsCross = targetMapConfig.isCross == 1;

        // 3. 本服 -> 跨服公共图（流程 A）：向 Center 路由跨服分线，再执行带数据直连切服
        if (!inCrossProcess && targetIsCross) {
            int finalPreferredLine = preferredLineId;
            boolean finalIgnoreLoad = ignoreLoad;
            CenterRouteCrossMapAnswer centerRouteCrossMapAnswer = Cluster.callCenter(stub -> stub.routeCrossPublicMap(
                    CenterRouteCrossMapAsk.newBuilder()
                            .setMapId(targetMapConfig.id)
                            .setPreferredLineId(finalPreferredLine)
                            .setRequireExactLine(false)
                            .setIgnoreLoad(finalIgnoreLoad)
                            .setRoleId(player.getPlayerId())
                            .build()
            ));
            if (centerRouteCrossMapAnswer == null || centerRouteCrossMapAnswer.getCode() != ErrorCode.ErrOk) {
                ErrorCode errorCode = centerRouteCrossMapAnswer != null
                        ? centerRouteCrossMapAnswer.getCode()
                        : ErrorCode.ErrServerBusy;
                playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(errorCode).build());
                return;
            }
            MapChangeMapResp mapChangeMapResp = MapChangeMapResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(targetMapConfig.id)
                    .setIsCross(true)
                    .setLineId(centerRouteCrossMapAnswer.getLineId())
                    .build();
            ErrorCode transferError = playerService.callCrossGameInitiateTransfer(
                    playerActor,
                    centerRouteCrossMapAnswer.getMapNodeId(),
                    targetMapConfig.id,
                    centerRouteCrossMapAnswer.getMapIndex(),
                    centerRouteCrossMapAnswer.getLineId(),
                    spawnX,
                    spawnY,
                    centerRouteCrossMapAnswer.getReservationToken(),
                    mapChangeMapResp
            );
            if (transferError != ErrorCode.ErrOk) {
                playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(transferError).build());
            }
            return;
        }

        // 4. 跨服 -> 本服地图（流程 B）：离图后回传最新 DbRole 给 HomeGame 落库并下发回服重定向
        if (inCrossProcess && !targetIsCross) {
            MapChangeMapResp mapChangeMapResp = MapChangeMapResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(targetMapConfig.id)
                    .setIsCross(false)
                    .setLineId(preferredLineId)
                    .build();
            ErrorCode transferBackError = playerService.callHomeGameInitiateTransferBack(
                    playerActor,
                    targetMapConfig.id,
                    preferredLineId,
                    spawnX,
                    spawnY,
                    mapChangeMapResp
            );
            if (transferBackError != ErrorCode.ErrOk) {
                playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(transferBackError).build());
            }
            return;
        }

        // 5. 同进程切图（本服 map1 <-> map2，或跨服内同进程切换跨服公共图）
        SubLineRouteResult routeResult = mapActorManager.routeLine(targetMapConfig.id, preferredLineId, false, ignoreLoad);
        if (!routeResult.isOk()) {
            playerService.postToClient(player, MapChangeMapResp.newBuilder().setCode(routeResult.code()).build());
            return;
        }
        playerService.callMapActorLeaveCurrent(player);
        player.bindMapInCurrentProcess(
                targetMapConfig.id,
                routeResult.lineId(),
                routeResult.mapIndex(),
                targetIsCross,
                spawnX,
                spawnY,
                routeResult.reservationToken()
        );

        String lineLabel = player.getCurrentLineId() > 0 ? (" " + player.getCurrentLineId() + "线") : "";
        playerService.postToClient(player, MapChangeMapResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMapId(targetMapConfig.id)
                .setIsCross(targetIsCross)
                .setLineId(player.getCurrentLineId())
                .build());
        playerService.postToClient(player, MapSwitchPush.newBuilder()
                .setMapId(targetMapConfig.id)
                .setMapIndex(player.getCurrentMapIndex())
                .setIsCross(targetIsCross)
                .setLineId(player.getCurrentLineId())
                .setReason("已传送至【" + targetMapConfig.name + lineLabel + "】")
                .build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：处理玩家在同进程地图内拾取地面掉落物品。
     */
    public void handleMapPickItem(PlayerActor playerActor, MapPickItemReq mapPickItemReq) {
        // 1. 构造拾取掉落请求并同进程直调当前 MapActor 结算拾取
        Player player = playerActor.getState().getPlayer();
        MapActorPickItemAsk mapActorPickItemAsk = MapActorPickItemAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setEntityId(mapPickItemReq.getEntityId())
                .build();
        MapActorPickItemAnswer mapActorPickItemAnswer = mapActorManager.callMapActorPickItem(mapActorPickItemAsk);

        // 2. 组装拾取结果并回包客户端
        MapPickItemResp mapPickItemResp = mapActorPickItemAnswer != null
                ? MapPickItemResp.newBuilder()
                        .setCode(mapActorPickItemAnswer.getCode())
                        .setItemId(mapActorPickItemAnswer.getItemId())
                        .setNum(mapActorPickItemAnswer.getNum())
                        .build()
                : MapPickItemResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        playerService.postToClient(player, mapPickItemResp);
    }

    /*
     功能：处理查看同进程场景内目标玩家详情。
     */
    public void handleMapInspectPlayer(PlayerActor playerActor, MapInspectPlayerReq mapInspectPlayerReq) {
        // 1. 同进程直调当前 MapActor 查询目标玩家资料
        Player player = playerActor.getState().getPlayer();
        MapActorInspectAsk mapActorInspectAsk = MapActorInspectAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setEntityId(mapInspectPlayerReq.getEntityId())
                .build();
        MapActorInspectAnswer mapActorInspectAnswer = mapActorManager.callMapActorInspectPlayer(mapActorInspectAsk);

        // 2. 回包目标玩家资料或未找到错误码
        MapInspectPlayerResp mapInspectPlayerResp = mapActorInspectAnswer != null
                ? mapActorInspectAnswer.getResp()
                : MapInspectPlayerResp.newBuilder().setCode(ErrorCode.RoleNotFound).build();
        playerService.postToClient(player, mapInspectPlayerResp);
    }

    /*
     功能：向 Center 发起跨服副本匹配并携带当前实际在线节点 ID。
     */
    public void handleCopyMatchStart(PlayerActor playerActor, MapCopyMatchStartReq mapCopyMatchStartReq) {
        // 1. 解析副本传送门 ID 与当前实际在线节点 ID，向 Center 提交跨服匹配
        Player player = playerActor.getState().getPlayer();
        int doorId = mapCopyMatchStartReq.getDoorId() > 0 ? mapCopyMatchStartReq.getDoorId() : 2;
        int currentNodeId = NodeContext.isIdentityInitialized() ? NodeContext.getNodeId().id() : player.getSectorId();
        CenterStartCopyMatchAnswer centerStartCopyMatchAnswer = Cluster.callCenter(stub -> stub.startCopyMatch(
                CenterStartCopyMatchAsk.newBuilder()
                        .setRoleId(player.getPlayerId())
                        .setSectorId(player.getSectorId())
                        .setDoorId(doorId)
                        .setTeamId(player.getTeamId())
                        .setCurrentNodeId(currentNodeId)
                        .build()
        ));

        // 2. 匹配受理成功时记录本地匹配状态并回包客户端
        ErrorCode errorCode = centerStartCopyMatchAnswer != null
                ? centerStartCopyMatchAnswer.getCode()
                : ErrorCode.ErrServerBusy;
        if (errorCode == ErrorCode.ErrOk) {
            player.setMatchingCopyDoorId(doorId);
        }
        playerService.postToClient(player, MapCopyMatchStartResp.newBuilder()
                .setCode(errorCode)
                .setDoorId(doorId)
                .build());
    }

    /*
     功能：向 Center 取消跨服副本匹配并清空本地匹配状态。
     */
    public void handleCopyMatchCancel(PlayerActor playerActor, MapCopyMatchCancelReq mapCopyMatchCancelReq) {
        Player player = playerActor.getState().getPlayer();
        CenterCancelCopyMatchAnswer centerCancelCopyMatchAnswer = Cluster.callCenter(stub -> stub.cancelCopyMatch(
                CenterCancelCopyMatchAsk.newBuilder()
                        .setRoleId(player.getPlayerId())
                        .setSectorId(player.getSectorId())
                        .build()
        ));
        player.setMatchingCopyDoorId(0);
        ErrorCode errorCode = centerCancelCopyMatchAnswer != null
                ? centerCancelCopyMatchAnswer.getCode()
                : ErrorCode.ErrOk;
        playerService.postToClient(player, MapCopyMatchCancelResp.newBuilder().setCode(errorCode).build());
    }

    /*
     功能：处理玩家原地金币复活或免费回比奇安全区满血复活（跨服内回城复活自动触发回服迁移）。
     */
    public void handleMapRespawn(PlayerActor playerActor, MapRespawnReq mapRespawnReq) {
        // 1. 若选择原地复活则先校验金币余额，并同进程直调 MapActor 执行复活结算
        Player player = playerActor.getState().getPlayer();
        GlobalConfig globalConfig = LegendConfigModule.getGlobal();
        if (mapRespawnReq.getInPlace() && player.getDbRole().getGold() < globalConfig.respawnInPlaceGold) {
            playerService.postToClient(player, MapRespawnResp.newBuilder().setCode(ErrorCode.GoldNotEnough).build());
            return;
        }

        MapActorRespawnAsk mapActorRespawnAsk = MapActorRespawnAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setInPlace(mapRespawnReq.getInPlace())
                .build();
        MapActorRespawnAnswer mapActorRespawnAnswer = mapActorManager.callMapActorRespawn(mapActorRespawnAsk);
        if (mapActorRespawnAnswer == null || mapActorRespawnAnswer.getCode() != ErrorCode.ErrOk) {
            ErrorCode errorCode = mapActorRespawnAnswer != null
                    ? mapActorRespawnAnswer.getCode()
                    : ErrorCode.MapNotFound;
            playerService.postToClient(player, MapRespawnResp.newBuilder().setCode(errorCode).build());
            return;
        }

        // 2. 原地复活分支：扣减金币、更新血蓝并回包
        if (mapRespawnReq.getInPlace()) {
            player.getDbRole().setGold(player.getDbRole().getGold() - globalConfig.respawnInPlaceGold);
            player.getDbRole().setHp(mapActorRespawnAnswer.getHp());
            player.getDbRole().setMp(mapActorRespawnAnswer.getMp());
            playerService.postToClient(player, MapRespawnResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(player.getDbRole().getMapId())
                    .setX(mapActorRespawnAnswer.getX())
                    .setY(mapActorRespawnAnswer.getY())
                    .setHp(mapActorRespawnAnswer.getHp())
                    .setMp(mapActorRespawnAnswer.getMp())
                    .build());
            playerService.syncFullPlayerState(player, false);
            return;
        }

        // 3. 免费安全区回城复活分支：跨服内触发回服迁移，本服内路由至比奇安全区分线
        player.getDbRole().setHp(mapActorRespawnAnswer.getHp());
        player.getDbRole().setMp(mapActorRespawnAnswer.getMp());
        if (player.isCrossServer()) {
            player.setEnteredMap(false);
            MapRespawnResp mapRespawnResp = MapRespawnResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(globalConfig.safeZoneMapId)
                    .setX(globalConfig.safeZoneCenterX)
                    .setY(globalConfig.safeZoneCenterY)
                    .setHp(mapActorRespawnAnswer.getHp())
                    .setMp(mapActorRespawnAnswer.getMp())
                    .build();
            ErrorCode transferBackError = playerService.callHomeGameInitiateTransferBack(
                    playerActor,
                    globalConfig.safeZoneMapId,
                    0,
                    globalConfig.safeZoneCenterX,
                    globalConfig.safeZoneCenterY,
                    mapRespawnResp
            );
            if (transferBackError != ErrorCode.ErrOk) {
                playerService.postToClient(player, MapRespawnResp.newBuilder().setCode(transferBackError).build());
            }
            return;
        }

        boolean needSwitchMap = player.getDbRole().getMapId() != globalConfig.safeZoneMapId;
        if (needSwitchMap) {
            player.setEnteredMap(false);
            SubLineRouteResult routeResult = mapActorManager.routeLine(globalConfig.safeZoneMapId, 0, false, false);
            if (routeResult.isOk()) {
                player.bindLocalMap(
                        globalConfig.safeZoneMapId,
                        routeResult.lineId(),
                        routeResult.mapIndex(),
                        globalConfig.safeZoneCenterX,
                        globalConfig.safeZoneCenterY,
                        routeResult.reservationToken()
                );
            } else {
                player.bindLocalMap(globalConfig.safeZoneMapId, globalConfig.safeZoneCenterX, globalConfig.safeZoneCenterY);
            }
            playerService.postToClient(player, MapRespawnResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(globalConfig.safeZoneMapId)
                    .setX(globalConfig.safeZoneCenterX)
                    .setY(globalConfig.safeZoneCenterY)
                    .setHp(mapActorRespawnAnswer.getHp())
                    .setMp(mapActorRespawnAnswer.getMp())
                    .build());
            playerService.postToClient(player, MapSwitchPush.newBuilder()
                    .setMapId(globalConfig.safeZoneMapId)
                    .setMapIndex(player.getCurrentMapIndex())
                    .setIsCross(false)
                    .setLineId(player.getCurrentLineId())
                    .setReason("已在比奇安全区满血复活")
                    .build());
        } else {
            player.getDbRole().setX(mapActorRespawnAnswer.getX());
            player.getDbRole().setY(mapActorRespawnAnswer.getY());
            playerService.postToClient(player, MapRespawnResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(globalConfig.safeZoneMapId)
                    .setX(mapActorRespawnAnswer.getX())
                    .setY(mapActorRespawnAnswer.getY())
                    .setHp(mapActorRespawnAnswer.getHp())
                    .setMp(mapActorRespawnAnswer.getMp())
                    .build());
        }
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：只读查询指定或当前静态地图的活跃分线列表（本进程归属地图直读本地，本服查跨服图经 Center 查询）。
     */
    public void handleMapLineList(PlayerActor playerActor, MapLineListReq mapLineListReq) {
        // 1. 解析目标地图 ID 并校验该地图是否支持分线
        Player player = playerActor.getState().getPlayer();
        int targetMapId = mapLineListReq.getMapId() > 0 ? mapLineListReq.getMapId() : player.getDbRole().getMapId();
        MapConfig mapConfig = LegendConfigModule.getMap(targetMapId);
        if (mapConfig == null || !MapLineIdCodec.supportsSubLine(mapConfig)) {
            playerService.postToClient(player, MapLineListResp.newBuilder()
                    .setCode(ErrorCode.MapLineNotSupported)
                    .setMapId(targetMapId)
                    .build());
            return;
        }
        int currentLineId = player.getDbRole().getMapId() == targetMapId ? player.getCurrentLineId() : 0;

        // 2. 若在本服查询跨服公共图分线，则经 Center 转发查询
        boolean mapOwnedBySelf = (mapConfig.isCross == 1) == player.isCrossServer();
        if (!mapOwnedBySelf && mapConfig.isCross == 1) {
            CenterQueryCrossLinesAnswer centerQueryCrossLinesAnswer = Cluster.callCenter(stub -> stub.queryCrossMapLines(
                    CenterQueryCrossLinesAsk.newBuilder().setMapId(targetMapId).build()
            ));
            if (centerQueryCrossLinesAnswer == null || centerQueryCrossLinesAnswer.getCode() != ErrorCode.ErrOk) {
                ErrorCode errorCode = centerQueryCrossLinesAnswer != null
                        ? centerQueryCrossLinesAnswer.getCode()
                        : ErrorCode.ErrServerBusy;
                playerService.postToClient(player, MapLineListResp.newBuilder()
                        .setCode(errorCode)
                        .setMapId(targetMapId)
                        .build());
                return;
            }
            playerService.postToClient(player, MapLineListResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMapId(targetMapId)
                    .setCurrentLineId(currentLineId)
                    .setMaxLines(centerQueryCrossLinesAnswer.getMaxLines())
                    .addAllLines(centerQueryCrossLinesAnswer.getLinesList())
                    .build());
            return;
        }

        // 3. 归属本进程托管的公共大地图直接读取本地分线注册表并回包
        List<MapLineInfo> lines = mapActorManager.queryLines(targetMapId);
        playerService.postToClient(player, MapLineListResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMapId(targetMapId)
                .setCurrentLineId(currentLineId)
                .setMaxLines(MapLineIdCodec.resolveMaxLines(mapConfig))
                .addAllLines(lines)
                .build());
    }

    /*
     功能：处理玩家手动切换分线或一键跟随队长分线（始终在同进程完成分线切换）。
     */
    public void handleMapSwitchLine(PlayerActor playerActor, MapSwitchLineReq mapSwitchLineReq) {
        Player player = playerActor.getState().getPlayer();
        MapSwitchLineResp mapSwitchLineResp = doSwitchLine(
                player,
                mapSwitchLineReq.getTargetLineId(),
                mapSwitchLineReq.getFollowTeamLeader(),
                false
        );
        playerService.postToClient(player, mapSwitchLineResp);
    }

    /*
     功能：GM 调试切线（忽略切线冷却与软人数上限）。
     */
    public String executeGmSwitchLine(PlayerActor playerActor, int targetLineId) {
        Player player = playerActor.getState().getPlayer();
        MapSwitchLineResp mapSwitchLineResp = doSwitchLine(player, targetLineId, false, true);
        if (mapSwitchLineResp.getCode() == ErrorCode.ErrOk) {
            return "GM 已原地切换至【" + mapSwitchLineResp.getLineId() + "线】(mapIndex=" + mapSwitchLineResp.getMapIndex() + ")";
        }
        return "GM 切线失败: code=" + mapSwitchLineResp.getCode().name();
    }

    /*
     功能：GM 调试输出当前地图分线总览文本。
     */
    public String formatGmSubLineSummary(PlayerActor playerActor) {
        Player player = playerActor.getState().getPlayer();
        int mapId = player.getDbRole().getMapId();
        MapConfig mapConfig = LegendConfigModule.getMap(mapId);
        if (mapConfig == null || !MapLineIdCodec.supportsSubLine(mapConfig)) {
            return "当前地图（mapId=" + mapId + "）不支持分线";
        }
        List<MapLineInfo> lines = mapActorManager.queryLines(mapId);
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append(mapConfig.name).append("（当前 ").append(player.getCurrentLineId())
                .append("线，上限 ").append(MapLineIdCodec.resolveMaxLines(mapConfig)).append("线）：");
        for (MapLineInfo mapLineInfo : lines) {
            String loadText = switch (mapLineInfo.getLoad()) {
                case LineLoadFull -> "爆满";
                case LineLoadHeavy -> "繁忙";
                default -> "流畅";
            };
            stringBuilder.append(" [").append(mapLineInfo.getLineId()).append("线 ")
                    .append(mapLineInfo.getPlayerCount()).append("/").append(mapLineInfo.getMaxPlayers())
                    .append(" ").append(loadText);
            if (mapLineInfo.getHasBoss()) {
                stringBuilder.append(mapLineInfo.getBossAlive() ? " Boss存活" : " Boss冷却中");
            }
            stringBuilder.append("]");
        }
        return stringBuilder.toString();
    }

    private MapSwitchLineResp doSwitchLine(
            Player player,
            int requestedLineId,
            boolean followTeamLeader,
            boolean gmBypass
    ) {
        // 1. 校验地图支持切线、角色存活与非 GM 切线冷却时间
        int mapId = player.getDbRole().getMapId();
        MapConfig mapConfig = LegendConfigModule.getMap(mapId);
        if (mapConfig == null || !MapLineIdCodec.supportsSubLine(mapConfig) || (!gmBypass && mapConfig.allowSwitchLine != 1)) {
            return MapSwitchLineResp.newBuilder().setCode(ErrorCode.MapLineNotSupported).setMapId(mapId).build();
        }
        if (player.getDbRole().getHp() <= 0) {
            return MapSwitchLineResp.newBuilder().setCode(ErrorCode.MapRoleDead).setMapId(mapId).build();
        }

        GlobalConfig globalConfig = LegendConfigModule.getGlobal();
        long nowMillis = GameClock.nowMillis();
        long cooldownMillis = Math.max(1, globalConfig.switchLineCdSec) * 1000L;
        if (!gmBypass && player.getLastSwitchLineMillis() > 0L) {
            long cooldownEndMillis = player.getLastSwitchLineMillis() + cooldownMillis;
            if (nowMillis < cooldownEndMillis) {
                return MapSwitchLineResp.newBuilder()
                        .setCode(ErrorCode.MapLineCooldown)
                        .setMapId(mapId)
                        .setLineId(player.getCurrentLineId())
                        .setCdEndMillis(cooldownEndMillis)
                        .build();
            }
        }

        // 2. 确定目标分线号（一键跟随队长时查询队长同图分线并忽略负载软上限）
        int targetLineId = requestedLineId;
        boolean ignoreLoad = gmBypass;
        if (followTeamLeader) {
            if (player.getTeamId() <= 0L) {
                return MapSwitchLineResp.newBuilder().setCode(ErrorCode.TeamNotIn).setMapId(mapId).build();
            }
            CenterTeamLeaderLocAnswer centerTeamLeaderLocAnswer = queryLeaderLocation(player);
            if (centerTeamLeaderLocAnswer == null || !centerTeamLeaderLocAnswer.getHasLeader()
                    || !centerTeamLeaderLocAnswer.getOnline()) {
                return MapSwitchLineResp.newBuilder().setCode(ErrorCode.MapLineNotFound).setMapId(mapId).build();
            }
            boolean sameScope = mapConfig.isCross == 1
                    || centerTeamLeaderLocAnswer.getLeaderSectorId() == player.getSectorId();
            if (!sameScope || centerTeamLeaderLocAnswer.getMapId() != mapId
                    || centerTeamLeaderLocAnswer.getLineId() <= 0) {
                return MapSwitchLineResp.newBuilder().setCode(ErrorCode.MapLineNotFound).setMapId(mapId).build();
            }
            targetLineId = centerTeamLeaderLocAnswer.getLineId();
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

        // 3. 同进程内预占目标分线、离旧线并原地保留坐标绑定新分线
        int keepX = player.getDbRole().getX();
        int keepY = player.getDbRole().getY();
        SubLineRouteResult routeResult = mapActorManager.routeLine(mapId, targetLineId, true, ignoreLoad);
        if (!routeResult.isOk()) {
            return MapSwitchLineResp.newBuilder().setCode(routeResult.code()).setMapId(mapId).build();
        }
        playerService.callMapActorLeaveCurrent(player);
        player.bindMapInCurrentProcess(
                mapId,
                routeResult.lineId(),
                routeResult.mapIndex(),
                mapConfig.isCross == 1,
                keepX,
                keepY,
                routeResult.reservationToken()
        );

        // 4. 刷新切线冷却、推送切图通知与同步全量状态后返回切线响应
        if (!gmBypass) {
            player.setLastSwitchLineMillis(nowMillis);
        }
        long cooldownEndMillis = nowMillis + cooldownMillis;
        playerService.postToClient(player, MapSwitchPush.newBuilder()
                .setMapId(mapId)
                .setMapIndex(player.getCurrentMapIndex())
                .setIsCross(mapConfig.isCross == 1)
                .setLineId(player.getCurrentLineId())
                .setReason((followTeamLeader ? "已跟随队长切换至【" : "已切换至【")
                        + mapConfig.name + " " + player.getCurrentLineId() + "线】")
                .build());
        playerService.syncFullPlayerState(player, false);
        return MapSwitchLineResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMapId(mapId)
                .setLineId(player.getCurrentLineId())
                .setMapIndex(player.getCurrentMapIndex())
                .setCdEndMillis(cooldownEndMillis)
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
