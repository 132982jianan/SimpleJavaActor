package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.HealCalcParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.SkillHitEffect;

/*
 功能：HEAL_CALC 执行器——综合攻击系数、固定值与最大血量千分比执行统一治疗结算。
 */
public final class HealCalcExecutor implements IEffectExecutor<HealCalcParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.HEAL_CALC;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, HealCalcParam param) {
        MapEntityBase caster = ctx.getCaster();
        MapEntityBase target = ctx.getTarget();
        if (target == null || target.isDead()) {
            return null;
        }
        int baseAtk = caster != null ? caster.getMagicAttack() : target.getMagicAttack();
        long raw = (baseAtk * (long) param.coef()) / 1000L
                + param.flat()
                + (target.getHpMax() * (long) param.maxHpPct()) / 1000L;
        int totalHeal = Math.max(1, (int) (raw * ctx.getBuffLayer()));
        SkillHitEffect hit = ctx.getScene().getModCombat().getDamageEngine().settleHeal(ctx.getScene(), caster, target, totalHeal);
        if (hit != null) {
            ctx.getOutHits().add(hit);
        }
        return null;
    }
}
