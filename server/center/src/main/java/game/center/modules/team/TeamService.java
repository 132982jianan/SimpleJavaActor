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
     功能：受理跨服组队动作请求。
     */
    public CenterTeamActionAnswer teamAction(CenterTeamActionAsk ask) {
        return teamActorManager.dispatchTeamAction(ask);
    }

    /*
     功能：玩家上线时同步队伍在线状态并返回所属队伍 ID。
     */
    public long onPlayerOnline(CenterPlayerOnlineAsk ask) {
        return teamActorManager.notifyPlayerOnline(ask);
    }

    /*
     功能：玩家下线时同步队伍离线状态（队长离线自动顺延）。
     */
    public void onPlayerOffline(CenterPlayerOfflineAsk ask) {
        teamActorManager.notifyPlayerOffline(ask);
    }

    /*
     功能：同步在线队员的等级、战力、所在地图与分线变更。
     */
    public void onPlayerUpdate(CenterPlayerUpdateAsk ask) {
        teamActorManager.notifyPlayerUpdate(ask);
    }

    /*
     功能：查询玩家所属队伍的队长实时地图与分线位置。
     */
    public CenterTeamLeaderLocAnswer queryTeamLeaderLocation(CenterTeamLeaderLocAsk ask) {
        return teamActorManager.queryTeamLeaderLocation(ask);
    }

    /*
     功能：TeamActor 邮箱内处理组队操作。
     */
    public CenterTeamActionAnswer handleTeamAction(TeamActor actor, CenterTeamActionAsk ask, boolean spawning) {
        return teamActorManager.handleTeamAction(actor, ask, spawning);
    }

    /*
     功能：TeamActor 邮箱内处理玩家上线。
     */
    public CenterPlayerOnlineAnswer handlePlayerOnline(TeamActor actor, CenterPlayerOnlineAsk ask, boolean spawning) {
        return teamActorManager.handlePlayerOnline(actor, ask, spawning);
    }

    /*
     功能：TeamActor 邮箱内处理玩家下线。
     */
    public CenterPlayerOfflineAnswer handlePlayerOffline(TeamActor actor, CenterPlayerOfflineAsk ask, boolean spawning) {
        return teamActorManager.handlePlayerOffline(actor, ask, spawning);
    }

    /*
     功能：TeamActor 邮箱内处理玩家状态更新。
     */
    public CenterPlayerUpdateAnswer handlePlayerUpdate(TeamActor actor, CenterPlayerUpdateAsk ask, boolean spawning) {
        return teamActorManager.handlePlayerUpdate(actor, ask, spawning);
    }

    /*
     功能：TeamActor 邮箱内查询队长位置。
     */
    public CenterTeamLeaderLocAnswer handleQueryTeamLeaderLocation(
            TeamActor actor,
            CenterTeamLeaderLocAsk ask,
            boolean spawning
    ) {
        return teamActorManager.handleQueryTeamLeaderLocation(actor, ask, spawning);
    }
}
