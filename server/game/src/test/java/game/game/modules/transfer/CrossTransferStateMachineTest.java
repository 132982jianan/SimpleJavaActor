package game.game.modules.transfer;

import com.google.protobuf.ByteString;
import game.common.db.DbRole;
import game.common.db.model.BagItemDoc;
import game.common.db.model.EquipSlotsDoc;
import game.common.db.model.MailDoc;
import game.common.db.model.QuestProgressDoc;
import game.common.db.model.QuickPotionDoc;
import game.common.db.model.SignInDoc;
import game.common.time.GameClock;
import game.game.modules.map.engine.MapLineIdCodec;
import game.game.modules.map.engine.SubLineRouteResult;
import game.game.modules.transfer.manager.TransferManager;
import game.game.modules.transfer.model.CrossOutRecord;
import game.game.modules.transfer.model.PendingTransfer;
import game.game.modules.transfer.model.RoleSnapshotCodec;
import game.game.modules.transfer.model.RoleTransferState;
import game.proto.ErrorCode;
import game.rpc.proto.GameAbortTransferOutAnswer;
import game.rpc.proto.GameAbortTransferOutAsk;
import game.rpc.proto.GameKickCrossPlayerAnswer;
import game.rpc.proto.GameSyncRoleSnapshotAnswer;
import game.rpc.proto.GameSyncRoleSnapshotAsk;
import game.rpc.proto.GameTransferBackAnswer;
import game.rpc.proto.GameTransferBackAsk;
import game.rpc.proto.GameTransferInAnswer;
import game.rpc.proto.GameTransferInAsk;
import game.rpc.proto.TransferBackType;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：跨服直连迁移主权状态机单元测试——覆盖 DbRole JSON 往返、正常迁入/迁出、transferEpoch 防旧包覆盖、30 秒超时回滚、CrossGame 宕机解锁与跨服顶号回收。
 */
class CrossTransferStateMachineTest {
    private static DbRole sampleRole(long roleId, long gold, int level) {
        DbRole role = new DbRole();
        role.setId(roleId);
        role.setAccountId("LoginDebug_hero1");
        role.setSectorId(1);
        role.setNickname("沙城战神");
        role.setHeroId(1);
        role.setLevel(level);
        role.setExp(420);
        role.setGold(gold);
        role.setPower(8888);
        role.setHp(500);
        role.setMp(200);
        role.setMapId(4);
        role.setLineId(1);
        role.setX(640);
        role.setY(720);
        role.setBag(List.of(new BagItemDoc(0, 1107, 1), new BagItemDoc(1, 1602, 5)));
        role.setEquip(new EquipSlotsDoc(1107, 1201, 1301, 1401, 1501));
        role.setLearnedSkills(List.of(1001, 1002));
        role.setSkillSlots(List.of(1001, 1002, 0, 0));
        role.setHpSlot(new QuickPotionDoc(1602, 10));
        role.setMpSlot(new QuickPotionDoc(1702, 8));
        role.setEquippedTitleId(3);
        role.setUnlockedTitles(List.of(1, 3));
        role.setQuests(List.of(new QuestProgressDoc(1, 3, 1)));
        role.setMails(List.of(new MailDoc(1001L, "暗之魔龙奖励", "恭喜击杀跨服 Boss", 500L, 1107, 1, false, 1700000000000L)));
        role.setSignIn(new SignInDoc(3, "2026-12-22"));
        role.setLastModuleSyncDay(LocalDate.of(2026, 12, 22));
        role.setCreatedAt(Instant.ofEpochMilli(1700000000000L));
        role.setLastLoginAt(Instant.ofEpochMilli(1700000100000L));
        return role;
    }

    @Test
    void roleSnapshotCodecPreservesAllNestedFields() {
        DbRole original = sampleRole(10001L, 9999L, 12);
        byte[] encoded = RoleSnapshotCodec.encode(original);
        DbRole decoded = RoleSnapshotCodec.decode(encoded);
        assertEquals(original, decoded);
    }

