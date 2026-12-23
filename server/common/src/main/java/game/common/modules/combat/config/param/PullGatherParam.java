package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：PULL_GATHER 参数（pullRatio, origin）。
 */
public record PullGatherParam(int pullRatio, OriginKind origin) implements IEffectParam {
    public enum OriginKind {
        CASTER,
        CENTER
    }

    @Override
    public EffectType getEffectType() {
        return EffectType.PULL_GATHER;
    }

    public static PullGatherParam compile(EffectParamReader reader) {
        int pullRatio = reader.requireInt(0, "pullRatio");
        OriginKind origin = reader.optionalEnum(1, OriginKind.class, OriginKind.CENTER);
        return new PullGatherParam(pullRatio, origin);
    }
}
