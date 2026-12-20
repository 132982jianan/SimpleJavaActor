package game.common.modules.id.model;

/*
 功能：玩家全局唯一 ID 值对象（携带分区码与原子序号）。
 */
public record PlayerId(long value) {
    public static final long HEADER = 10_123_456_789L;
    public static final long ROBOT_MAX = 26_000L;
    public static final int SEQ_BITS = 28;
    public static final long SEQ_MASK = (1L << SEQ_BITS) - 1L;

    public static PlayerId genPlayerId(long seq, int area) {
        if (area < 0 || seq < 1L || seq > (SEQ_MASK - ROBOT_MAX)) {
            throw new IllegalArgumentException("非法的玩家发号参数: area=" + area + ", seq=" + seq);
        }
        return new PlayerId(HEADER + ((long) area << SEQ_BITS) + ROBOT_MAX + seq);
    }
}
