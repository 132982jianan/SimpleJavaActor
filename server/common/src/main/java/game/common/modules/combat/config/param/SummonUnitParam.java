package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：SUMMON_UNIT 参数（summonConfigId, durationMs, maxCount, inheritAtkPct, inheritHpPct）。
 */
public record SummonUnitParam(
        int summonConfigId,
        int durationMs,
        int maxCount,
        int inheritAtkPct,
        int inheritHpPct
) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.SUMMON_UNIT;
    }

    public static SummonUnitParam compile(EffectParamReader reader) {
        int summonConfigId = reader.requireInt(0, "summonConfigId");
        int durationMs = Math.max(0, reader.optionalInt(1, 0));
        int maxCount = Math.max(0, reader.optionalInt(2, 0));
        int inheritAtkPct = Math.max(0, reader.optionalInt(3, 0));
        int inheritHpPct = Math.max(0, reader.optionalInt(4, 0));
        return new SummonUnitParam(summonConfigId, durationMs, maxCount, inheritAtkPct, inheritHpPct);
    }
}
