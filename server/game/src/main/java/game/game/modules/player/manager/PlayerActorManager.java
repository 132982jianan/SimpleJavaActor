package game.game.modules.player.manager;

import game.common.actor.ActorManagerService;
import game.common.context.NodeContext;
import game.common.db.DbPlayer;
import game.common.db.model.GomokuPlayerStats;
import game.common.modules.gomoku.config.GomokuConfigModule;
import game.common.modules.player.PlayerOnlineService;
import game.common.modules.player.config.PlayerConfigModule;
import game.common.mongo.Db;
import game.common.nacos.NodeId;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.actor.PlayerActorId;
import game.game.modules.player.actor.PlayerActorState;
import game.game.modules.player.model.Player;
import game.game.modules.rank.RankService;
import game.proto.ErrorCode;
import game.proto.GameType;
import game.proto.PlayerBrief;
import game.proto.PlayerLoginFinishPush;
import game.proto.PlayerLoginResp;
import game.rpc.proto.CenterPlayerOfflineAnswer;
import game.rpc.proto.CenterPlayerOfflineAsk;
import game.rpc.proto.CenterPlayerOnlineAnswer;
import game.rpc.proto.CenterPlayerOnlineAsk;
import game.rpc.proto.GameBroadcastAnswer;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameGomokuMatchSuccessAnswer;
import game.rpc.proto.GameGomokuMatchSuccessAsk;
import game.rpc.proto.GameGomokuSettleAnswer;
import game.rpc.proto.GameGomokuSettleAsk;
import game.rpc.proto.GamePushPlayerAnswer;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.GomokuRoomPlayerOfflineAsk;
import game.rpc.proto.GomokuRoomPlayerReconnectAnswer;
import game.rpc.proto.GomokuRoomPlayerReconnectAsk;
import game.rpc.proto.PlayerClientMsgAsk;
import game.rpc.proto.PlayerHeartbeatAsk;
import game.rpc.proto.PlayerLoginAnswer;
import game.rpc.proto.PlayerLoginAsk;
import game.rpc.proto.PlayerLogoutAnswer;
import game.rpc.proto.PlayerLogoutAsk;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：PlayerActor 生命周期管理、上线建角/重连恢复、下线退队退款强落库与全 Protobuf 邮箱投递管理器。
 */
