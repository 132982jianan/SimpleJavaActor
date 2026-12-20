package game.common.modules.id.model;

import java.util.concurrent.atomic.AtomicLong;

/*
 功能：进程内轻量级发号器（用于会话 ID 与房间聊天消息 ID），通过 group 分组位避免跨节点撞号。
 */
public final class IdGroup {
    private static final int GROUP_BITS = 10;
    private static final long MAX_GROUP = (1L << GROUP_BITS) - 1L;
    private static final long EPOCH_SEC = 1_700_000_000L;

    private final long groupId;
    private final AtomicLong sequence = new AtomicLong(1L);

    public IdGroup(int groupId) {
        if (groupId < 0 || groupId > MAX_GROUP) {
            throw new IllegalArgumentException("IdGroup 分组号超出范围(0..1023): " + groupId);
        }
        this.groupId = groupId;
    }

    public long genId() {
        long seq = sequence.getAndIncrement();
        long timePart = Math.max(1L, (System.currentTimeMillis() / 1000L) - EPOCH_SEC);
        return (timePart << 24) | (groupId << 14) | (seq & 0x3FFFL);
    }
}
