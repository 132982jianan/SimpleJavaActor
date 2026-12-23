package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.SpawnDotZoneParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.MapSkillEffectPush;
import game.proto.SkillEffectKind;
import java.util.List;

/*
 功能：SPAWN_DOT_ZONE 执行器——创建持续区域（GROUND/FOLLOW/TARGET）；当 durationMs <= intervalMs 时执行一次性范围爆发。
 */
public final class SpawnDotZoneExecutor implements IEffectExecutor<SpawnDotZoneParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.SPAWN_DOT_ZONE;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, SpawnDotZoneParam param) {
        MapEntityBase caster = ctx.getCaster();
        MapEntityBase target = ctx.getTarget();
        if (caster == null) {
            caster = target;
        }
        if (caster == null) {
            return null;
        }

        double centerX;
        double centerY;
        boolean followCaster = false;
        switch (param.anchor()) {
            case FOLLOW -> {
                centerX = caster.getX();
                centerY = caster.getY();
                followCaster = true;
            }
            case TARGET -> {
                MapEntityBase anchor = target != null ? target : caster;
                centerX = anchor.getX();
                centerY = anchor.getY();
            }
            default -> {
                centerX = ctx.getCastX();
                centerY = ctx.getCastY();
            }
        }

        // 一次性范围爆发（如圣光爆发 214、炎爆 216）
        if (param.durationMs() <= param.intervalMs()) {
            boolean friendly = param.faction() == SpawnDotZoneParam.FactionKind.ALLY;
            List<MapEntityBase> targets = friendly
                    ? ctx.getScene().getModCombat().findAlliesInRadius(caster, centerX, centerY, param.radius())
                    : ctx.getScene().getModCombat().findEnemiesInRadius(caster, centerX, centerY, param.radius());
            for (MapEntityBase candidate : targets) {
                EffectContext burstCtx = new EffectContext(
                        ctx.getScene(), caster, candidate, candidate, ctx.getSkillId(),
                        centerX, centerY, ctx.getNowMillis(), 1, 0, 0L, 1000,
                        ctx.getChainDepth() + 1, ctx.getOutHits()
                );
                ctx.getScene().getModCombat().getEffectEngine().executeList(burstCtx, param.tickEffectIds(), null);
                for (int buffId : param.tickBuffIds()) {
                    candidate.getBuffs().addBuff(
                            ctx.getScene(), caster, buffId, 1, 0,
                            ctx.getNowMillis(), ctx.getChainDepth() + 1, ctx.getOutHits()
                    );
                }
            }
            ctx.getScene().getModAoi().sendToAoi(target != null ? target : caster, MapSkillEffectPush.newBuilder()
                    .setKind(SkillEffectKind.FxZoneSpawn)
                    .setCasterId(caster.getEntityId())
                    .setSkillId(ctx.getSkillId())
                    .setFromX((int) Math.round(centerX))
                    .setFromY((int) Math.round(centerY))
                    .setToX((int) Math.round(centerX))
                    .setToY((int) Math.round(centerY))
                    .setDurationMs(450)
                    .setRadius(param.radius())
                    .setFriendly(friendly)
                    .build());
            return null;
        }

        // 持续周期区域（如烈火旋风 130、火墙 230、毒雾 330）
        ctx.getScene().getModCombat().spawnDotZone(
                caster, ctx.getSkillId(), followCaster, centerX, centerY, param, ctx.getNowMillis()
        );
        return null;
    }
}
