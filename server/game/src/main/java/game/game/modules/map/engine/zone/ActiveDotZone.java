package game.game.modules.map.engine.zone;

import java.util.List;
import lombok.Getter;

/*
 功能：配置驱动的持续区域对象（支持定点/跟随自身、敌方跳伤/友方跳疗与附加 Buff）。
 */
@Getter
public final class ActiveDotZone {
    private final int objectId;
    private final int casterEntityId;
    private final int skillId;
    private final boolean followCaster;
    private final double fixedX;
    private final double fixedY;
    private final int radius;
    private final int intervalMs;
    private final long expireAtMillis;
    private long nextTickMillis;
    private final List<Integer> tickEffectIds;
    private final List<Integer> tickBuffIds;
    private final boolean friendly;

    public ActiveDotZone(
            int objectId,
            int casterEntityId,
            int skillId,
            boolean followCaster,
            double fixedX,
            double fixedY,
            int radius,
            int intervalMs,
            long firstTickMillis,
            long expireAtMillis,
            List<Integer> tickEffectIds,
            List<Integer> tickBuffIds,
            boolean friendly
    ) {
        this.objectId = objectId;
        this.casterEntityId = casterEntityId;
        this.skillId = skillId;
        this.followCaster = followCaster;
        this.fixedX = fixedX;
        this.fixedY = fixedY;
        this.radius = radius;
        this.intervalMs = Math.max(100, intervalMs);
        this.nextTickMillis = firstTickMillis;
        this.expireAtMillis = expireAtMillis;
        this.tickEffectIds = tickEffectIds != null ? List.copyOf(tickEffectIds) : List.of();
        this.tickBuffIds = tickBuffIds != null ? List.copyOf(tickBuffIds) : List.of();
        this.friendly = friendly;
    }

    public void advanceNextTick() {
        this.nextTickMillis += this.intervalMs;
    }
}
