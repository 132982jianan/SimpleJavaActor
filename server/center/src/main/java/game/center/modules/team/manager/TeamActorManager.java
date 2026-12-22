package game.center.modules.team.manager;

import game.center.modules.player.CenterPlayerService;
import game.center.modules.player.model.CenterOnlinePlayer;
import game.center.modules.team.actor.TeamActor;
import game.center.modules.team.actor.TeamActorId;
import game.center.modules.team.actor.TeamActorState;
import game.center.modules.team.model.TeamMemberRuntime;
import game.center.modules.team.model.TeamRuntime;
import game.common.actor.ActorManagerService;
import game.common.modules.id.IdService;
import game.common.modules.legend.util.LegendTextUtil;
import game.common.modules.player.config.PlayerConfigModule;
import game.common.nacos.NodeId;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.proto.ChatChannel;
import game.proto.ChatMessage;
import game.proto.ChatMessagePush;
import game.proto.ErrorCode;
import game.proto.MsgId;
import game.proto.TeamInvitePush;
import game.proto.TeamUpdatePush;
import game.rpc.proto.CenterPlayerOfflineAsk;
import game.rpc.proto.CenterPlayerOnlineAnswer;
import game.rpc.proto.CenterPlayerOnlineAsk;
import game.rpc.proto.CenterPlayerUpdateAsk;
import game.rpc.proto.CenterTeamActionAnswer;
import game.rpc.proto.CenterTeamActionAsk;
import game.rpc.proto.CenterTeamLeaderLocAnswer;
import game.rpc.proto.CenterTeamLeaderLocAsk;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.GameTeamOrMatchNotifyAsk;
import java.util.Map;

/*
 功能：跨服组队 Actor 业务管理器（完整支持跨 1~5 服建队、加入、退队、踢人、换队长、跨服邀请、队长分线查询与跨服队聊）。
 */
public final class TeamActorManager implements IService {
    public static final int ACTION_LIST = 1;
    public static final int ACTION_CREATE = 2;
    public static final int ACTION_JOIN = 3;
    public static final int ACTION_LEAVE = 4;
    public static final int ACTION_KICK = 5;
    public static final int ACTION_TRANSFER_LEADER = 6;
    public static final int ACTION_INVITE = 7;
    public static final int ACTION_RESPOND_INVITE = 8;
    public static final int ACTION_CHAT = 9;
    public static final int ACTION_GET_MINE = 10;

