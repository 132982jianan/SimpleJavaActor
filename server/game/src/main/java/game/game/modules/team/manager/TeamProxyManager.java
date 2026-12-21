package game.game.modules.team.manager;

import game.common.db.DbRole;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.TeamCreateReq;
import game.proto.TeamCreateResp;
import game.proto.TeamInviteReq;
import game.proto.TeamInviteResp;
import game.proto.TeamJoinReq;
import game.proto.TeamJoinResp;
import game.proto.TeamKickReq;
import game.proto.TeamKickResp;
import game.proto.TeamLeaveReq;
import game.proto.TeamLeaveResp;
import game.proto.TeamListReq;
import game.proto.TeamListResp;
import game.proto.TeamRespondInviteReq;
import game.proto.TeamRespondInviteResp;
import game.proto.TeamTransferLeaderReq;
import game.proto.TeamTransferLeaderResp;
import game.rpc.proto.CenterTeamActionAnswer;
import game.rpc.proto.CenterTeamActionAsk;

/*
 功能：跨服组队代理管理器，将本服玩家的组队/换队长/踢人/跨服邀请请求转发至 Center TeamActor。
 */
public final class TeamProxyManager implements IService {
    // 推送跨服组队响应至客户端并同步本地 teamId
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    public void handleTeamList(PlayerActor actor, TeamListReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 1).setGoalMapId(req.getGoalMapId()).build());
        TeamListResp.Builder resp = TeamListResp.newBuilder().setCode(ans.getCode());
        resp.addAllTeams(ans.getTeamsList());
        playerService.postToClient(player, resp.build());
    }

    public void handleTeamCreate(PlayerActor actor, TeamCreateReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 2)
                .setTeamName(req.getTeamName())
                .setGoalMapId(req.getGoalMapId())
                .build());
        if (ans.getCode() == ErrorCode.ErrOk && ans.hasTeam()) {
            player.setTeamId(ans.getTeam().getTeamId());
            playerService.syncFullPlayerState(player, true);
        }
        TeamCreateResp.Builder resp = TeamCreateResp.newBuilder().setCode(ans.getCode());
        if (ans.hasTeam()) {
            resp.setTeam(ans.getTeam());
        }
        playerService.postToClient(player, resp.build());
    }

    public void handleTeamJoin(PlayerActor actor, TeamJoinReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 3).setTeamId(req.getTeamId()).build());
        if (ans.getCode() == ErrorCode.ErrOk && ans.hasTeam()) {
            player.setTeamId(ans.getTeam().getTeamId());
            playerService.syncFullPlayerState(player, true);
        }
        TeamJoinResp.Builder resp = TeamJoinResp.newBuilder().setCode(ans.getCode());
        if (ans.hasTeam()) {
            resp.setTeam(ans.getTeam());
        }
        playerService.postToClient(player, resp.build());
    }

    public void handleTeamLeave(PlayerActor actor, TeamLeaveReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 4).build());
        if (ans.getCode() == ErrorCode.ErrOk) {
            player.setTeamId(0L);
            playerService.syncFullPlayerState(player, true);
        }
        playerService.postToClient(player, TeamLeaveResp.newBuilder().setCode(ans.getCode()).build());
    }

    public void handleTeamKick(PlayerActor actor, TeamKickReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 5)
                .setTargetRoleId(req.getTargetRoleId())
                .build());
        playerService.postToClient(player, TeamKickResp.newBuilder().setCode(ans.getCode()).build());
    }

    public void handleTeamTransferLeader(PlayerActor actor, TeamTransferLeaderReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 6)
                .setTargetRoleId(req.getTargetRoleId())
                .build());
        playerService.postToClient(player, TeamTransferLeaderResp.newBuilder().setCode(ans.getCode()).build());
    }

    public void handleTeamInvite(PlayerActor actor, TeamInviteReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 7)
                .setTargetRoleId(req.getTargetRoleId())
                .setTargetSectorId(req.getTargetSectorId())
                .build());
        playerService.postToClient(player, TeamInviteResp.newBuilder().setCode(ans.getCode()).build());
    }

    public void handleTeamRespondInvite(PlayerActor actor, TeamRespondInviteReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 8)
                .setTeamId(req.getTeamId())
                .setAccept(req.getAccept())
                .build());
        if (ans.getCode() == ErrorCode.ErrOk && req.getAccept() && ans.hasTeam()) {
            player.setTeamId(ans.getTeam().getTeamId());
            playerService.syncFullPlayerState(player, true);
        }
        TeamRespondInviteResp.Builder resp = TeamRespondInviteResp.newBuilder().setCode(ans.getCode());
        if (ans.hasTeam()) {
            resp.setTeam(ans.getTeam());
        }
        playerService.postToClient(player, resp.build());
    }

    private CenterTeamActionAnswer callCenter(CenterTeamActionAsk ask) {
        CenterTeamActionAnswer ans = Cluster.callCenter(stub -> stub.teamAction(ask));
        return ans != null ? ans : CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
    }

    private static CenterTeamActionAsk.Builder buildBaseAsk(Player player, int actionType) {
        DbRole role = player.getDbRole();
        return CenterTeamActionAsk.newBuilder()
                .setActionType(actionType)
                .setRoleId(role.getId())
                .setSectorId(role.getSectorId())
                .setNickname(role.getNickname())
                .setHeroId(role.getHeroId())
                .setLevel(role.getLevel())
                .setPower(role.getPower())
                .setMapId(role.getMapId())
                .setTeamId(player.getTeamId())
                .setSenderTitleId(role.getEquippedTitleId())
                .setLineId(player.getCurrentLineId());
    }
}
