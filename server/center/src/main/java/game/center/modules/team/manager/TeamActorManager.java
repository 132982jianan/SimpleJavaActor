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

    public CenterTeamActionAnswer dispatchTeamAction(CenterTeamActionAsk ask) {
        CenterTeamActionAnswer ans = actorManagerService.callProto(TeamActorId.INSTANCE, ask);
        return ans != null ? ans : CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
    }

    public long notifyPlayerOnline(CenterPlayerOnlineAsk ask) {
        CenterPlayerOnlineAnswer ans = actorManagerService.callProto(TeamActorId.INSTANCE, ask);
        return ans != null ? ans.getTeamId() : 0L;
    }

    public void notifyPlayerOffline(CenterPlayerOfflineAsk ask) {
        actorManagerService.postProto(TeamActorId.INSTANCE, ask);
    }

    public void notifyPlayerUpdate(CenterPlayerUpdateAsk ask) {
        actorManagerService.postProto(TeamActorId.INSTANCE, ask);
    }

    public CenterTeamLeaderLocAnswer queryTeamLeaderLocation(CenterTeamLeaderLocAsk ask) {
        CenterTeamLeaderLocAnswer ans = actorManagerService.callProto(TeamActorId.INSTANCE, ask);
        return ans != null ? ans : CenterTeamLeaderLocAnswer.newBuilder().setHasLeader(false).build();
    }

    // ==================== TeamActor 邮箱内串行处理 ====================

    public CenterTeamActionAnswer handleTeamAction(TeamActor actor, CenterTeamActionAsk ask, boolean spawning) {
        ensureState(actor, spawning);
        TeamActorState state = actor.getState();
        return switch (ask.getActionType()) {
            case ACTION_LIST -> handleList(state, ask);
            case ACTION_CREATE -> handleCreate(state, ask);
            case ACTION_JOIN -> handleJoin(state, ask);
            case ACTION_LEAVE -> handleLeave(state, ask.getRoleId(), "主动退出队伍");
            case ACTION_KICK -> handleKick(state, ask);
            case ACTION_TRANSFER_LEADER -> handleTransferLeader(state, ask);
            case ACTION_INVITE -> handleInvite(state, ask);
            case ACTION_RESPOND_INVITE -> handleRespondInvite(state, ask);
            case ACTION_CHAT -> handleTeamChat(state, ask);
            case ACTION_GET_MINE -> handleGetMine(state, ask.getRoleId());
            default -> CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
        };
    }

    public CenterPlayerOnlineAnswer handlePlayerOnline(TeamActor actor, CenterPlayerOnlineAsk ask, boolean spawning) {
        ensureState(actor, spawning);
        TeamActorState state = actor.getState();
        Long teamId = state.getRoleId2TeamIdMap().get(ask.getRoleId());
        if (teamId == null) {
            return CenterPlayerOnlineAnswer.newBuilder().setOk(true).setTeamId(0L).build();
        }
        TeamRuntime team = state.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            state.getRoleId2TeamIdMap().remove(ask.getRoleId());
            return CenterPlayerOnlineAnswer.newBuilder().setOk(true).setTeamId(0L).build();
        }
        TeamMemberRuntime member = team.findMember(ask.getRoleId());
        if (member != null) {
            member.setOnline(true);
            member.setLevel(ask.getLevel());
            member.setPower(ask.getPower());
            member.setMapId(ask.getMapId());
            member.setLineId(ask.getLineId());
            broadcastTeamUpdate(team, member.getNickname() + " 重新上线了");
        }
        return CenterPlayerOnlineAnswer.newBuilder().setOk(true).setTeamId(teamId).build();
    }

    public game.rpc.proto.CenterPlayerOfflineAnswer handlePlayerOffline(
            TeamActor actor,
            CenterPlayerOfflineAsk ask,
            boolean spawning
    ) {
        ensureState(actor, spawning);
        TeamActorState state = actor.getState();
        Long teamId = state.getRoleId2TeamIdMap().get(ask.getRoleId());
        if (teamId != null) {
            TeamRuntime team = state.getTeamId2TeamMap().get(teamId);
            if (team != null) {
                TeamMemberRuntime member = team.findMember(ask.getRoleId());
                if (member != null) {
                    member.setOnline(false);
                    // 若队长掉线，自动将队长移交给另一名在线队员
                    if (team.getLeaderRoleId() == ask.getRoleId()) {
                        for (TeamMemberRuntime candidate : team.getMembers()) {
                            if (candidate.isOnline() && candidate.getRoleId() != ask.getRoleId()) {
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

    public game.rpc.proto.CenterPlayerUpdateAnswer handlePlayerUpdate(
            TeamActor actor,
            CenterPlayerUpdateAsk ask,
            boolean spawning
    ) {
        ensureState(actor, spawning);
        TeamActorState state = actor.getState();
        Long teamId = state.getRoleId2TeamIdMap().get(ask.getRoleId());
        if (teamId != null) {
            TeamRuntime team = state.getTeamId2TeamMap().get(teamId);
            if (team != null) {
                TeamMemberRuntime member = team.findMember(ask.getRoleId());
                if (member != null) {
                    member.setLevel(ask.getLevel());
                    member.setPower(ask.getPower());
                    member.setMapId(ask.getMapId());
                    member.setLineId(ask.getLineId());
                    broadcastTeamUpdate(team, "");
                }
            }
        }
        return game.rpc.proto.CenterPlayerUpdateAnswer.newBuilder().setOk(true).build();
    }

    public CenterTeamLeaderLocAnswer handleQueryTeamLeaderLocation(
            TeamActor actor,
            CenterTeamLeaderLocAsk ask,
            boolean spawning
    ) {
        ensureState(actor, spawning);
        TeamActorState state = actor.getState();
        Long teamId = ask.getTeamId() > 0L ? ask.getTeamId() : state.getRoleId2TeamIdMap().get(ask.getRoleId());
        if (teamId == null || teamId <= 0L) {
            return CenterTeamLeaderLocAnswer.newBuilder().setHasLeader(false).build();
        }
        TeamRuntime team = state.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamLeaderLocAnswer.newBuilder().setHasLeader(false).build();
        }
        TeamMemberRuntime leader = team.findMember(team.getLeaderRoleId());
        if (leader == null || leader.getRoleId() == ask.getRoleId()) {
            return CenterTeamLeaderLocAnswer.newBuilder().setHasLeader(false).build();
        }
        return CenterTeamLeaderLocAnswer.newBuilder()
                .setHasLeader(true)
                .setLeaderRoleId(leader.getRoleId())
                .setLeaderSectorId(leader.getSectorId())
                .setMapId(leader.getMapId())
                .setLineId(leader.getLineId())
                .setOnline(leader.isOnline())
                .build();
    }

    private CenterTeamActionAnswer handleList(TeamActorState state, CenterTeamActionAsk ask) {
        CenterTeamActionAnswer.Builder builder = CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk);
        int filterGoal = ask.getGoalMapId();
        for (TeamRuntime team : state.getTeamId2TeamMap().values()) {
            if (filterGoal == 0 || team.getGoalMapId() == filterGoal) {
                builder.addTeams(team.toProto());
            }
        }
        return builder.build();
    }

    private CenterTeamActionAnswer handleGetMine(TeamActorState state, long roleId) {
        Long teamId = state.getRoleId2TeamIdMap().get(roleId);
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        TeamRuntime team = state.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).setTeam(team.toProto()).build();
    }

    private CenterTeamActionAnswer handleCreate(TeamActorState state, CenterTeamActionAsk ask) {
        if (state.getRoleId2TeamIdMap().containsKey(ask.getRoleId())) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamAlreadyIn).build();
        }
        long teamId = idService.newTeamId();
        String rawName = ask.getTeamName() != null ? ask.getTeamName().trim() : "";
        String teamName = rawName.isEmpty()
                ? (ask.getNickname() + "的远征队")
                : LegendTextUtil.filterSensitiveWords(rawName);
        int goalMapId = ask.getGoalMapId() > 0 ? ask.getGoalMapId() : 3;
        int maxMembers = PlayerConfigModule.getTeamMaxMembers();

        TeamRuntime team = new TeamRuntime(teamId, teamName, goalMapId, maxMembers, ask.getRoleId());
        team.getMembers().add(new TeamMemberRuntime(
                ask.getRoleId(),
                ask.getSectorId(),
                ask.getNickname(),
                ask.getHeroId(),
                ask.getLevel(),
                ask.getPower(),
                ask.getMapId(),
                ask.getLineId(),
                true
        ));
        state.getTeamId2TeamMap().put(teamId, team);
        state.getRoleId2TeamIdMap().put(ask.getRoleId(), teamId);

        notifyGamePlayerTeamId(ask.getRoleId(), ask.getSectorId(), teamId);
        broadcastTeamUpdate(team, "队伍【" + teamName + "】已创建");
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).setTeam(team.toProto()).build();
    }

    private CenterTeamActionAnswer handleJoin(TeamActorState state, CenterTeamActionAsk ask) {
        if (state.getRoleId2TeamIdMap().containsKey(ask.getRoleId())) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamAlreadyIn).build();
        }
        TeamRuntime team = state.getTeamId2TeamMap().get(ask.getTeamId());
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotFound).build();
        }
        if (team.getMembers().size() >= team.getMaxMembers()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamFull).build();
        }
        team.getMembers().add(new TeamMemberRuntime(
                ask.getRoleId(),
                ask.getSectorId(),
                ask.getNickname(),
                ask.getHeroId(),
                ask.getLevel(),
                ask.getPower(),
                ask.getMapId(),
                ask.getLineId(),
                true
        ));
        state.getRoleId2TeamIdMap().put(ask.getRoleId(), team.getTeamId());

        notifyGamePlayerTeamId(ask.getRoleId(), ask.getSectorId(), team.getTeamId());
        broadcastTeamUpdate(team, "[" + ask.getSectorId() + "服]" + ask.getNickname() + " 加入了队伍");
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).setTeam(team.toProto()).build();
    }

    private CenterTeamActionAnswer handleLeave(TeamActorState state, long roleId, String reasonText) {
        Long teamId = state.getRoleId2TeamIdMap().remove(roleId);
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        TeamRuntime team = state.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
        }
        TeamMemberRuntime removed = team.findMember(roleId);
        if (removed != null) {
            team.getMembers().remove(removed);
            notifyGamePlayerTeamId(removed.getRoleId(), removed.getSectorId(), 0L);
            pushTeamRemoved(removed.getRoleId(), removed.getSectorId(), reasonText);
        }
        if (team.getMembers().isEmpty()) {
            state.getTeamId2TeamMap().remove(teamId);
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

    private CenterTeamActionAnswer handleKick(TeamActorState state, CenterTeamActionAsk ask) {
        Long teamId = state.getRoleId2TeamIdMap().get(ask.getRoleId());
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        TeamRuntime team = state.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotFound).build();
        }
        if (team.getLeaderRoleId() != ask.getRoleId()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotLeader).build();
        }
        long targetId = ask.getTargetRoleId();
        if (targetId == ask.getRoleId() || team.findMember(targetId) == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamMemberNotFound).build();
        }
        return handleLeave(state, targetId, "您已被队长移出队伍");
    }

    private CenterTeamActionAnswer handleTransferLeader(TeamActorState state, CenterTeamActionAsk ask) {
        Long teamId = state.getRoleId2TeamIdMap().get(ask.getRoleId());
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        TeamRuntime team = state.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotFound).build();
        }
        if (team.getLeaderRoleId() != ask.getRoleId()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotLeader).build();
        }
        TeamMemberRuntime newLeader = team.findMember(ask.getTargetRoleId());
        if (newLeader == null || newLeader.getRoleId() == ask.getRoleId()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamMemberNotFound).build();
        }
        team.setLeaderRoleId(newLeader.getRoleId());
        broadcastTeamUpdate(team, "队长已转让给【" + newLeader.getNickname() + "】！");
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).setTeam(team.toProto()).build();
    }

    private CenterTeamActionAnswer handleInvite(TeamActorState state, CenterTeamActionAsk ask) {
        Long teamId = state.getRoleId2TeamIdMap().get(ask.getRoleId());
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotIn).build();
        }
        TeamRuntime team = state.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamNotFound).build();
        }
        if (team.getMembers().size() >= team.getMaxMembers()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamFull).build();
        }
        CenterOnlinePlayer target = centerPlayerService.getOnline(ask.getTargetRoleId());
        if (target == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamTargetOffline).build();
        }
        if (state.getRoleId2TeamIdMap().containsKey(target.roleId())) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.TeamAlreadyIn).build();
        }
        TeamInvitePush invitePush = TeamInvitePush.newBuilder()
                .setTeamId(team.getTeamId())
                .setTeamName(team.getTeamName())
                .setInviterRoleId(ask.getRoleId())
                .setInviterSectorId(ask.getSectorId())
                .setInviterName(ask.getNickname())
                .build();
        pushToGamePlayer(target.roleId(), target.sectorId(), MsgId.MsgTeamInvitePush, invitePush.toByteString());
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    private CenterTeamActionAnswer handleRespondInvite(TeamActorState state, CenterTeamActionAsk ask) {
        if (!ask.getAccept()) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).build();
        }
        return handleJoin(state, ask);
    }

    private CenterTeamActionAnswer handleTeamChat(TeamActorState state, CenterTeamActionAsk ask) {
        Long teamId = state.getRoleId2TeamIdMap().get(ask.getRoleId());
        if (teamId == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ChatNotInTeam).build();
        }
        TeamRuntime team = state.getTeamId2TeamMap().get(teamId);
        if (team == null) {
            return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ChatNotInTeam).build();
        }
        ChatMessage msg = ChatMessage.newBuilder()
                .setMessageId(idService.newChatId())
                .setChannel(ChatChannel.ChatTeam)
                .setSenderId(ask.getRoleId())
                .setSenderSectorId(ask.getSectorId())
                .setSenderName(ask.getNickname())
                .setSenderHeroId(ask.getHeroId())
                .setSenderTitleId(ask.getSenderTitleId())
                .setContent(LegendTextUtil.filterSensitiveWords(ask.getChatContent()))
                .setSentAtMillis(GameClock.nowMillis())
                .build();
        ChatMessagePush push = ChatMessagePush.newBuilder().setMessage(msg).build();
        for (TeamMemberRuntime member : team.getMembers()) {
            if (member.isOnline()) {
                pushToGamePlayer(member.getRoleId(), member.getSectorId(), MsgId.MsgChatMessagePush, push.toByteString());
            }
        }
        return CenterTeamActionAnswer.newBuilder().setCode(ErrorCode.ErrOk).setChatMsg(msg).build();
    }

    private void broadcastTeamUpdate(TeamRuntime team, String reason) {
        TeamUpdatePush push = TeamUpdatePush.newBuilder()
                .setInTeam(true)
                .setTeam(team.toProto())
                .setReason(reason != null ? reason : "")
                .build();
        for (TeamMemberRuntime member : team.getMembers()) {
            if (member.isOnline()) {
                pushToGamePlayer(member.getRoleId(), member.getSectorId(), MsgId.MsgTeamUpdatePush, push.toByteString());
            }
        }
    }

    private void pushTeamRemoved(long roleId, int sectorId, String reason) {
        TeamUpdatePush push = TeamUpdatePush.newBuilder()
                .setInTeam(false)
                .setReason(reason != null ? reason : "")
                .build();
        pushToGamePlayer(roleId, sectorId, MsgId.MsgTeamUpdatePush, push.toByteString());
    }

    private void notifyGamePlayerTeamId(long roleId, int sectorId, long teamId) {
        GameTeamOrMatchNotifyAsk notify = GameTeamOrMatchNotifyAsk.newBuilder()
                .setRoleId(roleId)
                .setNotifyType(1)
                .setTeamId(teamId)
                .build();
        Cluster.postGame(new NodeId(sectorId), stub -> stub.notifyTeamOrMatch(notify));
    }

    private void pushToGamePlayer(long roleId, int sectorId, MsgId msgId, com.google.protobuf.ByteString body) {
        GamePushPlayerAsk pushAsk = GamePushPlayerAsk.newBuilder()
                .setRoleId(roleId)
                .setMsgId(msgId)
                .setBody(body)
                .build();
        Cluster.postGame(new NodeId(sectorId), stub -> stub.pushToPlayer(pushAsk));
    }

    private static void ensureState(TeamActor actor, boolean spawning) {
        if (spawning || actor.getState() == null) {
            actor.setState(new TeamActorState());
        }
    }
}