    @Test
    void normalTransferInSyncEpochGuardAndTransferBackFlow() {
        TransferManager home = new TransferManager();
        TransferManager cross = new TransferManager();

        AtomicReference<DbRole> savedRole = new AtomicReference<>();
        AtomicInteger rankSynced = new AtomicInteger();
        home.configureHooksForTest(
                role -> {
                    savedRole.set(role.copy());
                    return true;
                },
                role -> rankSynced.incrementAndGet(),
                ignored -> {
                },
                ignored -> {
                },
                mapId -> new SubLineRouteResult(ErrorCode.ErrOk, mapId, 1, MapLineIdCodec.encodeStaticMapIndex(mapId, 1), 77L),
                ignored -> {
                },
                ignored -> {
                }
        );

        DbRole role = sampleRole(10001L, 500L, 5);
        long epoch1 = home.beginTransferOut(10001L);
        assertEquals(1L, epoch1);
        assertEquals(RoleTransferState.TRANSFERRING_OUT, home.getRoleState(10001L));
        // 防重入并发迁出
        assertEquals(-1L, home.beginTransferOut(10001L));

        GameTransferInAnswer inAns = cross.handlePrepareTransferIn(GameTransferInAsk.newBuilder()
                .setRoleId(10001L)
                .setAccountId(role.getAccountId())
                .setLoginName("hero1")
                .setHomeSectorId(1)
                .setTransferEpoch(epoch1)
                .setRoleSnapshotJson(ByteString.copyFrom(RoleSnapshotCodec.encode(role)))
                .setTargetMapId(4)
                .setTargetMapIndex(MapLineIdCodec.encodeStaticMapIndex(4, 1))
                .setTargetLineId(1)
                .setSpawnX(640)
                .setSpawnY(720)
                .setReservationToken(55L)
                .build());
        assertEquals(ErrorCode.ErrOk, inAns.getCode());
        assertFalse(inAns.getTransferToken().isBlank());

        home.commitTransferOut(new CrossOutRecord(10001L, role.getAccountId(), "hero1", 101, epoch1, GameClock.nowMillis()));
        assertEquals(RoleTransferState.IN_CROSS, home.getRoleState(10001L));

        // 消费一次性跨服令牌，二次消费必失败
        PendingTransfer consumed = cross.consumePendingTransfer(inAns.getTransferToken(), 10001L);
        assertNotNull(consumed);
        assertNull(cross.consumePendingTransfer(inAns.getTransferToken(), 10001L));

        // 模拟跨服游玩获得金币与升级：旧 epoch 或错误 crossNodeId 同步必须被拒绝
        DbRole staleRole = sampleRole(10001L, 1L, 1);
        GameSyncRoleSnapshotAnswer badEpochSync = home.handleSyncCrossRoleSnapshot(GameSyncRoleSnapshotAsk.newBuilder()
                .setRoleId(10001L)
                .setCrossNodeId(101)
                .setTransferEpoch(epoch1 + 1)
                .setRoleSnapshotJson(ByteString.copyFrom(RoleSnapshotCodec.encode(staleRole)))
                .build());
        assertFalse(badEpochSync.getOk());
        assertNull(savedRole.get());

        // 合法 epoch 快照同步成功落库并刷新排行榜
        DbRole progressedRole = sampleRole(10001L, 12888L, 8);
        GameSyncRoleSnapshotAnswer okSync = home.handleSyncCrossRoleSnapshot(GameSyncRoleSnapshotAsk.newBuilder()
                .setRoleId(10001L)
                .setCrossNodeId(101)
                .setTransferEpoch(epoch1)
                .setRoleSnapshotJson(ByteString.copyFrom(RoleSnapshotCodec.encode(progressedRole)))
                .build());
        assertTrue(okSync.getOk());
        assertEquals(12888L, savedRole.get().getGold());
        assertEquals(1, rankSynced.get());

        // 主动切回本服地图（RETURN_TO_HOME_MAP）
        GameTransferBackAnswer backAns = home.handleCommitTransferBack(GameTransferBackAsk.newBuilder()
                .setBackType(TransferBackType.TRANSFER_BACK_RETURN_TO_HOME_MAP)
                .setRoleId(10001L)
                .setAccountId(role.getAccountId())
                .setLoginName("hero1")
                .setCrossNodeId(101)
                .setTransferEpoch(epoch1)
                .setRoleSnapshotJson(ByteString.copyFrom(RoleSnapshotCodec.encode(progressedRole)))
                .setTargetMapId(1)
                .setSpawnX(1280)
                .setSpawnY(1856)
                .build());
        assertEquals(ErrorCode.ErrOk, backAns.getCode());
        assertFalse(backAns.getTransferToken().isBlank());
        assertEquals(RoleTransferState.TRANSFERRING_BACK, home.getRoleState(10001L));
        assertNull(home.getCrossOutByRole(10001L));

        // 消费回服令牌后，主权回到 LOCAL
        PendingTransfer homePending = home.consumePendingTransfer(backAns.getTransferToken(), 10001L);
        assertNotNull(homePending);
        assertEquals(RoleTransferState.LOCAL, home.getRoleState(10001L));
        assertEquals(1, homePending.targetMapId());
    }

