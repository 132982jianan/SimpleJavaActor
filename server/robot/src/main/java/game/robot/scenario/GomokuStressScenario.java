package game.robot.scenario;

import game.common.concurrent.VirtualExecutors;
import game.proto.AccountFailPush;
import game.proto.AccountLoginReq;
import game.proto.AccountLoginResp;
import game.proto.ChatChannel;
import game.proto.ChatSendReq;
import game.proto.ClientMsg;
import game.proto.ErrorCode;
import game.proto.GomokuGameOverPush;
import game.proto.GomokuMatchStartReq;
import game.proto.GomokuMatchStartResp;
import game.proto.GomokuMatchSuccessPush;
import game.proto.GomokuMovePush;
import game.proto.GomokuMoveRecord;
import game.proto.GomokuMoveReq;
import game.proto.GomokuMoveResp;
import game.proto.GomokuPieceColor;
import game.proto.GomokuRoomPlayerInfo;
import game.proto.GomokuRoomSnapshotPush;
import game.proto.LoginType;
import game.proto.MsgId;
import game.proto.PlayerLoginFinishPush;
import game.proto.PlayerLoginReq;
import game.proto.PlayerLoginResp;
import game.robot.client.RobotSessionState;
import game.robot.client.RobotWsClient;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：基于 Java 21 虚拟线程的五子棋全链路压测场景编排器（登录 -> 匹配 -> 对弈 -> 房内聊天 -> 断线重连）。
 */
public final class GomokuStressScenario {
    private static final Logger logger = LoggerFactory.getLogger(GomokuStressScenario.class);

    private final String portalUrl;
    private final int robotCount;
    private final int durationSeconds;
    private final int rampUpSeconds;
    private final String prefix;
    private final boolean enableReconnect;
    private final StressMetricsReporter metrics = new StressMetricsReporter();

    public GomokuStressScenario(
            String portalUrl,
            int robotCount,
            int durationSeconds,
            int rampUpSeconds,
            String prefix,
            boolean enableReconnect
    ) {
        this.portalUrl = portalUrl;
        this.robotCount = Math.max(2, robotCount);
        this.durationSeconds = Math.max(5, durationSeconds);
        this.rampUpSeconds = Math.max(0, rampUpSeconds);
        this.prefix = prefix;
        this.enableReconnect = enableReconnect;
    }

    /*
     功能：启动所有压测机器人虚拟线程并按周期打印实时报表，达到压测时长后统一收口退出。
     */
    public void run() {
        EventLoopGroup eventLoopGroup = new NioEventLoopGroup(Math.max(2, Runtime.getRuntime().availableProcessors()));
        AtomicBoolean running = new AtomicBoolean(true);
        long deadlineMillis = System.currentTimeMillis() + durationSeconds * 1000L;
        ScheduledFuture<?> reportFuture = VirtualExecutors.scheduleAtFixedRate(
                () -> logger.info("{}", metrics.formatSummary("PROGRESS")),
                5L,
                5L,
                TimeUnit.SECONDS
        );

        List<Thread> workers = new ArrayList<>(robotCount);
        long intervalMs = (rampUpSeconds > 0 && robotCount > 1)
                ? (rampUpSeconds * 1000L) / robotCount
                : 0L;

        try {
            for (int i = 1; i <= robotCount; i++) {
                int index = i;
                String loginName = prefix + "_" + index;
                Thread worker = Thread.ofVirtual().name("robot-" + index).start(() -> {
                    if (intervalMs > 0L) {
                        sleepQuietly(intervalMs * (index - 1));
                    }
                    runSingleRobot(eventLoopGroup, loginName, running, deadlineMillis);
                });
                workers.add(worker);
            }

            long remaining = deadlineMillis - System.currentTimeMillis();
            if (remaining > 0L) {
                sleepQuietly(remaining);
            }
            running.set(false);
            for (Thread worker : workers) {
                try {
                    worker.join(3_000L);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                }
            }
        } finally {
            running.set(false);
            reportFuture.cancel(false);
            eventLoopGroup.shutdownGracefully(0, 2, TimeUnit.SECONDS).syncUninterruptibly();
            logger.info("{}", metrics.formatSummary("FINAL"));
        }
    }

