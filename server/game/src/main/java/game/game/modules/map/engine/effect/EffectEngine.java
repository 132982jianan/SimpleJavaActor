package game.game.modules.map.engine.effect;

import game.common.modules.combat.config.CombatConfigModule;
import game.common.modules.combat.config.CompiledEffect;
import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.IEffectParam;
import game.game.modules.map.engine.effect.executor.AddBuffExecutor;
import game.game.modules.map.engine.effect.executor.AddShieldExecutor;
import game.game.modules.map.engine.effect.executor.AuraPulseExecutor;
import game.game.modules.map.engine.effect.executor.ChainBounceExecutor;
import game.game.modules.map.engine.effect.executor.DamageByTargetBuffExecutor;
import game.game.modules.map.engine.effect.executor.DamageCalcExecutor;
import game.game.modules.map.engine.effect.executor.DamagePercentHpExecutor;
import game.game.modules.map.engine.effect.executor.DashChargeExecutor;
import game.game.modules.map.engine.effect.executor.DispelBuffExecutor;
import game.game.modules.map.engine.effect.executor.HealCalcExecutor;
import game.game.modules.map.engine.effect.executor.KnockbackExecutor;
import game.game.modules.map.engine.effect.executor.ModifyMpExecutor;
import game.game.modules.map.engine.effect.executor.ModifyNumericExecutor;
import game.game.modules.map.engine.effect.executor.PullGatherExecutor;
import game.game.modules.map.engine.effect.executor.ReduceCooldownExecutor;
import game.game.modules.map.engine.effect.executor.RegisterTriggerExecutor;
import game.game.modules.map.engine.effect.executor.SetStateFlagExecutor;
import game.game.modules.map.engine.effect.executor.SpawnDotZoneExecutor;
import game.game.modules.map.engine.effect.executor.SpawnTrapExecutor;
import game.game.modules.map.engine.effect.executor.SummonUnitExecutor;
import game.game.modules.map.engine.effect.executor.TauntExecutor;
import game.game.modules.map.engine.effect.executor.TeleportExecutor;
import java.util.EnumMap;
import java.util.List;

/*
 功能：原子效果执行分发引擎，启动期绑定全部 22 种 EffectType 执行器，运行时零反射查表直调。
 */
public final class EffectEngine {
    private final EnumMap<EffectType, IEffectExecutor<? extends IEffectParam>> type2ExecutorMap = new EnumMap<>(EffectType.class);

    public EffectEngine() {
        register(new ModifyNumericExecutor());
        register(new SetStateFlagExecutor());
        register(new DamageCalcExecutor());
        register(new DamagePercentHpExecutor());
        register(new DamageByTargetBuffExecutor());
        register(new HealCalcExecutor());
        register(new ModifyMpExecutor());
        register(new AddShieldExecutor());
        register(new AddBuffExecutor());
        register(new DispelBuffExecutor());
        register(new TeleportExecutor());
        register(new DashChargeExecutor());
        register(new KnockbackExecutor());
        register(new PullGatherExecutor());
        register(new SpawnDotZoneExecutor());
        register(new SpawnTrapExecutor());
        register(new ChainBounceExecutor());
        register(new SummonUnitExecutor());
        register(new ReduceCooldownExecutor());
        register(new TauntExecutor());
        register(new AuraPulseExecutor());
        register(new RegisterTriggerExecutor());
    }

    private void register(IEffectExecutor<? extends IEffectParam> executor) {
        type2ExecutorMap.put(executor.getEffectType(), executor);
    }

    /*
     功能：按编译后的 effectId 执行单个原子效果，返回可回滚句柄（即时效果返回 null）。
     */
    @SuppressWarnings("unchecked")
    public IRevertibleEffect execute(EffectContext ctx, int effectId) {
        CompiledEffect compiled = CombatConfigModule.getEffect(effectId);
        if (compiled == null) {
            return null;
        }
        IEffectExecutor<IEffectParam> executor = (IEffectExecutor<IEffectParam>) type2ExecutorMap.get(compiled.effectType());
        if (executor == null) {
            return null;
        }
        return executor.execute(ctx, compiled.param());
    }

    /*
     功能：按顺序执行一组 effectId，并将所有非空可回滚句柄收集到 revertCollector。
     */
    public void executeList(EffectContext ctx, List<Integer> effectIds, List<IRevertibleEffect> revertCollector) {
        if (effectIds == null || effectIds.isEmpty()) {
            return;
        }
        for (int effectId : effectIds) {
            IRevertibleEffect revert = execute(ctx, effectId);
            if (revert != null && revertCollector != null) {
                revertCollector.add(revert);
            }
        }
    }
}
