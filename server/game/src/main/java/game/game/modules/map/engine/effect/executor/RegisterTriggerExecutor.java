package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.RegisterTriggerParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.game.modules.map.engine.event.CombatEventType;
import game.game.modules.map.engine.event.ICombatEventListener;
import java.util.concurrent.ThreadLocalRandom;

/*
 功能：REGISTER_TRIGGER 执行器——向场景战斗事件总线登记带内置冷却、概率与技能过滤的触发器，Buff 移除时自动解绑。
 */
public final class RegisterTriggerExecutor implements IEffectExecutor<RegisterTriggerParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.REGISTER_TRIGGER;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, RegisterTriggerParam param) {
        MapEntityBase owner = ctx.getTarget();
        if (owner == null) {
            return null;
        }
        CombatEventType eventType = CombatEventType.valueOf(param.eventType());
        long[] lastTriggerAt = new long[]{Long.MIN_VALUE / 2};

        ICombatEventListener listener = event -> {
            if (event.getChainDepth() >= EffectContext.MAX_CHAIN_DEPTH) {
                return false;
            }
            if (param.skillIdFilter() > 0 && event.getSkillId() != param.skillIdFilter()) {
                return false;
            }
            if (param.internalCdMs() > 0 && event.getNowMillis() - lastTriggerAt[0] < param.internalCdMs()) {
                return false;
            }
            if (param.chance() < 1000 && ThreadLocalRandom.current().nextInt(1000) >= param.chance()) {
                return false;
            }
            lastTriggerAt[0] = event.getNowMillis();
            EffectContext triggerCtx = new EffectContext(
                    ctx.getScene(), owner, owner, owner, event.getSkillId(),
                    owner.getX(), owner.getY(), event.getNowMillis(),
                    1, 0, 0L, 1000, event.getChainDepth() + 1, event.getOutHits()
            );
            ctx.getScene().getModCombat().getEffectEngine().executeList(triggerCtx, param.triggerEffectIds(), null);
            return true;
        };

        Runnable unregister = ctx.getScene().getEventBus().register(owner.getEntityId(), eventType, listener);
        return unregister::run;
    }
}
