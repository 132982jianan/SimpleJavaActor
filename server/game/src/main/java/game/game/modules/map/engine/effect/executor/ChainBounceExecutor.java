package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.ChainBounceParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapWorldEngine;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.MapPoint;
import game.proto.MapSkillEffectPush;
import game.proto.SkillEffectKind;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/*
 功能：CHAIN_BOUNCE 执行器——从首目标起逐跳弹射至最近敌人，按衰减比例结算子效果并推送折线路径点。
 */
public final class ChainBounceExecutor implements IEffectExecutor<ChainBounceParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.CHAIN_BOUNCE;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, ChainBounceParam param) {
        MapEntityBase caster = ctx.getCaster();
        MapEntityBase current = ctx.getTarget();
        if (caster == null || current == null || current.isDead()) {
            return null;
        }

        Set<Integer> visited = new HashSet<>();
        List<MapPoint> points = new ArrayList<>();
        points.add(MapPoint.newBuilder()
                .setX((int) Math.round(caster.getX()))
                .setY((int) Math.round(caster.getY()))
                .build());

        double multiplier = 1000.0;
        double decayFactor = Math.max(0.1, (1000.0 - param.decay()) / 1000.0);

        for (int bounce = 0; bounce < param.maxBounces() && current != null; bounce++) {
            visited.add(current.getEntityId());
            points.add(MapPoint.newBuilder()
                    .setX((int) Math.round(current.getX()))
                    .setY((int) Math.round(current.getY()))
                    .build());

            if (bounce == 0 && param.firstTargetBuffId() > 0) {
                current.getBuffs().addBuff(
                        ctx.getScene(), caster, param.firstTargetBuffId(), 1, 0,
                        ctx.getNowMillis(), ctx.getChainDepth(), ctx.getOutHits()
                );
            }

            int multPermille = Math.max(100, (int) Math.round(multiplier));
            ctx.getScene().getModCombat().getEffectEngine().execute(
                    ctx.withTargetAndMultiplier(current, multPermille),
                    param.effectId()
            );

            multiplier *= decayFactor;
            current = findNextBounceTarget(ctx.getScene(), caster, current, param.bounceRadius(), visited, param.allowRepeat());
        }

        ctx.getScene().getModAoi().sendToAoi(caster, MapSkillEffectPush.newBuilder()
                .setKind(SkillEffectKind.FxChain)
                .setCasterId(caster.getEntityId())
                .setSkillId(ctx.getSkillId())
                .setDurationMs(450)
                .addAllPoints(points)
                .build());
        return null;
    }

    private static MapEntityBase findNextBounceTarget(
            MapWorldEngine scene,
            MapEntityBase caster,
            MapEntityBase from,
            int radius,
            Set<Integer> visited,
            boolean allowRepeat
    ) {
        List<MapEntityBase> candidates = scene.getModCombat().findEnemiesInRadius(caster, from.getX(), from.getY(), radius);
        MapEntityBase nearest = null;
        double bestDist = Double.MAX_VALUE;
        for (MapEntityBase candidate : candidates) {
            if (candidate.getEntityId() == from.getEntityId()) {
                continue;
            }
            if (!allowRepeat && visited.contains(candidate.getEntityId())) {
                continue;
            }
            double d = MapWorldEngine.dist(from.getX(), from.getY(), candidate.getX(), candidate.getY());
            if (d < bestDist) {
                bestDist = d;
                nearest = candidate;
            }
        }
        return nearest;
    }
}
