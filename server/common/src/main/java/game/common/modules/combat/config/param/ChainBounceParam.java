package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：CHAIN_BOUNCE 参数（maxBounces, bounceRadius, decay, effectId, allowRepeat, firstTargetBuffId）。
 */
public record ChainBounceParam(
        int maxBounces,
        int bounceRadius,
        int decay,
        int effectId,
        boolean allowRepeat,
        int firstTargetBuffId
) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.CHAIN_BOUNCE;
    }

    public static ChainBounceParam compile(EffectParamReader reader) {
        int maxBounces = Math.max(1, reader.requireInt(0, "maxBounces"));
        int bounceRadius = reader.requireInt(1, "bounceRadius");
        int decay = Math.max(0, reader.optionalInt(2, 0));
        int effectId = reader.requireInt(3, "effectId");
        boolean allowRepeat = reader.optionalBoolInt(4, false);
        int firstTargetBuffId = reader.optionalInt(5, 0);
        return new ChainBounceParam(maxBounces, bounceRadius, decay, effectId, allowRepeat, firstTargetBuffId);
    }
}
