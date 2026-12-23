package game.game.modules.map.engine.scheduler;

import lombok.Getter;

/*
 功能：场景单线程调度器的可取消定时任务条目（按执行时间戳与自增任务 ID 严格有序）。
 */
@Getter
public final class ScheduledTask implements Comparable<ScheduledTask> {
    private final long taskId;
    private final long execTimeMillis;
    private final Runnable action;
    private boolean cancelled;

    public ScheduledTask(long taskId, long execTimeMillis, Runnable action) {
        this.taskId = taskId;
        this.execTimeMillis = execTimeMillis;
        this.action = action;
    }

    public void cancel() {
        this.cancelled = true;
    }

    @Override
    public int compareTo(ScheduledTask other) {
        int timeCompare = Long.compare(this.execTimeMillis, other.execTimeMillis);
        if (timeCompare != 0) {
            return timeCompare;
        }
        return Long.compare(this.taskId, other.taskId);
    }
}
