package game.game.modules.team.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.team.TeamProxyService;
import game.proto.TeamKickReq;

/*
 功能：队长踢出队员请求处理器（Owner=PlayerActor）。
 */
public final class MsgTeamKickHandler extends AbsPlayerRequestHandler<PlayerActor, TeamKickReq> {
    // 转发踢人请求至 Center
    private TeamProxyService teamProxyService;

    @Override
    public void onInit() {
        teamProxyService = TeamProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, TeamKickReq teamKickReq) {
        teamProxyService.handleTeamKick(playerActor, teamKickReq);
    }
}
