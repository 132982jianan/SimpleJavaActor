package game.robot.scenario;

import game.common.concurrent.VirtualExecutors;
import game.proto.AccountFailPush;
import game.proto.AccountLoginReq;
import game.proto.AccountLoginResp;
import game.proto.ChatChannel;
import game.proto.ChatSendReq;
import game.proto.ClientMsg;
import game.proto.CrossTransferPush;
import game.proto.ErrorCode;
import game.proto.LoginType;
import game.proto.MapEnterReq;
import game.proto.MapEnterResp;
import game.proto.MapEntity;
import game.proto.MapEntityChangePush;
import game.proto.MapEntityType;
import game.proto.MapMoveReq;
import game.proto.MapPoint;
import game.proto.MapUseSkillReq;
import game.proto.MapUseSkillResp;
import game.proto.MsgId;
import game.proto.PlayerLoginFinishPush;
import game.proto.PlayerLoginReq;
import game.proto.PlayerLoginResp;
import game.proto.RoleCreateReq;
import game.proto.RoleCreateResp;
import game.proto.TransferLoginReq;
import game.proto.TransferLoginResp;
import game.robot.client.PortalServerItem;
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
 功能：基于 Java 25 虚拟线程的 10 服传奇 MMO 全链路压测场景编排器（选服登录 -> 创角/进图 -> 移动打怪 -> 世界聊天 -> 断线重连）。
 */
public final class LegendMmoStressScenario {
    private static final Logger logger = LoggerFactory.getLogger(LegendMmoStressScenario.class);

    private final String portalUrl;
    private final int robotCount;
    private final int durationSeconds;
    private final int rampUpSeconds;
    private final String prefix;
    private final boolean enableReconnect;
    private final StressMetricsReporter metrics = new StressMetricsReporter();

    public LegendMmoStressScenario(
            String portalUrl,
            int robotCount,
            int durationSeconds,
            int rampUpSeconds,
            String prefix,
            boolean enableReconnect
    ) {
        this.portalUrl = portalUrl;
        this.robotCount = Math.max(1, robotCount);
        this.durationSeconds = Math.max(5, durationSeconds);
        this.rampUpSeconds = Math.max(0, rampUpSeconds);
        this.prefix = prefix;
        this.enableReconnect = enableReconnect;
    }

