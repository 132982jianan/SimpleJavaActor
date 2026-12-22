package game.game.modules.transfer;

import game.common.db.DbRole;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.map.engine.SubLineRouteResult;
import game.game.modules.transfer.manager.TransferManager;
import game.game.modules.transfer.model.CrossOutRecord;
import game.game.modules.transfer.model.PendingTransfer;
import game.game.modules.transfer.model.RoleTransferState;
import game.rpc.proto.GameAbortTransferOutAnswer;
import game.rpc.proto.GameAbortTransferOutAsk;
import game.rpc.proto.GameKickCrossPlayerAnswer;
import game.rpc.proto.GameSyncRoleSnapshotAnswer;
import game.rpc.proto.GameSyncRoleSnapshotAsk;
import game.rpc.proto.GameTransferBackAnswer;
import game.rpc.proto.GameTransferBackAsk;
import game.rpc.proto.GameTransferInAnswer;
import game.rpc.proto.GameTransferInAsk;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/*
 功能：带数据直连跨服迁移领域服务唯一入口。
 */
public final class TransferService implements IService {
    // 托管跨服主权状态机、一次性切服令牌生命周期、快照回写校验与宕机自动解锁
    private TransferManager transferManager;

    public static TransferService getIns() {
        return SingletonFactory.getInst(TransferService.class);
    }

    @Override
    public void onInit() {
        transferManager = SingletonFactory.getInst(TransferManager.class);
    }

    /*
     功能：启动过期切服令牌巡检与普通服跨服节点下线自动解锁监听。
     */
    public void startWatchers(boolean isCrossNode) {
        transferManager.startWatchers(isCrossNode);
    }

    /*
     功能：标记当前节点正在停服，拒绝受理新的跨服迁入请求。
     */
    public void markShuttingDown() {
        transferManager.markShuttingDown();
    }

    /*
     功能：查询本服视角下角色当前的写主权状态。
     */
    public RoleTransferState getRoleState(long roleId) {
        return transferManager.getRoleState(roleId);
    }

    /*
     功能：按角色 ID 查询本服跨服托管记录。
     */
    public CrossOutRecord getCrossOutByRole(long roleId) {
        return transferManager.getCrossOutByRole(roleId);
    }

    /*
     功能：按账号 ID 查询本服跨服托管记录。
     */
    public CrossOutRecord getCrossOutByAccount(String accountId) {
        return transferManager.getCrossOutByAccount(accountId);
    }

    /*
     功能：在本服将角色切换至 TRANSFERRING_OUT 并分配严格递增的 transferEpoch。
     */
    public long beginTransferOut(long roleId) {
        return transferManager.beginTransferOut(roleId);
    }

    /*
     功能：跨服预接入失败时将本服角色状态回滚至 LOCAL。
     */
    public void rollbackTransferOut(long roleId, long transferEpoch) {
        transferManager.rollbackTransferOut(roleId, transferEpoch);
    }

    /*
     功能：跨服预接入成功后正式登记 CrossOutRecord 并切换至 IN_CROSS。
     */
    public void commitTransferOut(CrossOutRecord crossOutRecord) {
        transferManager.commitTransferOut(crossOutRecord);
    }

    /*
     功能：目标跨服受理 PrepareTransferIn RPC 并签发一次性 transferToken。
     */
    public GameTransferInAnswer handlePrepareTransferIn(GameTransferInAsk gameTransferInAsk) {
        return transferManager.handlePrepareTransferIn(gameTransferInAsk);
    }

    /*
     功能：客户端凭 transferToken 登录目标服时原子消费待接入上下文。
     */
    public PendingTransfer consumePendingTransfer(String transferToken, long roleId) {
        return transferManager.consumePendingTransfer(transferToken, roleId);
    }

    /*
     功能：取消指定角色尚未消费的待接入凭证并释放预占令牌。
     */
    public PendingTransfer cancelPendingTransferByRole(long roleId) {
        return transferManager.cancelPendingTransferByRole(roleId);
    }

    /*
     功能：本服受理跨服定期/稀有事件快照回写 RPC。
     */
    public GameSyncRoleSnapshotAnswer handleSyncCrossRoleSnapshot(GameSyncRoleSnapshotAsk gameSyncRoleSnapshotAsk) {
        return transferManager.handleSyncCrossRoleSnapshot(gameSyncRoleSnapshotAsk);
    }

    /*
     功能：本服受理跨服回传 RPC（主动回本服地图或跨服内登出）。
     */
    public GameTransferBackAnswer handleCommitTransferBack(GameTransferBackAsk gameTransferBackAsk) {
        return transferManager.handleCommitTransferBack(gameTransferBackAsk);
    }

    /*
     功能：本服受理跨服超时中止回调。
     */
    public GameAbortTransferOutAnswer handleAbortTransferOut(GameAbortTransferOutAsk gameAbortTransferOutAsk) {
        return transferManager.handleAbortTransferOut(gameAbortTransferOutAsk);
    }

    /*
     功能：本服顶号时同步调用 CrossGame 强踢跨服连接并回收落库最新角色快照。
     */
    public boolean callCrossGameKickPlayerForRelogin(String accountId) {
        return transferManager.callCrossGameKickPlayerForRelogin(accountId);
    }

    /*
     功能：本服顶号时使用自定义远程踢人调用器执行跨服强踢回收（供单测使用）。
     */
    public boolean callCrossGameKickPlayerForRelogin(
            String accountId,
            Function<CrossOutRecord, GameKickCrossPlayerAnswer> remoteKickInvoker
    ) {
        return transferManager.callCrossGameKickPlayerForRelogin(accountId, remoteKickInvoker);
    }

    /*
     功能：清理指定时间点已过期的待消费切服凭证。
     */
    public int sweepExpiredPendingTransfers(long nowMillis) {
        return transferManager.sweepExpiredPendingTransfers(nowMillis);
    }

    /*
     功能：当跨服节点宕机下线时解锁归属该跨服节点的全部本服角色主权。
     */
    public int unlockByDeadCrossNode(int deadCrossNodeId) {
        return transferManager.unlockByDeadCrossNode(deadCrossNodeId);
    }

    /*
     功能：供单元测试注入内存替身基础设施回调。
     */
    public void configureHooksForTest(
            Predicate<DbRole> rolePersister,
            Consumer<DbRole> rankSyncer,
            Consumer<String> accountOccupancyReleaser,
            Consumer<CrossOutRecord> offlineNotifier,
            Function<Integer, SubLineRouteResult> localLineRouter,
            Consumer<PendingTransfer> reservationReleaser,
            Consumer<PendingTransfer> remoteAbortNotifier
    ) {
        transferManager.configureHooksForTest(
                rolePersister,
                rankSyncer,
                accountOccupancyReleaser,
                offlineNotifier,
                localLineRouter,
                reservationReleaser,
                remoteAbortNotifier
        );
    }
}
