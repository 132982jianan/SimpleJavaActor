package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：TELEPORT 参数（maxDist, mode）。
 */
public record TeleportParam(int maxDist, TeleportMode mode) implements IEffectParam {
    public enum TeleportMode {
        POINT,
        DIRECTION
    }

    @Override
    public EffectType getEffectType() {
        return EffectType.TELEPORT;
    }

    public static TeleportParam compile(EffectParamReader reader) {
        int maxDist = reader.requireInt(0, "maxDist");
        TeleportMode mode = reader.optionalEnum(1, TeleportMode.class, TeleportMode.POINT);
        return new TeleportParam(maxDist, mode);
    }
}
