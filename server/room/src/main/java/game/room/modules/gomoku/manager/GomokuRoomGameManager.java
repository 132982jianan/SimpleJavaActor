package game.room.modules.gomoku.manager;

import com.google.protobuf.Message;
import game.common.db.DbGomokuReplay;
import game.common.db.model.GomokuRecordedAction;
import game.common.db.model.GomokuReplayParticipant;
import game.common.modules.chat.config.ChatConfigModule;
import game.common.modules.gomoku.GomokuReplayArchiveService;
import game.common.modules.gomoku.config.GomokuConfigModule;
import game.common.modules.id.IdService;
import game.common.nacos.NodeId;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.proto.ChatChannel;
import game.proto.ChatHistoryResp;
import game.proto.ChatMessage;
import game.proto.ChatMessagePush;
import game.proto.ChatSendReq;
import game.proto.ChatSendResp;
import game.proto.ErrorCode;
import game.proto.GomokuDrawOfferPush;
import game.proto.GomokuDrawOfferResp;
import game.proto.GomokuDrawRespondReq;
import game.proto.GomokuDrawRespondResp;
import game.proto.GomokuDrawResultPush;
import game.proto.GomokuGameOverPush;
import game.proto.GomokuGameOverReason;
import game.proto.GomokuMovePush;
import game.proto.GomokuMoveRecord;
import game.proto.GomokuMoveReq;
import game.proto.GomokuMoveResp;
import game.proto.GomokuPieceColor;
import game.proto.GomokuPlayerStatusPush;
import game.proto.GomokuReplayActionKind;
import game.proto.GomokuResignResp;
import game.proto.GomokuRoomPlayerInfo;
import game.proto.GomokuRoomSnapshotPush;
import game.proto.GomokuSettleDetail;
import game.room.modules.gomoku.actor.GomokuRoomActor;
import game.room.modules.gomoku.actor.GomokuRoomActorState;
import game.room.modules.gomoku.model.GomokuRoomPlayerState;
import game.rpc.proto.CenterGomokuRoomFinishedAsk;
import game.rpc.proto.GameGomokuSettleAnswer;
import game.rpc.proto.GameGomokuSettleAsk;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.GomokuRoomCreateAnswer;
import game.rpc.proto.GomokuRoomCreateAsk;
import game.rpc.proto.GomokuRoomPlayerInit;
import game.rpc.proto.GomokuRoomPlayerOfflineAnswer;
import game.rpc.proto.GomokuRoomPlayerOfflineAsk;
import game.rpc.proto.GomokuRoomPlayerReconnectAnswer;
import game.rpc.proto.GomokuRoomPlayerReconnectAsk;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：五子棋对局规则、断线重连快照恢复、房间聊天与终局棋谱归档/双方结算管理器。
 */
