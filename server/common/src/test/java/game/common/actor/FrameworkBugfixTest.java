package game.common.actor;

import game.common.netty.CryptServerCodec;
import game.common.time.GameClock;
import game.rpc.proto.PlayerCheckDayAnswer;
import game.rpc.proto.PlayerCheckDayAsk;
import game.rpc.proto.PlayerHeartbeatAnswer;
import game.rpc.proto.PlayerHeartbeatAsk;
import game.rpc.proto.SessionConnectedAnswer;
import game.rpc.proto.SessionConnectedAsk;
import game.rpc.proto.SessionShutdownAnswer;
import game.rpc.proto.SessionShutdownAsk;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.embedded.EmbeddedChannel;
import java.security.KeyPairGenerator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：虚拟线程 Actor 框架核心回归测试（含 10,000+ 并发 Actor 吞吐与无锁串行一致性、关闭窗口竞态、防僵尸 Actor、onClose 顺序、时钟单调性及加密编解码）。
 */
class FrameworkBugfixTest {
    private record TestActorId(long id) implements ActorIdBase {
    }

    private static final class TestActorState implements ActorStateBase<TestActorId> {
        private int value;

        private TestActorState(int value) {
            this.value = value;
        }
    }

    @Test
    void failedSpawnClosesActorInsteadOfLeavingZombie() {
        ActorManagerService manager = new ActorManagerService();
        AtomicInteger attempt = new AtomicInteger(0);
        manager.serve(TestActorId.class, builder -> {
            builder.protoRequestSpawn(PlayerCheckDayAsk.class, PlayerCheckDayAnswer.class, (actor, ask, spawning) -> {
                int count = attempt.incrementAndGet();
                if (count == 1) {
                    throw new IllegalStateException("模拟首次初始化失败");
                }
                actor.setState(new TestActorState(count));
                return PlayerCheckDayAnswer.newBuilder().setOk(true).build();
            });
        });

        try {
            TestActorId actorId = new TestActorId(1L);
            assertThrows(
                    IllegalStateException.class,
                    () -> manager.callProto(actorId, PlayerCheckDayAsk.getDefaultInstance())
            );

            PlayerCheckDayAnswer retryAnswer = manager.callProto(actorId, PlayerCheckDayAsk.getDefaultInstance());
            assertNotNull(retryAnswer);
            assertTrue(retryAnswer.getOk());
            assertEquals(2, attempt.get());
        } finally {
            manager.onShutdown();
        }
    }

    @Test
    void requestSpawnWaitsForClosingActorInsteadOfFailingDuringCloseWindow() throws Exception {
        ActorManagerService manager = new ActorManagerService();
        CompletableFuture<Void> closeHookStarted = new CompletableFuture<>();
        CompletableFuture<Void> allowCloseHookFinish = new CompletableFuture<>();
        AtomicBoolean closeHookFinished = new AtomicBoolean(false);
        AtomicInteger spawnCount = new AtomicInteger(0);

        manager.serve(TestActorId.class, builder -> {
            builder.protoRequestSpawn(PlayerCheckDayAsk.class, PlayerCheckDayAnswer.class, (actor, ask, spawning) -> {
                if (spawning) {
                    int seq = spawnCount.incrementAndGet();
                    actor.setState(new TestActorState(seq));
                    if (seq == 1) {
                        actor.onClose(() -> {
                            closeHookStarted.complete(null);
                            allowCloseHookFinish.join();
                            closeHookFinished.set(true);
                        });
                    }
                }
                return PlayerCheckDayAnswer.newBuilder().setOk(true).build();
            });
            builder.protoRequest(SessionShutdownAsk.class, SessionShutdownAnswer.class, (actor, ask) -> {
                actor.close();
                return SessionShutdownAnswer.newBuilder().setOk(true).build();
            });
        });

        try {
            TestActorId actorId = new TestActorId(2L);
            PlayerCheckDayAnswer first = manager.callProto(actorId, PlayerCheckDayAsk.getDefaultInstance());
            assertNotNull(first);
            assertTrue(first.getOk());

            manager.postProto(actorId, SessionShutdownAsk.getDefaultInstance());
            closeHookStarted.get(3, TimeUnit.SECONDS);

            CompletableFuture<PlayerCheckDayAnswer> respawnFuture = CompletableFuture.supplyAsync(
                    () -> manager.callProto(actorId, PlayerCheckDayAsk.getDefaultInstance()),
                    runnable -> Thread.ofVirtual().start(runnable)
            );
            Thread.sleep(50L);
            assertEquals(1, spawnCount.get());

            allowCloseHookFinish.complete(null);
            PlayerCheckDayAnswer respawnAnswer = respawnFuture.get(3, TimeUnit.SECONDS);
            assertNotNull(respawnAnswer);
            assertTrue(respawnAnswer.getOk());
            assertTrue(closeHookFinished.get());
            assertEquals(2, spawnCount.get());
        } finally {
            manager.onShutdown();
        }
    }

