package game.game.modules.map.engine.event;

/*
 功能：场景同步战斗事件监听器接口（返回 true 表示本次监听成功触发）。
 */
@FunctionalInterface
public interface ICombatEventListener {
    boolean onEvent(CombatEvent event);
}