public final class GomokuRoomGameManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(GomokuRoomGameManager.class);

    // 终局时将完整五子棋动作棋谱归档至 MongoDB 供 72 小时内回放
    private GomokuReplayArchiveService gomokuReplayArchiveService;
    // 建房时分配唯一棋谱 ID，房内聊天时生成聊天消息 ID
    private IdService idService;

    @Override
    public void onInit() {
        gomokuReplayArchiveService = GomokuReplayArchiveService.getIns();
        idService = IdService.getIns();
    }

    /*
     功能：初始化新建五子棋对局房间并向双方下发首帧全量棋盘快照。
     */
    public GomokuRoomCreateAnswer handleCreate(GomokuRoomActor actor, GomokuRoomCreateAsk req) {
        if (req.getPlayersList().size() != 2) {
            actor.close();
            return GomokuRoomCreateAnswer.newBuilder().setOk(false).setMessage("房间必须恰好包含 2 名玩家").build();
        }

        GomokuRoomActorState state = new GomokuRoomActorState(
                actor.getActorId().roomId(),
                idService.newGomokuReplayId()
        );
        for (GomokuRoomPlayerInit initPlayer : req.getPlayersList()) {
            GomokuPieceColor parsedColor = GomokuPieceColor.forNumber(initPlayer.getColor());
            GomokuPieceColor color = parsedColor != null ? parsedColor : GomokuPieceColor.GomokuPieceBlack;
            GomokuRoomPlayerState roomPlayerState = new GomokuRoomPlayerState(
                    initPlayer.getBrief(),
                    new NodeId(initPlayer.getGameNodeId()),
                    color,
                    true
            );
            state.getPlayerId2RoomPlayerStateMap().put(roomPlayerState.getPlayerId(), roomPlayerState);
        }
        actor.setState(state);

        GomokuRoomSnapshotPush roomSnapshot = buildSnapshot(state);
        logger.info("GomokuRoomActor 创建完成: roomId={}, players={}",
                state.getRoomId(), state.getPlayerId2RoomPlayerStateMap().keySet());
        // 首帧快照随 CreateAnswer 返回给 Center，由 Center -> Game 单因果链顺序下发，杜绝 Room/Center 双源竞态乱序
        return GomokuRoomCreateAnswer.newBuilder()
                .setOk(true)
                .setInitialSnapshot(roomSnapshot)
                .build();
    }

    /*
     功能：处理五子棋房间内玩家重连，刷新新 Game 节点并推送全量快照与对手在线状态。
     */
    public GomokuRoomPlayerReconnectAnswer handleReconnect(GomokuRoomActor actor, GomokuRoomPlayerReconnectAsk req) {
        if (!actor.hasState() || actor.getState().isFinished()) {
            return GomokuRoomPlayerReconnectAnswer.newBuilder()
                    .setOk(false)
                    .setCode(ErrorCode.GomokuRoomNotFound)
                    .build();
        }
        GomokuRoomActorState state = actor.getState();
        GomokuRoomPlayerState player = state.getPlayerId2RoomPlayerStateMap().get(req.getPlayerId());
        if (player == null) {
            return GomokuRoomPlayerReconnectAnswer.newBuilder()
                    .setOk(false)
                    .setCode(ErrorCode.GomokuRoomNotFound)
                    .build();
        }

        player.setGameNodeId(new NodeId(req.getNewGameNodeId()));
        player.setBrief(req.getLatestBrief());
        player.setOnline(true);

        GomokuRoomPlayerState opponent = state.opponentOf(req.getPlayerId());
        if (opponent != null && opponent.isOnline()) {
            postGamePushToPlayer(
                    opponent,
                    GomokuPlayerStatusPush.newBuilder()
                            .setRoomId(state.getRoomId())
                            .setPlayerId(req.getPlayerId())
                            .setOnline(true)
                            .build()
            );
        }

        // 重连快照随 ReconnectAnswer 返回给 Game，由 PlayerActor 在发送登录完成帧后同线程严格顺序下发
        GomokuRoomSnapshotPush snapshot = buildSnapshot(state);
        logger.info("玩家重连恢复五子棋房间成功: roomId={}, playerId={}, newGame={}",
                state.getRoomId(), req.getPlayerId(), req.getNewGameNodeId());
        return GomokuRoomPlayerReconnectAnswer.newBuilder()
                .setOk(true)
                .setCode(ErrorCode.ErrOk)
                .setSnapshot(snapshot)
                .build();
    }

    /*
     功能：处理五子棋房间内玩家离线（不判负、保留纯内存房间并通知对手状态）。
     */
    public GomokuRoomPlayerOfflineAnswer handleOffline(GomokuRoomActor actor, GomokuRoomPlayerOfflineAsk req) {
        if (!actor.hasState() || actor.getState().isFinished()) {
            return GomokuRoomPlayerOfflineAnswer.newBuilder()
                    .setOk(false)
                    .setCode(ErrorCode.GomokuRoomNotFound)
                    .build();
        }
        GomokuRoomActorState state = actor.getState();
        GomokuRoomPlayerState player = state.getPlayerId2RoomPlayerStateMap().get(req.getPlayerId());
        if (player == null) {
            return GomokuRoomPlayerOfflineAnswer.newBuilder()
                    .setOk(false)
                    .setCode(ErrorCode.GomokuRoomNotFound)
                    .build();
        }

        player.setOnline(false);
        GomokuRoomPlayerState opponent = state.opponentOf(req.getPlayerId());
        if (opponent != null && opponent.isOnline()) {
            postGamePushToPlayer(
                    opponent,
                    GomokuPlayerStatusPush.newBuilder()
                            .setRoomId(state.getRoomId())
                            .setPlayerId(req.getPlayerId())
                            .setOnline(false)
                            .build()
            );
        }
        logger.info("五子棋房间内玩家离线（不判负、保留纯内存房间）: roomId={}, playerId={}",
                state.getRoomId(), req.getPlayerId());
        return GomokuRoomPlayerOfflineAnswer.newBuilder().setOk(true).setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：校验轮次和落子位置，更新棋盘、记录棋谱动作并检查五连或满盘终局。
     */
    public GomokuMoveResp handleGomokuMove(GomokuRoomActor actor, long playerId, GomokuMoveReq request) {
        GomokuRoomActorState state = actor.getState();
        if (state.isFinished()) {
            return GomokuMoveResp.newBuilder().setCode(ErrorCode.GomokuAlreadyFinished).build();
        }
        GomokuRoomPlayerState player = state.getPlayerId2RoomPlayerStateMap().get(playerId);
        if (player == null) {
            return GomokuMoveResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build();
        }
        if (player.getColor() != state.getCurrentTurn()) {
            return GomokuMoveResp.newBuilder().setCode(ErrorCode.GomokuNotYourTurn).build();
        }
        if (!state.getBoard().isInBounds(request.getX(), request.getY())) {
            return GomokuMoveResp.newBuilder().setCode(ErrorCode.GomokuOutOfBounds).build();
        }
        if (!state.getBoard().isEmpty(request.getX(), request.getY())) {
            return GomokuMoveResp.newBuilder().setCode(ErrorCode.GomokuCellOccupied).build();
        }

        long now = GameClock.nowMillis();
        GomokuMoveRecord moveRecord = state.getBoard().place(
                request.getX(),
                request.getY(),
                player.getColor(),
                playerId,
                now
        );
        state.setPendingDrawOfferBy(null);
        state.getReplayActions().add(new GomokuRecordedAction(
                GomokuReplayActionKind.GomokuReplayMove.getNumber(),
                player.getColor().getNumber(),
                request.getX(),
                request.getY()
        ));

        boolean won = state.getBoard().checkWinAt(request.getX(), request.getY(), player.getColor());
        boolean full = !won && state.getBoard().isFull();
        GomokuPieceColor nextTurn;
        if (won || full) {
            nextTurn = GomokuPieceColor.GomokuPieceNone;
        } else if (state.getCurrentTurn() == GomokuPieceColor.GomokuPieceBlack) {
            nextTurn = GomokuPieceColor.GomokuPieceWhite;
        } else {
            nextTurn = GomokuPieceColor.GomokuPieceBlack;
        }
        state.setCurrentTurn(nextTurn);

        GomokuMovePush movePush = GomokuMovePush.newBuilder()
                .setRoomId(state.getRoomId())
                .setMove(moveRecord)
                .setNextTurn(nextTurn)
                .build();
        for (GomokuRoomPlayerState roomPlayer : state.getPlayerId2RoomPlayerStateMap().values()) {
            if (roomPlayer.isOnline()) {
                postGamePushToPlayer(roomPlayer, movePush);
            }
        }

        if (won) {
            finishGame(actor, player, GomokuGameOverReason.GomokuGameOverFiveInRow);
        } else if (full) {
            finishGame(actor, null, GomokuGameOverReason.GomokuGameOverBoardFull);
        }

        return GomokuMoveResp.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：处理认输并按对手获胜结算对局。
     */
    public GomokuResignResp handleGomokuResign(GomokuRoomActor actor, long playerId) {
        GomokuRoomActorState state = actor.getState();
        if (state.isFinished()) {
            return GomokuResignResp.newBuilder().setCode(ErrorCode.GomokuAlreadyFinished).build();
        }
        GomokuRoomPlayerState resigningPlayer = state.getPlayerId2RoomPlayerStateMap().get(playerId);
        if (resigningPlayer == null) {
            return GomokuResignResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build();
        }
        state.getReplayActions().add(new GomokuRecordedAction(
                GomokuReplayActionKind.GomokuReplayResign.getNumber(),
                resigningPlayer.getColor().getNumber()
        ));
        GomokuRoomPlayerState winner = state.opponentOf(playerId);
        finishGame(actor, winner, GomokuGameOverReason.GomokuGameOverResign);
        return GomokuResignResp.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：记录求和方并通知对手处理求和。
     */
    public GomokuDrawOfferResp handleGomokuDrawOffer(GomokuRoomActorState state, long playerId) {
        if (state.isFinished()) {
            return GomokuDrawOfferResp.newBuilder().setCode(ErrorCode.GomokuAlreadyFinished).build();
        }
        GomokuRoomPlayerState player = state.getPlayerId2RoomPlayerStateMap().get(playerId);
        if (player == null) {
            return GomokuDrawOfferResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build();
        }
        if (state.getPendingDrawOfferBy() != null) {
            return GomokuDrawOfferResp.newBuilder().setCode(ErrorCode.GomokuDrawAlreadyPending).build();
        }

        state.getReplayActions().add(new GomokuRecordedAction(
                GomokuReplayActionKind.GomokuReplayOfferDraw.getNumber(),
                player.getColor().getNumber()
        ));
        state.setPendingDrawOfferBy(playerId);
        GomokuRoomPlayerState opponent = state.opponentOf(playerId);
        if (opponent != null && opponent.isOnline()) {
            postGamePushToPlayer(
                    opponent,
                    GomokuDrawOfferPush.newBuilder()
                            .setRoomId(state.getRoomId())
                            .setFromPlayerId(playerId)
                            .setFromNickname(player.getBrief().getNickname())
                            .build()
            );
        }
        return GomokuDrawOfferResp.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：处理对手的求和答复，同意时按和棋结算。
     */
    public GomokuDrawRespondResp handleGomokuDrawRespond(
            GomokuRoomActor actor,
            long playerId,
            GomokuDrawRespondReq request
    ) {
        GomokuRoomActorState state = actor.getState();
        if (state.isFinished()) {
            return GomokuDrawRespondResp.newBuilder().setCode(ErrorCode.GomokuAlreadyFinished).build();
        }
        GomokuRoomPlayerState respondingPlayer = state.getPlayerId2RoomPlayerStateMap().get(playerId);
        if (respondingPlayer == null) {
            return GomokuDrawRespondResp.newBuilder().setCode(ErrorCode.GomokuRoomNotFound).build();
        }
        Long pendingDrawOfferPlayerId = state.getPendingDrawOfferBy();
        if (pendingDrawOfferPlayerId == null || pendingDrawOfferPlayerId == playerId) {
            return GomokuDrawRespondResp.newBuilder().setCode(ErrorCode.GomokuDrawNoPending).build();
        }

        state.setPendingDrawOfferBy(null);
        GomokuReplayActionKind drawAction = request.getAccept()
                ? GomokuReplayActionKind.GomokuReplayAcceptDraw
                : GomokuReplayActionKind.GomokuReplayRejectDraw;
        state.getReplayActions().add(new GomokuRecordedAction(
                drawAction.getNumber(),
                respondingPlayer.getColor().getNumber()
        ));
        GomokuDrawResultPush resultPush = GomokuDrawResultPush.newBuilder()
                .setRoomId(state.getRoomId())
                .setAccepted(request.getAccept())
                .setResponderId(playerId)
                .build();
        for (GomokuRoomPlayerState roomPlayer : state.getPlayerId2RoomPlayerStateMap().values()) {
            if (roomPlayer.isOnline()) {
                postGamePushToPlayer(roomPlayer, resultPush);
            }
        }

        if (request.getAccept()) {
            finishGame(actor, null, GomokuGameOverReason.GomokuGameOverDrawAgree);
        }
        return GomokuDrawRespondResp.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：校验房间成员和消息内容，保存五子棋房间聊天并推送双方。
     */
    public ChatSendResp handleGomokuRoomChatSend(GomokuRoomActorState state, long playerId, ChatSendReq request) {
        GomokuRoomPlayerState player = state.getPlayerId2RoomPlayerStateMap().get(playerId);
        if (player == null) {
            return ChatSendResp.newBuilder().setCode(ErrorCode.ChatNotInRoom).build();
        }
        String content = request.getContent().trim();
        if (content.isEmpty()) {
            return ChatSendResp.newBuilder().setCode(ErrorCode.ChatEmptyContent).build();
        }
        if (content.length() > ChatConfigModule.getChatMaxContentLen()) {
            return ChatSendResp.newBuilder().setCode(ErrorCode.ChatTooLong).build();
        }

        ChatMessage chatMsg = ChatMessage.newBuilder()
                .setMsgUid(idService.newChatId())
                .setChannel(ChatChannel.ChatRoom)
                .setSenderId(playerId)
                .setSenderName(player.getBrief().getNickname())
                .setTargetId(state.getRoomId())
                .setContent(content)
                .setTimestamp(GameClock.nowMillis())
                .setSectorId(player.getBrief().getSectorId())
                .build();

        state.getRecentChats().addLast(chatMsg);
        while (state.getRecentChats().size() > ChatConfigModule.getChatHistoryLimit()) {
            state.getRecentChats().removeFirst();
        }

        ChatMessagePush push = ChatMessagePush.newBuilder().setMessage(chatMsg).build();
        for (GomokuRoomPlayerState roomPlayer : state.getPlayerId2RoomPlayerStateMap().values()) {
            if (roomPlayer.isOnline()) {
                postGamePushToPlayer(roomPlayer, push);
            }
        }
        return ChatSendResp.newBuilder().setCode(ErrorCode.ErrOk).build();
    }

    /*
     功能：返回当前五子棋房间最近的聊天记录。
     */
    public ChatHistoryResp handleGomokuRoomChatHistory(GomokuRoomActorState state) {
        return ChatHistoryResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setChannel(ChatChannel.ChatRoom)
                .setTargetId(state.getRoomId())
                .addAllMessages(state.getRecentChats())
                .build();
    }

    private void finishGame(GomokuRoomActor actor, GomokuRoomPlayerState winner, GomokuGameOverReason reason) {
        GomokuRoomActorState state = actor.getState();
        if (state.isFinished()) {
            return;
        }
        state.setFinished(true);
        state.setPendingDrawOfferBy(null);

        List<GomokuRoomPlayerState> sortedPlayers = new ArrayList<>(state.getPlayerId2RoomPlayerStateMap().values());
        sortedPlayers.sort(Comparator.comparingInt(item -> item.getColor().getNumber()));
        List<GomokuReplayParticipant> participants = new ArrayList<>(sortedPlayers.size());
        for (GomokuRoomPlayerState roomPlayer : sortedPlayers) {
            participants.add(new GomokuReplayParticipant(
                    roomPlayer.getPlayerId(),
                    roomPlayer.getBrief().getNickname(),
                    roomPlayer.getColor().getNumber()
            ));
        }

        DbGomokuReplay finishedReplay = new DbGomokuReplay(
                state.getReplayId(),
                GameClock.now(),
                participants,
                state.getBoard().getBoardSize(),
                state.getBoard().getTotalSteps(),
                winner != null ? winner.getColor().getNumber() : GomokuPieceColor.GomokuPieceNone.getNumber(),
                reason.getNumber(),
                List.copyOf(state.getReplayActions())
        );

        // 先回复当前玩家操作请求，再在 onClose 钩子内完成棋谱归档与跨节点结算回调，避免双向 call 死锁
        actor.onClose(() -> {
            try {
                archiveWithRetry(finishedReplay);
            } finally {
                settleFinishedRoom(state, winner, reason, finishedReplay);
            }
        });
        actor.close();
    }

    private void archiveWithRetry(DbGomokuReplay finishedReplay) {
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                gomokuReplayArchiveService.archiveFinishedGame(finishedReplay);
                return;
            } catch (Exception failure) {
                logger.error("五子棋终局棋谱写入失败: replayId={}, attempt={}", finishedReplay.getId(), attempt, failure);
                if (attempt < 3) {
                    try {
                        Thread.sleep(250L * attempt);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }
    }

    private void settleFinishedRoom(
            GomokuRoomActorState state,
            GomokuRoomPlayerState winner,
            GomokuGameOverReason reason,
            DbGomokuReplay finishedReplay
    ) {
        Cluster.postCenter(stub -> stub.gomokuRoomFinished(
                CenterGomokuRoomFinishedAsk.newBuilder()
                        .setRoomId(state.getRoomId())
                        .addAllPlayerIds(state.getPlayerId2RoomPlayerStateMap().keySet())
                        .build()
        ));

        GomokuPieceColor winnerColor = winner != null ? winner.getColor() : GomokuPieceColor.GomokuPieceNone;
        long winnerId = winner != null ? winner.getPlayerId() : 0L;
        List<GomokuSettleDetail> details = new ArrayList<>();

        for (GomokuRoomPlayerState roomPlayer : state.getPlayerId2RoomPlayerStateMap().values()) {
            int outcome;
            long beansDelta;
            int scoreDelta;
            if (winner == null) {
                outcome = 3;
                beansDelta = GomokuConfigModule.getDrawRefundBeans();
                scoreDelta = GomokuConfigModule.getScoreDrawDelta();
            } else if (roomPlayer.getPlayerId() == winner.getPlayerId()) {
                outcome = 1;
                beansDelta = GomokuConfigModule.getWinRewardBeans();
                scoreDelta = GomokuConfigModule.getScoreWinDelta();
            } else {
                outcome = 2;
                beansDelta = 0L;
                scoreDelta = GomokuConfigModule.getScoreLoseDelta();
            }

            long newBeans = Math.max(0L, roomPlayer.getBrief().getBeans() + beansDelta);
            int newScore = Math.max(0, roomPlayer.getBrief().getScore() + scoreDelta);

            GameGomokuSettleAnswer settleResp = Cluster.callGame(
                    roomPlayer.getGameNodeId(),
                    stub -> stub.notifyGomokuGameSettle(GameGomokuSettleAsk.newBuilder()
                            .setPlayerId(roomPlayer.getPlayerId())
                            .setRoomId(state.getRoomId())
                            .setReplayId(finishedReplay.getId())
                            .setEndedAtMillis(finishedReplay.getEndedAt().toEpochMilli())
                            .setMoveCount(finishedReplay.getMoveCount())
                            .setOutcome(outcome)
                            .setBeansDelta(beansDelta)
                            .setScoreDelta(scoreDelta)
                            .setWinnerColor(winnerColor)
                            .setWinnerPlayerId(winnerId)
                            .setReason(reason)
                            .build())
            );
            if (settleResp != null && settleResp.getOk()) {
                newBeans = settleResp.getNewBeans();
                newScore = settleResp.getNewScore();
            }

            details.add(GomokuSettleDetail.newBuilder()
                    .setPlayerId(roomPlayer.getPlayerId())
                    .setNickname(roomPlayer.getBrief().getNickname())
                    .setColor(roomPlayer.getColor())
                    .setBeansDelta(beansDelta)
                    .setNewBeans(newBeans)
                    .setScoreDelta(scoreDelta)
                    .setNewScore(newScore)
                    .build());
        }

        GomokuGameOverPush gameOverPush = GomokuGameOverPush.newBuilder()
                .setRoomId(state.getRoomId())
                .setWinnerColor(winnerColor)
                .setWinnerPlayerId(winnerId)
                .setReason(reason)
                .addAllDetails(details)
                .build();
        for (GomokuRoomPlayerState roomPlayer : state.getPlayerId2RoomPlayerStateMap().values()) {
            if (roomPlayer.isOnline()) {
                postGamePushToPlayer(roomPlayer, gameOverPush);
            }
        }
        logger.info("五子棋对局终局结算完成: roomId={}, winner={}, reason={}", state.getRoomId(), winnerId, reason);
    }

    private GomokuRoomSnapshotPush buildSnapshot(GomokuRoomActorState state) {
        List<GomokuRoomPlayerInfo> playerInfos = new ArrayList<>();
        for (GomokuRoomPlayerState roomPlayer : state.getPlayerId2RoomPlayerStateMap().values()) {
            playerInfos.add(roomPlayer.toProto());
        }
        GomokuRoomSnapshotPush.Builder snapshotBuilder = GomokuRoomSnapshotPush.newBuilder()
                .setRoomId(state.getRoomId())
                .addAllPlayers(playerInfos)
                .addAllBoard(state.getBoard().toBoardList())
                .setCurrentTurn(state.getCurrentTurn())
                .setTotalSteps(state.getBoard().getTotalSteps())
                .setFinished(state.isFinished())
                .setPendingDrawOfferBy(state.getPendingDrawOfferBy() != null ? state.getPendingDrawOfferBy() : 0L)
                .addAllRecentChats(state.getRecentChats());
        GomokuMoveRecord lastMoveRecord = state.getBoard().getLastMove();
        if (lastMoveRecord != null) {
            snapshotBuilder.setLastMove(lastMoveRecord);
        }
        return snapshotBuilder.build();
    }

    private void postGamePushToPlayer(GomokuRoomPlayerState player, Message message) {
        Cluster.postGame(player.getGameNodeId(), stub -> stub.pushToPlayer(
                GamePushPlayerAsk.newBuilder()
                        .setPlayerId(player.getPlayerId())
                        .setMsgId(ClientMsgProtocol.resolveOutboundMsgId(message))
                        .setBody(message.toByteString())
                        .build()
        ));
    }
}
