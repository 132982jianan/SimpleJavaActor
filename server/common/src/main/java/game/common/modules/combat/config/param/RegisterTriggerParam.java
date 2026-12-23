package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;
import java.util.List;

/*
 功能：REGISTER_TRIGGER 参数（eventType, chance, internalCdMs, skillIdFilter, triggerEffectIds）。
 */
public record RegisterTriggerParam(
        String eventType,
        int chance,
        int internalCdMs,
        int skillIdFilter,
        List<Integer> triggerEffectIds
) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.REGISTER_TRIGGER;
    }

    public static RegisterTriggerParam compile(EffectParamReader reader) {
        String eventType = reader.requireString(0, "eventType").toUpperCase();
        if (!"ON_HIT".equals(eventType)
                && !"ON_CRIT".equals(eventType)
                && !"ON_DAMAGED".equals(eventType)
                && !"ON_BEFORE_FATAL".equals(eventType)
                && !"ON_KILL".equals(eventType)) {
            throw new IllegalArgumentException(
                    "EffectConfig[" + reader.getEffectId() + "] REGISTER_TRIGGER 非法 eventType: " + eventType
            );
        }
        int chance = reader.optionalInt(1, 1000);
        int internalCdMs = Math.max(0, reader.optionalInt(2, 0));
        int skillIdFilter = Math.max(0, reader.optionalInt(3, 0));
        List<Integer> triggerEffectIds = reader.requireIntList(4, "triggerEffectIds");
        return new RegisterTriggerParam(eventType, chance, internalCdMs, skillIdFilter, triggerEffectIds);
    }
}
