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
        } catch (Exception exception) {
            logger.warn("获取 Portal /servers 失败，回退至 /game 轮询: {}", exception.getMessage());
            onlineServers = List.of();
        }

        List<Thread> workers = new ArrayList<>(robotCount);
        long rampUpIntervalMillis = (rampUpSeconds > 0 && robotCount > 1)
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
                    if (rampUpIntervalMillis > 0L) {
                        sleepQuietly(rampUpIntervalMillis * (index - 1));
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
                } catch (InterruptedException exception) {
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
        RobotSessionState sessionState = new RobotSessionState(loginName, heroId);
        AtomicLong loginStartMillis = new AtomicLong(System.currentTimeMillis());
        AtomicLong lastSkillSentMillis = new AtomicLong(0L);
        AtomicBoolean disconnectedReported = new AtomicBoolean(false);
        AtomicBoolean reconnectTested = new AtomicBoolean(false);
        AtomicBoolean transferring = new AtomicBoolean(false);
        CompletableFuture<Void> readyFuture = new CompletableFuture<>();

        RobotWsClient[] clientHolder = new RobotWsClient[1];
        RobotWsClient client = new RobotWsClient(
                eventLoopGroup,
                clientMsg -> handleServerMessage(
                        eventLoopGroup,
                        clientHolder,
                        sessionState,
                        clientMsg,
                        loginStartMillis,
                        lastSkillSentMillis,
                        readyFuture,
                        transferring,
                        disconnectedReported
                ),
                cause -> {
                    if (!transferring.get() && disconnectedReported.compareAndSet(false, true)) {
                        metrics.onDisconnected(sessionState.isLoggedIn(), sessionState.isInMap());
                    }
                }
        );
        clientHolder[0] = client;

        try {
            String wsUrl = assignedServer != null
                    ? RobotWsClient.toWsUrl(assignedServer)
                    : RobotWsClient.fetchGameWsUrl(portalUrl);
            if (assignedServer != null) {
                sessionState.setSectorId(assignedServer.sectorId());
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
                if (sessionState.isInMap() && !transferring.get()) {
                    step++;
                    if (step % 2 == 1) {
                        int nextX = Math.max(120, Math.min(1800, sessionState.getX() + ThreadLocalRandom.current().nextInt(-160, 161)));
                        int nextY = Math.max(120, Math.min(1800, sessionState.getY() + ThreadLocalRandom.current().nextInt(-160, 161)));
                        client.sendProto(
                                MsgId.MsgMapMoveReq,
                                MapMoveReq.newBuilder()
                                        .setX(sessionState.getX())
                                        .setY(sessionState.getY())
                                        .addPath(MapPoint.newBuilder().setX(nextX).setY(nextY).build())
                                        .build()
                        );
                        sessionState.setX(nextX);
                        sessionState.setY(nextY);
                        metrics.onMoveSent();
                    } else if (sessionState.getNearestMonsterEntityId() > 0 && sessionState.tryMarkActionInFlight()) {
                        lastSkillSentMillis.set(System.currentTimeMillis());
                        client.sendProto(
                                MsgId.MsgMapUseSkillReq,
                                MapUseSkillReq.newBuilder()
                                        .setSkillId(baseSkillId)
                                        .setTargetEntityId(sessionState.getNearestMonsterEntityId())
                                        .setX(sessionState.getNearestMonsterX())
                                        .setY(sessionState.getNearestMonsterY())
                                        .build()
                        );
                        metrics.onSkillSent();
                    }

                    if (step % 15 == 0) {
                        client.sendProto(
                                MsgId.MsgChatSendReq,
                                ChatSendReq.newBuilder()
                                        .setChannel(ChatChannel.ChatMap)
                                        .setContent("沙城勇士 [" + sessionState.getSectorId() + "服] 正在巡逻!")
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
                            sessionState.setInMap(false);
                            RobotWsClient newClient = new RobotWsClient(
                                    eventLoopGroup,
                                    clientMsg -> handleServerMessage(
                                            eventLoopGroup,
                                            clientHolder,
                                            sessionState,
                                            clientMsg,
                                            loginStartMillis,
                                            lastSkillSentMillis,
                                            reconnectReady,
                                            transferring,
                                            disconnectedReported
                                    ),
                                    cause -> {
                                        if (!transferring.get() && disconnectedReported.compareAndSet(false, true)) {
                                            metrics.onDisconnected(sessionState.isLoggedIn(), sessionState.isInMap());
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
        } catch (Exception exception) {
            metrics.onConnectFailure();
            logger.warn("压测机器人异常退出: loginName={}, err={}", loginName, exception.getMessage());
        } finally {
            clientHolder[0].close();
        }
    }

    private void handleServerMessage(
            EventLoopGroup eventLoopGroup,
            RobotWsClient[] clientHolder,
            RobotSessionState sessionState,
            ClientMsg clientMsg,
            AtomicLong loginStartMillis,
            AtomicLong lastSkillSentMillis,
            CompletableFuture<Void> readyFuture,
            AtomicBoolean transferring,
            AtomicBoolean disconnectedReported
    ) {
        RobotWsClient client = clientHolder[0];
        try {
            switch (clientMsg.getMsgId()) {
                case MsgAccountFailPush -> {
                    AccountFailPush accountFailPush = AccountFailPush.parseFrom(clientMsg.getBody());
                    metrics.recordError(accountFailPush.getCode());
                    readyFuture.completeExceptionally(new IllegalStateException("账号登录失败: " + accountFailPush.getCode()));
                }
                case MsgAccountLoginResp -> {
                    AccountLoginResp accountLoginResp = AccountLoginResp.parseFrom(clientMsg.getBody());
                    sessionState.setSectorId(accountLoginResp.getSectorId());
                    if (accountLoginResp.getRolesCount() > 0) {
                        long roleId = accountLoginResp.getRoles(0).getRoleId();
                        sessionState.setRoleId(roleId);
                        client.sendProto(MsgId.MsgPlayerLoginReq, PlayerLoginReq.newBuilder().setRoleId(roleId).build());
                    } else {
                        String nickname = "沙城" + sessionState.getLoginName();
                        if (nickname.length() > 12) {
                            nickname = nickname.substring(0, 12);
                        }
                        client.sendProto(
                                MsgId.MsgRoleCreateReq,
                                RoleCreateReq.newBuilder().setHeroId(sessionState.getHeroId()).setNickname(nickname).build()
                        );
                    }
                }
                case MsgRoleCreateResp -> {
                    RoleCreateResp roleCreateResp = RoleCreateResp.parseFrom(clientMsg.getBody());
                    if (roleCreateResp.getCode() != ErrorCode.ErrOk) {
                        metrics.recordError(roleCreateResp.getCode());
                        readyFuture.completeExceptionally(new IllegalStateException("创角失败: " + roleCreateResp.getCode()));
                    } else {
                        long roleId = roleCreateResp.getRole().getRoleId();
                        sessionState.setRoleId(roleId);
                        client.sendProto(MsgId.MsgPlayerLoginReq, PlayerLoginReq.newBuilder().setRoleId(roleId).build());
                    }
                }
                case MsgPlayerLoginResp -> {
                    PlayerLoginResp playerLoginResp = PlayerLoginResp.parseFrom(clientMsg.getBody());
                    if (playerLoginResp.getCode() != ErrorCode.ErrOk) {
                        metrics.recordError(playerLoginResp.getCode());
                        readyFuture.completeExceptionally(new IllegalStateException("进服失败: " + playerLoginResp.getCode()));
                    } else {
                        sessionState.setLoggedIn(true);
                        metrics.onLoginSuccess(System.currentTimeMillis() - loginStartMillis.get());
                    }
                }
                case MsgTransferLoginResp -> {
                    TransferLoginResp transferLoginResp = TransferLoginResp.parseFrom(clientMsg.getBody());
                    if (transferLoginResp.getCode() != ErrorCode.ErrOk) {
                        transferring.set(false);
                        metrics.recordError(transferLoginResp.getCode());
                    } else {
                        sessionState.setLoggedIn(true);
                    }
                }
                case MsgCrossTransferPush -> {
                    CrossTransferPush crossTransferPush = CrossTransferPush.parseFrom(clientMsg.getBody());
                    if (transferring.compareAndSet(false, true)) {
                        sessionState.setInMap(false);
                        Thread.ofVirtual().name("robot-transfer-" + sessionState.getLoginName()).start(() -> {
                            try {
                                RobotWsClient oldClient = clientHolder[0];
                                RobotWsClient targetClient = new RobotWsClient(
                                        eventLoopGroup,
                                        nextClientMsg -> handleServerMessage(
                                                eventLoopGroup,
                                                clientHolder,
                                                sessionState,
                                                nextClientMsg,
                                                loginStartMillis,
                                                lastSkillSentMillis,
                                                readyFuture,
                                                transferring,
                                                disconnectedReported
                                        ),
                                        cause -> {
                                            if (!transferring.get() && disconnectedReported.compareAndSet(false, true)) {
                                                metrics.onDisconnected(sessionState.isLoggedIn(), sessionState.isInMap());
                                            }
                                        }
                                );
                                clientHolder[0] = targetClient;
                                oldClient.close();
                                targetClient.connect(crossTransferPush.getTargetWsUrl(), 10_000L);
                                targetClient.sendProto(
                                        MsgId.MsgTransferLoginReq,
                                        TransferLoginReq.newBuilder()
                                                .setTransferToken(crossTransferPush.getTransferToken())
                                                .setRoleId(crossTransferPush.getRoleId())
                                                .build()
                                );
                            } catch (Exception exception) {
                                transferring.set(false);
                                metrics.onConnectFailure();
                                logger.warn("机器人跨服直连失败: loginName={}, target={}, err={}",
                                        sessionState.getLoginName(), crossTransferPush.getTargetWsUrl(), exception.getMessage());
                            }
                        });
                    }
                }
                case MsgPlayerLoginFinishPush -> {
                    PlayerLoginFinishPush playerLoginFinishPush = PlayerLoginFinishPush.parseFrom(clientMsg.getBody());
                    sessionState.setMapId(playerLoginFinishPush.getMapId());
                    client.sendProto(MsgId.MsgMapEnterReq, MapEnterReq.getDefaultInstance());
                }
                case MsgMapEnterResp -> {
                    MapEnterResp mapEnterResp = MapEnterResp.parseFrom(clientMsg.getBody());
                    transferring.set(false);
                    if (mapEnterResp.getCode() == ErrorCode.ErrOk) {
                        sessionState.setMapId(mapEnterResp.getMapId());
                        sessionState.setMeEntityId(mapEnterResp.getMeEntityId());
                        sessionState.setInMap(true);
                        metrics.onEnterMap();
                        for (MapEntity mapEntity : mapEnterResp.getEntitiesList()) {
                            if (mapEntity.getEntityId() == mapEnterResp.getMeEntityId()) {
                                sessionState.setX(mapEntity.getX());
                                sessionState.setY(mapEntity.getY());
                            } else if (mapEntity.getType() == MapEntityType.EntityMonster) {
                                sessionState.updateNearestMonster(mapEntity.getEntityId(), mapEntity.getX(), mapEntity.getY());
                            }
                        }
                        readyFuture.complete(null);
                    } else {
                        metrics.recordError(mapEnterResp.getCode());
                        readyFuture.completeExceptionally(new IllegalStateException("进图失败: " + mapEnterResp.getCode()));
                    }
                }
                case MsgMapEntityChangePush -> {
                    MapEntityChangePush mapEntityChangePush = MapEntityChangePush.parseFrom(clientMsg.getBody());
                    for (MapEntity mapEntity : mapEntityChangePush.getAddEntitiesList()) {
                        if (mapEntity.getType() == MapEntityType.EntityMonster) {
                            sessionState.updateNearestMonster(mapEntity.getEntityId(), mapEntity.getX(), mapEntity.getY());
                        }
                    }
                    for (Integer deletedEntityId : mapEntityChangePush.getDelEntityIdsList()) {
                        sessionState.clearNearestMonster(deletedEntityId);
                    }
                }
                case MsgMapUseSkillResp -> {
                    MapUseSkillResp mapUseSkillResp = MapUseSkillResp.parseFrom(clientMsg.getBody());
                    sessionState.clearActionInFlight();
                    if (mapUseSkillResp.getCode() != ErrorCode.ErrOk) {
                        metrics.recordError(mapUseSkillResp.getCode());
                    } else if (lastSkillSentMillis.get() > 0L) {
                        metrics.onSkillAck(System.currentTimeMillis() - lastSkillSentMillis.get());
                    }
                }
                default -> {
                    // 其他推送消息在压测中直接忽略
                }
            }
        } catch (Exception exception) {
            logger.debug("机器人解析服务端消息失败: msgId={}, err={}", clientMsg.getMsgId(), exception.getMessage());
        }
    }

    private static void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
