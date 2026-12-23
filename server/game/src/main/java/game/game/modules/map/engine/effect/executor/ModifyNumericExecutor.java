package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.ModifyNumericParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;

/*
 功能：MODIFY_NUMERIC 执行器——按 Buff 层数增减目标分层数值槽位，返回精确回滚句柄。
 */
public final class ModifyNumericExecutor implements IEffectExecutor<ModifyNumericParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.MODIFY_NUMERIC;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, ModifyNumericParam param) {
        MapEntityBase target = ctx.getTarget();
        if (target == null) {
            return null;
        }
        int delta = param.value() * ctx.getBuffLayer();
        target.getNumeric().modify(param.numericType(), param.layer(), delta);
        return () -> target.getNumeric().modify(param.numericType(), param.layer(), -delta);
    }
}
