package game.game.modules.player;

import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import game.common.db.DbPlayer;
import game.common.modules.event.EventService;
import game.common.proto.ClientMsgProtocol;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.time.GameClock;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.clientMessage.registry.PlayerRequestRegistry;
import game.game.modules.event.model.PlayerMinuteHeartbeatEventData;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.manager.PlayerActorManager;
import game.game.modules.player.manager.PlayerDailyResetManager;
import game.game.modules.player.manager.PlayerSaveManager;
import game.game.modules.player.manager.PlayerSyncManager;
import game.game.modules.player.model.Player;
import game.proto.ClientMsg;
import game.proto.MsgId;
import game.rpc.proto.GameBroadcastAnswer;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameGomokuMatchSuccessAnswer;
import game.rpc.proto.GameGomokuMatchSuccessAsk;
import game.rpc.proto.GameGomokuSettleAnswer;
import game.rpc.proto.GameGomokuSettleAsk;
import game.rpc.proto.GamePushPlayerAnswer;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.PlayerClientMsgAsk;
import game.rpc.proto.PlayerLoginAnswer;
import game.rpc.proto.PlayerLoginAsk;
import game.rpc.proto.PlayerLogoutAnswer;
import game.rpc.proto.PlayerLogoutAsk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Game 玩家领域唯一对外服务入口，全部跨模块调用使用 Protobuf 消息通信。
 */
public final class PlayerService implements IService {
    private static final Logger logger = LoggerFactory.getLogger(PlayerService.class);
    private static final long MINUTE_HEARTBEAT_INTERVAL_MILLIS = 60_000L;

    // 在玩家心跳达到分钟间隔时发布 PlayerMinuteHeartbeatEventData 领域事件
    private EventService eventService;
    // 按上行消息号查找 Player 阶段的强类型客户端请求处理器
    private PlayerRequestRegistry playerRequestRegistry;
    // 执行登录及自然零点/GM 调时后的玩家业务日三阶段同步检查
    private PlayerDailyResetManager playerDailyResetManager;
    // 执行玩家主档 5 分钟定时脏存盘检查
    private PlayerSaveManager playerSaveManager;
    // 负责向客户端推送消息字节、同步玩家资料与向 Center 同步在线档案摘要
    private PlayerSyncManager playerSyncManager;
    // 管理 PlayerActor 邮箱投递、角色上线重连恢复与下线退队落库
    private PlayerActorManager playerActorManager;
    // 玩家不在线时兜底执行五子棋终局离线结算入账
    private GomokuService gomokuService;

    public static PlayerService getIns() {
        return SingletonFactory.getInst(PlayerService.class);
    }

    @Override
    public void onInit() {
        eventService = EventService.getIns();
        playerRequestRegistry = PlayerRequestRegistry.getIns();
        playerDailyResetManager = SingletonFactory.getInst(PlayerDailyResetManager.class);
        playerSaveManager = SingletonFactory.getInst(PlayerSaveManager.class);
        playerSyncManager = SingletonFactory.getInst(PlayerSyncManager.class);
        playerActorManager = SingletonFactory.getInst(PlayerActorManager.class);
        gomokuService = GomokuService.getIns();
    }

    /*
     功能：受理玩家上线登录请求。
     */
    public PlayerLoginAnswer callPlayerActorLogin(long playerId, PlayerLoginAsk request) {
        return playerActorManager.callPlayerActorLogin(playerId, request);
    }

    /*
     功能：受理玩家登出下线请求。
     */
    public PlayerLogoutAnswer callPlayerActorLogout(long playerId, PlayerLogoutAsk request) {
        return playerActorManager.callPlayerActorLogout(playerId, request);
    }

    /*
     功能：受理玩家客户端上行业务消息。
     */
    public boolean postPlayerActorClientMsg(long playerId, PlayerClientMsgAsk request) {
        return playerActorManager.postPlayerActorClientMsg(playerId, request);
    }

    /*
     功能：异步投递玩家心跳至 PlayerActor。
     */
    public boolean postPlayerActorHeartbeat(long playerId) {
        return playerActorManager.postPlayerActorHeartbeat(playerId);
    }

    /*
     功能：向指定在线玩家推送下行消息。
     */
    public GamePushPlayerAnswer postPlayerActorPush(GamePushPlayerAsk request) {
        return playerActorManager.postPlayerActorPush(request);
    }

    /*
     功能：向本 Game 全部在线玩家广播消息。
     */
    public GameBroadcastAnswer postAllPlayerActorBroadcast(GameBroadcastAsk request) {
        return playerActorManager.postAllPlayerActorBroadcast(request);
    }

    /*
     功能：通知在线玩家五子棋匹配成功并绑定房间。
     */
    public GameGomokuMatchSuccessAnswer callPlayerActorGomokuMatchSuccess(GameGomokuMatchSuccessAsk request) {
        return playerActorManager.callPlayerActorGomokuMatchSuccess(request);
    }

