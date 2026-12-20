package game.game.modules.event.model;

import game.common.modules.event.model.IEventData;
import game.game.modules.player.model.Player;

/*
 功能：Game 玩家域事件基础接口，所有玩家事件均携带当前邮箱独占的 Player 对象。
 */
public interface IPlayerEventData extends IEventData {
    Player getPlayer();
}
