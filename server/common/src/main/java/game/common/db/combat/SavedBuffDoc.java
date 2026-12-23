package game.common.db.combat;

import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 功能：角色持久化长效 Buff 快照文档（随 DbRole 落库并随 RoleSnapshotCodec 跨服无损携带）。
 */
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode
public final class SavedBuffDoc {
    private int buffConfigId;
    private int layer = 1;
    private long remainMillis;
    private long expireAtMillis;
    private long sourceRoleId;

    public SavedBuffDoc(int buffConfigId, int layer, long remainMillis, long expireAtMillis, long sourceRoleId) {
        this.buffConfigId = buffConfigId;
        this.layer = Math.max(1, layer);
        this.remainMillis = Math.max(0L, remainMillis);
        this.expireAtMillis = Math.max(0L, expireAtMillis);
        this.sourceRoleId = sourceRoleId;
    }

    public int getLayer() {
        return Math.max(1, layer);
    }

    public void setLayer(int layer) {
        this.layer = Math.max(1, layer);
    }

    public void setRemainMillis(long remainMillis) {
        this.remainMillis = Math.max(0L, remainMillis);
    }

    public void setExpireAtMillis(long expireAtMillis) {
        this.expireAtMillis = Math.max(0L, expireAtMillis);
    }

    public SavedBuffDoc copy() {
        return new SavedBuffDoc(buffConfigId, layer, remainMillis, expireAtMillis, sourceRoleId);
    }
}
