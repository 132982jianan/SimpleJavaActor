package game.common.actor;

import com.google.protobuf.MessageLite;
import game.common.log.CallOrigin;
import game.common.log.MsgLog;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：具体的 Actor 消息执行单元，支持异步投递（post）与基于 CompletableFuture 的虚拟线程阻塞等待（call）。
 */
public final class ActorInvoke<
        ActorId extends ActorIdBase,
        ActorState extends ActorStateBase<ActorId>,
        A extends Actor<ActorId, ActorState>,
        Answer extends MessageLite,
        Ask extends MessageLite
> implements ActorInvokeBase<ActorId, ActorState, A> {
    private static final Logger logger = LoggerFactory.getLogger(ActorInvoke.class);

    private final Ask req;
    private final ActorTask<ActorId, ActorState, A, Answer, Ask> task;
    private final String callerOrigin;
    private final String rpcServicePrefix;
    private CompletableFuture<Answer> answerFuture;

    public ActorInvoke(
            Ask ask,
            ActorTask<ActorId, ActorState, A, Answer, Ask> task,
            String callerOrigin,
            String rpcServicePrefix
    ) {
        this.req = ask;
        this.task = task;
        this.callerOrigin = callerOrigin;
        this.rpcServicePrefix = rpcServicePrefix;
    }

    public void callPrepare() {
        this.answerFuture = new CompletableFuture<>();
    }

    public Answer callAwait() {
        CompletableFuture<Answer> pendingFuture = this.answerFuture;
        if (pendingFuture == null) {
            throw new IllegalStateException("callPrepare() must be called before callAwait()");
        }
        try {
            return pendingFuture.get();
        } catch (InterruptedException interruptedException) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("等待 Actor 回包时线程被中断", interruptedException);
        } catch (ExecutionException executionException) {
            Throwable cause = executionException.getCause();
            if (cause instanceof RuntimeException runtimeException) {
                throw runtimeException;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw new RuntimeException(cause);
        }
    }

    @Override
    public void callProcess(A actor, boolean spawning) {
        String targetActorOrigin = CallOrigin.formatActor(actor.getActorId());
        String askName = req.getClass().getSimpleName();
        boolean includeBody = rpcServicePrefix == null || !askName.startsWith(rpcServicePrefix);
        long startNanos = System.nanoTime();
        MsgLog.logActorRecv(callerOrigin, targetActorOrigin, req, includeBody);
        try {
            Answer answer = task.func().invoke(actor, req, spawning);
            if (answerFuture != null) {
                long costMillis = (System.nanoTime() - startNanos) / 1_000_000L;
                boolean includeAnswerBody = rpcServicePrefix == null
                        || !answer.getClass().getSimpleName().startsWith(rpcServicePrefix);
                MsgLog.logActorSend(targetActorOrigin, callerOrigin, askName, answer, costMillis, includeAnswerBody);
                answerFuture.complete(answer);
            }
        } catch (Throwable throwable) {
            logger.error("Actor[{}] 处理消息 {} 异常 (from={})", targetActorOrigin, askName, callerOrigin, throwable);
            if (spawning) {
                // 首条初始化消息抛异常时自动关闭 Actor，防止未初始化状态的僵尸 Actor 残留于 Map
                actor.close();
            }
            if (answerFuture != null) {
                answerFuture.completeExceptionally(throwable);
            }
        }
    }

    @Override
    public void returnException(Throwable cause) {
        if (answerFuture != null) {
            answerFuture.completeExceptionally(cause);
        }
    }

    @Override
    public boolean canSpawn() {
        return task.spawn();
    }

    @Override
    public boolean canRequest() {
        return task.request();
    }
}
