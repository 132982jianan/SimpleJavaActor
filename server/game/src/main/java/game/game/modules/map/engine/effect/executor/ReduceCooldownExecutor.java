package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.NumericType;
import game.common.modules.combat.config.param.ReduceCooldownParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.MapSkillStatePush;
import game.proto.SkillRuntimeInfo;
import java.util.List;

/*
 功能：REDUCE_COOLDOWN 执行器——缩减或刷新目标指定/全部技能冷却并补充 1 层充能，同时推送最新运行态至本人。
 */
public final class ReduceCooldownExecutor implements IEffectExecutor<ReduceCooldownParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.REDUCE_COOLDOWN;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, ReduceCooldownParam param) {
        MapEntityBase target = ctx.getTarget();
        if (target == null) {
            return null;
        }
        int cdrPct = target.getNumeric().getFinal(NumericType.CDR_PCT);
        List<SkillRuntimeInfo> changed = target.getSkillState().reduceCooldown(
                param.allSkills(),
                param.targetSkillId(),
                param.reduceMs(),
                param.reducePct(),
                ctx.getNowMillis(),
                cdrPct
        );
        if (!changed.isEmpty() && target instanceof MapPlayerEntity player) {
            ctx.getScene().getTransport().sendToPlayer(
                    player.getRoleId(),
                    player.getSectorId(),
                    MapSkillStatePush.newBuilder().addAllSkills(changed).build()
            );
        }
        return null;
    }
}
