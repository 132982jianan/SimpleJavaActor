package game.center.modules.team;

import game.center.modules.team.actor.TeamActor;
import game.center.modules.team.manager.TeamActorManager;
import game.common.service.IService;
import game.common.service.SingletonFactory;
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
 功能：Center 跨服组队领域服务唯一入口（支持跨 1~5 服建队、加入、踢人、换队长、邀请、队长分线查询与队聊）。
 */
public final class TeamService implements IService {
    // 托管 TeamActor 跨服组队串行调度与业务状态
    private TeamActorManager teamActorManager;

    public static TeamService getIns() {
        return SingletonFactory.getInst(TeamService.class);
    }

    @Override
    public void onInit() {
        teamActorManager = SingletonFactory.getInst(TeamActorManager.class);
    }

    /*
     功能：同步调用 TeamActor 执行跨服组队动作请求。
     */
    public CenterTeamActionAnswer callTeamActorAction(CenterTeamActionAsk centerTeamActionAsk) {
        return teamActorManager.callTeamActorAction(centerTeamActionAsk);
    }

    /*
     功能：同步调用 TeamActor 更新玩家上线状态并返回所属队伍 ID。
     */
    public long callTeamActorPlayerOnline(CenterPlayerOnlineAsk centerPlayerOnlineAsk) {
        return teamActorManager.callTeamActorPlayerOnline(centerPlayerOnlineAsk);
    }

    /*
     功能：异步向 TeamActor 投递玩家离线通知（队长离线自动顺延）。
     */
    public void postTeamActorPlayerOffline(CenterPlayerOfflineAsk centerPlayerOfflineAsk) {
        teamActorManager.postTeamActorPlayerOffline(centerPlayerOfflineAsk);
    }

    /*
     功能：异步向 TeamActor 投递在线队员等级、战力、地图与分线变更。
     */
    public void postTeamActorPlayerUpdate(CenterPlayerUpdateAsk centerPlayerUpdateAsk) {
        teamActorManager.postTeamActorPlayerUpdate(centerPlayerUpdateAsk);
    }

    /*
     功能：同步调用 TeamActor 查询玩家所属队伍的队长实时地图与分线位置。
     */
    public CenterTeamLeaderLocAnswer callTeamActorQueryLeaderLocation(CenterTeamLeaderLocAsk centerTeamLeaderLocAsk) {
        return teamActorManager.callTeamActorQueryLeaderLocation(centerTeamLeaderLocAsk);
    }

    /*
     功能：TeamActor 邮箱内处理组队操作。
     */
    public CenterTeamActionAnswer handleTeamAction(
            TeamActor teamActor,
            CenterTeamActionAsk centerTeamActionAsk,
            boolean spawning
    ) {
        return teamActorManager.handleTeamAction(teamActor, centerTeamActionAsk, spawning);
    }

    /*
     功能：TeamActor 邮箱内处理玩家上线。
     */
    public CenterPlayerOnlineAnswer handlePlayerOnline(
            TeamActor teamActor,
            CenterPlayerOnlineAsk centerPlayerOnlineAsk,
            boolean spawning
    ) {
        return teamActorManager.handlePlayerOnline(teamActor, centerPlayerOnlineAsk, spawning);
    }

    /*
     功能：TeamActor 邮箱内处理玩家下线。
     */
    public CenterPlayerOfflineAnswer handlePlayerOffline(
            TeamActor teamActor,
            CenterPlayerOfflineAsk centerPlayerOfflineAsk,
            boolean spawning
    ) {
        return teamActorManager.handlePlayerOffline(teamActor, centerPlayerOfflineAsk, spawning);
    }

    /*
     功能：TeamActor 邮箱内处理玩家状态更新。
     */
    public CenterPlayerUpdateAnswer handlePlayerUpdate(
            TeamActor teamActor,
            CenterPlayerUpdateAsk centerPlayerUpdateAsk,
            boolean spawning
    ) {
        return teamActorManager.handlePlayerUpdate(teamActor, centerPlayerUpdateAsk, spawning);
    }

    /*
     功能：TeamActor 邮箱内查询队长位置。
     */
    public CenterTeamLeaderLocAnswer handleQueryTeamLeaderLocation(
            TeamActor teamActor,
            CenterTeamLeaderLocAsk centerTeamLeaderLocAsk,
            boolean spawning
    ) {
        return teamActorManager.handleQueryTeamLeaderLocation(teamActor, centerTeamLeaderLocAsk, spawning);
    }
}
