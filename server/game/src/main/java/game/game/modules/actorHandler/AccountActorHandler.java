package game.game.modules.actorHandler;

import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.game.modules.account.AccountService;
import game.game.modules.account.actor.AccountActor;
import game.game.modules.account.actor.AccountActorId;
import game.game.modules.account.actor.AccountActorState;
import game.rpc.proto.AccountHeartbeatAnswer;
import game.rpc.proto.AccountHeartbeatAsk;
import game.rpc.proto.GameAccountLoginAnswer;
import game.rpc.proto.GameAccountLoginAsk;
import game.rpc.proto.GameAccountLogoutAnswer;
import game.rpc.proto.GameAccountLogoutAsk;
import game.rpc.proto.GameClientMsgAnswer;
import game.rpc.proto.GameClientMsgAsk;
import game.rpc.proto.GameKickAccountAnswer;
import game.rpc.proto.GameKickAccountAsk;

/*
 功能：AccountActor 的消息注册入口。
 */
public final class AccountActorHandler extends AbsActorHandler<AccountActorId, AccountActorState, AccountActor> {
    // 处理 AccountActor 邮箱内的账号登录占位、客户端消息转发、心跳、登出与互踢
    private AccountService accountService;

    @Override
    public void onInit() {
        accountService = AccountService.getIns();
    }

    @Override
    protected void configure(ActorRegistryBuilder<AccountActorId, AccountActorState, AccountActor> builder) {
        /*******************玩家请求*******************/

        //功能：（Game.SessionActor -> Game.AccountActor）为登录账号原子占位并绑定本地会话，重复登录时互踢旧会话。
        builder.protoRequestSpawn(
                GameAccountLoginAsk.class,
                GameAccountLoginAnswer.class,
                (actor, ask, spawning) -> accountService.handleAccountLogin(actor, ask, spawning)
        );

        //功能：（Game.SessionActor -> Game.AccountActor）处理选服和角色登录，并将已登录角色的业务消息投递给 PlayerActor。
        builder.protoRequest(GameClientMsgAsk.class, GameClientMsgAnswer.class, (actor, ask) -> {
            accountService.handleAccountClientMsg(actor, ask);
            return GameClientMsgAnswer.newBuilder().setOk(true).build();
        });

        /*******************非玩家请求*******************/

        //功能：（Game.SessionActor -> Game.AccountActor）核对会话 ID 后将心跳转发至在线 PlayerActor。
        builder.protoRequest(AccountHeartbeatAsk.class, AccountHeartbeatAnswer.class, (actor, ask) -> {
            accountService.handleAccountHeartbeat(actor, ask);
            return AccountHeartbeatAnswer.newBuilder().setOk(true).build();
        });

        //功能：（Game.SessionActor -> Game.AccountActor）核对本地会话 ID，释放对应账号占位并通知玩家下线。
        builder.protoRequest(GameAccountLogoutAsk.class, GameAccountLogoutAnswer.class, (actor, ask) -> {
            accountService.handleAccountLogout(actor, ask);
            return GameAccountLogoutAnswer.newBuilder().setOk(true).build();
        });

        //功能：（新 Game.AccountActor -> 旧 Game.AccountActor，或停服）清理旧账号会话和占位，并通知踢下旧连接。
        builder.protoRequest(GameKickAccountAsk.class, GameKickAccountAnswer.class, (actor, ask) -> {
            accountService.handleAccountKick(actor, ask.getReason(), ask.getMessage(), true);
            return GameKickAccountAnswer.newBuilder().setOk(true).build();
        });
    }
}
