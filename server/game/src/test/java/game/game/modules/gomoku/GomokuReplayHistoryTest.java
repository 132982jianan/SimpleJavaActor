package game.game.modules.gomoku;

import com.mongodb.client.MongoDatabase;
import game.common.config.MongoConfig;
import game.common.db.DbGlobal;
import game.common.db.DbGomokuReplay;
import game.common.db.model.GomokuRecordedAction;
import game.common.db.model.GomokuReplayParticipant;
import game.common.modules.gomoku.GomokuReplayArchiveService;
import game.common.modules.id.IdService;
import game.common.mongo.Db;
import game.common.mongo.Mongo;
import game.common.time.GameClock;
import game.proto.GomokuReplayActionKind;
import game.proto.GomokuReplayListReq;
import game.proto.GomokuReplayPlayReq;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/*
 功能：五子棋 72 小时棋谱协议结构与参与者隔离、列表投影、过期永久删除测试。
 */
class GomokuReplayHistoryTest {
    @Test
    void minimalRequests() {
        assertEquals(List.of(), GomokuReplayListReq.getDescriptor().getFields());
        assertEquals(
                List.of("replayId"),
                GomokuReplayPlayReq.getDescriptor().getFields().stream().map(f -> f.getName()).toList()
        );
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "GAME_TEST_MONGO_URI", matches = ".+")
    void participantScopeOrderProjectionAndPermanentExpiry() {
        Mongo.init(new MongoConfig(System.getenv("GAME_TEST_MONGO_URI"), "game_replay_test_" + UUID.randomUUID()));
        MongoDatabase replayDatabase = Mongo.getDatabase();
        long now = GameClock.nowMillis();
        List<GomokuRecordedAction> replayActions = List.of(
                new GomokuRecordedAction(GomokuReplayActionKind.GomokuReplayOfferDraw.getNumber(), 1, 0, 0),
                new GomokuRecordedAction(GomokuReplayActionKind.GomokuReplayRejectDraw.getNumber(), 2, 0, 0),
                new GomokuRecordedAction(GomokuReplayActionKind.GomokuReplayResign.getNumber(), 1, 0, 0)
        );
        try {
            Db.start(replayDatabase);
            Db.dbGlobal.insert(new DbGlobal(DbGlobal.ID, 1, null, null));
            IdService idService = new IdService();
            GomokuReplayArchiveService archiveService = new GomokuReplayArchiveService();
            long firstReplayId = idService.newGomokuReplayId();
            long secondReplayId = idService.newGomokuReplayId();
            assertEquals(firstReplayId + 1, secondReplayId);

            List<GomokuReplayParticipant> participants = List.of(
                    new GomokuReplayParticipant(10L, "黑", 1),
                    new GomokuReplayParticipant(20L, "白", 2)
            );
            DbGomokuReplay firstReplay = new DbGomokuReplay(
                    firstReplayId,
                    Instant.ofEpochMilli(now),
                    participants,
                    15,
                    0,
                    2,
                    2,
                    replayActions
            );
            DbGomokuReplay secondReplay = new DbGomokuReplay(
                    secondReplayId,
                    Instant.ofEpochMilli(now),
                    participants,
                    15,
                    0,
                    2,
                    2,
                    replayActions
            );
            archiveService.archiveFinishedGame(firstReplay);
            archiveService.archiveFinishedGame(secondReplay);

            List<DbGomokuReplay> playerHistory = archiveService.listForPlayer(10L);
            assertEquals(
                    List.of(secondReplayId, firstReplayId),
                    playerHistory.stream().map(DbGomokuReplay::getId).toList()
            );
            assertEquals(List.of(), playerHistory.getFirst().getActions());
            DbGomokuReplay found = archiveService.findForPlayer(20L, firstReplayId);
            assertNotNull(found);
            assertEquals(replayActions, found.getActions());
            assertEquals(List.of(), archiveService.listForPlayer(30L));
            assertNull(archiveService.findForPlayer(30L, firstReplayId));

            long deadline = now + GomokuReplayArchiveService.RETENTION.toMillis();
            archiveService.deleteExpiredAt(deadline - 1);
            assertNotNull(Db.dbGomokuReplay.findOne(firstReplayId));
            archiveService.deleteExpiredAt(deadline);
            assertNull(archiveService.findForPlayer(10L, firstReplayId));
            assertEquals(secondReplayId + 1, idService.newGomokuReplayId());
        } finally {
            replayDatabase.drop();
            Mongo.close();
        }
    }
}
