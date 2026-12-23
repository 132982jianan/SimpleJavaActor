package game.common.modules.combat.config.param;

import game.common.modules.combat.config.DamageType;
import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：DAMAGE_CALC 参数（damageType, coef, flat, bonusCrit, ignoreArmor, lifesteal, executePerLost, executeCritBelowPct）。
 */
public record DamageCalcParam(
        DamageType damageType,
        int coef,
        int flat,
        int bonusCrit,
        int ignoreArmor,
        int lifesteal,
        int executePerLost,
        int executeCritBelowPct
) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.DAMAGE_CALC;
    }

    public static DamageCalcParam compile(EffectParamReader reader) {
        DamageType damageType = reader.requireEnum(0, DamageType.class, "damageType");
        int coef = reader.requireInt(1, "coef");
        int flat = reader.optionalInt(2, 0);
        int bonusCrit = reader.optionalInt(3, 0);
        int ignoreArmor = reader.optionalInt(4, 0);
        int lifesteal = reader.optionalInt(5, 0);
        int executePerLost = reader.optionalInt(6, 0);
        int executeCritBelowPct = reader.optionalInt(7, 0);
        return new DamageCalcParam(damageType, coef, flat, bonusCrit, ignoreArmor, lifesteal, executePerLost, executeCritBelowPct);
    }
}
