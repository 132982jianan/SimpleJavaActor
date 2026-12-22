package game.game.modules.player.manager;

import com.google.protobuf.ByteString;
import game.common.actor.ActorManagerService;
import game.common.concurrent.VirtualExecutors;
import game.common.context.NodeContext;
import game.common.db.DbRole;
import game.common.log.CallOrigin;
import game.common.mongo.Db;
import game.common.nacos.NodeId;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.actor.PlayerActorId;
import game.game.modules.player.model.Player;
import game.game.modules.transfer.model.RoleSnapshotCodec;
import game.rpc.proto.GameSyncRoleSnapshotAnswer;
import game.rpc.proto.GameSyncRoleSnapshotAsk;
import game.rpc.proto.PlayerSaveProfileAsk;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：在线角色主档脏存盘管理器；普通服直接写本服 mmo_sN.Role，跨服节点经 SyncCrossRoleSnapshot RPC 回写归属本服落库。
 */
public final class PlayerSaveManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(PlayerSaveManager.class);
    private static final long SAVE_INTERVAL_MILLIS = TimeUnit.MINUTES.toMillis(5);
    private static final int MAX_LOGOUT_SAVE_RETRIES = 5;
    private static final long LOGOUT_RETRY_DELAY_MILLIS = TimeUnit.SECONDS.toMillis(5);

    // 定时每 5 分钟向在线 PlayerActor 邮箱投递脏存盘检查消息
    private ActorManagerService actorManagerService;

    @Override
    public void onInit() {
        actorManagerService = ActorManagerService.getIns();
    }

    /*
     功能：为上线角色注册 5 分钟周期性脏存盘定时任务，并在 Actor 关闭时自动取消。
     */
    public void scheduleProfileSave(PlayerActor playerActor) {
        PlayerActorId playerActorId = playerActor.getActorId();
        ScheduledFuture<?> saveFuture = VirtualExecutors.scheduleAtFixedRate(
                () -> CallOrigin.runWithComponentOrigin(
                        "PlayerSaveManager",
                        () -> actorManagerService.postProto(playerActorId, PlayerSaveProfileAsk.getDefaultInstance())
                ),
                SAVE_INTERVAL_MILLIS,
                SAVE_INTERVAL_MILLIS,
                TimeUnit.MILLISECONDS
        );
        playerActor.onClose(() -> saveFuture.cancel(false));
    }

    /*
     功能：检测角色档案是否相对上次存盘发生变化，普通服直写 MongoDB，跨服节点同步回写 HomeGame 落库。
     */
    public boolean saveChangedProfile(Player player) {
        if (player.isCrossServer()) {
            return player.saveIfChanged(snapshot -> syncCrossSnapshotToHome(player, snapshot));
        }
        return player.saveIfChanged(Db.dbRole::replace);
    }

    /*
     功能：角色下线或跨服迁出前使用默认持久化和重试间隔强制保存最新档案至本服 MongoDB。
     */
    public boolean saveProfileOnLogout(Player player) {
        return saveProfileOnLogout(player, Db.dbRole::replace, LOGOUT_RETRY_DELAY_MILLIS);
    }

    /*
     功能：按指定持久化函数与退避间隔执行角色下线存盘，失败时最多重试 5 次。
     */
    public boolean saveProfileOnLogout(Player player, Predicate<DbRole> persist, long retryDelayMillis) {
        // 1. 循环执行持久化并在失败时按配置间隔退避重试（最多 5 次）
        for (int retry = 0; retry <= MAX_LOGOUT_SAVE_RETRIES; retry++) {
            try {
                player.saveProfile(persist);
                return true;
            } catch (Exception failure) {
                if (retry < MAX_LOGOUT_SAVE_RETRIES) {
                    int nextRetry = retry + 1;
                    logger.warn("下线存盘失败，{} 毫秒后进行第 {}/{} 次重试: roleId={}",
                            retryDelayMillis, nextRetry, MAX_LOGOUT_SAVE_RETRIES, player.getPlayerId(), failure);
                    if (retryDelayMillis > 0L) {
                        try {
                            Thread.sleep(retryDelayMillis);
                        } catch (InterruptedException interruptedException) {
                            Thread.currentThread().interrupt();
                            return false;
                        }
                    }
                } else {
                    logger.error("下线存盘重试 {} 次后仍失败，放弃保存: roleId={}",
                            MAX_LOGOUT_SAVE_RETRIES, player.getPlayerId(), failure);
                }
            }
        }

        // 2. 重试耗尽仍未成功则返回 false
        return false;
    }

    private boolean syncCrossSnapshotToHome(Player player, DbRole snapshot) {
        // 1. 序列化最新完整 DbRole 快照并携带当前跨服节点 ID 与 transferEpoch
        int selfCrossNodeId = NodeContext.isIdentityInitialized() ? NodeContext.getNodeId().id() : 0;
        byte[] jsonBytes = RoleSnapshotCodec.encode(snapshot);

        // 2. 同步调用归属本服 SyncCrossRoleSnapshot RPC 落库并校验返回结果
        GameSyncRoleSnapshotAnswer gameSyncRoleSnapshotAnswer = Cluster.callGame(
                new NodeId(player.getSectorId()),
                stub -> stub.syncCrossRoleSnapshot(GameSyncRoleSnapshotAsk.newBuilder()
                        .setRoleId(player.getPlayerId())
                        .setCrossNodeId(selfCrossNodeId)
                        .setTransferEpoch(player.getTransferEpoch())
                        .setRoleSnapshotJson(ByteString.copyFrom(jsonBytes))
                        .build())
        );
        if (gameSyncRoleSnapshotAnswer == null || !gameSyncRoleSnapshotAnswer.getOk()) {
            logger.warn("跨服定时同步角色快照至 HomeGame 失败: roleId={}, homeSector={}服, msg={}",
                    player.getPlayerId(), player.getSectorId(),
                    gameSyncRoleSnapshotAnswer != null ? gameSyncRoleSnapshotAnswer.getMessage() : "RPC 不可达");
            return false;
        }
        return true;
    }
}
