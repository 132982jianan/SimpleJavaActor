package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.NumericType;
import game.common.modules.combat.config.param.KnockbackParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapGrid;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.MapMovePush;
import game.proto.MapSkillEffectPush;
import game.proto.SkillEffectKind;
import game.proto.SkillHitEffect;

/*
 功能：KNOCKBACK 执行器——击退目标并沿网格射线检测撞墙，霸体/无敌免疫，撞墙时施加额外眩晕 Buff。
 */
public final class KnockbackExecutor implements IEffectExecutor<KnockbackParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.KNOCKBACK;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, KnockbackParam param) {
        MapEntityBase target = ctx.getTarget();
        MapEntityBase caster = ctx.getCaster();
        if (target == null || target.isDead()) {
            return null;
        }
        if (target.getNumeric().hasState(NumericType.STATE_SUPER_ARMOR)
                || target.getNumeric().hasState(NumericType.STATE_INVINCIBLE)) {
            ctx.getOutHits().add(SkillHitEffect.newBuilder()
                    .setTargetEntityId(target.getEntityId())
                    .setIsImmune(true)
                    .setHpAfter(target.getHp())
                    .setSourceEntityId(caster != null ? caster.getEntityId() : 0)
                    .build());
            return null;
        }

        double originX = (param.origin() == KnockbackParam.OriginKind.CASTER && caster != null)
                ? caster.getX()
                : ctx.getCastX();
        double originY = (param.origin() == KnockbackParam.OriginKind.CASTER && caster != null)
                ? caster.getY()
                : ctx.getCastY();
        double startX = target.getX();
        double startY = target.getY();
        double dx = startX - originX;
        double dy = startY - originY;
        double dist = Math.hypot(dx, dy);
        double ux = dist > 1e-3 ? dx / dist : 1.0;
        double uy = dist > 1e-3 ? dy / dist : 0.0;

        double desiredX = startX + ux * param.distance();
        double desiredY = startY + uy * param.distance();
        MapGrid.RaycastResult ray = ctx.getScene().getModAoi().getGrid().raycastWalkable(startX, startY, desiredX, desiredY);

        target.getPath().clear();
        target.setPosition(ray.x(), ray.y());
        ctx.getScene().getModAoi().updateEntityAoi(target, ctx.getNowMillis());

        int endX = (int) Math.round(ray.x());
        int endY = (int) Math.round(ray.y());
        ctx.getScene().getModAoi().sendToAoi(target, MapMovePush.newBuilder()
                .setEntityId(target.getEntityId())
                .setX(endX)
                .setY(endY)
                .build());
        ctx.getScene().getModAoi().sendToAoi(target, MapSkillEffectPush.newBuilder()
                .setKind(SkillEffectKind.FxDisplace)
                .setCasterId(caster != null ? caster.getEntityId() : 0)
                .setSkillId(ctx.getSkillId())
                .setTargetEntityId(target.getEntityId())
                .setFromX((int) Math.round(startX))
                .setFromY((int) Math.round(startY))
                .setToX(endX)
                .setToY(endY)
                .addEntityIds(target.getEntityId())
                .build());

        if (ray.hitWall() && param.wallStunBuffId() > 0) {
            target.getBuffs().addBuff(
                    ctx.getScene(), caster, param.wallStunBuffId(), 1, 0,
                    ctx.getNowMillis(), ctx.getChainDepth(), ctx.getOutHits()
            );
        }
        return null;
    }
}