    @Test
    void expiredTokenTriggersReservationReleaseAndAbortTransferOut() {
        TransferManager home = new TransferManager();
        TransferManager cross = new TransferManager();

        List<String> releasedAccounts = new ArrayList<>();
        List<Long> releasedReservations = new ArrayList<>();
        List<Long> offlineRoles = new ArrayList<>();

        home.configureHooksForTest(
                role -> true,
                role -> {
                },
                releasedAccounts::add,
                rec -> offlineRoles.add(rec.roleId()),
                mapId -> null,
                ignored -> {
                },
                ignored -> {
                }
        );
        cross.configureHooksForTest(
                role -> true,
                role -> {
                },
                ignored -> {
                },
                ignored -> {
                },
                mapId -> null,
                pending -> releasedReservations.add(pending.reservationToken()),
                pending -> {
                    GameAbortTransferOutAnswer abortAns = home.handleAbortTransferOut(GameAbortTransferOutAsk.newBuilder()
                            .setRoleId(pending.roleId())
                            .setAccountId(pending.accountId())
                            .setCrossNodeId(101)
                            .setTransferEpoch(pending.transferEpoch())
                            .setReason("超时未连接")
                            .build());
                    assertTrue(abortAns.getOk());
                }
        );

        DbRole role = sampleRole(20002L, 300L, 4);
        long epoch = home.beginTransferOut(20002L);
        GameTransferInAnswer inAns = cross.handlePrepareTransferIn(GameTransferInAsk.newBuilder()
                .setRoleId(20002L)
                .setAccountId(role.getAccountId())
                .setLoginName("hero1")
                .setHomeSectorId(1)
                .setTransferEpoch(epoch)
                .setRoleSnapshotJson(ByteString.copyFrom(RoleSnapshotCodec.encode(role)))
                .setTargetMapId(4)
                .setTargetMapIndex(MapLineIdCodec.encodeStaticMapIndex(4, 1))
                .setTargetLineId(1)
                .setReservationToken(999L)
                .build());
        assertEquals(ErrorCode.ErrOk, inAns.getCode());
        home.commitTransferOut(new CrossOutRecord(20002L, role.getAccountId(), "hero1", 101, epoch, GameClock.nowMillis()));

        // 模拟超过 30 秒 TTL 后执行定时巡检
        int swept = cross.sweepExpiredPendingTransfers(GameClock.nowMillis() + TransferManager.TRANSFER_TOKEN_TTL_MILLIS + 1000L);
        assertEquals(1, swept);
        assertEquals(List.of(999L), releasedReservations);
        assertEquals(RoleTransferState.LOCAL, home.getRoleState(20002L));
        assertNull(home.getCrossOutByRole(20002L));
        assertEquals(List.of(role.getAccountId()), releasedAccounts);
        assertEquals(List.of(20002L), offlineRoles);
    }

    @Test
    void deadCrossNodeAutoUnlocksAndReloginKickRecoversLatestRoleSnapshot() {
        TransferManager home = new TransferManager();
        AtomicReference<DbRole> savedRole = new AtomicReference<>();
        List<String> releasedAccounts = new ArrayList<>();
        List<Long> offlineRoles = new ArrayList<>();

        home.configureHooksForTest(
                role -> {
                    savedRole.set(role.copy());
                    return true;
                },
                role -> {
                },
                releasedAccounts::add,
                rec -> offlineRoles.add(rec.roleId()),
                mapId -> null,
                ignored -> {
                },
                ignored -> {
                }
        );

        // 1. 模拟跨服节点 101 宕机自动解锁
        long epoch1 = home.beginTransferOut(30001L);
        home.commitTransferOut(new CrossOutRecord(30001L, "LoginDebug_a", "a", 101, epoch1, GameClock.nowMillis()));
        int unlocked = home.unlockByDeadCrossNode(101);
        assertEquals(1, unlocked);
        assertEquals(RoleTransferState.LOCAL, home.getRoleState(30001L));
        assertNull(home.getCrossOutByAccount("LoginDebug_a"));
        assertTrue(releasedAccounts.contains("LoginDebug_a"));
        assertTrue(offlineRoles.contains(30001L));

        // 2. 模拟跨服游玩期间另一设备在本服顶号：强踢跨服并回收最新快照落库
        long epoch2 = home.beginTransferOut(30002L);
        home.commitTransferOut(new CrossOutRecord(30002L, "LoginDebug_b", "b", 102, epoch2, GameClock.nowMillis()));
        DbRole latestInCross = sampleRole(30002L, 77777L, 15);
        latestInCross.setAccountId("LoginDebug_b");
        boolean kicked = home.callCrossGameKickPlayerForRelogin("LoginDebug_b", rec -> GameKickCrossPlayerAnswer.newBuilder()
                .setOk(true)
                .setHasRoleSnapshot(true)
                .setRoleSnapshotJson(ByteString.copyFrom(RoleSnapshotCodec.encode(latestInCross)))
                .build());
        assertTrue(kicked);
        assertEquals(RoleTransferState.LOCAL, home.getRoleState(30002L));
        assertNull(home.getCrossOutByAccount("LoginDebug_b"));
        assertNotNull(savedRole.get());
        assertEquals(77777L, savedRole.get().getGold());
        assertEquals(15, savedRole.get().getLevel());
    }
}
