package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;
import java.util.List;

/*
 功能：SPAWN_DOT_ZONE 参数（anchor, radius, durationMs, intervalMs, tickEffectIds, tickBuffIds, faction）。
 */
public record SpawnDotZoneParam(
        AnchorKind anchor,
        int radius,
        int durationMs,
        int intervalMs,
        List<Integer> tickEffectIds,
        List<Integer> tickBuffIds,
        FactionKind faction
) implements IEffectParam {
    public enum AnchorKind {
        GROUND,
        FOLLOW,
        TARGET
    }

    public enum FactionKind {
        ENEMY,
        ALLY
    }

    @Override
    public EffectType getEffectType() {
        return EffectType.SPAWN_DOT_ZONE;
    }

    public static SpawnDotZoneParam compile(EffectParamReader reader) {
        AnchorKind anchor = reader.requireEnum(0, AnchorKind.class, "anchor");
        int radius = reader.requireInt(1, "radius");
        int durationMs = reader.optionalInt(2, 0);
        int intervalMs = reader.optionalInt(3, 0);
        List<Integer> tickEffectIds = reader.optionalIntList(4);
        List<Integer> tickBuffIds = reader.optionalIntList(5);
        FactionKind faction = reader.optionalEnum(6, FactionKind.class, FactionKind.ENEMY);
        return new SpawnDotZoneParam(anchor, radius, durationMs, intervalMs, tickEffectIds, tickBuffIds, faction);
    }
}
