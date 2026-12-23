package game.game.modules.map.engine.effect;

/*
 功能：可回滚效果句柄（由修改属性、设置状态位、护盾、事件触发器等效果返回，Buff 移除或重算时精确回滚）。
 */
@FunctionalInterface
public interface IRevertibleEffect {
    void revert();
}
