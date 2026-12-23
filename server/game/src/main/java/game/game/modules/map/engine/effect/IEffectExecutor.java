package game.game.modules.map.engine.effect;

import game.common.modules.combat.config.IEffectParam;

/*
 功能：战斗原子效果执行器接口，每种 EffectType 对应一个独立无状态执行器实现。
 */
public interface IEffectExecutor<P extends IEffectParam> {
    game.common.modules.combat.config.EffectType getEffectType();

    IRevertibleEffect execute(EffectContext ctx, P param);
}
