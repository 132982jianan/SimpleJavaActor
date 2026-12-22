package game.game.modules.team.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.team.TeamProxyService;
import game.proto.TeamTransferLeaderReq;

/*
 功能：队长转让队长职务（换队长）请求处理器（Owner=PlayerActor）。
 */
public final class MsgTeamTransferLeaderHandler extends AbsPlayerRequestHandler<PlayerActor, TeamTransferLeaderReq> {
    // 转发换队长请求至 Center
    private TeamProxyService teamProxyService;

    @Override
    public void onInit() {
        teamProxyService = TeamProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, TeamTransferLeaderReq teamTransferLeaderReq) {
        teamProxyService.handleTeamTransferLeader(playerActor, teamTransferLeaderReq);
    }
}
