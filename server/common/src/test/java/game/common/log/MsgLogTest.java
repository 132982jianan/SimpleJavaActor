package game.common.log;

import com.google.protobuf.ByteString;
import game.common.actor.ActorIdBase;
import game.common.actor.ActorManagerService;
import game.common.actor.ActorStateBase;
import game.common.concurrent.VirtualExecutors;
import game.common.context.NodeContext;
import game.common.nacos.NodeId;
import game.common.nacos.NodeKind;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.RpcClientLoggingInterceptor;
import game.common.rpc.RpcServerLoggingInterceptor;
import game.common.rpc.RpcUnary;
import game.proto.AccountFailPush;
import game.proto.AccountLoginReq;
import game.proto.ErrorCode;
import game.proto.GomokuMoveReq;
import game.proto.GomokuMoveResp;
import game.proto.LoginType;
import game.proto.MsgId;
import game.rpc.proto.DaemonReloadConfigAnswer;
import game.rpc.proto.DaemonReloadConfigAsk;
import game.rpc.proto.DaemonRpcServiceGrpc;
import game.rpc.proto.PlayerCheckDayAnswer;
import game.rpc.proto.PlayerCheckDayAsk;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.ServerBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import io.grpc.stub.StreamObserver;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.Test;
import org.slf4j.event.Level;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：验证客户端收发日志、HTTP 日志、全链路 gRPC + Actor 调用源透传日志及所有 MsgId 解析器完整性。
 */
class MsgLogTest {
    private enum MockActorId implements ActorIdBase {
        INSTANCE;

        @Override
        public String toString() {
            return "GomokuMatchActorId";
        }
    }

    private static final class MockActorState implements ActorStateBase<MockActorId> {
    }

    @Test
    void clientMessageLogFormatsPreLoginAndPostLoginIdentities() {
        AccountLoginReq loginReq = AccountLoginReq.newBuilder()
                .setLoginType(LoginType.LoginDebug)
                .setLoginName("alice")
                .build();
        String preLoginRecv = MsgLog.formatClientMessageLine(
                "RECV",
                null,
                null,
                MsgId.MsgAccountLoginReq,
                loginReq,
                loginReq.getSerializedSize()
        );
        assertTrue(preLoginRecv.startsWith("[RECV][-][-] MsgAccountLoginReq size="));
        assertTrue(preLoginRecv.contains("\"loginName\":\"alice\""));

        AccountFailPush failPush = AccountFailPush.newBuilder()
                .setCode(ErrorCode.LoginAlreadyLogin)
                .setMessage("already online")
                .build();
        String preLoginSend = MsgLog.formatClientMessageLine(
                "SEND",
                null,
                null,
                MsgId.MsgAccountFailPush,
                failPush,
                failPush.getSerializedSize()
        );
        assertTrue(preLoginSend.startsWith("[SEND][-][-] MsgAccountFailPush size="));
        assertTrue(preLoginSend.contains("\"code\":\"LoginAlreadyLogin\""));

        String accountStageRecv = MsgLog.formatClientMessageLine(
                "RECV",
                "LoginDebug_alice",
                null,
                MsgId.MsgSectorListReq,
                ClientMsgProtocol.parseMessage(MsgId.MsgSectorListReq, ByteString.EMPTY),
                0
        );
        assertEquals("[RECV][LoginDebug_alice][-] MsgSectorListReq size=0 msg={}", accountStageRecv);

        GomokuMoveReq moveReq = GomokuMoveReq.newBuilder().setX(7).setY(8).build();
        String inGameRecv = MsgLog.formatClientMessageLine(
                "RECV",
                "LoginDebug_alice",
                10001L,
                MsgId.MsgGomokuMoveReq,
                moveReq,
                moveReq.getSerializedSize()
        );
        assertTrue(inGameRecv.startsWith("[RECV][LoginDebug_alice][10001] MsgGomokuMoveReq size="));
        assertTrue(inGameRecv.contains("\"x\":7"));
        assertTrue(inGameRecv.contains("\"y\":8"));

        GomokuMoveResp moveResp = GomokuMoveResp.newBuilder().setCode(ErrorCode.ErrOk).build();
        String largeSend = MsgLog.formatClientMessageLine(
                "SEND",
                "LoginDebug_alice",
                10001L,
                MsgId.MsgGomokuMoveResp,
                moveResp,
                8192
        );
        assertEquals("[SEND][LoginDebug_alice][10001] MsgGomokuMoveResp size=8192", largeSend);
    }