public final class PlayerActorManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(PlayerActorManager.class);

    // 向 PlayerActor 邮箱投递登录、登出、客户端上行、心跳、下行推送、广播与结算消息
    private ActorManagerService actorManagerService;
    // 玩家上线登录时执行首次业务日跨天同步流程
    private PlayerDailyResetManager playerDailyResetManager;
    // 玩家上线时启动 5 分钟脏存盘调度，下线时执行重试强落库
    private PlayerSaveManager playerSaveManager;
    // 向客户端推送登录响应/资料同步并向 Center 同步玩家简要资料
    private PlayerSyncManager playerSyncManager;
    // 在 Redis 维护玩家上线所在 Game 节点快照并在下线时清除
    private PlayerOnlineService playerOnlineService;
    // 玩家上线建角及下线退匹配退款后同步刷新积分榜与豆子榜
    private RankService rankService;

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
        playerDailyResetManager = SingletonFactory.getInst(PlayerDailyResetManager.class);
        playerSaveManager = SingletonFactory.getInst(PlayerSaveManager.class);
        playerSyncManager = SingletonFactory.getInst(PlayerSyncManager.class);
        playerOnlineService = PlayerOnlineService.getIns();
        rankService = RankService.getIns();
    }

    /*
     功能：使用 Protobuf 触发玩家登录上线。
     */
    public PlayerLoginAnswer callPlayerActorLogin(long playerId, PlayerLoginAsk request) {
        PlayerLoginAnswer answer = actorManagerService.callProto(new PlayerActorId(playerId), request);
        return answer != null ? answer : PlayerLoginAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：使用 Protobuf 触发玩家登出下线。
     */
    public PlayerLogoutAnswer callPlayerActorLogout(long playerId, PlayerLogoutAsk request) {
        PlayerLogoutAnswer answer = actorManagerService.callProto(new PlayerActorId(playerId), request);
        return answer != null ? answer : PlayerLogoutAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：使用 Protobuf 异步投递客户端上行业务消息至 PlayerActor。
     */
    public boolean postPlayerActorClientMsg(long playerId, PlayerClientMsgAsk request) {
        return actorManagerService.postProto(new PlayerActorId(playerId), request);
    }

    /*
     功能：使用 Protobuf 异步投递玩家心跳至 PlayerActor。
     */
    public boolean postPlayerActorHeartbeat(long playerId) {
        return actorManagerService.postProto(new PlayerActorId(playerId), PlayerHeartbeatAsk.getDefaultInstance());
    }

    /*
     功能：直接透传 GamePushPlayerAsk Protobuf 向指定在线玩家推送下行消息。
     */
    public GamePushPlayerAnswer postPlayerActorPush(GamePushPlayerAsk request) {
        boolean ok = actorManagerService.postProto(new PlayerActorId(request.getPlayerId()), request);
        return GamePushPlayerAnswer.newBuilder().setOk(ok).build();
    }

    /*
     功能：向本 Game 全部在线玩家广播下行消息。
     */
    public GameBroadcastAnswer postAllPlayerActorBroadcast(GameBroadcastAsk request) {
        GamePushPlayerAsk pushAsk = GamePushPlayerAsk.newBuilder()
                .setMsgId(request.getMsgId())
                .setBody(request.getBody())
                .build();
        int count = actorManagerService.broadcastProto(PlayerActorId.class, pushAsk);
        return GameBroadcastAnswer.newBuilder().setDeliveredCount(count).build();
    }

    /*
     功能：透传 GameGomokuMatchSuccessAsk 绑定五子棋对局房间。
     */
    public GameGomokuMatchSuccessAnswer callPlayerActorGomokuMatchSuccess(GameGomokuMatchSuccessAsk request) {
        GameGomokuMatchSuccessAnswer answer = actorManagerService.callProto(
                new PlayerActorId(request.getPlayerId()),
                request
        );
        return answer != null ? answer : GameGomokuMatchSuccessAnswer.newBuilder().setOk(false).build();
    }

    /*
     功能：尝试向在线 PlayerActor 投递五子棋对局结算 Protobuf（不在线返回 null 交由离线兜底）。
     */
    public GameGomokuSettleAnswer callPlayerActorGomokuGameSettle(GameGomokuSettleAsk request) {
        return actorManagerService.callProto(new PlayerActorId(request.getPlayerId()), request);
    }

    /*
     功能：加载或创建玩家主档，同步上线状态与排行榜，执行登录事件同步并恢复未结束的五子棋对局。
     */
    public void handleLogin(PlayerActor actor, PlayerLoginAsk req, boolean spawning) {
        long playerId = actor.getActorId().playerId();
        Instant now = GameClock.now();
        if (spawning || !actor.hasState()) {
            DbPlayer storedPlayer = Db.dbPlayer.findOne(playerId);
            DbPlayer dbPlayer;
            if (storedPlayer != null) {
                dbPlayer = storedPlayer.copy();
                dbPlayer.setLastLoginAt(now);
            } else {
                dbPlayer = new DbPlayer(
                        playerId,
                        req.getAccountId(),
                        req.getSectorId(),
                        req.getLoginName(),
                        PlayerConfigModule.getInitScore(),
                        PlayerConfigModule.getInitBeans(),
                        new GomokuPlayerStats(),
                        1,
                        1,
                        null,
                        now,
                        now
                );
            }
            Player player = new Player(dbPlayer, req.getSessionId(), storedPlayer);
            actor.setState(new PlayerActorState(player));
            if (storedPlayer == null) {
                playerSaveManager.saveChangedProfile(player);
            }
            playerSaveManager.scheduleProfileSave(actor);
        } else {
            Player existing = actor.getState().getPlayer();
            DbPlayer updated = existing.getDbPlayer().copy();
            updated.setLastLoginAt(now);
            existing.setDbPlayer(updated);
            existing.setSessionId(req.getSessionId());
        }

        Player state = actor.getState().getPlayer();
        int selfGameId = NodeContext.getNodeId().id();

        playerOnlineService.setPlayerOnline(state.getPlayerId(), selfGameId);
        rankService.syncPlayerRank(state.getDbPlayer());

        boolean inRoom = false;
        long roomId = 0L;
        NodeId roomNodeId = null;
        GameType activeGameType = GameType.GameUnknown;

        CenterPlayerOnlineAnswer onlineResp = Cluster.callCenter(stub -> stub.playerOnline(
                CenterPlayerOnlineAsk.newBuilder()
                        .setBrief(state.getDbPlayer().toBrief(true))
                        .setGameNodeId(selfGameId)
                        .build()
        ));
        if (onlineResp != null && onlineResp.getInRoom() && onlineResp.getRoomId() != 0L && onlineResp.getRoomNodeId() > 0) {
            inRoom = true;
            roomId = onlineResp.getRoomId();
            roomNodeId = new NodeId(onlineResp.getRoomNodeId());
            activeGameType = onlineResp.getGameType() != GameType.GameUnknown
                    ? onlineResp.getGameType()
                    : GameType.GameGomoku;
            state.setRoomId(roomId);
            state.setRoomNodeId(roomNodeId);
            state.setActiveGameType(activeGameType);
            state.setMatchingGameType(GameType.GameUnknown);
        }

        playerDailyResetManager.synchronize(state, true);
        PlayerBrief brief = state.getDbPlayer().toBrief(true);
        playerSyncManager.postToClient(
                state,
                PlayerLoginResp.newBuilder()
                        .setCode(ErrorCode.ErrOk)
                        .setPlayer(brief)
                        .setSectorId(state.getDbPlayer().getSectorId())
                        .setServerTime(GameClock.nowMillis())
                        .build()
        );
        playerSyncManager.postToClient(
                state,
                PlayerLoginFinishPush.newBuilder()
                        .setPlayerId(state.getPlayerId())
                        .setInRoom(inRoom)
                        .setRoomId(roomId)
                        .setGameType(activeGameType)
                        .build()
        );

        if (inRoom && roomNodeId != null) {
            long targetRoomId = roomId;
            GomokuRoomPlayerReconnectAnswer reconnectResp = Cluster.callGomokuRoom(
                    roomNodeId,
                    stub -> stub.playerReconnect(
                            GomokuRoomPlayerReconnectAsk.newBuilder()
                                    .setRoomId(targetRoomId)
                                    .setPlayerId(state.getPlayerId())
                                    .setNewGameNodeId(selfGameId)
                                    .setLatestBrief(brief)
                                    .build()
                    )
            );
            if (reconnectResp == null || !reconnectResp.getOk()) {
                state.setRoomId(null);
                state.setRoomNodeId(null);
                state.setActiveGameType(GameType.GameUnknown);
            } else if (reconnectResp.hasSnapshot()) {
                playerSyncManager.postToClient(state, reconnectResp.getSnapshot());
            }
        }
        logger.info(
                "PlayerActor 登录完成: playerId={}, inRoom={}, gameType={}, roomId={}",
                state.getPlayerId(),
                inRoom,
                activeGameType,
                roomId
        );
    }

    /*
     功能：处理玩家下线，通知 Center/Room 离线、自动退队退款、强制保存最终主档并关闭 PlayerActor。
     */
    public void handleLogout(PlayerActor actor) {
        if (!actor.hasState()) {
            actor.close();
            return;
        }
        Player state = actor.getState().getPlayer();
        long playerId = state.getPlayerId();
        int selfGameId = NodeContext.getNodeId().id();

        CenterPlayerOfflineAnswer offlineResp = Cluster.callCenter(stub -> stub.playerOffline(
                CenterPlayerOfflineAsk.newBuilder()
                        .setPlayerId(playerId)
                        .setGameNodeId(selfGameId)
                        .build()
        ));

        if (offlineResp != null && offlineResp.getRemovedFromGomokuMatch()) {
            long entryFee = GomokuConfigModule.getMatchEntryFee();
            DbPlayer updated = state.getDbPlayer().copy();
            updated.setBeans(updated.getBeans() + entryFee);
            state.setDbPlayer(updated);
            rankService.syncPlayerRank(updated);
            logger.info("玩家下线时自动退出五子棋匹配队列并退还 {} 豆: playerId={}", entryFee, playerId);
        }
        state.setMatchingGameType(GameType.GameUnknown);

        Long activeRoomId = state.getRoomId();
        NodeId activeRoomNode = state.getRoomNodeId();
        if (activeRoomId != null && activeRoomNode != null) {
            Cluster.postGomokuRoom(
                    activeRoomNode,
                    stub -> stub.playerOffline(
                            GomokuRoomPlayerOfflineAsk.newBuilder()
                                    .setRoomId(activeRoomId)
                                    .setPlayerId(playerId)
                                    .build()
                    )
            );
        }

        boolean saved = playerSaveManager.saveProfileOnLogout(state);
        playerOnlineService.removePlayerOnline(playerId);
        actor.close();

        if (saved) {
            logger.info("PlayerActor 下线保存完成: playerId={}", playerId);
        } else {
            logger.error("PlayerActor 下线保存失败，已释放玩家状态: playerId={}", playerId);
        }
    }
}
