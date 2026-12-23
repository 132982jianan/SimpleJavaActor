package game.game.modules.map.engine.effect;

import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapWorldEngine;
import game.proto.SkillHitEffect;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

/*
 功能：原子效果执行上下文（串联场景、施法者、目标、落点、Buff 层数、衰减倍率与链式递归深度保护）。
 */
@Getter
public final class EffectContext {
    public static final int MAX_CHAIN_DEPTH = 4;

    private final MapWorldEngine scene;
    private final MapEntityBase caster;
    private final MapEntityBase target;
    private final MapEntityBase skillTarget;
    private final int skillId;
    private final double castX;
    private final double castY;
    private final long nowMillis;
    private final int buffLayer;
    private final int buffInstanceId;
    private final long buffExpireAtMillis;
    private final int damageMultiplierPermille;
    private final int chainDepth;
    private final List<SkillHitEffect> outHits;

    public EffectContext(
            MapWorldEngine scene,
            MapEntityBase caster,
            MapEntityBase target,
            MapEntityBase skillTarget,
            int skillId,
            double castX,
            double castY,
            long nowMillis,
            int buffLayer,
            int buffInstanceId,
            long buffExpireAtMillis,
            int damageMultiplierPermille,
            int chainDepth,
            List<SkillHitEffect> outHits
    ) {
        this.scene = scene;
        this.caster = caster;
        this.target = target;
        this.skillTarget = skillTarget;
        this.skillId = skillId;
        this.castX = castX;
        this.castY = castY;
        this.nowMillis = nowMillis;
        this.buffLayer = Math.max(1, buffLayer);
        this.buffInstanceId = buffInstanceId;
        this.buffExpireAtMillis = buffExpireAtMillis;
        this.damageMultiplierPermille = damageMultiplierPermille > 0 ? damageMultiplierPermille : 1000;
        this.chainDepth = chainDepth;
        this.outHits = outHits != null ? outHits : new ArrayList<>();
    }

    public static EffectContext forSkill(
            MapWorldEngine scene,
            MapEntityBase caster,
            MapEntityBase target,
            MapEntityBase skillTarget,
            int skillId,
            double castX,
            double castY,
            long nowMillis,
            List<SkillHitEffect> outHits
    ) {
        return new EffectContext(
                scene, caster, target, skillTarget, skillId, castX, castY,
                nowMillis, 1, 0, 0L, 1000, 0, outHits
        );
    }

    public static EffectContext forBuff(
            MapWorldEngine scene,
            MapEntityBase caster,
            MapEntityBase target,
            int buffLayer,
            int buffInstanceId,
            long buffExpireAtMillis,
            long nowMillis,
            int chainDepth,
            List<SkillHitEffect> outHits
    ) {
        return new EffectContext(
                scene, caster, target, target, 0,
                target != null ? target.getX() : 0.0,
                target != null ? target.getY() : 0.0,
                nowMillis, buffLayer, buffInstanceId, buffExpireAtMillis, 1000, chainDepth, outHits
        );
    }

    public EffectContext withTargetAndMultiplier(MapEntityBase newTarget, int newMultiplierPermille) {
        return new EffectContext(
                scene, caster, newTarget, skillTarget, skillId, castX, castY,
                nowMillis, buffLayer, buffInstanceId, buffExpireAtMillis,
                newMultiplierPermille, chainDepth, outHits
        );
    }

    public EffectContext nextChain(MapEntityBase newCaster, MapEntityBase newTarget, int newSkillId) {
        return new EffectContext(
                scene, newCaster, newTarget, newTarget, newSkillId,
                newTarget != null ? newTarget.getX() : castX,
                newTarget != null ? newTarget.getY() : castY,
                nowMillis, 1, 0, 0L, 1000, chainDepth + 1, outHits
        );
    }
}
