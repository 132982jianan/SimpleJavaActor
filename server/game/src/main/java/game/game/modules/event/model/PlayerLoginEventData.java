package game.game.modules.event.model;

import game.game.modules.player.model.Player;
import java.time.LocalDate;

/*
 功能：玩家登录或在线跨日初始化事件。
 */
public record PlayerLoginEventData(
        Player player,
        boolean newDay,
        long nowMillis,
        LocalDate day,
        boolean login
) implements IPlayerEventData {
    @Override
    public Player getPlayer() {
        return player;
    }
}
