package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.SpawnTrapParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;

/*
 功能：SPAWN_TRAP 执行器——在目标落点埋设带预热期的地面触发陷阱，超出 maxTraps 自动顶掉最早陷阱。
 */
public final class SpawnTrapExecutor implements IEffectExecutor<SpawnTrapParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.SPAWN_TRAP;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, SpawnTrapParam param) {
        MapEntityBase caster = ctx.getCaster();
        if (caster == null || caster.isDead()) {
            return null;
        }
        double trapX = ctx.getScene().getModAoi().clampX(ctx.getCastX());
        double trapY = ctx.getScene().getModAoi().clampY(ctx.getCastY());
        ctx.getScene().getModCombat().spawnTrap(caster, ctx.getSkillId(), trapX, trapY, param, ctx.getNowMillis());
        return null;
    }
}
