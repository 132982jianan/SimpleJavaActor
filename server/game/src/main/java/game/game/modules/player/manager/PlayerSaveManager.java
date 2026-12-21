package game.game.modules.player.manager;

import game.common.actor.ActorManagerService;
import game.common.concurrent.VirtualExecutors;
import game.common.db.DbRole;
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
 功能：在线角色主档脏存盘管理器；每 5 分钟向 PlayerActor 投递存盘检查消息，下线时强制重试落库至本服 mmo_sN.Role。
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

    public boolean saveChangedProfile(Player player) {
        return player.saveIfChanged(Db.dbRole::replace);
    }

    public boolean saveProfileOnLogout(Player player) {
        return saveProfileOnLogout(player, Db.dbRole::replace, LOGOUT_RETRY_DELAY_MILLIS);
    }

    public boolean saveProfileOnLogout(Player player, Predicate<DbRole> persist, long retryDelayMillis) {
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
                        } catch (InterruptedException ex) {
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
        return false;
    }
}
