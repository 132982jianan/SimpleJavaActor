package game.game.modules.player.manager;

import game.common.actor.ActorManagerService;
import game.common.concurrent.VirtualExecutors;
import game.common.db.DbPlayer;
import game.common.log.CallOrigin;
import game.common.mongo.Db;
import game.common.service.IService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.actor.PlayerActorId;
import game.game.modules.player.model.Player;
import game.rpc.proto.PlayerSaveProfileAsk;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：在线玩家主档脏存盘管理器；每 5 分钟向 PlayerActor 投递存盘检查消息，下线时强制重试落库。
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
     功能：从玩家上线开始每 5 分钟投递一次存盘检查消息，Actor 关闭时取消定时任务。
     */
    public void scheduleProfileSave(PlayerActor actor) {
        PlayerActorId playerId = actor.getActorId();
        ScheduledFuture<?> future = VirtualExecutors.scheduleAtFixedRate(
                () -> CallOrigin.runWithComponentOrigin(
                        "PlayerSaveManager",
                        () -> actorManagerService.postProto(playerId, PlayerSaveProfileAsk.getDefaultInstance())
                ),
                SAVE_INTERVAL_MILLIS,
                SAVE_INTERVAL_MILLIS,
                TimeUnit.MILLISECONDS
        );
        actor.onClose(() -> future.cancel(false));
    }

    /*
     功能：在玩家邮箱内保存已变更的主档，未变更时跳过写入，失败时保留未保存快照供下次重试。
     */
    public boolean saveChangedProfile(Player player) {
        return player.saveIfChanged(Db.dbPlayer::replace);
    }

    /*
     功能：下线时强制写入最终快照，默认持久化至 MongoDB Player 集合。
     */
    public boolean saveProfileOnLogout(Player player) {
        return saveProfileOnLogout(player, Db.dbPlayer::replace, LOGOUT_RETRY_DELAY_MILLIS);
    }

    /*
     功能：下线时强制写入最终快照；存储暂时不可用时最多重试 5 次，全部失败则记录错误日志并结束。
     */
    public boolean saveProfileOnLogout(Player player, Predicate<DbPlayer> persist, long retryDelayMillis) {
        for (int retry = 0; retry <= MAX_LOGOUT_SAVE_RETRIES; retry++) {
            try {
                player.saveProfile(persist);
                return true;
            } catch (Exception failure) {
                if (retry < MAX_LOGOUT_SAVE_RETRIES) {
                    int nextRetry = retry + 1;
                    logger.warn(
                            "下线存盘失败，{} 毫秒后进行第 {}/{} 次重试: playerId={}",
                            retryDelayMillis,
                            nextRetry,
                            MAX_LOGOUT_SAVE_RETRIES,
                            player.getPlayerId(),
                            failure
                    );
                    if (retryDelayMillis > 0L) {
                        try {
                            Thread.sleep(retryDelayMillis);
                        } catch (InterruptedException ex) {
                            Thread.currentThread().interrupt();
                            return false;
                        }
                    }
                } else {
                    logger.error(
                            "下线存盘重试 {} 次后仍失败，放弃保存: playerId={}",
                            MAX_LOGOUT_SAVE_RETRIES,
                            player.getPlayerId(),
                            failure
                    );
                }
            }
        }
        return false;
    }
}
