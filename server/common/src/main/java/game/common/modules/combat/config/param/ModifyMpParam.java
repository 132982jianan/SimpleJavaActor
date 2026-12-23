package game.common.modules.combat.config.param;

import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;

/*
 功能：MODIFY_MP 参数（flat, maxMpPct）。
 */
public record ModifyMpParam(int flat, int maxMpPct) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.MODIFY_MP;
    }

    public static ModifyMpParam compile(EffectParamReader reader) {
        int flat = reader.optionalInt(0, 0);
        int maxMpPct = reader.optionalInt(1, 0);
        return new ModifyMpParam(flat, maxMpPct);
    }
}
