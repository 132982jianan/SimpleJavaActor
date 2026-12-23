package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：ADD_BUFF 参数（buffId, layer, durationOverrideMs, chance）。
 */
public record AddBuffParam(int buffId, int layer, int durationOverrideMs, int chance) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.ADD_BUFF;
    }

    public static AddBuffParam compile(EffectParamReader reader) {
        int buffId = reader.requireInt(0, "buffId");
        int layer = Math.max(1, reader.optionalInt(1, 1));
        int durationOverrideMs = reader.optionalInt(2, 0);
        int chance = reader.optionalInt(3, 1000);
        return new AddBuffParam(buffId, layer, durationOverrideMs, chance);
    }
}
