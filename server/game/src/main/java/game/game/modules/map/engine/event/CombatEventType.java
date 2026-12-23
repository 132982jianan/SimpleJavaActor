package game.game.modules.map.engine.event;

/*
 功能：场景内同步战斗事件类型枚举（供被动技能与 Buff 触发器监听）。
 */
public enum CombatEventType {
    ON_HIT,
    ON_CRIT,
    ON_DAMAGED,
    ON_BEFORE_FATAL,
    ON_KILL
}