    /*
     功能：拉取在线区服列表，启动全部虚拟线程压测机器人并周期打印延迟与吞吐统计。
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

        List<PortalServerItem> onlineServers;
        try {
            onlineServers = RobotWsClient.fetchOnlineServers(portalUrl);
        } catch (Exception ex) {
            logger.warn("获取 Portal /servers 失败，回退至 /game 轮询: {}", ex.getMessage());
            onlineServers = List.of();
        }

        List<Thread> workers = new ArrayList<>(robotCount);
        long intervalMs = (rampUpSeconds > 0 && robotCount > 1)
                ? (rampUpSeconds * 1000L) / robotCount
                : 0L;

        try {
            List<PortalServerItem> serverPool = onlineServers;
            for (int i = 1; i <= robotCount; i++) {
                int index = i;
                String loginName = prefix + "_" + index;
                PortalServerItem assignedServer = serverPool.isEmpty()
                        ? null
                        : serverPool.get((index - 1) % serverPool.size());
                Thread worker = Thread.ofVirtual().name("mmo-robot-" + index).start(() -> {
                    if (intervalMs > 0L) {
                        sleepQuietly(intervalMs * (index - 1));
                    }
                    runSingleRobot(eventLoopGroup, loginName, index, assignedServer, running, deadlineMillis);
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
            int index,
            PortalServerItem assignedServer,
            AtomicBoolean running,
            long deadlineMillis
    ) {
        int heroId = ((index - 1) % 3) + 1;
        RobotSessionState state = new RobotSessionState(loginName, heroId);
        AtomicLong loginStartMillis = new AtomicLong(System.currentTimeMillis());
        AtomicLong lastSkillSentMillis = new AtomicLong(0L);
        AtomicBoolean disconnectedReported = new AtomicBoolean(false);
        AtomicBoolean reconnectTested = new AtomicBoolean(false);
        AtomicBoolean transferring = new AtomicBoolean(false);
        CompletableFuture<Void> readyFuture = new CompletableFuture<>();

        RobotWsClient[] clientHolder = new RobotWsClient[1];
        RobotWsClient client = new RobotWsClient(
                eventLoopGroup,
                msg -> handleServerMessage(
                        eventLoopGroup,
                        clientHolder,
                        state,
                        msg,
                        loginStartMillis,
                        lastSkillSentMillis,
                        readyFuture,
                        transferring,
                        disconnectedReported
                ),
                cause -> {
                    if (!transferring.get() && disconnectedReported.compareAndSet(false, true)) {
                        metrics.onDisconnected(state.isLoggedIn(), state.isInMap());
                    }
                }
        );
        clientHolder[0] = client;

        try {
            String wsUrl = assignedServer != null
                    ? RobotWsClient.toWsUrl(assignedServer)
                    : RobotWsClient.fetchGameWsUrl(portalUrl);
            if (assignedServer != null) {
                state.setSectorId(assignedServer.sectorId());
            }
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

            int baseSkillId = heroId == 1 ? 1001 : (heroId == 2 ? 1101 : 1201);
            int step = 0;

            while (running.get() && System.currentTimeMillis() < deadlineMillis
                    && (clientHolder[0].isConnected() || transferring.get())) {
                client = clientHolder[0];
                if (state.isInMap() && !transferring.get()) {
                    step++;
                    if (step % 2 == 1) {
                        int nx = Math.max(120, Math.min(1800, state.getX() + ThreadLocalRandom.current().nextInt(-160, 161)));
                        int ny = Math.max(120, Math.min(1800, state.getY() + ThreadLocalRandom.current().nextInt(-160, 161)));
                        client.sendProto(
                                MsgId.MsgMapMoveReq,
                                MapMoveReq.newBuilder()
                                        .setX(state.getX())
                                        .setY(state.getY())
                                        .addPath(MapPoint.newBuilder().setX(nx).setY(ny).build())
                                        .build()
                        );
                        state.setX(nx);
                        state.setY(ny);
                        metrics.onMoveSent();
                    } else if (state.getNearestMonsterEntityId() > 0 && state.tryMarkActionInFlight()) {
                        lastSkillSentMillis.set(System.currentTimeMillis());
                        client.sendProto(
                                MsgId.MsgMapUseSkillReq,
                                MapUseSkillReq.newBuilder()
                                        .setSkillId(baseSkillId)
                                        .setTargetEntityId(state.getNearestMonsterEntityId())
                                        .setX(state.getNearestMonsterX())
                                        .setY(state.getNearestMonsterY())
                                        .build()
                        );
                        metrics.onSkillSent();
                    }

                    if (step % 15 == 0) {
                        client.sendProto(
                                MsgId.MsgChatSendReq,
                                ChatSendReq.newBuilder()
                                        .setChannel(ChatChannel.ChatMap)
                                        .setContent("沙城勇士 [" + state.getSectorId() + "服] 正在巡逻!")
                                        .build()
                        );
                        metrics.onChatSent();
                    }

                    if (enableReconnect && step == 6 && reconnectTested.compareAndSet(false, true)) {
                        client.close();
                        sleepQuietly(300L);
                        if (running.get() && System.currentTimeMillis() < deadlineMillis) {
                            CompletableFuture<Void> reconnectReady = new CompletableFuture<>();
                            disconnectedReported.set(false);
                            state.setInMap(false);
                            RobotWsClient newClient = new RobotWsClient(
                                    eventLoopGroup,
                                    msg -> handleServerMessage(
                                            eventLoopGroup,
                                            clientHolder,
                                            state,
                                            msg,
                                            loginStartMillis,
                                            lastSkillSentMillis,
                                            reconnectReady,
                                            transferring,
                                            disconnectedReported
                                    ),
                                    cause -> {
                                        if (!transferring.get() && disconnectedReported.compareAndSet(false, true)) {
                                            metrics.onDisconnected(state.isLoggedIn(), state.isInMap());
                                        }
                                    }
                            );
                            clientHolder[0] = newClient;
                            client = newClient;
                            client.connect(wsUrl, 10_000L);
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
                }
                sleepQuietly(500L);
            }
        } catch (Exception ex) {
            metrics.onConnectFailure();
            logger.warn("压测机器人异常退出: loginName={}, err={}", loginName, ex.getMessage());
        } finally {
            clientHolder[0].close();
        }
    }

    private void handleServerMessage(
            EventLoopGroup eventLoopGroup,
            RobotWsClient[] clientHolder,
            RobotSessionState state,
            ClientMsg msg,
            AtomicLong loginStartMillis,
            AtomicLong lastSkillSentMillis,
            CompletableFuture<Void> readyFuture,
            AtomicBoolean transferring,
            AtomicBoolean disconnectedReported
    ) {
        RobotWsClient client = clientHolder[0];
        try {
            switch (msg.getMsgId()) {
                case MsgAccountFailPush -> {
                    AccountFailPush push = AccountFailPush.parseFrom(msg.getBody());
                    metrics.recordError(push.getCode());
                    readyFuture.completeExceptionally(new IllegalStateException("账号登录失败: " + push.getCode()));
                }
                case MsgAccountLoginResp -> {
                    AccountLoginResp resp = AccountLoginResp.parseFrom(msg.getBody());
                    state.setSectorId(resp.getSectorId());
                    if (resp.getRolesCount() > 0) {
                        long rid = resp.getRoles(0).getRoleId();
                        state.setRoleId(rid);
                        client.sendProto(MsgId.MsgPlayerLoginReq, PlayerLoginReq.newBuilder().setRoleId(rid).build());
                    } else {
                        String nick = "沙城" + state.getLoginName();
                        if (nick.length() > 12) {
                            nick = nick.substring(0, 12);
                        }
                        client.sendProto(
                                MsgId.MsgRoleCreateReq,
                                RoleCreateReq.newBuilder().setHeroId(state.getHeroId()).setNickname(nick).build()
                        );
                    }
                }
                case MsgRoleCreateResp -> {
                    RoleCreateResp resp = RoleCreateResp.parseFrom(msg.getBody());
                    if (resp.getCode() != ErrorCode.ErrOk) {
                        metrics.recordError(resp.getCode());
                        readyFuture.completeExceptionally(new IllegalStateException("创角失败: " + resp.getCode()));
                    } else {
                        long rid = resp.getRole().getRoleId();
                        state.setRoleId(rid);
                        client.sendProto(MsgId.MsgPlayerLoginReq, PlayerLoginReq.newBuilder().setRoleId(rid).build());
                    }
                }
                case MsgPlayerLoginResp -> {
                    PlayerLoginResp resp = PlayerLoginResp.parseFrom(msg.getBody());
                    if (resp.getCode() != ErrorCode.ErrOk) {
                        metrics.recordError(resp.getCode());
                        readyFuture.completeExceptionally(new IllegalStateException("进服失败: " + resp.getCode()));
                    } else {
                        state.setLoggedIn(true);
                        metrics.onLoginSuccess(System.currentTimeMillis() - loginStartMillis.get());
                    }
                }
                case MsgTransferLoginResp -> {
                    TransferLoginResp resp = TransferLoginResp.parseFrom(msg.getBody());
                    if (resp.getCode() != ErrorCode.ErrOk) {
                        transferring.set(false);
                        metrics.recordError(resp.getCode());
                    } else {
                        state.setLoggedIn(true);
                    }
                }
                case MsgCrossTransferPush -> {
                    CrossTransferPush push = CrossTransferPush.parseFrom(msg.getBody());
                    if (transferring.compareAndSet(false, true)) {
                        state.setInMap(false);
                        Thread.ofVirtual().name("robot-transfer-" + state.getLoginName()).start(() -> {
                            try {
                                RobotWsClient oldClient = clientHolder[0];
                                RobotWsClient targetClient = new RobotWsClient(
                                        eventLoopGroup,
                                        nextMsg -> handleServerMessage(
                                                eventLoopGroup,
                                                clientHolder,
                                                state,
                                                nextMsg,
                                                loginStartMillis,
                                                lastSkillSentMillis,
                                                readyFuture,
                                                transferring,
                                                disconnectedReported
                                        ),
                                        cause -> {
                                            if (!transferring.get() && disconnectedReported.compareAndSet(false, true)) {
                                                metrics.onDisconnected(state.isLoggedIn(), state.isInMap());
                                            }
                                        }
                                );
                                clientHolder[0] = targetClient;
                                oldClient.close();
                                targetClient.connect(push.getTargetWsUrl(), 10_000L);
                                targetClient.sendProto(
                                        MsgId.MsgTransferLoginReq,
                                        TransferLoginReq.newBuilder()
                                                .setTransferToken(push.getTransferToken())
                                                .setRoleId(push.getRoleId())
                                                .build()
                                );
                            } catch (Exception ex) {
                                transferring.set(false);
                                metrics.onConnectFailure();
                                logger.warn("机器人跨服直连失败: loginName={}, target={}, err={}",
                                        state.getLoginName(), push.getTargetWsUrl(), ex.getMessage());
                            }
                        });
                    }
                }
                case MsgPlayerLoginFinishPush -> {
                    PlayerLoginFinishPush push = PlayerLoginFinishPush.parseFrom(msg.getBody());
                    state.setMapId(push.getMapId());
                    client.sendProto(MsgId.MsgMapEnterReq, MapEnterReq.getDefaultInstance());
                }
                case MsgMapEnterResp -> {
                    MapEnterResp resp = MapEnterResp.parseFrom(msg.getBody());
                    transferring.set(false);
                    if (resp.getCode() == ErrorCode.ErrOk) {
                        state.setMapId(resp.getMapId());
                        state.setMeEntityId(resp.getMeEntityId());
                        state.setInMap(true);
                        metrics.onEnterMap();
                        for (MapEntity ent : resp.getEntitiesList()) {
                            if (ent.getEntityId() == resp.getMeEntityId()) {
                                state.setX(ent.getX());
                                state.setY(ent.getY());
                            } else if (ent.getType() == MapEntityType.EntityMonster) {
                                state.updateNearestMonster(ent.getEntityId(), ent.getX(), ent.getY());
                            }
                        }
                        readyFuture.complete(null);
                    } else {
                        metrics.recordError(resp.getCode());
                        readyFuture.completeExceptionally(new IllegalStateException("进图失败: " + resp.getCode()));
                    }
                }
                case MsgMapEntityChangePush -> {
                    MapEntityChangePush push = MapEntityChangePush.parseFrom(msg.getBody());
                    for (MapEntity ent : push.getAddEntitiesList()) {
                        if (ent.getType() == MapEntityType.EntityMonster) {
                            state.updateNearestMonster(ent.getEntityId(), ent.getX(), ent.getY());
                        }
                    }
                    for (Integer delId : push.getDelEntityIdsList()) {
                        state.clearNearestMonster(delId);
                    }
                }
                case MsgMapUseSkillResp -> {
                    MapUseSkillResp resp = MapUseSkillResp.parseFrom(msg.getBody());
                    state.clearActionInFlight();
                    if (resp.getCode() != ErrorCode.ErrOk) {
                        metrics.recordError(resp.getCode());
                    } else if (lastSkillSentMillis.get() > 0L) {
                        metrics.onSkillAck(System.currentTimeMillis() - lastSkillSentMillis.get());
                    }
                }
                default -> {
                    // 其他推送消息在压测中直接忽略
                }
            }
        } catch (Exception ex) {
            logger.debug("机器人解析服务端消息失败: msgId={}, err={}", msg.getMsgId(), ex.getMessage());
        }
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
