package game.game.modules.event.model;

import game.game.modules.player.model.Player;

/*
 功能：在线玩家依托客户端心跳触发的分钟级节流事件。
 */
public record PlayerMinuteHeartbeatEventData(
        Player player,
        long nowMillis
) implements IPlayerEventData {
    @Override
    public Player getPlayer() {
        return player;
    }
}