    private void runSingleRobot(
            EventLoopGroup eventLoopGroup,
            String loginName,
            AtomicBoolean running,
            long deadlineMillis
    ) {
        RobotSessionState state = new RobotSessionState(loginName);
        AtomicLong loginStartMillis = new AtomicLong(System.currentTimeMillis());
        AtomicLong lastMoveSentMillis = new AtomicLong(0L);
        AtomicBoolean disconnectedReported = new AtomicBoolean(false);
        AtomicBoolean reconnectTested = new AtomicBoolean(false);
        CompletableFuture<Void> readyFuture = new CompletableFuture<>();

        RobotWsClient[] clientHolder = new RobotWsClient[1];
        RobotWsClient client = new RobotWsClient(
                eventLoopGroup,
                msg -> handleServerMessage(clientHolder[0], state, msg, loginStartMillis, lastMoveSentMillis, readyFuture),
                cause -> {
                    if (disconnectedReported.compareAndSet(false, true)) {
                        metrics.onDisconnected(state.isLoggedIn(), state.isInRoom());
                    }
                }
        );
        clientHolder[0] = client;

        try {
            String wsUrl = RobotWsClient.fetchGameWsUrl(portalUrl);
            loginStartMillis.set(System.currentTimeMillis());
            client.connect(wsUrl, 10_000L);
            metrics.onConnected();

            client.sendProto(
                    MsgId.MsgAccountLoginReq,
                    AccountLoginReq.newBuilder()
                            .setLoginType(LoginType.LoginDebug)
                            .setLoginName(loginName)
                            .build()
            );
            readyFuture.get(15, TimeUnit.SECONDS);

            if (!state.isInRoom()) {
                client.sendProto(MsgId.MsgGomokuMatchStartReq, GomokuMatchStartReq.getDefaultInstance());
            }

            while (running.get() && System.currentTimeMillis() < deadlineMillis && client.isConnected()) {
                if (state.isInRoom()
                        && state.getMyColor() != GomokuPieceColor.GomokuPieceNone
                        && state.getCurrentTurn() == state.getMyColor()
                        && state.tryMarkMoveInFlight()) {
                    int[] nextMove = state.pickEmptyCell();
                    if (nextMove != null) {
                        lastMoveSentMillis.set(System.currentTimeMillis());
                        client.sendProto(
                                MsgId.MsgGomokuMoveReq,
                                GomokuMoveReq.newBuilder().setX(nextMove[0]).setY(nextMove[1]).build()
                        );
                        metrics.onMoveSent();

                        if (ThreadLocalRandom.current().nextInt(10) == 0) {
                            client.sendProto(
                                    MsgId.MsgChatSendReq,
                                    ChatSendReq.newBuilder()
                                            .setChannel(ChatChannel.ChatRoom)
                                            .setContent("好棋! (" + nextMove[0] + "," + nextMove[1] + ")")
                                            .build()
                            );
                            metrics.onChatSent();
                        }

                        if (enableReconnect && reconnectTested.compareAndSet(false, true)) {
                            sleepQuietly(150L);
                            client.close();
                            sleepQuietly(300L);
                            if (running.get() && System.currentTimeMillis() < deadlineMillis) {
                                CompletableFuture<Void> reconnectReady = new CompletableFuture<>();
                                disconnectedReported.set(false);
                                String reconnectUrl = RobotWsClient.fetchGameWsUrl(portalUrl);
                                RobotWsClient newClient = new RobotWsClient(
                                        eventLoopGroup,
                                        msg -> handleServerMessage(
                                                clientHolder[0],
                                                state,
                                                msg,
                                                loginStartMillis,
                                                lastMoveSentMillis,
                                                reconnectReady
                                        ),
                                        cause -> {
                                            if (disconnectedReported.compareAndSet(false, true)) {
                                                metrics.onDisconnected(state.isLoggedIn(), state.isInRoom());
                                            }
                                        }
                                );
                                clientHolder[0] = newClient;
                                client = newClient;
                                client.connect(reconnectUrl, 10_000L);
                                metrics.onConnected();
                                client.sendProto(
                                        MsgId.MsgAccountLoginReq,
                                        AccountLoginReq.newBuilder()
                                                .setLoginType(LoginType.LoginDebug)
                                                .setLoginName(loginName)
                                                .build()
                                );
                                reconnectReady.get(15, TimeUnit.SECONDS);
                                metrics.onReconnectCompleted();
                            }
                        }
                    } else {
                        state.clearMoveInFlight();
                    }
                }
                sleepQuietly(80L);
            }
        } catch (Exception ex) {
            metrics.onConnectFailure();
            logger.warn("压测机器人异常退出: loginName={}, err={}", loginName, ex.getMessage());
        } finally {
            clientHolder[0].close();
        }
    }

