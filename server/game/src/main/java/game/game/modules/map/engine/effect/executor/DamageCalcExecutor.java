package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.DamageType;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.DamageCalcParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.SkillHitEffect;

/*
 功能：DAMAGE_CALC 执行器——按攻防系数、固定值、斩杀增伤与残血必暴计算原始伤害并提交统一伤害管线。
 */
public final class DamageCalcExecutor implements IEffectExecutor<DamageCalcParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.DAMAGE_CALC;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, DamageCalcParam param) {
        MapEntityBase caster = ctx.getCaster();
        MapEntityBase target = ctx.getTarget();
        if (caster == null || target == null || target.isDead()) {
            return null;
        }
        int baseAtk = param.damageType() == DamageType.MAGIC ? caster.getMagicAttack() : caster.getAttack();
        double raw = ((baseAtk * (long) param.coef()) / 1000.0 + param.flat()) * ctx.getBuffLayer();

        int bonusCrit = param.bonusCrit();
        int hpMax = Math.max(1, target.getHpMax());
        int hpPct = (int) ((target.getHp() * 100L) / hpMax);
        if (param.executePerLost() > 0) {
            int lostPct = Math.max(0, 100 - hpPct);
            raw = raw * (1000.0 + lostPct * param.executePerLost()) / 1000.0;
        }
        if (param.executeCritBelowPct() > 0 && hpPct < param.executeCritBelowPct()) {
            bonusCrit = 1000;
        }

        int rawDamage = Math.max(1, (int) Math.round(raw));
        boolean canDodge = ctx.getBuffInstanceId() == 0;
        SkillHitEffect hit = ctx.getScene().getModCombat().getDamageEngine().settleDamage(
                ctx, caster, target, param.damageType(), rawDamage,
                bonusCrit, param.ignoreArmor(), param.lifesteal(),
                false, canDodge, true
        );
        if (hit != null) {
            ctx.getOutHits().add(hit);
        }
        return null;
    }
}
