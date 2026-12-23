package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.ModifyMpParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;

/*
 功能：MODIFY_MP 执行器——即时回蓝或烧蓝并广播实体状态。
 */
public final class ModifyMpExecutor implements IEffectExecutor<ModifyMpParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.MODIFY_MP;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, ModifyMpParam param) {
        MapEntityBase target = ctx.getTarget();
        if (target == null || target.isDead()) {
            return null;
        }
        int delta = param.flat() + (int) ((target.getMpMax() * (long) param.maxMpPct()) / 1000L);
        if (delta == 0) {
            return null;
        }
        int before = target.getMp();
        target.setMp(before + delta);
        if (target.getMp() != before) {
            ctx.getScene().getModAoi().broadcastEntityStat(target);
        }
        return null;
    }
}
