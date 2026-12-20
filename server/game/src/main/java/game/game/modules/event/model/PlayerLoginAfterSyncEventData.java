package game.game.modules.event.model;

import game.game.modules.player.model.Player;

/*
 功能：玩家登录或跨日同步完成后的后置处理事件。
 */
public record PlayerLoginAfterSyncEventData(
        Player player,
        boolean login
) implements IPlayerEventData {
    @Override
    public Player getPlayer() {
        return player;
    }
}
