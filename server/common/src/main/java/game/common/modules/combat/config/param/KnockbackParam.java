package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：KNOCKBACK 参数（distance, origin, wallStunBuffId）。
 */
public record KnockbackParam(int distance, OriginKind origin, int wallStunBuffId) implements IEffectParam {
    public enum OriginKind {
        CASTER,
        CENTER
    }

    @Override
    public EffectType getEffectType() {
        return EffectType.KNOCKBACK;
    }

    public static KnockbackParam compile(EffectParamReader reader) {
        int distance = reader.requireInt(0, "distance");
        OriginKind origin = reader.optionalEnum(1, OriginKind.class, OriginKind.CASTER);
        int wallStunBuffId = reader.optionalInt(2, 0);
        return new KnockbackParam(distance, origin, wallStunBuffId);
    }
}
