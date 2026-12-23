package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.DamagePercentHpParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.SkillHitEffect;

/*
 功能：DAMAGE_PERCENT_HP 执行器——按目标最大/已损血量或自身最大血量千分比造成带上限的百分比伤害。
 */
public final class DamagePercentHpExecutor implements IEffectExecutor<DamagePercentHpParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.DAMAGE_PERCENT_HP;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, DamagePercentHpParam param) {
        MapEntityBase caster = ctx.getCaster();
        MapEntityBase target = ctx.getTarget();
        if (caster == null || target == null || target.isDead()) {
            return null;
        }
        long baseHp = switch (param.base()) {
            case TARGET_MAX_HP -> target.getHpMax();
            case TARGET_LOST_HP -> Math.max(0, target.getHpMax() - target.getHp());
            case SELF_MAX_HP -> caster.getHpMax();
        };
        long dmg = (baseHp * param.pct()) / 1000L;
        if (param.cap() > 0) {
            dmg = Math.min(dmg, param.cap());
        }
        int finalRaw = Math.max(1, (int) dmg);
        SkillHitEffect hit = ctx.getScene().getModCombat().getDamageEngine().settleDamage(
                ctx, caster, target, param.damageType(), finalRaw,
                0, 0, 0, false, false, false
        );
        if (hit != null) {
            ctx.getOutHits().add(hit);
        }
        return null;
    }
}
