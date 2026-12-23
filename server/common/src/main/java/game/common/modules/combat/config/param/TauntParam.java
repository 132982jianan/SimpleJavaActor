package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：TAUNT 参数（radius, durationMs）。
 */
public record TauntParam(int radius, int durationMs) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.TAUNT;
    }

    public static TauntParam compile(EffectParamReader reader) {
        int radius = reader.requireInt(0, "radius");
        int durationMs = reader.requireInt(1, "durationMs");
        return new TauntParam(radius, durationMs);
    }
}
