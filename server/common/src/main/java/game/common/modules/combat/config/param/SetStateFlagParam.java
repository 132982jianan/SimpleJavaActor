package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;
import game.common.modules.combat.config.NumericType;

/*
 功能：SET_STATE_FLAG 参数（stateType, count）。
 */
public record SetStateFlagParam(NumericType stateType, int count) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.SET_STATE_FLAG;
    }

    public static SetStateFlagParam compile(EffectParamReader reader) {
        NumericType stateType = reader.requireEnum(0, NumericType.class, "stateType");
        if (!stateType.isStateFlag()) {
            throw new IllegalArgumentException("EffectConfig[" + reader.getEffectId() + "] SET_STATE_FLAG 仅允许状态位枚举: " + stateType);
        }
        int count = reader.optionalInt(1, 1);
        if (count <= 0) {
            throw new IllegalArgumentException("EffectConfig[" + reader.getEffectId() + "] SET_STATE_FLAG count 必须 > 0");
        }
        return new SetStateFlagParam(stateType, count);
    }
}
