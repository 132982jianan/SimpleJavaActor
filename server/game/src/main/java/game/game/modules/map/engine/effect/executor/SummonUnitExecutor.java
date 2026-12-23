package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.SummonUnitParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;

/*
 功能：SUMMON_UNIT 执行器——在施法者附近召唤独立召唤物实体（继承主人攻血，超上限自动替换最早召唤物）。
 */
public final class SummonUnitExecutor implements IEffectExecutor<SummonUnitParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.SUMMON_UNIT;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, SummonUnitParam param) {
        MapEntityBase caster = ctx.getCaster();
        if (caster == null || caster.isDead()) {
            return null;
        }
        ctx.getScene().getModCombat().spawnSummon(caster, param, ctx.getNowMillis());
        return null;
    }
}
