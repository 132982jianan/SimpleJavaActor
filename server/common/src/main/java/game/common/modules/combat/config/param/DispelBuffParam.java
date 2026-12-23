package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：DISPEL_BUFF 参数（kind, maxCount, specificBuffId）。
 */
public record DispelBuffParam(DispelKind kind, int maxCount, int specificBuffId) implements IEffectParam {
    public enum DispelKind {
        POSITIVE,
        NEGATIVE,
        CONTROL,
        DEBUFF_ALL
    }

    @Override
    public EffectType getEffectType() {
        return EffectType.DISPEL_BUFF;
    }

    public static DispelBuffParam compile(EffectParamReader reader) {
        DispelKind kind = reader.requireEnum(0, DispelKind.class, "kind");
        int maxCount = Math.max(1, reader.optionalInt(1, 1));
        int specificBuffId = reader.optionalInt(2, 0);
        return new DispelBuffParam(kind, maxCount, specificBuffId);
    }
}
