package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.param.TeleportParam;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapGrid;
import game.game.modules.map.engine.effect.EffectContext;
import game.game.modules.map.engine.effect.IEffectExecutor;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.MapMovePush;
import game.proto.MapSkillEffectPush;
import game.proto.SkillEffectKind;

/*
 功能：TELEPORT 执行器——支持点位瞬移(POINT)与方向闪现(DIRECTION)，沿 MapGrid 射线步进采样防穿墙。
 */
public final class TeleportExecutor implements IEffectExecutor<TeleportParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.TELEPORT;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, TeleportParam param) {
        MapEntityBase target = ctx.getTarget();
        if (target == null || target.isDead()) {
            return null;
        }
        double startX = target.getX();
        double startY = target.getY();
        double dx = ctx.getCastX() - startX;
        double dy = ctx.getCastY() - startY;
        double dist = Math.hypot(dx, dy);

        double desiredX;
        double desiredY;
        if (param.mode() == TeleportParam.TeleportMode.DIRECTION) {
            if (dist < 1.0) {
                desiredX = startX + param.maxDist();
                desiredY = startY;
            } else {
                desiredX = startX + (dx / dist) * param.maxDist();
                desiredY = startY + (dy / dist) * param.maxDist();
            }
        } else {
            if (dist > param.maxDist() && dist > 1.0) {
                desiredX = startX + (dx / dist) * param.maxDist();
                desiredY = startY + (dy / dist) * param.maxDist();
            } else {
                desiredX = ctx.getCastX();
                desiredY = ctx.getCastY();
            }
        }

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
                .setCasterId(target.getEntityId())
                .setSkillId(ctx.getSkillId())
                .setFromX((int) Math.round(startX))
                .setFromY((int) Math.round(startY))
                .setToX(endX)
                .setToY(endY)
                .addEntityIds(target.getEntityId())
                .build());
        return null;
    }
}
