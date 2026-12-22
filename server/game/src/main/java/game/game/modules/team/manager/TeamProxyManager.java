package game.game.modules.team.manager;

import game.common.context.NodeContext;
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

    /*
     功能：向 Center 查询跨服组队大厅列表并下发给客户端。
     */
    public void handleTeamList(PlayerActor actor, TeamListReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 1).setGoalMapId(req.getGoalMapId()).build());
        TeamListResp.Builder resp = TeamListResp.newBuilder().setCode(ans.getCode());
        resp.addAllTeams(ans.getTeamsList());
        playerService.postToClient(player, resp.build());
    }

    /*
     功能：向 Center 发起创建跨服队伍，成功后更新本地 teamId 并同步玩家状态。
     */
    public void handleTeamCreate(PlayerActor actor, TeamCreateReq req) {
        // 1. 转发创建跨服队伍请求至 Center TeamActor
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 2)
                .setTeamName(req.getTeamName())
                .setGoalMapId(req.getGoalMapId())
                .build());

        // 2. 创建成功时更新本地队伍 ID 并同步至当前地图实体
        if (ans.getCode() == ErrorCode.ErrOk && ans.hasTeam()) {
            player.setTeamId(ans.getTeam().getTeamId());
            playerService.syncFullPlayerState(player, true);
        }

        // 3. 组装并下发创建队伍响应
        TeamCreateResp.Builder resp = TeamCreateResp.newBuilder().setCode(ans.getCode());
        if (ans.hasTeam()) {
            resp.setTeam(ans.getTeam());
        }
        playerService.postToClient(player, resp.build());
    }

    /*
     功能：向 Center 发起加入指定跨服队伍，成功后更新本地 teamId 并同步玩家状态。
     */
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

    /*
     功能：向 Center 发起退出当前跨服队伍，成功后清零本地 teamId 并同步玩家状态。
     */
    public void handleTeamLeave(PlayerActor actor, TeamLeaveReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 4).build());
        if (ans.getCode() == ErrorCode.ErrOk) {
            player.setTeamId(0L);
            playerService.syncFullPlayerState(player, true);
        }
        playerService.postToClient(player, TeamLeaveResp.newBuilder().setCode(ans.getCode()).build());
    }

    /*
     功能：将队长踢出指定队员的请求转发至 Center 队伍服务。
     */
    public void handleTeamKick(PlayerActor actor, TeamKickReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 5)
                .setTargetRoleId(req.getTargetRoleId())
                .build());
        playerService.postToClient(player, TeamKickResp.newBuilder().setCode(ans.getCode()).build());
    }

    /*
     功能：将队长转让队长职务的请求转发至 Center 队伍服务。
     */
    public void handleTeamTransferLeader(PlayerActor actor, TeamTransferLeaderReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 6)
                .setTargetRoleId(req.getTargetRoleId())
                .build());
        playerService.postToClient(player, TeamTransferLeaderResp.newBuilder().setCode(ans.getCode()).build());
    }

    /*
     功能：将邀请跨服在线玩家入队的请求转发至 Center 队伍服务。
     */
    public void handleTeamInvite(PlayerActor actor, TeamInviteReq req) {
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 7)
                .setTargetRoleId(req.getTargetRoleId())
                .setTargetSectorId(req.getTargetSectorId())
                .build());
        playerService.postToClient(player, TeamInviteResp.newBuilder().setCode(ans.getCode()).build());
    }

    /*
     功能：向 Center 响应跨服组队邀请，接受成功时更新本地 teamId 并同步玩家状态。
     */
    public void handleTeamRespondInvite(PlayerActor actor, TeamRespondInviteReq req) {
        // 1. 将接受或拒绝组队邀请的响应转发至 Center TeamActor
        Player player = actor.getState().getPlayer();
        CenterTeamActionAnswer ans = callCenter(buildBaseAsk(player, 8)
                .setTeamId(req.getTeamId())
                .setAccept(req.getAccept())
                .build());

        // 2. 接受并成功入队时绑定本地 teamId 并同步场景实体
        if (ans.getCode() == ErrorCode.ErrOk && req.getAccept() && ans.hasTeam()) {
            player.setTeamId(ans.getTeam().getTeamId());
            playerService.syncFullPlayerState(player, true);
        }

        // 3. 封装队伍详情并回包客户端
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
        // 1. 提取角色档案并填充跨服组队操作所需的通用身份、战力、地图与分线字段
        DbRole role = player.getDbRole();
        int currentNodeId = NodeContext.isIdentityInitialized() ? NodeContext.getNodeId().id() : role.getSectorId();
        return CenterTeamActionAsk.newBuilder()
                .setActionType(actionType)
                .setRoleId(role.getId())
                .setSectorId(role.getSectorId())
                .setCurrentNodeId(currentNodeId)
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
