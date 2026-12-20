package game.game.modules.actorHandler;

import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.game.modules.gomoku.GomokuService;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.actor.PlayerActorId;
import game.game.modules.player.actor.PlayerActorState;
import game.rpc.proto.GameGomokuMatchSuccessAnswer;
import game.rpc.proto.GameGomokuMatchSuccessAsk;
import game.rpc.proto.GameGomokuSettleAnswer;
import game.rpc.proto.GameGomokuSettleAsk;
import game.rpc.proto.GamePushPlayerAnswer;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.PlayerCheckDayAnswer;
import game.rpc.proto.PlayerCheckDayAsk;
import game.rpc.proto.PlayerClientMsgAnswer;
import game.rpc.proto.PlayerClientMsgAsk;
import game.rpc.proto.PlayerHeartbeatAnswer;
import game.rpc.proto.PlayerHeartbeatAsk;
import game.rpc.proto.PlayerLoginAnswer;
import game.rpc.proto.PlayerLoginAsk;
import game.rpc.proto.PlayerLogoutAnswer;
import game.rpc.proto.PlayerLogoutAsk;
import game.rpc.proto.PlayerSaveProfileAnswer;
import game.rpc.proto.PlayerSaveProfileAsk;

/*
 功能：PlayerActor 的消息注册入口。
 */
public final class PlayerActorHandler extends AbsActorHandler<PlayerActorId, PlayerActorState, PlayerActor> {
    // 处理玩家登录、上行协议分发、跨天检查、心跳、脏存盘、登出与下行推送
    private PlayerService playerService;
    // 处理五子棋匹配成功房间绑定与在线对局终局结算入账
    private GomokuService gomokuService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
        gomokuService = GomokuService.getIns();
    }

    @Override
    protected void configure(ActorRegistryBuilder<PlayerActorId, PlayerActorState, PlayerActor> builder) {
        /*******************玩家请求*******************/

        //功能：（AccountActor 转发角色登录）加载或创建玩家档案，绑定会话并检查是否需要恢复未结束对局。
        builder.protoRequestSpawn(PlayerLoginAsk.class, PlayerLoginAnswer.class, (actor, ask, spawning) -> {
            playerService.handlePlayerLogin(actor, ask, spawning);
            return PlayerLoginAnswer.newBuilder().setOk(true).build();
        });

        //功能：（AccountActor 转发）按消息号分发五子棋匹配、对局、回放、房内聊天及排行榜请求。
        builder.protoRequest(PlayerClientMsgAsk.class, PlayerClientMsgAnswer.class, (actor, ask) -> {
            playerService.dispatchPlayerRequest(actor, ask);
            return PlayerClientMsgAnswer.newBuilder().setOk(true).build();
        });

        /*******************非玩家请求*******************/

        //功能：（Game.PlayerDailyResetManager -> Game.PlayerActor）检查自然零点或 GM 调时后的玩家业务日。
        builder.protoRequest(PlayerCheckDayAsk.class, PlayerCheckDayAnswer.class, (actor, ask) -> {
            if (actor.hasState()) {
                playerService.checkPlayerDay(actor.getState().getPlayer());
            }
            return PlayerCheckDayAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Game.AccountActor -> Game.PlayerActor）转发客户端心跳，在玩家邮箱内驱动分钟级心跳检测。
        builder.protoRequest(PlayerHeartbeatAsk.class, PlayerHeartbeatAnswer.class, (actor, ask) -> {
            if (actor.hasState()) {
                playerService.handlePlayerHeartbeat(actor.getState().getPlayer());
            }
            return PlayerHeartbeatAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Game.PlayerSaveManager -> Game.PlayerActor）在玩家邮箱内保存自上次成功存盘以来的档案变更。
        builder.protoRequest(PlayerSaveProfileAsk.class, PlayerSaveProfileAnswer.class, (actor, ask) -> {
            if (actor.hasState()) {
                playerService.saveChangedProfile(actor.getState().getPlayer());
            }
            return PlayerSaveProfileAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Game.AccountActor -> Game.PlayerActor）同步玩家离线状态，通知相关节点并结束 PlayerActor。
        builder.protoRequest(PlayerLogoutAsk.class, PlayerLogoutAnswer.class, (actor, ask) -> {
            playerService.saveAndLogoutPlayer(actor);
            return PlayerLogoutAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Room.GomokuRoomActor -> Game.PlayerActor）通过玩家绑定的本地会话向客户端转发指定下行消息。
        builder.protoRequest(GamePushPlayerAsk.class, GamePushPlayerAnswer.class, (actor, ask) -> {
            if (actor.hasState()) {
                playerService.postBytesToClient(actor.getState().getPlayer(), ask.getMsgId(), ask.getBody());
            }
            return GamePushPlayerAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Center.GomokuMatchActor -> Game.PlayerActor）为在线玩家绑定匹配成功的五子棋房间并通知客户端。
        builder.protoRequest(GameGomokuMatchSuccessAsk.class, GameGomokuMatchSuccessAnswer.class, (actor, ask) -> {
            gomokuService.applyGomokuMatchAssignment(actor, ask);
            return GameGomokuMatchSuccessAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Room.GomokuRoomActor -> Game.PlayerActor）更新在线玩家的豆子、积分和五子棋战绩，并同步结算结果。
        builder.protoRequest(
                GameGomokuSettleAsk.class,
                GameGomokuSettleAnswer.class,
                (actor, ask) -> gomokuService.applyOnlineGomokuSettlement(actor, ask)
        );
    }
}
