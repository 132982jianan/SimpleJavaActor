package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：REDUCE_COOLDOWN 参数（scope: ALL 或指定技能 ID, reduceMs, reducePct）。
 */
public record ReduceCooldownParam(boolean allSkills, int targetSkillId, int reduceMs, int reducePct) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.REDUCE_COOLDOWN;
    }

    public static ReduceCooldownParam compile(EffectParamReader reader) {
        String scope = reader.requireString(0, "scope");
        boolean allSkills = "ALL".equalsIgnoreCase(scope);
        int targetSkillId = 0;
        if (!allSkills) {
            try {
                targetSkillId = Integer.parseInt(scope);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(
                        "EffectConfig[" + reader.getEffectId() + "] REDUCE_COOLDOWN scope 必须为 ALL 或技能 ID: " + scope, ex
                );
            }
        }
        int reduceMs = Math.max(0, reader.optionalInt(1, 0));
        int reducePct = Math.max(0, reader.optionalInt(2, 0));
        return new ReduceCooldownParam(allSkills, targetSkillId, reduceMs, reducePct);
    }
}
