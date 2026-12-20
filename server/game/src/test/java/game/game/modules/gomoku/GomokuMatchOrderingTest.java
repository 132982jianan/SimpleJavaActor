package game.game.modules.gomoku;

import game.common.actor.ActorManagerService;
import game.common.constant.PackageConstant;
import game.common.db.DbPlayer;
import game.common.db.model.GomokuPlayerStats;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.service.registry.ServiceRegistry;
import game.game.modules.actorHandler.PlayerActorHandler;
import game.game.modules.actorHandler.SessionActorHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.actor.PlayerActorId;
import game.game.modules.player.actor.PlayerActorState;
import game.game.modules.player.model.Player;
import game.game.modules.session.SessionService;
import game.game.modules.session.actor.SessionActorId;
import game.game.modules.session.actor.SessionActorState;
import game.proto.ClientMsg;
import game.proto.GomokuPieceColor;
import game.proto.GomokuRoomPlayerInfo;
import game.proto.GomokuRoomSnapshotPush;
import game.proto.MsgId;
import game.rpc.proto.GameGomokuMatchSuccessAnswer;
import game.rpc.proto.GameGomokuMatchSuccessAsk;
import game.rpc.proto.SessionConnectedAsk;
import game.rpc.proto.SessionPushAnswer;
import game.rpc.proto.SessionPushAsk;
import io.netty.channel.embedded.EmbeddedChannel;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：验证五子棋开局单因果链时序——PlayerActor 绑定房间后严格按 MsgGomokuMatchSuccessPush -> MsgGomokuRoomSnapshotPush 顺序写出客户端。
 */
class GomokuMatchOrderingTest {
    @Test
    void matchSuccessAlwaysPrecedesInitialRoomSnapshotInStrictFifoOrder() throws Exception {
        EmbeddedChannel channel = new EmbeddedChannel();
        List<IService> services = ServiceRegistry.scan(PackageConstant.COMMON_SERVICES, PackageConstant.GAME_SERVICES);
        SingletonFactory.register(services);
        try {
            SingletonFactory.getInst(SessionActorHandler.class).registerHandlers();
            SingletonFactory.getInst(PlayerActorHandler.class).registerHandlers();

            long sessionId = 1001L;
            long playerId = 2001L;
            SessionService sessionService = SingletonFactory.getInst(SessionService.class);
            sessionService.postSessionActorConnected(
                    sessionId,
                    SessionConnectedAsk.getDefaultInstance(),
                    new SessionActorState(channel)
            );

            Instant now = Instant.now();
            DbPlayer dbPlayer = new DbPlayer(
                    playerId,
                    "LoginDebug_alice2",
                    1,
                    "alice2",
                    1000,
                    950L,
                    new GomokuPlayerStats(),
                    1,
                    1,
                    null,
                    now,
                    now
            );
            Player player = new Player(dbPlayer, sessionId);

            // 直接在受测 PlayerActor 状态中触发匹配分配，校验同回合先绑定房间再顺序下发两帧
            GomokuService gomokuService = SingletonFactory.getInst(GomokuService.class);
            GomokuRoomSnapshotPush snapshot = GomokuRoomSnapshotPush.newBuilder()
                    .setRoomId(9L)
                    .setCurrentTurn(GomokuPieceColor.GomokuPieceBlack)
                    .addPlayers(GomokuRoomPlayerInfo.newBuilder()
                            .setBrief(dbPlayer.toBrief(true))
                            .setColor(GomokuPieceColor.GomokuPieceWhite)
                            .setOnline(true)
                            .build())
                    .build();

            GameGomokuMatchSuccessAsk matchAsk = GameGomokuMatchSuccessAsk.newBuilder()
                    .setPlayerId(playerId)
                    .setRoomId(9L)
                    .setRoomNodeId(1)
                    .setOpponentId(2000L)
                    .setOpponentName("alice1")
                    .setMyColor(GomokuPieceColor.GomokuPieceWhite.getNumber())
                    .setInitialSnapshot(snapshot)
                    .build();

            PlayerActor dummyActor = new PlayerActor(
                    new PlayerActorId(playerId),
                    null,
                    game.common.actor.Actor.UNLIMITED_CAPACITY,
                    game.common.actor.BufferOverflow.SUSPEND
            );
            dummyActor.setState(new PlayerActorState(player));
            gomokuService.applyGomokuMatchAssignment(dummyActor, matchAsk);

            assertEquals(9L, player.getRoomId());
            assertEquals(1, player.getRoomNodeId().id());

            // 向 SessionActor 投递排空标记，确保两帧全部写出到 EmbeddedChannel
            ActorManagerService actors = SingletonFactory.getInst(ActorManagerService.class);
            SessionPushAnswer ack = actors.callProto(
                    new SessionActorId(sessionId),
                    SessionPushAsk.newBuilder().setMsgId(MsgId.MsgNone).build()
            );
            assertNotNull(ack);
            assertTrue(ack.getOk());

            ClientMsg first = channel.readOutbound();
            ClientMsg second = channel.readOutbound();
            ClientMsg marker = channel.readOutbound();

            assertNotNull(first);
            assertNotNull(second);
            assertNotNull(marker);
            assertEquals(MsgId.MsgGomokuMatchSuccessPush, first.getMsgId());
            assertEquals(MsgId.MsgGomokuRoomSnapshotPush, second.getMsgId());
            assertEquals(MsgId.MsgNone, marker.getMsgId());
            assertNull(channel.readOutbound());
        } finally {
            SessionService sessionService = SingletonFactory.findInst(SessionService.class);
            if (sessionService != null) {
                sessionService.callAllSessionActorShutdown();
            }
            ActorManagerService actors = SingletonFactory.findInst(ActorManagerService.class);
            if (actors != null) {
                actors.onShutdown();
            }
            channel.finishAndReleaseAll();
            SingletonFactory.clear();
        }
    }
}
