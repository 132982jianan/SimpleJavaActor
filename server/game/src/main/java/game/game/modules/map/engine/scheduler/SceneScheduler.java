package game.game.modules.map.engine.scheduler;

import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：MapWorldEngine 内置单线程优先队列高精度战斗调度器（由 50ms 心跳驱动，零额外线程与锁竞争）。
 */
public final class SceneScheduler {
    private static final Logger logger = LoggerFactory.getLogger(SceneScheduler.class);

    private long nextTaskId = 1L;
    private final PriorityQueue<ScheduledTask> taskQueue = new PriorityQueue<>();
    private final Map<Long, ScheduledTask> taskId2TaskMap = new HashMap<>();

    /*
     功能：在指定绝对逻辑时间戳注册一次性定时任务，返回可用于取消的任务句柄 ID。
     */
    public long scheduleAt(long execTimeMillis, Runnable action) {
        if (action == null) {
            throw new IllegalArgumentException("调度任务回调不能为空");
        }
        long taskId = nextTaskId++;
        ScheduledTask task = new ScheduledTask(taskId, execTimeMillis, action);
        taskQueue.add(task);
        taskId2TaskMap.put(taskId, task);
        return taskId;
    }

    /*
     功能：在当前逻辑时间延迟指定毫秒后执行一次性任务。
     */
    public long scheduleAfter(long nowMillis, long delayMillis, Runnable action) {
        return scheduleAt(nowMillis + Math.max(0L, delayMillis), action);
    }

    /*
     功能：按任务 ID 惰性取消尚未执行的定时任务。
     */
    public void cancel(long taskId) {
        if (taskId <= 0L) {
            return;
        }
        ScheduledTask task = taskId2TaskMap.remove(taskId);
        if (task != null) {
            task.cancel();
        }
    }

    /*
     功能：推进至当前逻辑时间，串行触发全部到期且未取消的定时任务。
     */
    public void tick(long nowMillis) {
        while (!taskQueue.isEmpty()) {
            ScheduledTask head = taskQueue.peek();
            if (head.getExecTimeMillis() > nowMillis) {
                break;
            }
            taskQueue.poll();
            if (head.isCancelled()) {
                continue;
            }
            taskId2TaskMap.remove(head.getTaskId());
            try {
                head.getAction().run();
            } catch (Exception ex) {
                logger.error("SceneScheduler 执行定时任务异常: taskId={}", head.getTaskId(), ex);
            }
        }
    }

    public int pendingCount() {
        return taskId2TaskMap.size();
    }

    public void clear() {
        for (ScheduledTask task : taskId2TaskMap.values()) {
            task.cancel();
        }
        taskId2TaskMap.clear();
        taskQueue.clear();
    }
}
