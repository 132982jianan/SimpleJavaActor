package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.DamageType;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.DamageByTargetBuffParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.buff.BuffRemoveReason;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.SkillHitEffect;

/*
 功能：DAMAGE_BY_TARGET_BUFF 执行器——按目标指定 Buff 是否存在或总层数计算联动伤害，支持引爆后消耗这些 Buff。
 */
public final class DamageByTargetBuffExecutor implements IEffectExecutor<DamageByTargetBuffParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.DAMAGE_BY_TARGET_BUFF;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, DamageByTargetBuffParam param) {
        MapEntityBase caster = ctx.getCaster();
        MapEntityBase target = ctx.getTarget();
        if (caster == null || target == null || target.isDead()) {
            return null;
        }
        int totalLayers = target.getBuffs().getTotalLayers(param.buffIds());
        int totalCoef;
        int bonusCrit = 0;
        if (totalLayers > 0) {
            totalCoef = param.coefWithBuff() + param.coefPerLayer() * totalLayers;
            bonusCrit = param.bonusCritWithBuff();
        } else {
            totalCoef = param.coefWithoutBuff();
        }
        if (totalCoef <= 0) {
            return null;
        }

        if (totalLayers > 0 && param.consume()) {
            for (int buffId : param.buffIds()) {
                target.getBuffs().removeAllByConfigId(
                        ctx.getScene(), buffId, BuffRemoveReason.MANUAL,
                        ctx.getNowMillis(), ctx.getChainDepth(), ctx.getOutHits()
                );
            }
        }

        int baseAtk = param.damageType() == DamageType.MAGIC ? caster.getMagicAttack() : caster.getAttack();
        int rawDamage = Math.max(1, (int) ((baseAtk * (long) totalCoef) / 1000L));
        SkillHitEffect hit = ctx.getScene().getModCombat().getDamageEngine().settleDamage(
                ctx, caster, target, param.damageType(), rawDamage,
                bonusCrit, 0, 0, false, false, true
        );
        if (hit != null) {
            ctx.getOutHits().add(hit);
        }
        return null;
    }
}
