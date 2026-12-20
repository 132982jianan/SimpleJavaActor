package game.common.time;

/*
 功能：分布式逻辑时间变更监听器（用于唤醒跨天定时器、广播在线会话校时等）。
 */
public interface IGameTimeListener {
    void onGameTimeChanged(long previousOffsetMillis, long newOffsetMillis, boolean forceReset);
}
