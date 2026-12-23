package game.game.modules.map.engine.zone;

import java.util.List;
import lombok.Getter;

/*
 功能：地面预热触发式陷阱（经过 armDelayMs 后进入武装状态，敌方踩入 triggerRadius 即引爆 effectRadius 并销毁）。
 */
@Getter
public final class ActiveTrapZone {
    private final int objectId;
    private final int casterEntityId;
    private final int skillId;
    private final double x;
    private final double y;
    private final int triggerRadius;
    private final int effectRadius;
    private final long armedAtMillis;
    private final long expireAtMillis;
    private final List<Integer> triggerEffectIds;
    private final List<Integer> triggerBuffIds;

    public ActiveTrapZone(
            int objectId,
            int casterEntityId,
            int skillId,
            double x,
            double y,
            int triggerRadius,
            int effectRadius,
            long armedAtMillis,
            long expireAtMillis,
            List<Integer> triggerEffectIds,
            List<Integer> triggerBuffIds
    ) {
        this.objectId = objectId;
        this.casterEntityId = casterEntityId;
        this.skillId = skillId;
        this.x = x;
        this.y = y;
        this.triggerRadius = Math.max(20, triggerRadius);
        this.effectRadius = Math.max(this.triggerRadius, effectRadius);
        this.armedAtMillis = armedAtMillis;
        this.expireAtMillis = expireAtMillis;
        this.triggerEffectIds = triggerEffectIds != null ? List.copyOf(triggerEffectIds) : List.of();
        this.triggerBuffIds = triggerBuffIds != null ? List.copyOf(triggerBuffIds) : List.of();
    }

    public boolean isArmed(long nowMillis) {
        return nowMillis >= armedAtMillis;
    }
}
