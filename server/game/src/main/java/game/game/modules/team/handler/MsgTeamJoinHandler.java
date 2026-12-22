package game.game.modules.team.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.team.TeamProxyService;
import game.proto.TeamJoinReq;

/*
 功能：加入目标跨服队伍请求处理器（Owner=PlayerActor）。
 */
public final class MsgTeamJoinHandler extends AbsPlayerRequestHandler<PlayerActor, TeamJoinReq> {
    // 转发加入队伍请求至 Center
    private TeamProxyService teamProxyService;

    @Override
    public void onInit() {
        teamProxyService = TeamProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, TeamJoinReq teamJoinReq) {
        teamProxyService.handleTeamJoin(playerActor, teamJoinReq);
    }
}
