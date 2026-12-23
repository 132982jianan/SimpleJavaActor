package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.DispelBuffParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;

/*
 功能：DISPEL_BUFF 执行器——驱散目标 dispelPriority > 0 的指定类型 Buff（原因 DISPEL，不触发 expireEffects）。
 */
public final class DispelBuffExecutor implements IEffectExecutor<DispelBuffParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.DISPEL_BUFF;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, DispelBuffParam param) {
        MapEntityBase target = ctx.getTarget();
        if (target == null || target.isDead()) {
            return null;
        }
        target.getBuffs().dispel(
                ctx.getScene(),
                param.kind(),
                param.maxCount(),
                param.specificBuffId(),
                ctx.getNowMillis(),
                ctx.getChainDepth(),
                ctx.getOutHits()
        );
        return null;
    }
}