    /*
     功能：尝试向在线 PlayerActor 投递五子棋对局结算（不在线返回 null）。
     */
    public GameGomokuSettleAnswer callPlayerActorGomokuGameSettle(GameGomokuSettleAsk request) {
        return playerActorManager.callPlayerActorGomokuGameSettle(request);
    }

    /*
     功能：处理玩家五子棋对局结算（在线走 PlayerActor 串行处理，离线走 GomokuService 兜底落库）。
     */
    public GameGomokuSettleAnswer callPlayerActorOrOfflineGomokuGameSettle(GameGomokuSettleAsk request) {
        GameGomokuSettleAnswer onlineResp = playerActorManager.callPlayerActorGomokuGameSettle(request);
        if (onlineResp != null) {
            return onlineResp;
        }
        return gomokuService.applyOfflineGomokuSettlement(request);
    }

    /*
     功能：将玩家简要资料和在线状态同步给 Center。
     */
    public void postCenterUpdatePlayerBrief(DbPlayer dbPlayer, boolean online) {
        playerSyncManager.postCenterUpdatePlayerBrief(dbPlayer, online);
    }

    /*
     功能：向当前客户端推送最新的玩家资料与资产。
     */
    public void postPlayerInfoSync(Player player) {
        playerSyncManager.postPlayerInfoSync(player);
    }

    /*
     功能：将业务响应或推送发送给玩家当前绑定的客户端连接。
     */
    public void postToClient(Player player, Message message) {
        playerSyncManager.postToClient(player, message);
    }

    /*
     功能：将已编码的跨节点消息按原协议号转发给客户端。
     */
    public void postBytesToClient(Player player, MsgId msgId, ByteString body) {
        playerSyncManager.postBytesToClient(player, msgId, body);
    }

    /*
     功能：加载或创建角色，绑定会话并检查是否需要恢复未结束的对局。
     */
    public void handlePlayerLogin(PlayerActor actor, PlayerLoginAsk req, boolean spawning) {
        playerActorManager.handleLogin(actor, req, spawning);
    }

    /*
     功能：处理玩家下线，等待最终主档写入后关闭玩家 Actor。
     */
    public void saveAndLogoutPlayer(PlayerActor actor) {
        playerActorManager.handleLogout(actor);
    }

    /*
     功能：检查自然零点或 GM 调时后的玩家业务日期，跨天时同步并推送客户端。
     */
    public void checkPlayerDay(Player player) {
        playerDailyResetManager.synchronize(player, false);
    }

    /*
     功能：在玩家邮箱内执行心跳检测，按 60 秒节流发布 PlayerMinuteHeartbeatEventData。
     */
    public void handlePlayerHeartbeat(Player player) {
        long nowMillis = GameClock.nowMillis();
        long lastBeat = player.getLastMinuteHeartbeatMillis();
        boolean due = lastBeat <= 0L
                || nowMillis < lastBeat
                || (nowMillis - lastBeat) >= MINUTE_HEARTBEAT_INTERVAL_MILLIS;
        if (!due) {
            return;
        }
        player.setLastMinuteHeartbeatMillis(nowMillis);
        eventService.sendEventData(
                new PlayerMinuteHeartbeatEventData(player, nowMillis),
                (listenerClass, ex) -> logger.error(
                        "玩家分钟级心跳监听异常: playerId={}, listener={}",
                        player.getPlayerId(),
                        listenerClass.getName(),
                        ex
                )
        );
    }

    /*
     功能：按协议号查找注册的 Player 级 Handler，在当前玩家邮箱内串行执行。
     */
    public void dispatchPlayerRequest(PlayerActor actor, PlayerClientMsgAsk req) {
        if (!actor.hasState()) {
            return;
        }
        Player player = actor.getState().getPlayer();
        AbsPlayerRequestHandler<Player, ?> handler = playerRequestRegistry.find(req.getMsgId(), Player.class);
        if (handler == null) {
            logger.warn("未注册的玩家请求: playerId={}, msgId={}", player.getPlayerId(), req.getMsgIdValue());
            return;
        }
        if (!handler.dispatchPlayerRequest(player, req.getBody(), player.getAccountId(), player.getPlayerId())) {
            ClientMsg reply = ClientMsgProtocol.buildInvalidRequestReply(
                    req.getMsgId(),
                    player.getDbPlayer().getBeans()
            );
            postBytesToClient(player, reply.getMsgId(), reply.getBody());
        }
    }

    /*
     功能：在玩家邮箱内检查主档变更并执行定时脏存盘。
     */
    public void saveChangedProfile(Player player) {
        playerSaveManager.saveChangedProfile(player);
    }
}
