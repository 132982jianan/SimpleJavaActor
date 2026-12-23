package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.NumericType;
import game.common.modules.combat.config.param.SetStateFlagParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;

/*
 功能：SET_STATE_FLAG 执行器——增减目标控制/特殊状态位引用计数，触发 STUN/ROOT 清路径与 STUN/SILENCE 打断施法。
 */
public final class SetStateFlagExecutor implements IEffectExecutor<SetStateFlagParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.SET_STATE_FLAG;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, SetStateFlagParam param) {
        MapEntityBase target = ctx.getTarget();
        if (target == null) {
            return null;
        }
        NumericType stateType = param.stateType();
        int count = param.count();
        target.getNumeric().addStateRef(stateType, count);
        if (stateType == NumericType.STATE_STUN || stateType == NumericType.STATE_ROOT) {
            target.getPath().clear();
        }
        if (stateType == NumericType.STATE_STUN || stateType == NumericType.STATE_SILENCE) {
            ctx.getScene().getModCombat().interruptCastOnControl(target);
        }
        return () -> target.getNumeric().addStateRef(stateType, -count);
    }
}
