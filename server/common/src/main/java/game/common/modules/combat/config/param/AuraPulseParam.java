package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：AURA_PULSE 参数（radius, faction, buffId）。
 */
public record AuraPulseParam(int radius, FactionKind faction, int buffId) implements IEffectParam {
    public enum FactionKind {
        ALLY,
        ENEMY
    }

    @Override
    public EffectType getEffectType() {
        return EffectType.AURA_PULSE;
    }

    public static AuraPulseParam compile(EffectParamReader reader) {
        int radius = reader.requireInt(0, "radius");
        FactionKind faction = reader.requireEnum(1, FactionKind.class, "faction");
        int buffId = reader.requireInt(2, "buffId");
        return new AuraPulseParam(radius, faction, buffId);
    }
}