    @Test
    void actorOriginLabelsLogLevelsAndAllMsgParsersMatchExpectations() {
        assertEquals("GomokuMatchActor", CallOrigin.formatActorLabel("GomokuMatchActorId"));
        assertEquals("PlayerActor(10001)", CallOrigin.formatActorLabel("PlayerActorId[playerId=10001]"));
        assertEquals("AccountActor(LoginDebug_alice)", CallOrigin.formatActorLabel("AccountActorId[accountId=LoginDebug_alice]"));

        assertEquals(Level.TRACE, MsgLog.resolveClientMsgLogLevel(MsgId.MsgHeartBeatReq));
        assertEquals(Level.TRACE, MsgLog.resolveClientMsgLogLevel(MsgId.MsgHeartBeatResp));
        assertEquals(Level.INFO, MsgLog.resolveClientMsgLogLevel(MsgId.MsgGomokuMoveReq));
        assertEquals(Level.INFO, MsgLog.resolveClientMsgLogLevel(MsgId.MsgGomokuMoveResp));
        assertEquals(Level.DEBUG, MsgLog.resolveRpcLogLevel("DaemonRpcService/NodeStatus"));
        assertEquals(Level.INFO, MsgLog.resolveRpcLogLevel("CenterRpcService/JoinGomokuMatch"));
        assertEquals(Level.TRACE, MsgLog.resolveActorLogLevel("SessionClientMsgAsk"));
        assertEquals(Level.INFO, MsgLog.resolveActorLogLevel("PlayerCheckDayAsk"));

        for (MsgId msgId : MsgId.values()) {
            if (msgId == MsgId.MsgNone || msgId == MsgId.UNRECOGNIZED) {
                continue;
            }
            assertNotNull(ClientMsgProtocol.parseMessage(msgId, ByteString.EMPTY), "缺少解析器: " + msgId);
        }
    }

