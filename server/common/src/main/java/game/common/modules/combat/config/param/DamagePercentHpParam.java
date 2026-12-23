package game.common.modules.combat.config.param;

import game.common.modules.combat.config.DamageType;
import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：DAMAGE_PERCENT_HP 参数（base, pct, cap, damageType）。
 */
public record DamagePercentHpParam(
        BaseKind base,
        int pct,
        int cap,
        DamageType damageType
) implements IEffectParam {
    public enum BaseKind {
        TARGET_MAX_HP,
        TARGET_LOST_HP,
        SELF_MAX_HP
    }

    @Override
    public EffectType getEffectType() {
        return EffectType.DAMAGE_PERCENT_HP;
    }

    public static DamagePercentHpParam compile(EffectParamReader reader) {
        BaseKind base = reader.requireEnum(0, BaseKind.class, "base");
        int pct = reader.requireInt(1, "pct");
        int cap = reader.optionalInt(2, 0);
        DamageType damageType = reader.optionalEnum(3, DamageType.class, DamageType.TRUE);
        return new DamagePercentHpParam(base, pct, cap, damageType);
    }
}
