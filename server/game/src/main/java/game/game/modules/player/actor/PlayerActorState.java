package game.game.modules.player.actor;

import game.common.actor.ActorStateBase;
import game.game.modules.player.model.Player;
import lombok.AllArgsConstructor;
import lombok.Getter;

/*
 功能：PlayerActor 独占内存状态容器。
 */
@Getter
@AllArgsConstructor
public final class PlayerActorState implements ActorStateBase<PlayerActorId> {
    private final Player player;
}
