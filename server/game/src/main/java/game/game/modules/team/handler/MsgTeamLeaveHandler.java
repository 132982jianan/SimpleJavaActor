package game.game.modules.team.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.team.TeamProxyService;
import game.proto.TeamLeaveReq;

/*
 功能：退出当前队伍请求处理器（Owner=PlayerActor）。
 */
public final class MsgTeamLeaveHandler extends AbsPlayerRequestHandler<PlayerActor, TeamLeaveReq> {
    // 转发退队请求至 Center
    private TeamProxyService teamProxyService;

    @Override
    public void onInit() {
        teamProxyService = TeamProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, TeamLeaveReq teamLeaveReq) {
        teamProxyService.handleTeamLeave(playerActor, teamLeaveReq);
    }
}
