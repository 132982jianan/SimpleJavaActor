package game.game.modules.map.engine.effect.executor;

import game.common.modules.combat.config.EffectType;
import game.common.modules.combat.config.NumericType;
import game.common.modules.combat.config.param.PullGatherParam;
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
 功能：PULL_GATHER 执行器——将目标按比例牵引至施法者或技能落点中心（霸体/无敌免疫，沿网格防穿墙）。
 */
public final class PullGatherExecutor implements IEffectExecutor<PullGatherParam> {
    @Override
    public EffectType getEffectType() {
        return EffectType.PULL_GATHER;
    }

    @Override
    public IRevertibleEffect execute(EffectContext ctx, PullGatherParam param) {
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

        double centerX = (param.origin() == PullGatherParam.OriginKind.CASTER && caster != null)
                ? caster.getX()
                : ctx.getCastX();
        double centerY = (param.origin() == PullGatherParam.OriginKind.CASTER && caster != null)
                ? caster.getY()
                : ctx.getCastY();
        double startX = target.getX();
        double startY = target.getY();
        double ratio = Math.max(0.0, Math.min(1.0, param.pullRatio() / 1000.0));
        double desiredX = startX + (centerX - startX) * ratio;
        double desiredY = startY + (centerY - startY) * ratio;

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
        return null;
    }
}
