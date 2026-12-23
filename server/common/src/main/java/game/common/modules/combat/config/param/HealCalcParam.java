package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：HEAL_CALC 参数（coef, flat, maxHpPct）。
 */
public record HealCalcParam(int coef, int flat, int maxHpPct) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.HEAL_CALC;
    }

    public static HealCalcParam compile(EffectParamReader reader) {
        int coef = reader.optionalInt(0, 0);
        int flat = reader.optionalInt(1, 0);
        int maxHpPct = reader.optionalInt(2, 0);
        return new HealCalcParam(coef, flat, maxHpPct);
    }
}
