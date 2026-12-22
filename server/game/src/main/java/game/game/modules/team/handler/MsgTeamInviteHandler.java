package game.game.modules.team.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.team.TeamProxyService;
import game.proto.TeamInviteReq;

/*
 功能：跨服邀请入队请求处理器（Owner=PlayerActor）。
 */
public final class MsgTeamInviteHandler extends AbsPlayerRequestHandler<PlayerActor, TeamInviteReq> {
    // 转发跨服邀请请求至 Center
    private TeamProxyService teamProxyService;

    @Override
    public void onInit() {
        teamProxyService = TeamProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, TeamInviteReq teamInviteReq) {
        teamProxyService.handleTeamInvite(playerActor, teamInviteReq);
    }
}
