package game.game.modules.actorHandler;

import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.actor.PlayerActorId;
import game.game.modules.player.actor.PlayerActorState;
import game.rpc.proto.GameBroadcastAnswer;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameMapCallbackAnswer;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.GamePushPlayerAnswer;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.GameTeamOrMatchNotifyAnswer;
import game.rpc.proto.GameTeamOrMatchNotifyAsk;
import game.rpc.proto.PlayerCheckDayAnswer;
import game.rpc.proto.PlayerCheckDayAsk;
import game.rpc.proto.PlayerClientMsgAnswer;
import game.rpc.proto.PlayerClientMsgAsk;
import game.rpc.proto.PlayerCrossKickAnswer;
import game.rpc.proto.PlayerCrossKickAsk;
import game.rpc.proto.PlayerHeartbeatAnswer;
import game.rpc.proto.PlayerHeartbeatAsk;
import game.rpc.proto.PlayerLoginAnswer;
import game.rpc.proto.PlayerLoginAsk;
import game.rpc.proto.PlayerLogoutAnswer;
import game.rpc.proto.PlayerLogoutAsk;
import game.rpc.proto.PlayerSaveProfileAnswer;
import game.rpc.proto.PlayerSaveProfileAsk;
import game.rpc.proto.PlayerTransferLoginAnswer;
import game.rpc.proto.PlayerTransferLoginAsk;

/*
 功能：Game 节点 PlayerActor 消息注册处理器。
 */
public final class PlayerActorHandler extends AbsActorHandler<PlayerActorId, PlayerActorState, PlayerActor> {
    // 委托 PlayerService 处理角色生命周期、直连切服登录、顶号强踢回收、客户端消息、同进程地图回调与跨服通知
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    @Override
    protected void configure(ActorRegistryBuilder<PlayerActorId, PlayerActorState, PlayerActor> builder) {
        /*******************玩家请求*******************/

        //功能：（Game.AccountActor -> Game.PlayerActor）本服选角进入游戏并创建 PlayerActor。
        builder.protoSpawn(PlayerLoginAsk.class, PlayerLoginAnswer.class,
                (actor, ask) -> playerService.handlePlayerLogin(actor, ask));
        //功能：（Game.AccountActor -> Game.PlayerActor）跨服或回服直连令牌接入并创建 PlayerActor。
        builder.protoSpawn(PlayerTransferLoginAsk.class, PlayerTransferLoginAnswer.class,
                (actor, ask) -> playerService.handlePlayerTransferLogin(actor, ask));
        //功能：（Game.AccountActor -> Game.PlayerActor）转发玩家已登录后的客户端上行业务请求。
        builder.protoRequest(PlayerClientMsgAsk.class, PlayerClientMsgAnswer.class, (actor, ask) -> {
            playerService.handlePlayerClientMsg(actor, ask);
            return PlayerClientMsgAnswer.newBuilder().setOk(true).build();
        });
        //功能：（Game.AccountActor -> Game.PlayerActor）驱动分钟级在线心跳检测。
        builder.protoRequest(PlayerHeartbeatAsk.class, PlayerHeartbeatAnswer.class, (actor, ask) -> {
            playerService.handlePlayerHeartbeat(actor);
            return PlayerHeartbeatAnswer.newBuilder().setOk(true).build();
        });

        /*******************非玩家请求*******************/

        //功能：（Game.AccountActor -> Game.PlayerActor）角色登出离图与强制存盘或跨服回传落库关闭。
        builder.protoRequest(PlayerLogoutAsk.class, PlayerLogoutAnswer.class, (actor, ask) -> {
            playerService.handlePlayerLogout(actor, ask);
            return PlayerLogoutAnswer.newBuilder().setOk(true).build();
        });
        //功能：（Game.GameRpcImpl.kickCrossPlayer -> CrossGame.PlayerActor）跨服中被本服顶号强踢，离图并带出最新角色快照。
        builder.protoRequest(PlayerCrossKickAsk.class, PlayerCrossKickAnswer.class,
                (actor, ask) -> playerService.handlePlayerCrossKick(actor, ask));
        //功能：（Game.PlayerDailyResetManager 定时器 -> Game.PlayerActor）检查在线玩家逻辑业务日变化。
        builder.protoRequest(PlayerCheckDayAsk.class, PlayerCheckDayAnswer.class, (actor, ask) -> {
            playerService.handlePlayerCheckDay(actor);
            return PlayerCheckDayAnswer.newBuilder().setOk(true).build();
        });
        //功能：（Game.PlayerSaveManager 定时器 -> Game.PlayerActor）检查并落库角色脏档案（跨服节点回写本服）。
        builder.protoRequest(PlayerSaveProfileAsk.class, PlayerSaveProfileAnswer.class, (actor, ask) -> {
            playerService.handlePlayerSaveProfile(actor);
            return PlayerSaveProfileAnswer.newBuilder().setOk(true).build();
        });
        //功能：（同进程 MapActor / Center.TeamActor -> Game.PlayerActor）向在线玩家推送客户端下行协议。
        builder.protoRequest(GamePushPlayerAsk.class, GamePushPlayerAnswer.class, (actor, ask) -> {
            playerService.handlePlayerPush(actor, ask);
            return GamePushPlayerAnswer.newBuilder().setOk(true).build();
        });
        //功能：（同进程 MapActor / Game.PlayerActor -> Game.PlayerActor）接收全服在线玩家广播推送。
        builder.protoRequest(GameBroadcastAsk.class, GameBroadcastAnswer.class, (actor, ask) -> {
            playerService.handlePlayerBroadcast(actor, ask);
            return GameBroadcastAnswer.newBuilder().setDeliveredCount(1).build();
        });
        //功能：（同进程 MapActor -> Game.PlayerActor）同进程结算战斗经验、拾取、死亡爆装与世界 Boss 邮件发奖。
        builder.protoRequest(GameMapCallbackAsk.class, GameMapCallbackAnswer.class, (actor, ask) -> {
            playerService.handlePlayerMapCallback(actor, ask);
            return GameMapCallbackAnswer.newBuilder().setOk(true).build();
        });
        //功能：（Center.TeamActor / Center.CrossMatchActor -> Game.PlayerActor）受理队伍 ID 更新或跨服副本匹配成功切图/切服通知。
        builder.protoRequest(GameTeamOrMatchNotifyAsk.class, GameTeamOrMatchNotifyAnswer.class, (actor, ask) -> {
            playerService.handlePlayerTeamOrMatchNotify(actor, ask);
            return GameTeamOrMatchNotifyAnswer.newBuilder().setOk(true).build();
        });
    }
}
