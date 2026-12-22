package game.center.modules.actorHandler;

import game.center.modules.team.TeamService;
import game.center.modules.team.actor.TeamActor;
import game.center.modules.team.actor.TeamActorId;
import game.center.modules.team.actor.TeamActorState;
import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.rpc.proto.CenterPlayerOfflineAnswer;
import game.rpc.proto.CenterPlayerOfflineAsk;
import game.rpc.proto.CenterPlayerOnlineAnswer;
import game.rpc.proto.CenterPlayerOnlineAsk;
import game.rpc.proto.CenterPlayerUpdateAnswer;
import game.rpc.proto.CenterPlayerUpdateAsk;
import game.rpc.proto.CenterTeamActionAnswer;
import game.rpc.proto.CenterTeamActionAsk;
import game.rpc.proto.CenterTeamLeaderLocAnswer;
import game.rpc.proto.CenterTeamLeaderLocAsk;

/*
 功能：Center 跨服组队 TeamActor 消息注册处理器。
 */
public final class TeamActorHandler extends AbsActorHandler<TeamActorId, TeamActorState, TeamActor> {
    // 委托 TeamService 执行跨服组队与换队长逻辑
    private TeamService teamService;

    @Override
    public void onInit() {
        teamService = TeamService.getIns();
    }

    @Override
    protected void configure(ActorRegistryBuilder<TeamActorId, TeamActorState, TeamActor> builder) {
        /*******************非玩家请求*******************/

        //功能：（Game.PlayerActor 或 Center.CrossMatchActor -> Center.TeamActor）跨服组队全部操作（建队/入队/退队/踢人/换队长/邀请/队聊）。
        builder.protoRequestSpawn(
                CenterTeamActionAsk.class,
                CenterTeamActionAnswer.class,
                (actor, ask, spawning) -> teamService.handleTeamAction(actor, ask, spawning)
        );

        //功能：（Game.PlayerActor -> Center.CenterRpcImpl.playerOnline -> Center.TeamActor）玩家上线同步队伍在线状态。
        builder.protoRequestSpawn(
                CenterPlayerOnlineAsk.class,
                CenterPlayerOnlineAnswer.class,
                (actor, ask, spawning) -> teamService.handlePlayerOnline(actor, ask, spawning)
        );

        //功能：（Game.PlayerActor -> Center.CenterRpcImpl.playerOffline -> Center.TeamActor）玩家下线更新队伍状态并处理队长离线顺延。
        builder.protoRequestSpawn(
                CenterPlayerOfflineAsk.class,
                CenterPlayerOfflineAnswer.class,
                (actor, ask, spawning) -> teamService.handlePlayerOffline(actor, ask, spawning)
        );

        //功能：（Game.PlayerActor -> Center.CenterRpcImpl.playerUpdate -> Center.TeamActor）同步队员等级/战力/地图与分线变动。
        builder.protoRequestSpawn(
                CenterPlayerUpdateAsk.class,
                CenterPlayerUpdateAnswer.class,
                (actor, ask, spawning) -> teamService.handlePlayerUpdate(actor, ask, spawning)
        );

        //功能：（Game.PlayerActor -> Center.TeamActor）查询玩家所在队伍的队长实时地图与分线位置。
        builder.protoRequestSpawn(
                CenterTeamLeaderLocAsk.class,
                CenterTeamLeaderLocAnswer.class,
                (actor, ask, spawning) -> teamService.handleQueryTeamLeaderLocation(actor, ask, spawning)
        );
    }
}
