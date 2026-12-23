package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;
import java.util.List;

/*
 功能：SPAWN_TRAP 参数（triggerRadius, effectRadius, armDelayMs, durationMs, maxTraps, triggerEffectIds, triggerBuffIds）。
 */
public record SpawnTrapParam(
        int triggerRadius,
        int effectRadius,
        int armDelayMs,
        int durationMs,
        int maxTraps,
        List<Integer> triggerEffectIds,
        List<Integer> triggerBuffIds
) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.SPAWN_TRAP;
    }

    public static SpawnTrapParam compile(EffectParamReader reader) {
        int triggerRadius = reader.requireInt(0, "triggerRadius");
        int effectRadius = reader.requireInt(1, "effectRadius");
        int armDelayMs = Math.max(0, reader.optionalInt(2, 0));
        int durationMs = reader.requireInt(3, "durationMs");
        int maxTraps = Math.max(1, reader.optionalInt(4, 3));
        List<Integer> triggerEffectIds = reader.optionalIntList(5);
        List<Integer> triggerBuffIds = reader.optionalIntList(6);
        return new SpawnTrapParam(triggerRadius, effectRadius, armDelayMs, durationMs, maxTraps, triggerEffectIds, triggerBuffIds);
    }
}
