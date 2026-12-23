package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：ADD_SHIELD 参数（flat, atkPct, maxHpPct）。
 */
public record AddShieldParam(int flat, int atkPct, int maxHpPct) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.ADD_SHIELD;
    }

    public static AddShieldParam compile(EffectParamReader reader) {
        int flat = reader.optionalInt(0, 0);
        int atkPct = reader.optionalInt(1, 0);
        int maxHpPct = reader.optionalInt(2, 0);
        return new AddShieldParam(flat, atkPct, maxHpPct);
    }
}