    @Test
    void actorCloseHooksRunInOrderEvenOnShutdown() throws Exception {
        ActorManagerService manager = new ActorManagerService();
        List<String> hookOrder = new CopyOnWriteArrayList<>();
        CompletableFuture<Boolean> hookExecuted = new CompletableFuture<>();
        manager.serve(TestActorId.class, builder -> {
            builder.protoRequestSpawn(PlayerCheckDayAsk.class, PlayerCheckDayAnswer.class, (actor, ask, spawning) -> {
                if (spawning) {
                    actor.setState(new TestActorState(1));
                    actor.onClose(() -> {
                        try {
                            Thread.sleep(20L);
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                        }
                        hookOrder.add("hook-1");
                    });
                    actor.onClose(() -> {
                        hookOrder.add("hook-2");
                        hookExecuted.complete(true);
                    });
                }
                return PlayerCheckDayAnswer.newBuilder().setOk(true).build();
            });
        });

        TestActorId actorId = new TestActorId(3L);
        assertNotNull(manager.callProto(actorId, PlayerCheckDayAsk.getDefaultInstance()));
        manager.onShutdown();
        assertTrue(hookExecuted.get(3, TimeUnit.SECONDS));
        assertEquals(List.of("hook-1", "hook-2"), hookOrder);
    }

    @Test
    void actorRegistryRejectsDuplicateAskDuplicateGroupAndInvalidBoundedSuspend() {
        ActorManagerService manager = new ActorManagerService();
        assertThrows(IllegalArgumentException.class, () -> manager.serve(TestActorId.class, builder -> {
            builder.protoRequest(SessionShutdownAsk.class, SessionShutdownAnswer.class, (actor, ask) -> SessionShutdownAnswer.getDefaultInstance());
            builder.protoRequest(SessionShutdownAsk.class, SessionShutdownAnswer.class, (actor, ask) -> SessionShutdownAnswer.getDefaultInstance());
        }));
        assertThrows(IllegalArgumentException.class, () -> manager.serve(TestActorId.class, builder ->
                builder.protoRequest(SessionShutdownAsk.class, PlayerCheckDayAnswer.class, (actor, ask) -> PlayerCheckDayAnswer.getDefaultInstance())
        ));
        assertThrows(
                IllegalArgumentException.class,
                () -> manager.serve(TestActorId.class, 16, BufferOverflow.SUSPEND, builder ->
                        builder.protoSpawn(SessionConnectedAsk.class, SessionConnectedAnswer.class, (actor, ask) -> SessionConnectedAnswer.getDefaultInstance()))
        );
        manager.serve(TestActorId.class, builder ->
                builder.protoSpawn(SessionConnectedAsk.class, SessionConnectedAnswer.class, (actor, ask) -> SessionConnectedAnswer.getDefaultInstance()));
        assertThrows(
                IllegalArgumentException.class,
                () -> manager.serve(TestActorId.class, builder ->
                        builder.protoSpawn(SessionConnectedAsk.class, SessionConnectedAnswer.class, (actor, ask) -> SessionConnectedAnswer.getDefaultInstance()))
        );
        manager.onShutdown();
    }

    @Test
    void singleActorSerializesConcurrentLockFreeCounterUpdates() throws Exception {
        ActorManagerService manager = new ActorManagerService();
        AtomicInteger finalValue = new AtomicInteger(0);
        manager.serve(TestActorId.class, builder -> {
            builder.protoRequestSpawn(PlayerHeartbeatAsk.class, PlayerHeartbeatAnswer.class, (actor, ask, spawning) -> {
                if (spawning || !actor.hasState()) {
                    actor.setState(new TestActorState(0));
                }
                assertTrue(Thread.currentThread().isVirtual(), "Actor 必须运行在 Java 21 虚拟线程上");
                TestActorState state = (TestActorState) actor.getState();
                state.value += 1;
                finalValue.set(state.value);
                return PlayerHeartbeatAnswer.newBuilder().setOk(true).build();
            });
        });

        try {
            TestActorId actorId = new TestActorId(101L);
            int workers = 20;
            int incrementsPerWorker = 100;
            CountDownLatch latch = new CountDownLatch(workers);
            for (int w = 0; w < workers; w++) {
                Thread.ofVirtual().start(() -> {
                    try {
                        for (int i = 0; i < incrementsPerWorker; i++) {
                            PlayerHeartbeatAnswer ans = manager.callProto(actorId, PlayerHeartbeatAsk.getDefaultInstance());
                            assertNotNull(ans);
                            assertTrue(ans.getOk());
                        }
                    } finally {
                        latch.countDown();
                    }
                });
            }
            assertTrue(latch.await(15, TimeUnit.SECONDS));
            assertEquals(workers * incrementsPerWorker, finalValue.get());
        } finally {
            manager.onShutdown();
        }
    }

