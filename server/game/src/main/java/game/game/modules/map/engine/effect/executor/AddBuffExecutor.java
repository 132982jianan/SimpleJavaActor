package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.AddBuffParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.buff.BuffAddResult;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.SkillHitEffect;
import java.util.concurrent.ThreadLocalRandom;

/*
 功能：ADD_BUFF 执行器——按千分概率给目标施加指定 Buff，免疫时记录免疫飘字。
 */
public final class AddBuffExecutor implements IEffectExecutor<AddBuffParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.ADD_BUFF;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, AddBuffParam param) {
        MapEntityBase target = ctx.getTarget();
        if (target == null || target.isDead()) {
            return null;
        }
        if (param.chance() < 1000 && ThreadLocalRandom.current().nextInt(1000) >= param.chance()) {
            return null;
        }
        BuffAddResult result = target.getBuffs().addBuff(
                ctx.getScene(),
                ctx.getCaster(),
                param.buffId(),
                param.layer(),
                param.durationOverrideMs(),
                ctx.getNowMillis(),
                ctx.getChainDepth(),
                ctx.getOutHits()
        );
        if (result == BuffAddResult.IMMUNE) {
            ctx.getOutHits().add(SkillHitEffect.newBuilder()
                    .setTargetEntityId(target.getEntityId())
                    .setValue(0)
                    .setIsImmune(true)
                    .setHpAfter(target.getHp())
                    .setSourceEntityId(ctx.getCaster() != null ? ctx.getCaster().getEntityId() : 0)
                    .build());
        }
        return null;
    }
}
