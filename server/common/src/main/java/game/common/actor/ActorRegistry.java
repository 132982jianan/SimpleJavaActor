package game.common.actor;

import com.google.protobuf.MessageLite;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/*
 功能：Actor 消息处理器不可变注册表，按 Protobuf Ask 类型查找处理器。
 */
public final class ActorRegistry<
        ActorId extends ActorIdBase,
        ActorState extends ActorStateBase<ActorId>,
        A extends Actor<ActorId, ActorState>
> {
    private final Map<Class<? extends MessageLite>, ActorTask<ActorId, ActorState, A, ?, ?>> protoClass2ActorTaskMap;

    public ActorRegistry(
            Map<Class<? extends MessageLite>, ActorTask<ActorId, ActorState, A, ?, ?>> protoClass2ActorTaskMap
    ) {
        this.protoClass2ActorTaskMap = Collections.unmodifiableMap(new HashMap<>(protoClass2ActorTaskMap));
    }

    @SuppressWarnings("unchecked")
    public <Ask extends MessageLite, Answer extends MessageLite> ActorTask<ActorId, ActorState, A, Answer, Ask> getProtoTask(
            Class<?> protoClass
    ) {
        return (ActorTask<ActorId, ActorState, A, Answer, Ask>) protoClass2ActorTaskMap.get(protoClass);
    }
}