    private void handleServerMessage(
            RobotWsClient client,
            RobotSessionState state,
            ClientMsg msg,
            AtomicLong loginStartMillis,
            AtomicLong lastMoveSentMillis,
            CompletableFuture<Void> readyFuture
    ) {
        try {
            switch (msg.getMsgId()) {
                case MsgAccountFailPush -> {
                    AccountFailPush push = AccountFailPush.parseFrom(msg.getBody());
                    metrics.recordError(push.getCode());
                    readyFuture.completeExceptionally(new IllegalStateException("账号登录失败: " + push.getCode()));
                }
                case MsgAccountLoginResp -> {
                    AccountLoginResp resp = AccountLoginResp.parseFrom(msg.getBody());
                    int sectorId = resp.hasDefaultSector() ? resp.getDefaultSector().getSectorId() : 1;
                    client.sendProto(
                            MsgId.MsgPlayerLoginReq,
                            PlayerLoginReq.newBuilder().setSectorId(sectorId).build()
                    );
                }
                case MsgPlayerLoginResp -> {
                    PlayerLoginResp resp = PlayerLoginResp.parseFrom(msg.getBody());
                    if (resp.getCode() != ErrorCode.ErrOk) {
                        metrics.recordError(resp.getCode());
                        readyFuture.completeExceptionally(new IllegalStateException("角色登录失败: " + resp.getCode()));
                        return;
                    }
                    state.setPlayerId(resp.getPlayer().getPlayerId());
                }
                case MsgPlayerLoginFinishPush -> {
                    PlayerLoginFinishPush push = PlayerLoginFinishPush.parseFrom(msg.getBody());
                    if (!state.isLoggedIn()) {
                        state.setLoggedIn(true);
                        metrics.onLoginSuccess(System.currentTimeMillis() - loginStartMillis.get());
                    }
                    state.setInRoom(push.getInRoom());
                    state.setRoomId(push.getRoomId());
                    readyFuture.complete(null);
                }
                case MsgGomokuMatchStartResp -> {
                    GomokuMatchStartResp resp = GomokuMatchStartResp.parseFrom(msg.getBody());
                    if (resp.getCode() != ErrorCode.ErrOk) {
                        metrics.recordError(resp.getCode());
                    }
                }
                case MsgGomokuMatchSuccessPush -> {
                    GomokuMatchSuccessPush push = GomokuMatchSuccessPush.parseFrom(msg.getBody());
                    if (!state.isInRoom()) {
                        state.setInRoom(true);
                        metrics.onEnterRoom();
                    }
                    boolean isNewRoom = state.getRoomId() != push.getRoomId();
                    state.setRoomId(push.getRoomId());
                    GomokuPieceColor resolvedColor = GomokuPieceColor.forNumber(push.getMyColor());
                    state.setMyColor(resolvedColor != null ? resolvedColor : GomokuPieceColor.GomokuPieceNone);
                    if (isNewRoom) {
                        state.resetBoard(15);
                    }
                    state.clearMoveInFlight();
                }
                case MsgGomokuRoomSnapshotPush -> {
                    GomokuRoomSnapshotPush push = GomokuRoomSnapshotPush.parseFrom(msg.getBody());
                    state.setInRoom(true);
                    state.setRoomId(push.getRoomId());
                    for (GomokuRoomPlayerInfo playerInfo : push.getPlayersList()) {
                        if (playerInfo.getBrief().getPlayerId() == state.getPlayerId()) {
                            state.setMyColor(playerInfo.getColor());
                            break;
                        }
                    }
                    state.setCurrentTurn(push.getCurrentTurn());
                    int boardSize = (int) Math.round(Math.sqrt(push.getBoardCount()));
                    state.resetBoard(boardSize > 0 ? boardSize : 15);
                    int size = state.getBoardSize();
                    for (int idx = 0; idx < push.getBoardCount(); idx++) {
                        int val = push.getBoard(idx);
                        if (val != 0) {
                            state.setCell(idx % size, idx / size, val);
                        }
                    }
                    state.clearMoveInFlight();
                }
                case MsgGomokuMoveResp -> {
                    GomokuMoveResp resp = GomokuMoveResp.parseFrom(msg.getBody());
                    if (resp.getCode() != ErrorCode.ErrOk) {
                        metrics.recordError(resp.getCode());
                        state.clearMoveInFlight();
                    } else {
                        long sentAt = lastMoveSentMillis.get();
                        if (sentAt > 0L) {
                            metrics.onMoveAck(System.currentTimeMillis() - sentAt);
                        }
                    }
                }
                case MsgGomokuMovePush -> {
                    GomokuMovePush push = GomokuMovePush.parseFrom(msg.getBody());
                    GomokuMoveRecord move = push.getMove();
                    state.setCell(move.getX(), move.getY(), move.getColorValue());
                    state.setCurrentTurn(push.getNextTurn());
                    state.clearMoveInFlight();
                }
                case MsgGomokuGameOverPush -> {
                    GomokuGameOverPush.parseFrom(msg.getBody());
                    if (state.isInRoom()) {
                        state.setInRoom(false);
                        metrics.onLeaveRoom();
                    }
                    state.setRoomId(0L);
                    state.setCurrentTurn(GomokuPieceColor.GomokuPieceNone);
                    state.clearMoveInFlight();
                    metrics.onGameFinished();
                    client.sendProto(MsgId.MsgGomokuMatchStartReq, GomokuMatchStartReq.getDefaultInstance());
                }
                default -> {
                    // 其他推送消息在压测中无需特殊处理
                }
            }
        } catch (Exception ex) {
            logger.warn("处理服务端消息失败: loginName={}, msgId={}", state.getLoginName(), msg.getMsgId(), ex);
        }
    }

    private static void sleepQuietly(long millis) {
        if (millis <= 0L) {
            return;
        }
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
