package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;
import game.common.modules.combat.config.NumericLayer;
import game.common.modules.combat.config.NumericType;

/*
 功能：MODIFY_NUMERIC 参数（numericType, layer, value）。
 */
public record ModifyNumericParam(NumericType numericType, NumericLayer layer, int value) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.MODIFY_NUMERIC;
    }

    public static ModifyNumericParam compile(EffectParamReader reader) {
        NumericType numericType = reader.requireEnum(0, NumericType.class, "numericType");
        if (numericType.isStateFlag()) {
            throw new IllegalArgumentException("EffectConfig[" + reader.getEffectId() + "] MODIFY_NUMERIC 不支持状态位: " + numericType);
        }
        NumericLayer layer = reader.requireEnum(1, NumericLayer.class, "layer");
        if (layer == NumericLayer.BASE) {
            throw new IllegalArgumentException("EffectConfig[" + reader.getEffectId() + "] MODIFY_NUMERIC 禁止直接修改 BASE 层");
        }
        int value = reader.requireInt(2, "value");
        return new ModifyNumericParam(numericType, layer, value);
    }
}
