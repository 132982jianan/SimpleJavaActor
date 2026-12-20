package game.game.modules.event.model;

import game.game.modules.player.model.Player;
import java.time.LocalDate;

/*
 功能：玩家登录或跨日模块数据同步事件。
 */
public record PlayerSyncModuleDataEventData(
        Player player,
        boolean login,
        LocalDate day
) implements IPlayerEventData {
    @Override
    public Player getPlayer() {
        return player;
    }
}
