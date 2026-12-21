package game.game.modules.team;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.team.manager.TeamProxyManager;
import game.proto.TeamCreateReq;
import game.proto.TeamInviteReq;
import game.proto.TeamJoinReq;
import game.proto.TeamKickReq;
import game.proto.TeamLeaveReq;
import game.proto.TeamListReq;
import game.proto.TeamRespondInviteReq;
import game.proto.TeamTransferLeaderReq;

/*
 功能：跨服组队领域服务唯一入口（支持 1~10 服跨服建队、加入、退出、踢人、换队长与跨服邀请）。
 */
public final class TeamProxyService implements IService {
    // 转发跨服组队操作至 Center TeamActor 并回发响应
    private TeamProxyManager teamProxyManager;

    public static TeamProxyService getIns() {
        return SingletonFactory.getInst(TeamProxyService.class);
    }

    @Override
    public void onInit() {
        teamProxyManager = SingletonFactory.getInst(TeamProxyManager.class);
    }

    /*
     功能：拉取跨服队伍列表。
     */
    public void handleTeamList(PlayerActor actor, TeamListReq req) {
        teamProxyManager.handleTeamList(actor, req);
    }

    /*
     功能：创建跨服队伍。
     */
    public void handleTeamCreate(PlayerActor actor, TeamCreateReq req) {
        teamProxyManager.handleTeamCreate(actor, req);
    }

    /*
     功能：加入目标跨服队伍。
     */
    public void handleTeamJoin(PlayerActor actor, TeamJoinReq req) {
        teamProxyManager.handleTeamJoin(actor, req);
    }

    /*
     功能：退出当前队伍。
     */
    public void handleTeamLeave(PlayerActor actor, TeamLeaveReq req) {
        teamProxyManager.handleTeamLeave(actor, req);
    }

    /*
     功能：队长踢出指定队员。
     */
    public void handleTeamKick(PlayerActor actor, TeamKickReq req) {
        teamProxyManager.handleTeamKick(actor, req);
    }

    /*
     功能：队长转让队长职务给指定队员。
     */
    public void handleTeamTransferLeader(PlayerActor actor, TeamTransferLeaderReq req) {
        teamProxyManager.handleTeamTransferLeader(actor, req);
    }

    /*
     功能：邀请在线玩家入队。
     */
    public void handleTeamInvite(PlayerActor actor, TeamInviteReq req) {
        teamProxyManager.handleTeamInvite(actor, req);
    }

    /*
     功能：回应他人入队邀请。
     */
    public void handleTeamRespondInvite(PlayerActor actor, TeamRespondInviteReq req) {
        teamProxyManager.handleTeamRespondInvite(actor, req);
    }
}