    // 投递 TeamActor 串行处理组队请求
    private ActorManagerService actorManagerService;
    // 查询全区服在线玩家快照（用于跨服邀请目标校验）
    private CenterPlayerService centerPlayerService;
    // 分配跨服全局唯一队伍 ID 与队聊消息 ID
    private IdService idService;

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
        centerPlayerService = CenterPlayerService.getIns();
        idService = IdService.getIns();
    }

    /*
     功能：向 TeamActor 同步投递跨服组队动作请求。
     */
    public CenterTeamActionAnswer callTeamActorAction(CenterTeamActionAsk centerTeamActionAsk) {
        CenterTeamActionAnswer centerTeamActionAnswer = actorManagerService.callProto(
                TeamActorId.INSTANCE,
                centerTeamActionAsk
        );
        return centerTeamActionAnswer != null
                ? centerTeamActionAnswer
                : CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
    }

    /*
     功能：向 TeamActor 同步通知玩家上线并返回其所属队伍 ID。
     */
    public long callTeamActorPlayerOnline(CenterPlayerOnlineAsk centerPlayerOnlineAsk) {
        CenterPlayerOnlineAnswer centerPlayerOnlineAnswer = actorManagerService.callProto(
                TeamActorId.INSTANCE,
                centerPlayerOnlineAsk
        );
        return centerPlayerOnlineAnswer != null ? centerPlayerOnlineAnswer.getTeamId() : 0L;
    }

    /*
     功能：向 TeamActor 异步投递玩家离线通知。
     */
    public void postTeamActorPlayerOffline(CenterPlayerOfflineAsk centerPlayerOfflineAsk) {
        actorManagerService.postProto(TeamActorId.INSTANCE, centerPlayerOfflineAsk);
    }

    /*
     功能：向 TeamActor 异步投递玩家属性与地图分线变更通知。
     */
    public void postTeamActorPlayerUpdate(CenterPlayerUpdateAsk centerPlayerUpdateAsk) {
        actorManagerService.postProto(TeamActorId.INSTANCE, centerPlayerUpdateAsk);
    }

    /*
     功能：向 TeamActor 同步查询队伍当前队长所在区服与地图分线位置。
     */
    public CenterTeamLeaderLocAnswer callTeamActorQueryLeaderLocation(CenterTeamLeaderLocAsk centerTeamLeaderLocAsk) {
        CenterTeamLeaderLocAnswer centerTeamLeaderLocAnswer = actorManagerService.callProto(
                TeamActorId.INSTANCE,
                centerTeamLeaderLocAsk
        );
        return centerTeamLeaderLocAnswer != null
                ? centerTeamLeaderLocAnswer
                : CenterTeamLeaderLocAnswer.newBuilder().setHasLeader(false).build();
    }

    // ==================== TeamActor 邮箱内串行处理 ====================

    /*
     功能：在 TeamActor 邮箱内按动作类型串行分发建队、加队、退队、踢人、换队长、邀请与队聊请求。
     */
    public CenterTeamActionAnswer handleTeamAction(
            TeamActor teamActor,
            CenterTeamActionAsk centerTeamActionAsk,
            boolean spawning
    ) {
        // 1. 惰性初始化 TeamActor 状态容器
        ensureState(teamActor, spawning);
        TeamActorState teamActorState = teamActor.getState();

        // 2. 按动作码路由至对应的跨服组队处理子流程
        return switch (centerTeamActionAsk.getActionType()) {
            case ACTION_LIST -> handleList(teamActorState, centerTeamActionAsk);
            case ACTION_CREATE -> handleCreate(teamActorState, centerTeamActionAsk);
            case ACTION_JOIN -> handleJoin(teamActorState, centerTeamActionAsk);
            case ACTION_LEAVE -> handleLeave(teamActorState, centerTeamActionAsk.getRoleId(), "主动退出队伍");
            case ACTION_KICK -> handleKick(teamActorState, centerTeamActionAsk);
            case ACTION_TRANSFER_LEADER -> handleTransferLeader(teamActorState, centerTeamActionAsk);
            case ACTION_INVITE -> handleInvite(teamActorState, centerTeamActionAsk);
            case ACTION_RESPOND_INVITE -> handleRespondInvite(teamActorState, centerTeamActionAsk);
            case ACTION_CHAT -> handleTeamChat(teamActorState, centerTeamActionAsk);
            case ACTION_GET_MINE -> handleGetMine(teamActorState, centerTeamActionAsk.getRoleId());
            default -> CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
        };
    }

    /*
     功能：在 TeamActor 邮箱内标记队员上线并刷新其等级、战力与位置后广播队伍更新。
     */
    public CenterPlayerOnlineAnswer handlePlayerOnline(
            TeamActor teamActor,
            CenterPlayerOnlineAsk centerPlayerOnlineAsk,
            boolean spawning
    ) {
        // 1. 校验角色所属队伍及运行时对象是否仍有效
        ensureState(teamActor, spawning);
        TeamActorState teamActorState = teamActor.getState();
        Long teamId = teamActorState.getRoleId2TeamIdMap().get(centerPlayerOnlineAsk.getRoleId());
        if (teamId == null) {
            return CenterPlayerOnlineAnswer.newBuilder().setOk(true).setTeamId(0L).build();
        }
        TeamRuntime team = teamActorState.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            teamActorState.getRoleId2TeamIdMap().remove(centerPlayerOnlineAsk.getRoleId());
            return CenterPlayerOnlineAnswer.newBuilder().setOk(true).setTeamId(0L).build();
        }

        // 2. 标记队员恢复在线并同步最新属性与地图分线后广播队伍更新
        TeamMemberRuntime member = team.findMember(centerPlayerOnlineAsk.getRoleId());
        if (member != null) {
            member.setOnline(true);
            member.setLevel(centerPlayerOnlineAsk.getLevel());
            member.setPower(centerPlayerOnlineAsk.getPower());
            member.setMapId(centerPlayerOnlineAsk.getMapId());
            member.setLineId(centerPlayerOnlineAsk.getLineId());
            broadcastTeamUpdate(team, member.getNickname() + " 重新上线了");
        }
        return CenterPlayerOnlineAnswer.newBuilder().setOk(true).setTeamId(teamId).build();
    }

    /*
     功能：在 TeamActor 邮箱内标记队员离线，若队长掉线则自动顺延移交队长并广播通知。
     */
    public game.rpc.proto.CenterPlayerOfflineAnswer handlePlayerOffline(
            TeamActor teamActor,
            CenterPlayerOfflineAsk centerPlayerOfflineAsk,
            boolean spawning
    ) {
        // 1. 定位离线角色所属队伍及成员记录
        ensureState(teamActor, spawning);
        TeamActorState teamActorState = teamActor.getState();
        Long teamId = teamActorState.getRoleId2TeamIdMap().get(centerPlayerOfflineAsk.getRoleId());
        if (teamId != null) {
            TeamRuntime team = teamActorState.getTeamId2TeamMap().get(teamId);
            if (team != null) {
                TeamMemberRuntime member = team.findMember(centerPlayerOfflineAsk.getRoleId());
                if (member != null) {
                    // 2. 标记离线，若离线者为队长则顺延移交给在线队员并广播状态
                    member.setOnline(false);
                    // 若队长掉线，自动将队长移交给另一名在线队员
                    if (team.getLeaderRoleId() == centerPlayerOfflineAsk.getRoleId()) {
                        for (TeamMemberRuntime candidate : team.getMembers()) {
                            if (candidate.isOnline() && candidate.getRoleId() != centerPlayerOfflineAsk.getRoleId()) {
                                team.setLeaderRoleId(candidate.getRoleId());
                                broadcastTeamUpdate(team, "原队长离线，队长已自动移交给 " + candidate.getNickname());
                                return game.rpc.proto.CenterPlayerOfflineAnswer.newBuilder().setOk(true).build();
                            }
                        }
                    }
                    broadcastTeamUpdate(team, member.getNickname() + " 已离线");
                }
            }
        }
        return game.rpc.proto.CenterPlayerOfflineAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：在 TeamActor 邮箱内更新队员等级、战力及地图分线并广播最新队伍状态。
     */
    public game.rpc.proto.CenterPlayerUpdateAnswer handlePlayerUpdate(
            TeamActor teamActor,
            CenterPlayerUpdateAsk centerPlayerUpdateAsk,
            boolean spawning
    ) {
        // 1. 根据角色 ID 定位所属跨服队伍与成员快照
        ensureState(teamActor, spawning);
        TeamActorState teamActorState = teamActor.getState();
        Long teamId = teamActorState.getRoleId2TeamIdMap().get(centerPlayerUpdateAsk.getRoleId());
        if (teamId != null) {
            TeamRuntime team = teamActorState.getTeamId2TeamMap().get(teamId);
            if (team != null) {
                TeamMemberRuntime member = team.findMember(centerPlayerUpdateAsk.getRoleId());
                if (member != null) {
                    // 2. 刷新队员等级、战力及地图分线并广播给全队在线成员
                    member.setLevel(centerPlayerUpdateAsk.getLevel());
                    member.setPower(centerPlayerUpdateAsk.getPower());
                    member.setMapId(centerPlayerUpdateAsk.getMapId());
                    member.setLineId(centerPlayerUpdateAsk.getLineId());
                    broadcastTeamUpdate(team, "");
                }
            }
        }
        return game.rpc.proto.CenterPlayerUpdateAnswer.newBuilder().setOk(true).build();
    }

    /*
     功能：在 TeamActor 邮箱内查询指定队伍或角色所在队伍的队长位置与在线状态。
     */
    public CenterTeamLeaderLocAnswer handleQueryTeamLeaderLocation(
            TeamActor teamActor,
            CenterTeamLeaderLocAsk centerTeamLeaderLocAsk,
            boolean spawning
    ) {
        // 1. 解析目标队伍 ID 并校验队伍及队长存在（请求者本人即队长时返回无目标）
        ensureState(teamActor, spawning);
        TeamActorState teamActorState = teamActor.getState();
        Long teamId = centerTeamLeaderLocAsk.getTeamId() > 0L
                ? centerTeamLeaderLocAsk.getTeamId()
                : teamActorState.getRoleId2TeamIdMap().get(centerTeamLeaderLocAsk.getRoleId());
        if (teamId == null || teamId <= 0L) {
            return CenterTeamLeaderLocAnswer.newBuilder().setHasLeader(false).build();
        }
        TeamRuntime team = teamActorState.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamLeaderLocAnswer.newBuilder().setHasLeader(false).build();
        }
        TeamMemberRuntime leader = team.findMember(team.getLeaderRoleId());
        if (leader == null || leader.getRoleId() == centerTeamLeaderLocAsk.getRoleId()) {
            return CenterTeamLeaderLocAnswer.newBuilder().setHasLeader(false).build();
        }

        // 2. 组装队长所在区服、地图、分线及在线状态返回
        return CenterTeamLeaderLocAnswer.newBuilder()
                .setHasLeader(true)
                .setLeaderRoleId(leader.getRoleId())
                .setLeaderSectorId(leader.getSectorId())
                .setMapId(leader.getMapId())
                .setLineId(leader.getLineId())
                .setOnline(leader.isOnline())
                .build();
    }

    private CenterTeamActionAnswer handleList(TeamActorState teamActorState, CenterTeamActionAsk centerTeamActionAsk) {
        CenterTeamActionAnswer.Builder builder = CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk);
        int filterGoal = centerTeamActionAsk.getGoalMapId();
        for (TeamRuntime team : teamActorState.getTeamId2TeamMap().values()) {
            if (filterGoal == 0 || team.getGoalMapId() == filterGoal) {
                builder.addTeams(team.toProto());
            }
        }
        return builder.build();
    }

    private CenterTeamActionAnswer handleGetMine(TeamActorState teamActorState, long roleId) {
        Long teamId = teamActorState.getRoleId2TeamIdMap().get(roleId);
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        TeamRuntime team = teamActorState.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).setTeam(team.toProto()).build();
    }

    private CenterTeamActionAnswer handleCreate(TeamActorState teamActorState, CenterTeamActionAsk centerTeamActionAsk) {
        // 1. 校验发起者尚未在队伍中并分配跨服唯一队伍 ID 与过滤队名
        if (teamActorState.getRoleId2TeamIdMap().containsKey(centerTeamActionAsk.getRoleId())) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamAlreadyIn).build();
        }
        long teamId = idService.newTeamId();
        String rawName = centerTeamActionAsk.getTeamName() != null ? centerTeamActionAsk.getTeamName().trim() : "";
        String teamName = rawName.isEmpty()
                ? (centerTeamActionAsk.getNickname() + "的远征队")
                : LegendTextUtil.filterSensitiveWords(rawName);
        int goalMapId = centerTeamActionAsk.getGoalMapId() > 0 ? centerTeamActionAsk.getGoalMapId() : 3;
        int maxMembers = PlayerConfigModule.getTeamMaxMembers();

        // 2. 初始化队伍运行时对象、加入队长成员并建立双向索引
        TeamRuntime team = new TeamRuntime(teamId, teamName, goalMapId, maxMembers, centerTeamActionAsk.getRoleId());
        team.getMembers().add(new TeamMemberRuntime(
                centerTeamActionAsk.getRoleId(),
                centerTeamActionAsk.getSectorId(),
                centerTeamActionAsk.getNickname(),
                centerTeamActionAsk.getHeroId(),
                centerTeamActionAsk.getLevel(),
                centerTeamActionAsk.getPower(),
                centerTeamActionAsk.getMapId(),
                centerTeamActionAsk.getLineId(),
                true
        ));
        teamActorState.getTeamId2TeamMap().put(teamId, team);
        teamActorState.getRoleId2TeamIdMap().put(centerTeamActionAsk.getRoleId(), teamId);

        // 3. 通知 Game 服绑定 teamId 并广播建队消息
        notifyGamePlayerTeamId(centerTeamActionAsk.getRoleId(), centerTeamActionAsk.getSectorId(), teamId);
        broadcastTeamUpdate(team, "队伍【" + teamName + "】已创建");
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).setTeam(team.toProto()).build();
    }

    private CenterTeamActionAnswer handleJoin(TeamActorState teamActorState, CenterTeamActionAsk centerTeamActionAsk) {
        // 1. 校验申请者未入队、目标队伍存在且未达人数上限
        if (teamActorState.getRoleId2TeamIdMap().containsKey(centerTeamActionAsk.getRoleId())) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamAlreadyIn).build();
        }
        TeamRuntime team = teamActorState.getTeamId2TeamMap().get(centerTeamActionAsk.getTeamId());
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotFound).build();
        }
        if (team.getMembers().size() >= team.getMaxMembers()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamFull).build();
        }

        // 2. 将成员加入队伍并登记角色 -> 队伍索引
        team.getMembers().add(new TeamMemberRuntime(
                centerTeamActionAsk.getRoleId(),
                centerTeamActionAsk.getSectorId(),
                centerTeamActionAsk.getNickname(),
                centerTeamActionAsk.getHeroId(),
                centerTeamActionAsk.getLevel(),
                centerTeamActionAsk.getPower(),
                centerTeamActionAsk.getMapId(),
                centerTeamActionAsk.getLineId(),
                true
        ));
        teamActorState.getRoleId2TeamIdMap().put(centerTeamActionAsk.getRoleId(), team.getTeamId());

        // 3. 同步 Game 服 teamId 并向全队广播新成员加入
        notifyGamePlayerTeamId(centerTeamActionAsk.getRoleId(), centerTeamActionAsk.getSectorId(), team.getTeamId());
        broadcastTeamUpdate(
                team,
                "[" + centerTeamActionAsk.getSectorId() + "服]" + centerTeamActionAsk.getNickname() + " 加入了队伍"
        );
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).setTeam(team.toProto()).build();
    }

    private CenterTeamActionAnswer handleLeave(TeamActorState teamActorState, long roleId, String reasonText) {
        // 1. 解除角色队伍映射并从队伍成员列表移除该成员，同时通知其 Game 服清零 teamId
        Long teamId = teamActorState.getRoleId2TeamIdMap().remove(roleId);
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        TeamRuntime team = teamActorState.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
        }
        TeamMemberRuntime removed = team.findMember(roleId);
        if (removed != null) {
            team.getMembers().remove(removed);
            notifyGamePlayerTeamId(removed.getRoleId(), removed.getSectorId(), 0L);
            pushTeamRemoved(removed.getRoleId(), removed.getSectorId(), reasonText);
        }

        // 2. 若队伍已空则销毁队伍，否则在原队长离开时顺延移交队长并广播最新队伍快照
        if (team.getMembers().isEmpty()) {
            teamActorState.getTeamId2TeamMap().remove(teamId);
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
        }
        String broadcastReason = (removed != null ? removed.getNickname() : "成员") + " 离开了队伍";
        if (team.getLeaderRoleId() == roleId) {
            TeamMemberRuntime nextLeader = team.getMembers().getFirst();
            for (TeamMemberRuntime candidate : team.getMembers()) {
                if (candidate.isOnline()) {
                    nextLeader = candidate;
                    break;
                }
            }
            team.setLeaderRoleId(nextLeader.getRoleId());
            broadcastReason = broadcastReason + "，新队长已移交给 " + nextLeader.getNickname();
        }
        broadcastTeamUpdate(team, broadcastReason);
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    private CenterTeamActionAnswer handleKick(TeamActorState teamActorState, CenterTeamActionAsk centerTeamActionAsk) {
        // 1. 校验操作者队伍存在、具备队长权限且目标队员合法
        Long teamId = teamActorState.getRoleId2TeamIdMap().get(centerTeamActionAsk.getRoleId());
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        TeamRuntime team = teamActorState.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotFound).build();
        }
        if (team.getLeaderRoleId() != centerTeamActionAsk.getRoleId()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotLeader).build();
        }
        long targetRoleId = centerTeamActionAsk.getTargetRoleId();
        if (targetRoleId == centerTeamActionAsk.getRoleId() || team.findMember(targetRoleId) == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamMemberNotFound).build();
        }

        // 2. 复用退队逻辑移出被踢成员并下发移出原因
        return handleLeave(teamActorState, targetRoleId, "您已被队长移出队伍");
    }

    private CenterTeamActionAnswer handleTransferLeader(
            TeamActorState teamActorState,
            CenterTeamActionAsk centerTeamActionAsk
    ) {
        // 1. 校验当前队长权限及新队长为本队其他成员
        Long teamId = teamActorState.getRoleId2TeamIdMap().get(centerTeamActionAsk.getRoleId());
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        TeamRuntime team = teamActorState.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotFound).build();
        }
        if (team.getLeaderRoleId() != centerTeamActionAsk.getRoleId()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotLeader).build();
        }
        TeamMemberRuntime newLeader = team.findMember(centerTeamActionAsk.getTargetRoleId());
        if (newLeader == null || newLeader.getRoleId() == centerTeamActionAsk.getRoleId()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamMemberNotFound).build();
        }

        // 2. 更新队长角色 ID 并向全队广播队长转让通知
        team.setLeaderRoleId(newLeader.getRoleId());
        broadcastTeamUpdate(team, "队长已转让给【" + newLeader.getNickname() + "】！");
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).setTeam(team.toProto()).build();
    }

    private CenterTeamActionAnswer handleInvite(TeamActorState teamActorState, CenterTeamActionAsk centerTeamActionAsk) {
        // 1. 校验邀请者队伍存在、未满员且目标玩家跨服在线且尚未入队
        Long teamId = teamActorState.getRoleId2TeamIdMap().get(centerTeamActionAsk.getRoleId());
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        TeamRuntime team = teamActorState.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotFound).build();
        }
        if (team.getMembers().size() >= team.getMaxMembers()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamFull).build();
        }
        CenterOnlinePlayer target = centerPlayerService.getOnline(centerTeamActionAsk.getTargetRoleId());
        if (target == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamTargetOffline).build();
        }
        if (teamActorState.getRoleId2TeamIdMap().containsKey(target.roleId())) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamAlreadyIn).build();
        }

        // 2. 组装跨服组队邀请推送并定向下发至目标玩家所在 Game 服
        TeamInvitePush teamInvitePush = TeamInvitePush.newBuilder()
                .setTeamId(team.getTeamId())
                .setTeamName(team.getTeamName())
                .setInviterRoleId(centerTeamActionAsk.getRoleId())
                .setInviterSectorId(centerTeamActionAsk.getSectorId())
                .setInviterName(centerTeamActionAsk.getNickname())
                .build();
        pushToGamePlayer(
                target.roleId(),
                target.resolveTargetNodeId(),
                MsgId.MsgTeamInvitePush,
                teamInvitePush.toByteString()
        );
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    private CenterTeamActionAnswer handleRespondInvite(
            TeamActorState teamActorState,
            CenterTeamActionAsk centerTeamActionAsk
    ) {
        if (!centerTeamActionAsk.getAccept()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
        }
        return handleJoin(teamActorState, centerTeamActionAsk);
    }

    private CenterTeamActionAnswer handleTeamChat(TeamActorState teamActorState, CenterTeamActionAsk centerTeamActionAsk) {
        // 1. 校验发送者所在队伍有效并构造带敏感词过滤的队伍聊天消息
        Long teamId = teamActorState.getRoleId2TeamIdMap().get(centerTeamActionAsk.getRoleId());
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ChatNotInTeam).build();
        }
        TeamRuntime team = teamActorState.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ChatNotInTeam).build();
        }
        ChatMessage chatMessage = ChatMessage.newBuilder()
                .setMessageId(idService.newChatId())
                .setChannel(ChatChannel.ChatTeam)
                .setSenderId(centerTeamActionAsk.getRoleId())
                .setSenderSectorId(centerTeamActionAsk.getSectorId())
                .setSenderName(centerTeamActionAsk.getNickname())
                .setSenderHeroId(centerTeamActionAsk.getHeroId())
                .setSenderTitleId(centerTeamActionAsk.getSenderTitleId())
                .setContent(LegendTextUtil.filterSensitiveWords(centerTeamActionAsk.getChatContent()))
                .setSentAtMillis(GameClock.nowMillis())
                .build();

        // 2. 向所有在线队员所在 Game 服广播队聊推送并返回消息回执
        ChatMessagePush chatMessagePush = ChatMessagePush.newBuilder().setMessage(chatMessage).build();
        for (TeamMemberRuntime member : team.getMembers()) {
            if (member.isOnline()) {
                int targetNodeId = centerPlayerService.resolveCurrentNodeId(member.getRoleId(), member.getSectorId());
                pushToGamePlayer(
                        member.getRoleId(),
                        targetNodeId,
                        MsgId.MsgChatMessagePush,
                        chatMessagePush.toByteString()
                );
            }
        }
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).setChatMsg(chatMessage).build();
    }

    private void broadcastTeamUpdate(TeamRuntime team, String reason) {
        TeamUpdatePush teamUpdatePush = TeamUpdatePush.newBuilder()
                .setInTeam(true)
                .setTeam(team.toProto())
                .setReason(reason != null ? reason : "")
                .build();
        for (TeamMemberRuntime member : team.getMembers()) {
            if (member.isOnline()) {
                int targetNodeId = centerPlayerService.resolveCurrentNodeId(member.getRoleId(), member.getSectorId());
                pushToGamePlayer(
                        member.getRoleId(),
                        targetNodeId,
                        MsgId.MsgTeamUpdatePush,
                        teamUpdatePush.toByteString()
                );
            }
        }
    }

    private void pushTeamRemoved(long roleId, int sectorId, String reason) {
        TeamUpdatePush teamUpdatePush = TeamUpdatePush.newBuilder()
                .setInTeam(false)
                .setReason(reason != null ? reason : "")
                .build();
        int targetNodeId = centerPlayerService.resolveCurrentNodeId(roleId, sectorId);
        pushToGamePlayer(roleId, targetNodeId, MsgId.MsgTeamUpdatePush, teamUpdatePush.toByteString());
    }

    private void notifyGamePlayerTeamId(long roleId, int sectorId, long teamId) {
        int targetNodeId = centerPlayerService.resolveCurrentNodeId(roleId, sectorId);
        GameTeamOrMatchNotifyAsk gameTeamOrMatchNotifyAsk = GameTeamOrMatchNotifyAsk.newBuilder()
                .setRoleId(roleId)
                .setNotifyType(1)
                .setTeamId(teamId)
                .build();
        Cluster.postGame(new NodeId(targetNodeId), stub -> stub.notifyTeamOrMatch(gameTeamOrMatchNotifyAsk));
    }

    private void pushToGamePlayer(long roleId, int targetNodeId, MsgId msgId, com.google.protobuf.ByteString body) {
        GamePushPlayerAsk gamePushPlayerAsk = GamePushPlayerAsk.newBuilder()
                .setRoleId(roleId)
                .setMsgId(msgId)
                .setBody(body)
                .build();
        Cluster.postGame(new NodeId(targetNodeId), stub -> stub.pushToPlayer(gamePushPlayerAsk));
    }

    private static void ensureState(TeamActor teamActor, boolean spawning) {
        if (spawning || teamActor.getState() == null) {
            teamActor.setState(new TeamActorState());
        }
    }
}
