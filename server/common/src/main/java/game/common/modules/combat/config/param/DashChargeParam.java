package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：DASH_CHARGE 参数（maxDist, stopBefore）。
 */
public record DashChargeParam(int maxDist, int stopBefore) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.DASH_CHARGE;
    }

    public static DashChargeParam compile(EffectParamReader reader) {
        int maxDist = reader.requireInt(0, "maxDist");
        int stopBefore = Math.max(0, reader.optionalInt(1, 60));
        return new DashChargeParam(maxDist, stopBefore);
    }
}
