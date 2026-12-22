package game.game.modules.team.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.team.TeamProxyService;
import game.proto.TeamListReq;

/*
 功能：查询队伍列表请求处理器（Owner=PlayerActor）。
 */
public final class MsgTeamListHandler extends AbsPlayerRequestHandler<PlayerActor, TeamListReq> {
    // 转发查询全服/跨服队伍列表
    private TeamProxyService teamProxyService;

    @Override
    public void onInit() {
        teamProxyService = TeamProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, TeamListReq teamListReq) {
        teamProxyService.handleTeamList(playerActor, teamListReq);
    }
}
