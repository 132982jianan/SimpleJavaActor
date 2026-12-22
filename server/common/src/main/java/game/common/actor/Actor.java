package game.common.actor;

import game.common.log.CallOrigin;
import game.common.log.CallOriginSnapshot;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：基于 Java 21 虚拟线程的组合式 Actor 容器。
 每个 Actor 独占 1 条虚拟线程 + BlockingQueue 邮箱，保证同一 ActorId 状态访问完全串行无锁。
 */
public class Actor<ActorId extends ActorIdBase, ActorState extends ActorStateBase<ActorId>> {
    public static final int UNLIMITED_CAPACITY = Integer.MAX_VALUE;

    private static final Logger logger = LoggerFactory.getLogger(Actor.class);
    private static final Object POISON_PILL = new Object();

    private final ActorId actorId;
    private final ActorGroup<ActorId, ActorState, ?> actorGroup;
    private final BlockingQueue<Object> mailbox;
    private final BufferOverflow onBufferOverflow;

    // 构造即就绪的退出完成句柄，避免 putIfAbsent 与虚拟线程启动窗口期内 join() 跳过等待。
    private final CompletableFuture<Void> completed = new CompletableFuture<>();
    private final AtomicBoolean closed = new AtomicBoolean(false);
    private final List<Runnable> closeHooks = new ArrayList<>();

    private ActorState state;

    public Actor(
            ActorId actorId,
            ActorGroup<ActorId, ActorState, ?> actorGroup,
            int capacity,
            BufferOverflow onBufferOverflow
    ) {
        this.actorId = actorId;
        this.actorGroup = actorGroup;
        this.onBufferOverflow = onBufferOverflow;
        if (capacity == UNLIMITED_CAPACITY) {
            this.mailbox = new LinkedBlockingQueue<>();
        } else {
            if (capacity <= 0) {
                throw new IllegalArgumentException("Actor 邮箱容量必须大于 0: " + capacity);
            }
            this.mailbox = new ArrayBlockingQueue<>(capacity);
        }
    }

    public ActorId getActorId() {
        return actorId;
    }

    public ActorState getState() {
        if (state == null) {
            throw new IllegalStateException("Actor[" + actorId + "] 的状态尚未初始化");
        }
        return state;
    }

    public void setState(ActorState state) {
        this.state = state;
    }

    public boolean hasState() {
        return state != null;
    }

    public boolean isClosed() {
        return closed.get();
    }

    public void onClose(Runnable hook) {
        if (hook != null) {
            closeHooks.add(hook);
        }
    }

    @SuppressWarnings("unchecked")
    <A extends Actor<ActorId, ActorState>> void start(ActorInvokeBase<ActorId, ActorState, A> firstInvoke) {
        A self = (A) this;
        try {
            Thread.ofVirtual()
                    .name("actor-" + actorId)
                    .start(() -> mainLoop(self, firstInvoke));
        } catch (Throwable throwable) {
            closed.set(true);
            drainRemaining();
            actorGroup.remove(actorId, this);
            completed.complete(null);
            throw throwable;
        }
    }

    @SuppressWarnings("unchecked")
    private <A extends Actor<ActorId, ActorState>> void mainLoop(
            A self,
            ActorInvokeBase<ActorId, ActorState, A> firstInvoke
    ) {
        String actorOrigin = CallOrigin.formatActor(actorId);
        CallOrigin.setThreadSnapshot(new CallOriginSnapshot(actorOrigin));
        try {
            firstInvoke.callProcess(self, true);
            while (!closed.get()) {
                Object rawItem;
                try {
                    rawItem = mailbox.take();
                } catch (InterruptedException interruptedException) {
                    if (closed.get()) {
                        break;
                    }
                    continue;
                }
                if (rawItem == POISON_PILL) {
                    break;
                }
                ActorInvokeBase<ActorId, ActorState, A> invoke = (ActorInvokeBase<ActorId, ActorState, A>) rawItem;
                if (closed.get()) {
                    invoke.returnException(new ActorNotFoundException(actorId));
                    break;
                }
                invoke.callProcess(self, false);
            }
        } catch (Throwable throwable) {
            logger.error("Actor[{}] 主循环异常退出", actorId, throwable);
        } finally {
            closed.set(true);
            drainRemaining();
            // 清除当前虚拟线程中断标记，确保关闭钩子内的落库/RPC 不被误打断。
            Thread.interrupted();
            for (Runnable hook : closeHooks) {
                try {
                    hook.run();
                } catch (Throwable throwable) {
                    logger.error("Actor[{}] 执行关闭钩子异常", actorId, throwable);
                }
            }
            actorGroup.remove(actorId, this);
            completed.complete(null);
            CallOrigin.setThreadSnapshot(null);
        }
    }

    private void drainRemaining() {
        while (true) {
            Object pending = mailbox.poll();
            if (pending == null) {
                break;
            }
            if (pending instanceof ActorInvokeBase<?, ?, ?> invoke) {
                invoke.returnException(new ActorNotFoundException(actorId));
            }
        }
    }

    boolean send(ActorInvokeBase<ActorId, ActorState, ?> invoke) {
        if (closed.get()) {
            return false;
        }
        if (mailbox.offer(invoke)) {
            if (closed.get()) {
                if (mailbox.remove(invoke)) {
                    return false;
                }
            }
            return true;
        }
        if (onBufferOverflow == BufferOverflow.DROP_OLDEST) {
            Object dropped = mailbox.poll();
            if (dropped == POISON_PILL) {
                mailbox.offer(POISON_PILL);
                return false;
            }
            if (dropped instanceof ActorInvokeBase<?, ?, ?> droppedInvoke) {
                droppedInvoke.returnException(new ActorNotFoundException(actorId));
            }
            if (closed.get()) {
                return false;
            }
            return mailbox.offer(invoke);
        }
        return false;
    }

    public void close() {
        if (closed.compareAndSet(false, true)) {
            while (!mailbox.offer(POISON_PILL)) {
                Object dropped = mailbox.poll();
                if (dropped == null) {
                    break;
                }
                if (dropped instanceof ActorInvokeBase<?, ?, ?> droppedInvoke) {
                    droppedInvoke.returnException(new ActorNotFoundException(actorId));
                }
            }
        }
    }

    public void join() {
        try {
            completed.get();
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("等待 Actor 退出被中断: " + actorId, interruptedException);
        } catch (ExecutionException executionException) {
            throw new RuntimeException("等待 Actor 退出异常: " + actorId, executionException.getCause());
        }
    }

    public boolean join(long timeoutMillis) {
        try {
            completed.get(timeoutMillis, TimeUnit.MILLISECONDS);
            return true;
        } catch (TimeoutException timeoutException) {
            return false;
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException executionException) {
            return true;
        }
    }
}
