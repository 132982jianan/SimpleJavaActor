package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.AuraPulseParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import java.util.List;

/*
 功能：AURA_PULSE 执行器——以持有者为中心向半径内友方（自己+同队+自己召唤物）或敌方刷新短效光环 Buff。
 */
public final class AuraPulseExecutor implements IEffectExecutor<AuraPulseParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.AURA_PULSE;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, AuraPulseParam param) {
        MapEntityBase owner = ctx.getTarget();
        if (owner == null || owner.isDead()) {
            return null;
        }
        List<MapEntityBase> targets = param.faction() == AuraPulseParam.FactionKind.ALLY
                ? ctx.getScene().getModCombat().findAlliesInRadius(owner, owner.getX(), owner.getY(), param.radius())
                : ctx.getScene().getModCombat().findEnemiesInRadius(owner, owner.getX(), owner.getY(), param.radius());
        for (MapEntityBase candidate : targets) {
            candidate.getBuffs().addBuff(
                    ctx.getScene(), owner, param.buffId(), 1, 0,
                    ctx.getNowMillis(), ctx.getChainDepth(), ctx.getOutHits()
            );
        }
        return null;
    }
}
