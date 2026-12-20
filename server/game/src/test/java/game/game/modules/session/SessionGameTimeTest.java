package game.game.modules.session;

import game.common.actor.ActorManagerService;
import game.common.constant.PackageConstant;
import game.common.rpc.DaemonRpcImpl;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.service.registry.ServiceRegistry;
import game.common.time.GameClock;
import game.game.modules.actorHandler.SessionActorHandler;
import game.game.modules.session.actor.SessionActorId;
import game.game.modules.session.actor.SessionActorState;
import game.proto.ClientMsg;
import game.proto.GameTimeSyncPush;
import game.proto.MsgId;
import game.rpc.proto.DaemonUpdateGameTimeAnswer;
import game.rpc.proto.DaemonUpdateGameTimeAsk;
import game.rpc.proto.SessionConnectedAsk;
import game.rpc.proto.SessionPushAnswer;
import game.rpc.proto.SessionPushAsk;
import io.grpc.stub.StreamObserver;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：验证 DaemonRpcImpl 调时或重置生效后，无需客户端心跳即可实时向所有在线 Session 推送 MsgGameTimeSyncPush。
 */
class SessionGameTimeTest {
    @Test
    void daemonPushesAdvancesAndResetsToEverySessionWithoutHeartbeat() throws Exception {
        long previousOffset = GameClock.gmTimeOffsetMillis();
        List<EmbeddedChannel> channels = List.of(new EmbeddedChannel(), new EmbeddedChannel());
        List<IService> services = ServiceRegistry.scan(PackageConstant.COMMON_SERVICES, PackageConstant.GAME_SERVICES);
        SingletonFactory.register(services);
        try {
            GameClock.gmUpdateServerTimeOffset(0L, true);
            SessionService sessionService = SingletonFactory.getInst(SessionService.class);
            sessionService.onInit();
            SingletonFactory.getInst(SessionActorHandler.class).registerHandlers();

            for (int i = 0; i < channels.size(); i++) {
                long sessionId = i + 1L;
                sessionService.postSessionActorConnected(
                        sessionId,
                        SessionConnectedAsk.getDefaultInstance(),
                        new SessionActorState(channels.get(i))
                );
            }

            DaemonRpcImpl daemon = SingletonFactory.getInst(DaemonRpcImpl.class);
            ActorManagerService actors = SingletonFactory.getInst(ActorManagerService.class);

            checkUpdate(daemon, actors, channels, 86_400_000L, false, true);
            checkUpdate(daemon, actors, channels, 1L, false, false);
            checkUpdate(daemon, actors, channels, 0L, true, true);
        } finally {
            SessionService sessionService = SingletonFactory.findInst(SessionService.class);
            if (sessionService != null) {
                sessionService.callAllSessionActorShutdown();
                sessionService.onShutdown();
            }
            ActorManagerService actors = SingletonFactory.findInst(ActorManagerService.class);
            if (actors != null) {
                actors.onShutdown();
            }
            for (EmbeddedChannel channel : channels) {
                channel.finishAndReleaseAll();
            }
            GameClock.gmUpdateServerTimeOffset(previousOffset, true);
            SingletonFactory.clear();
        }
    }

    private static void checkUpdate(
            DaemonRpcImpl daemon,
            ActorManagerService actors,
            List<EmbeddedChannel> channels,
            long offset,
            boolean reset,
            boolean expected
    ) throws Exception {
        long before = GameClock.systemNowMillis();
        CompletableFuture<DaemonUpdateGameTimeAnswer> answerFuture = new CompletableFuture<>();
        daemon.updateGameTime(
                DaemonUpdateGameTimeAsk.newBuilder().setOffsetMillis(offset).setForceReset(reset).build(),
                new StreamObserver<>() {
                    @Override
                    public void onNext(DaemonUpdateGameTimeAnswer value) {
                        answerFuture.complete(value);
                    }

                    @Override
                    public void onError(Throwable t) {
                        answerFuture.completeExceptionally(t);
                    }

                    @Override
                    public void onCompleted() {
                    }
                }
        );
        DaemonUpdateGameTimeAnswer result = answerFuture.get();
        assertEquals(expected, result.getApplied());

        for (int i = 0; i < channels.size(); i++) {
            long sessionId = i + 1L;
            SessionPushAsk marker = SessionPushAsk.newBuilder().setMsgId(MsgId.MsgNone).build();
            SessionPushAnswer ack = actors.callProto(new SessionActorId(sessionId), marker);
            assertNotNull(ack);

            EmbeddedChannel channel = channels.get(i);
            if (expected) {
                ClientMsg message = channel.readOutbound();
                assertNotNull(message);
                assertEquals(MsgId.MsgGameTimeSyncPush, message.getMsgId());
                long time = GameTimeSyncPush.parseFrom(message.getBody()).getServerTime();
                long after = GameClock.systemNowMillis();
                assertTrue(time >= before + offset && time <= after + offset);
            }
            ClientMsg markerOut = channel.readOutbound();
            assertNotNull(markerOut);
            assertEquals(MsgId.MsgNone, markerOut.getMsgId());
            assertNull(channel.readOutbound());
        }
    }
}
