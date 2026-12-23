package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.TauntParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapMonsterEntity;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import java.util.List;

/*
 功能：TAUNT 执行器——嘲讽半径内敌方怪物强制锁定施法者，对敌方玩家附加嘲讽状态 Buff(2010)。
 */
public final class TauntExecutor implements IEffectExecutor<TauntParam> {
    private static final int TAUNT_BUFF_ID = 2010;

    @Override
    public EffectType getEffectType() {
        return EffectType.TAUNT;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, TauntParam param) {
        MapEntityBase caster = ctx.getTarget();
        if (caster == null || caster.isDead()) {
            return null;
        }
        List<MapEntityBase> enemies = ctx.getScene().getModCombat().findEnemiesInRadius(
                caster, caster.getX(), caster.getY(), param.radius()
        );
        long until = ctx.getNowMillis() + param.durationMs();
        for (MapEntityBase enemy : enemies) {
            if (enemy instanceof MapMonsterEntity monster) {
                monster.applyTaunt(caster.getEntityId(), until);
                monster.getBuffs().addBuff(
                        ctx.getScene(), caster, TAUNT_BUFF_ID, 1, param.durationMs(),
                        ctx.getNowMillis(), ctx.getChainDepth(), ctx.getOutHits()
                );
            } else if (enemy instanceof MapPlayerEntity) {
                enemy.getBuffs().addBuff(
                        ctx.getScene(), caster, TAUNT_BUFF_ID, 1, param.durationMs(),
                        ctx.getNowMillis(), ctx.getChainDepth(), ctx.getOutHits()
                );
            }
        }
        return null;
    }
}