    @Test
    void tenThousandVirtualThreadActorsProcessConcurrentlyAndShutdownCleanly() throws Exception {
        ActorManagerService manager = new ActorManagerService();
        int actorCount = 10_000;
        AtomicInteger handled = new AtomicInteger(0);
        manager.serve(TestActorId.class, builder -> {
            builder.protoRequestSpawn(PlayerCheckDayAsk.class, PlayerCheckDayAnswer.class, (actor, ask, spawning) -> {
                assertTrue(Thread.currentThread().isVirtual());
                if (spawning) {
                    actor.setState(new TestActorState(1));
                }
                handled.incrementAndGet();
                return PlayerCheckDayAnswer.newBuilder().setOk(true).build();
            });
        });

        try {
            CountDownLatch latch = new CountDownLatch(actorCount);
            for (int i = 1; i <= actorCount; i++) {
                long id = i;
                Thread.ofVirtual().start(() -> {
                    try {
                        PlayerCheckDayAnswer answer = manager.callProto(new TestActorId(id), PlayerCheckDayAsk.getDefaultInstance());
                        assertNotNull(answer);
                        assertTrue(answer.getOk());
                    } finally {
                        latch.countDown();
                    }
                });
            }
            assertTrue(latch.await(30, TimeUnit.SECONDS));
            assertEquals(actorCount, handled.get());
        } finally {
            manager.onShutdown();
        }
    }

    @Test
    void gameClockConcurrentOffsetUpdatesNeverRollBack() throws Exception {
        long previous = GameClock.gmTimeOffsetMillis();
        GameClock.gmUpdateServerTimeOffset(0L, true);
        try {
            List<Long> offsets = new ArrayList<>();
            for (long i = 1L; i <= 500L; i++) {
                offsets.add(i * 1_000L);
            }
            Collections.shuffle(offsets);
            CountDownLatch latch = new CountDownLatch(offsets.size());
            for (Long offset : offsets) {
                Thread.ofVirtual().start(() -> {
                    try {
                        GameClock.gmUpdateServerTimeOffset(offset, false);
                    } finally {
                        latch.countDown();
                    }
                });
            }
            assertTrue(latch.await(10, TimeUnit.SECONDS));
            assertEquals(500_000L, GameClock.gmTimeOffsetMillis());
            assertFalse(GameClock.gmUpdateServerTimeOffset(100_000L, false));
            assertEquals(500_000L, GameClock.gmTimeOffsetMillis());
        } finally {
            GameClock.gmUpdateServerTimeOffset(previous, true);
        }
    }

    @Test
    void cryptServerCodecSuppressesPreHandshakeChannelInactiveAndRejectsWeakRsaKey() throws Exception {
        AtomicInteger activeCount = new AtomicInteger(0);
        AtomicInteger inactiveCount = new AtomicInteger(0);

        EmbeddedChannel channelBeforeHandshake = new EmbeddedChannel(
                new CryptServerCodec(),
                newChannelLifecycleTracker(activeCount, inactiveCount)
        );
        channelBeforeHandshake.close().syncUninterruptibly();
        assertEquals(0, activeCount.get());
        assertEquals(0, inactiveCount.get());

        KeyPairGenerator weakKeyGen = KeyPairGenerator.getInstance("RSA");
        weakKeyGen.initialize(512);
        byte[] weakPubBytes = weakKeyGen.generateKeyPair().getPublic().getEncoded();
        EmbeddedChannel weakChannel = new EmbeddedChannel(
                new CryptServerCodec(),
                newChannelLifecycleTracker(activeCount, inactiveCount)
        );
        weakChannel.writeInbound(Unpooled.wrappedBuffer(weakPubBytes));
        assertFalse(weakChannel.isOpen());
        assertEquals(0, activeCount.get());
        assertEquals(0, inactiveCount.get());

        KeyPairGenerator validKeyGen = KeyPairGenerator.getInstance("RSA");
        validKeyGen.initialize(2048);
        byte[] validPubBytes = validKeyGen.generateKeyPair().getPublic().getEncoded();
        EmbeddedChannel validChannel = new EmbeddedChannel(
                new CryptServerCodec(),
                newChannelLifecycleTracker(activeCount, inactiveCount)
        );
        validChannel.writeInbound(Unpooled.wrappedBuffer(validPubBytes));
        assertTrue(validChannel.isOpen());
        assertEquals(1, activeCount.get());
        assertEquals(0, inactiveCount.get());
        validChannel.close().syncUninterruptibly();
        assertEquals(1, inactiveCount.get());
    }

    private static ChannelInboundHandlerAdapter newChannelLifecycleTracker(
            AtomicInteger activeCount,
            AtomicInteger inactiveCount
    ) {
        return new ChannelInboundHandlerAdapter() {
            @Override
            public void channelActive(ChannelHandlerContext ctx) {
                activeCount.incrementAndGet();
            }

            @Override
            public void channelInactive(ChannelHandlerContext ctx) {
                inactiveCount.incrementAndGet();
            }
        };
    }
}
