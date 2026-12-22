package game.game.modules.team.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.team.TeamProxyService;
import game.proto.TeamRespondInviteReq;

/*
 功能：回应入队邀请请求处理器（Owner=PlayerActor）。
 */
public final class MsgTeamRespondInviteHandler extends AbsPlayerRequestHandler<PlayerActor, TeamRespondInviteReq> {
    // 转发同意/拒绝入队邀请请求至 Center
    private TeamProxyService teamProxyService;

    @Override
    public void onInit() {
        teamProxyService = TeamProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, TeamRespondInviteReq teamRespondInviteReq) {
        teamProxyService.handleTeamRespondInvite(playerActor, teamRespondInviteReq);
    }
}
