package game.game.modules.map.engine.buff;

import game.common.xls.BuffConfig;
import game.game.modules.map.engine.effect.IRevertibleEffect;
import game.proto.MapBuffSnapshot;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/*
 功能：运行期 Buff 实例（记录配置、来源、层数、到期时间、调度器任务句柄与可回滚效果列表）。
 */
@Getter
public final class BuffInstance {
    private final int instanceId;
    private final BuffConfig config;
    @Setter
    private int sourceEntityId;
    @Setter
    private long sourceRoleId;
    private int layer;
    private long startAtMillis;
    private long expireAtMillis;
    private int durationMs;
    @Setter
    private long expireTaskId;
    @Setter
    private long tickTaskId;
    private final List<IRevertibleEffect> revertEffects = new ArrayList<>();
    private boolean removed;

    public BuffInstance(
            int instanceId,
            BuffConfig config,
            int sourceEntityId,
            long sourceRoleId,
            int layer,
            long startAtMillis,
            int durationMs
    ) {
        this.instanceId = instanceId;
        this.config = config;
        this.sourceEntityId = sourceEntityId;
        this.sourceRoleId = sourceRoleId;
        this.layer = Math.max(1, layer);
        this.startAtMillis = startAtMillis;
        this.durationMs = Math.max(0, durationMs);
        this.expireAtMillis = this.durationMs > 0 ? startAtMillis + this.durationMs : 0L;
    }

    public void setLayer(int layer) {
        this.layer = Math.max(1, layer);
    }

    public void refreshDuration(long nowMillis, int newDurationMs) {
        this.startAtMillis = nowMillis;
        this.durationMs = Math.max(0, newDurationMs);
        this.expireAtMillis = this.durationMs > 0 ? nowMillis + this.durationMs : 0L;
    }

    public void markRemoved() {
        this.removed = true;
    }

    public void revertAll() {
        for (int i = revertEffects.size() - 1; i >= 0; i--) {
            IRevertibleEffect effect = revertEffects.get(i);
            if (effect != null) {
                effect.revert();
            }
        }
        revertEffects.clear();
    }

    public MapBuffSnapshot toSnapshot() {
        return MapBuffSnapshot.newBuilder()
                .setBuffInstanceId(instanceId)
                .setBuffConfigId(config.id)
                .setLayer(layer)
                .setExpireAtMillis(expireAtMillis)
                .setSourceEntityId(sourceEntityId)
                .setDurationMs(durationMs)
                .build();
    }
}
