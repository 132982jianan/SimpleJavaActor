package game.game.modules.team.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.team.TeamProxyService;
import game.proto.TeamCreateReq;

/*
 功能：创建跨服队伍请求处理器（Owner=PlayerActor）。
 */
public final class MsgTeamCreateHandler extends AbsPlayerRequestHandler<PlayerActor, TeamCreateReq> {
    // 转发创建队伍请求至 Center
    private TeamProxyService teamProxyService;

    @Override
    public void onInit() {
        teamProxyService = TeamProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, TeamCreateReq teamCreateReq) {
        teamProxyService.handleTeamCreate(playerActor, teamCreateReq);
    }
}
