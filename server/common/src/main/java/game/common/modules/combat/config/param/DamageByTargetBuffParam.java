package game.common.modules.combat.config.param;

import game.common.modules.combat.config.DamageType;
import game.common.modules.combat.config.EffectParamReader;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;
import java.util.List;

/*
 功能：DAMAGE_BY_TARGET_BUFF 参数（buffIds, coefWithBuff, coefPerLayer, consume, damageType, coefWithoutBuff, bonusCritWithBuff）。
 */
public record DamageByTargetBuffParam(
        List<Integer> buffIds,
        int coefWithBuff,
        int coefPerLayer,
        boolean consume,
        DamageType damageType,
        int coefWithoutBuff,
        int bonusCritWithBuff
) implements IEffectParam {
    @Override
    public EffectType getEffectType() {
        return EffectType.DAMAGE_BY_TARGET_BUFF;
    }

    public static DamageByTargetBuffParam compile(EffectParamReader reader) {
        List<Integer> buffIds = reader.requireIntList(0, "buffIds");
        int coefWithBuff = reader.optionalInt(1, 0);
        int coefPerLayer = reader.optionalInt(2, 0);
        boolean consume = reader.optionalBoolInt(3, false);
        DamageType damageType = reader.optionalEnum(4, DamageType.class, DamageType.TRUE);
        int coefWithoutBuff = reader.optionalInt(5, 0);
        int bonusCritWithBuff = reader.optionalInt(6, 0);
        return new DamageByTargetBuffParam(buffIds, coefWithBuff, coefPerLayer, consume, damageType, coefWithoutBuff, bonusCritWithBuff);
    }
}
