package game.common.actor;

import com.google.protobuf.MessageLite;
import java.util.HashMap;
import java.util.Map;

/*
 功能：Actor 注册构建器，提供 protoSpawn / protoRequest / protoRequestSpawn 注册原语与启动期命名/重复校验。
 */
public final class ActorRegistryBuilder<
        ActorId extends ActorIdBase,
        ActorState extends ActorStateBase<ActorId>,
        A extends Actor<ActorId, ActorState>
> {
    private static final String RPC_PROTO_PACKAGE = "game.rpc.proto";
    private final Map<Class<? extends MessageLite>, ActorTask<ActorId, ActorState, A, ?, ?>> protoClass2ActorTaskMap =
            new HashMap<>();

    public <Ask extends MessageLite, Answer extends MessageLite> void protoSpawn(
            Class<Ask> askType,
            Class<Answer> answerType,
            IActorSimpleTaskFunc<ActorId, ActorState, A, Answer, Ask> func
    ) {
        registerProto(
                askType,
                answerType,
                new ActorTask<>(true, false, (actor, ask, spawning) -> func.invoke(actor, ask))
        );
    }

    public <Ask extends MessageLite, Answer extends MessageLite> void protoRequest(
            Class<Ask> askType,
            Class<Answer> answerType,
            IActorSimpleTaskFunc<ActorId, ActorState, A, Answer, Ask> func
    ) {
        registerProto(
                askType,
                answerType,
                new ActorTask<>(false, true, (actor, ask, spawning) -> func.invoke(actor, ask))
        );
    }

    public <Ask extends MessageLite, Answer extends MessageLite> void protoRequestSpawn(
            Class<Ask> askType,
            Class<Answer> answerType,
            IActorSimpleTaskFunc<ActorId, ActorState, A, Answer, Ask> func
    ) {
        registerProto(
                askType,
                answerType,
                new ActorTask<>(true, true, (actor, ask, spawning) -> func.invoke(actor, ask))
        );
    }

    public <Ask extends MessageLite, Answer extends MessageLite> void protoRequestSpawn(
            Class<Ask> askType,
            Class<Answer> answerType,
            IActorTaskFunc<ActorId, ActorState, A, Answer, Ask> func
    ) {
        registerProto(
                askType,
                answerType,
                new ActorTask<>(true, true, func)
        );
    }

    private <Ask extends MessageLite, Answer extends MessageLite> void registerProto(
            Class<Ask> askType,
            Class<Answer> answerType,
            ActorTask<ActorId, ActorState, A, Answer, Ask> task
    ) {
        if (!RPC_PROTO_PACKAGE.equals(askType.getPackageName()) || !askType.getSimpleName().endsWith("Ask")) {
            throw new IllegalArgumentException("Actor 入站消息必须使用内部 XxxAsk，实际为 " + askType.getName());
        }
        if (!RPC_PROTO_PACKAGE.equals(answerType.getPackageName()) || !answerType.getSimpleName().endsWith("Answer")) {
            throw new IllegalArgumentException("Actor 回包必须使用内部 XxxAnswer，实际为 " + answerType.getName());
        }
        String expectedAnswerName = askType.getSimpleName().substring(
                0,
                askType.getSimpleName().length() - "Ask".length()
        ) + "Answer";
        if (!expectedAnswerName.equals(answerType.getSimpleName())) {
            throw new IllegalArgumentException(
                    "Actor 入站消息与回包必须严格一一对应: " + askType.getSimpleName()
                            + " 必须对应 " + expectedAnswerName + "，实际为 " + answerType.getSimpleName()
            );
        }
        if (protoClass2ActorTaskMap.containsKey(askType)) {
            throw new IllegalArgumentException("Actor 重复注册消息处理器: " + askType.getName());
        }
        protoClass2ActorTaskMap.put(askType, task);
    }

    public ActorRegistry<ActorId, ActorState, A> build() {
        return new ActorRegistry<>(protoClass2ActorTaskMap);
    }
}
