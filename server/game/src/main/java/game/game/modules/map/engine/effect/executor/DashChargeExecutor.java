package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.DashChargeParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapGrid;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.MapMovePush;
import game.proto.MapSkillEffectPush;
import game.proto.SkillEffectKind;

/*
 功能：DASH_CHARGE 执行器——朝技能主目标直线冲锋至其身前 stopBefore 像素，沿网格射线防穿墙。
 */
public final class DashChargeExecutor implements IEffectExecutor<DashChargeParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.DASH_CHARGE;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, DashChargeParam param) {
        MapEntityBase caster = ctx.getTarget();
        MapEntityBase destTarget = ctx.getSkillTarget();
        if (caster == null || caster.isDead()) {
            return null;
        }
        double startX = caster.getX();
        double startY = caster.getY();
        double goalX = destTarget != null ? destTarget.getX() : ctx.getCastX();
        double goalY = destTarget != null ? destTarget.getY() : ctx.getCastY();

        double dx = goalX - startX;
        double dy = goalY - startY;
        double dist = Math.hypot(dx, dy);
        if (dist <= param.stopBefore() || dist < 1.0) {
            return null;
        }
        double travel = Math.min(param.maxDist(), dist - param.stopBefore());
        double desiredX = startX + (dx / dist) * travel;
        double desiredY = startY + (dy / dist) * travel;

        MapGrid.RaycastResult ray = ctx.getScene().getModAoi().getGrid().raycastWalkable(startX, startY, desiredX, desiredY);
        caster.getPath().clear();
        caster.setPosition(ray.x(), ray.y());
        ctx.getScene().getModAoi().updateEntityAoi(caster, ctx.getNowMillis());

        int endX = (int) Math.round(ray.x());
        int endY = (int) Math.round(ray.y());
        ctx.getScene().getModAoi().sendToAoi(caster, MapMovePush.newBuilder()
                .setEntityId(caster.getEntityId())
                .setX(endX)
                .setY(endY)
                .build());
        ctx.getScene().getModAoi().sendToAoi(caster, MapSkillEffectPush.newBuilder()
                .setKind(SkillEffectKind.FxDisplace)
                .setCasterId(caster.getEntityId())
                .setSkillId(ctx.getSkillId())
                .setTargetEntityId(destTarget != null ? destTarget.getEntityId() : 0)
                .setFromX((int) Math.round(startX))
                .setFromY((int) Math.round(startY))
                .setToX(endX)
                .setToY(endY)
                .addEntityIds(caster.getEntityId())
                .build());
        return null;
    }
}