    @Test
    void grpcAndActorLogsTraceFullCallerToTargetFlow() throws Exception {
        NodeContext.initIdentity(NodeKind.center, new NodeId(1));
        List<String> capturedRpcMessages = new CopyOnWriteArrayList<>();
        List<String> capturedActorMessages = new CopyOnWriteArrayList<>();
        LoggerContext loggerContext = (LoggerContext) LogManager.getContext(false);
        LoggerConfig rootLoggerConfig = loggerContext.getConfiguration().getRootLogger();
        AbstractAppender testAppender = new AbstractAppender(
                "FlowLogTestAppender",
                null,
                null,
                true,
                Property.EMPTY_ARRAY
        ) {
            @Override
            public void append(LogEvent event) {
                if ("RpcMsg".equals(event.getLoggerName())) {
                    capturedRpcMessages.add(event.getMessage().getFormattedMessage());
                } else if ("ActorMsg".equals(event.getLoggerName())) {
                    capturedActorMessages.add(event.getMessage().getFormattedMessage());
                }
            }
        };
        testAppender.start();
        rootLoggerConfig.addAppender(testAppender, org.apache.logging.log4j.Level.INFO, null);
        loggerContext.updateLoggers();

        ActorManagerService actorManagerService = new ActorManagerService();
        actorManagerService.serve(MockActorId.class, builder -> {
            builder.protoRequestSpawn(PlayerCheckDayAsk.class, PlayerCheckDayAnswer.class, (actor, ask, spawning) -> {
                if (spawning) {
                    actor.setState(new MockActorState());
                }
                return PlayerCheckDayAnswer.newBuilder().setOk(true).build();
            });
        });

        AtomicBoolean failNext = new AtomicBoolean(false);
        DaemonRpcServiceGrpc.DaemonRpcServiceImplBase serviceImpl = new DaemonRpcServiceGrpc.DaemonRpcServiceImplBase() {
            @Override
            public void reloadConfig(
                    DaemonReloadConfigAsk request,
                    StreamObserver<DaemonReloadConfigAnswer> responseObserver
            ) {
                RpcUnary.reply(responseObserver, () -> {
                    if (failNext.get()) {
                        throw Status.INTERNAL.withDescription("boom").asRuntimeException();
                    }
                    actorManagerService.callProto(MockActorId.INSTANCE, PlayerCheckDayAsk.getDefaultInstance());
                    return DaemonReloadConfigAnswer.newBuilder()
                            .setNodeKind("center")
                            .setNodeId(1)
                            .setOk(true)
                            .setMessage("reloaded")
                            .build();
                });
            }
        };

        Server grpcServer = ServerBuilder.forPort(0)
                .executor(VirtualExecutors.taskExecutor())
                .intercept(new RpcServerLoggingInterceptor())
                .addService(serviceImpl)
                .build()
                .start();
        ManagedChannel channel = ManagedChannelBuilder.forAddress("127.0.0.1", grpcServer.getPort())
                .usePlaintext()
                .intercept(new RpcClientLoggingInterceptor("center1"))
                .build();
        try {
            CallOrigin.runWithComponentOrigin("CenterStart.start", () -> {
                PlayerCheckDayAnswer initAnswer = actorManagerService.callProto(
                        MockActorId.INSTANCE,
                        PlayerCheckDayAsk.getDefaultInstance()
                );
                assertNotNull(initAnswer);
                assertTrue(initAnswer.getOk());
            });
            assertTrue(capturedActorMessages.stream().anyMatch(
                    it -> it.startsWith("[ACTOR-RECV][center1.CenterStart.start -> center1.GomokuMatchActor] PlayerCheckDayAsk ")
            ));
            assertTrue(capturedActorMessages.stream().anyMatch(
                    it -> it.startsWith("[ACTOR-SEND][center1.GomokuMatchActor -> center1.CenterStart.start] PlayerCheckDayAnswer cost=")
            ));

            capturedRpcMessages.clear();
            capturedActorMessages.clear();
            DaemonRpcServiceGrpc.DaemonRpcServiceBlockingStub stub = DaemonRpcServiceGrpc.newBlockingStub(channel);
            DaemonReloadConfigAnswer answer = CallOrigin.withSnapshot(
                    new CallOriginSnapshot("game1.PlayerActor(10001)"),
                    () -> stub.reloadConfig(DaemonReloadConfigAsk.getDefaultInstance())
            );
            assertTrue(answer.getOk());

            assertTrue(capturedRpcMessages.stream().anyMatch(
                    it -> it.startsWith("[RPC-SEND][game1.PlayerActor(10001) -> center1.DaemonRpcService/ReloadConfig] DaemonReloadConfigAsk ")
            ));
            assertTrue(capturedRpcMessages.stream().anyMatch(
                    it -> it.startsWith("[RPC-RECV][game1.PlayerActor(10001) -> center1.DaemonRpcService/ReloadConfig] DaemonReloadConfigAsk ")
            ));
            assertTrue(capturedActorMessages.stream().anyMatch(
                    it -> it.startsWith("[ACTOR-RECV][game1.PlayerActor(10001) -> center1.GomokuMatchActor] PlayerCheckDayAsk ")
            ));
            assertTrue(capturedActorMessages.stream().anyMatch(
                    it -> it.startsWith("[ACTOR-SEND][center1.GomokuMatchActor -> game1.PlayerActor(10001)] PlayerCheckDayAnswer cost=")
            ));
            assertTrue(capturedRpcMessages.stream().anyMatch(
                    it -> it.startsWith("[RPC-SEND][center1.DaemonRpcService/ReloadConfig -> game1.PlayerActor(10001)] DaemonReloadConfigAnswer cost=")
                            && it.contains("\"message\":\"reloaded\"")
            ));
            assertTrue(capturedRpcMessages.stream().anyMatch(
                    it -> it.startsWith("[RPC-RECV][center1.DaemonRpcService/ReloadConfig -> game1.PlayerActor(10001)] DaemonReloadConfigAnswer cost=")
                            && it.contains("\"ok\":true")
            ));

            capturedRpcMessages.clear();
            failNext.set(true);
            assertThrows(
                    StatusRuntimeException.class,
                    () -> CallOrigin.withSnapshot(
                            new CallOriginSnapshot("game1.PlayerActor(10001)"),
                            () -> stub.reloadConfig(DaemonReloadConfigAsk.getDefaultInstance())
                    )
            );
            assertTrue(capturedRpcMessages.stream().anyMatch(
                    it -> it.startsWith("[RPC-ERR][game1.PlayerActor(10001) -> center1.DaemonRpcService/ReloadConfig] cost=")
                            && it.contains("status=INTERNAL")
            ));
            assertFalse(capturedRpcMessages.stream().anyMatch(
                    it -> it.startsWith("[RPC-RECV][center1.DaemonRpcService/ReloadConfig -> game1.PlayerActor(10001)]")
            ));
        } finally {
            actorManagerService.onShutdown();
            channel.shutdownNow();
            grpcServer.shutdownNow();
            rootLoggerConfig.removeAppender(testAppender.getName());
            testAppender.stop();
            loggerContext.updateLoggers();
        }
    }

    @Test
    void httpMessageLogFormatsRouteParamsResponseErrorAndTruncation() {
        String okLine = MsgLog.formatHttpLine(
                "GET",
                "/game",
                200,
                2L,
                "{}",
                "{\"ip\":\"127.0.0.1\",\"port\":20100}"
        );
        assertEquals(
                "[HTTP] GET /game status=200 cost=2ms req={} resp={\"ip\":\"127.0.0.1\",\"port\":20100}",
                okLine
        );

        String errLine = MsgLog.formatHttpErrorLine(
                "POST",
                "/api/game-time/update",
                500,
                5L,
                "{\"body\":{\"action\":\"reset\"}}",
                new IllegalStateException("time sync failed")
        );
        assertEquals(
                "[HTTP-ERR] POST /api/game-time/update status=500 cost=5ms req={\"body\":{\"action\":\"reset\"}} err=IllegalStateException: time sync failed",
                errLine
        );

        String longResponse = "x".repeat(5000);
        String truncatedLine = MsgLog.formatHttpLine(
                "GET",
                "/api/config/global",
                200,
                1L,
                "{}",
                longResponse
        );
        assertTrue(truncatedLine.contains("...(truncated,len=5000)"));
    }
}
