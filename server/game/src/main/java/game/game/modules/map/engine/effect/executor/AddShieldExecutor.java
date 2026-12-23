package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.AddShieldParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;

/*
 功能：ADD_SHIELD 执行器——向目标登记吸收护盾，与所属 Buff 实例绑定并在 Buff 移除时自动回滚。
 */
public final class AddShieldExecutor implements IEffectExecutor<AddShieldParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.ADD_SHIELD;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, AddShieldParam param) {
        MapEntityBase target = ctx.getTarget();
        if (target == null || target.isDead()) {
            return null;
        }
        MapEntityBase caster = ctx.getCaster() != null ? ctx.getCaster() : target;
        long amount = param.flat()
                + (caster.getAttack() * (long) param.atkPct()) / 1000L
                + (target.getHpMax() * (long) param.maxHpPct()) / 1000L;
        int finalAmount = Math.max(1, (int) (amount * ctx.getBuffLayer()));
        int buffInstanceId = ctx.getBuffInstanceId();
        target.getBuffs().addShield(buffInstanceId, finalAmount, ctx.getBuffExpireAtMillis());
        return () -> target.getBuffs().removeShield(buffInstanceId);
    }
}
