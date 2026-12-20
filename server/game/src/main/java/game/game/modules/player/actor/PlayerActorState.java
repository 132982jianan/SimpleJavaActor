package game.game.modules.player.actor;

import game.common.actor.ActorStateBase;
import game.game.modules.player.model.Player;

/*
 功能：PlayerActor 独占内存状态容器。
 */
public final class PlayerActorState implements ActorStateBase<PlayerActorId> {
    private final Player player;

    public PlayerActorState(Player player) {
        this.player = player;
    }

    public Player getPlayer() {
        return player;
    }
}
