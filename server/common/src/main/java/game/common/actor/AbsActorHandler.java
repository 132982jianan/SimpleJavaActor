package game.common.actor;

import game.common.service.IActorHandler;
import game.common.service.SingletonFactory;
import java.lang.reflect.Constructor;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/*
 功能：泛型 Actor 消息处理器基类，通过类声明 <ActorId, ActorState, XxxActor> 直观标识本 Handler 操作的目标 Actor，
 并自动解析 ActorId 类型与强类型 Actor 工厂向 ActorManagerService 注册。
 */
public abstract class AbsActorHandler<
        ActorId extends ActorIdBase,
        ActorState extends ActorStateBase<ActorId>,
        A extends Actor<ActorId, ActorState>
> implements IActorHandler {
    private final Class<ActorId> actorIdClass;
    private final Class<A> actorClass;
    private final IActorFactory<ActorId, ActorState, A> actorFactory;

    @SuppressWarnings("unchecked")
    protected AbsActorHandler() {
        ParameterizedType superType = resolveSuperType(getClass());
        Type[] typeArgs = superType.getActualTypeArguments();
        this.actorIdClass = (Class<ActorId>) rawClassOf(typeArgs[0]);
        this.actorClass = (Class<A>) rawClassOf(typeArgs[2]);
        this.actorFactory = resolveActorFactory(this.actorClass);
    }

    public final Class<ActorId> getActorIdClass() {
        return actorIdClass;
    }

    public final Class<A> getActorClass() {
        return actorClass;
    }

    protected int mailboxCapacity() {
        return Actor.UNLIMITED_CAPACITY;
    }

    protected BufferOverflow onBufferOverflow() {
        return BufferOverflow.SUSPEND;
    }

    protected abstract void configure(ActorRegistryBuilder<ActorId, ActorState, A> builder);

    @Override
    public final void registerHandlers() {
        ActorManagerService actorManagerService = SingletonFactory.getInst(ActorManagerService.class);
        actorManagerService.serve(actorIdClass, actorFactory, mailboxCapacity(), onBufferOverflow(), this::configure);
    }

    private static ParameterizedType resolveSuperType(Class<?> handlerClass) {
        Type current = handlerClass.getGenericSuperclass();
        while (current != null) {
            if (current instanceof ParameterizedType parameterized
                    && parameterized.getRawType() == AbsActorHandler.class) {
                return parameterized;
            }
            if (current instanceof Class<?> clazz) {
                current = clazz.getGenericSuperclass();
            } else if (current instanceof ParameterizedType parameterized
                    && parameterized.getRawType() instanceof Class<?> raw) {
                current = raw.getGenericSuperclass();
            } else {
                break;
            }
        }
        throw new IllegalStateException("无法解析 AbsActorHandler 泛型参数: " + handlerClass.getName());
    }

    private static Class<?> rawClassOf(Type type) {
        if (type instanceof Class<?> clazz) {
            return clazz;
        }
        if (type instanceof ParameterizedType parameterized && parameterized.getRawType() instanceof Class<?> raw) {
            return raw;
        }
        throw new IllegalArgumentException("AbsActorHandler 泛型参数必须为具体类型: " + type);
    }

    @SuppressWarnings("unchecked")
    private static <
            ActorId extends ActorIdBase,
            ActorState extends ActorStateBase<ActorId>,
            A extends Actor<ActorId, ActorState>
    > IActorFactory<ActorId, ActorState, A> resolveActorFactory(Class<A> actorClass) {
        if (Actor.class.equals(actorClass)) {
            return (actorId, actorGroup, capacity, overflow) ->
                    (A) new Actor<>(actorId, actorGroup, capacity, overflow);
        }
        try {
            Constructor<A> constructor = null;
            for (Constructor<?> candidate : actorClass.getDeclaredConstructors()) {
                Class<?>[] paramTypes = candidate.getParameterTypes();
                if (paramTypes.length == 4
                        && ActorIdBase.class.isAssignableFrom(paramTypes[0])
                        && ActorGroup.class.isAssignableFrom(paramTypes[1])
                        && paramTypes[2] == int.class
                        && paramTypes[3] == BufferOverflow.class) {
                    constructor = (Constructor<A>) candidate;
                    break;
                }
            }
            if (constructor == null) {
                throw new IllegalStateException(
                        "强类型 Actor 子类必须提供 (XxxActorId, ActorGroup, int, BufferOverflow) 构造函数: "
                                + actorClass.getName()
                );
            }
            constructor.setAccessible(true);
            Constructor<A> targetConstructor = constructor;
            return (actorId, actorGroup, capacity, overflow) -> {
                try {
                    return targetConstructor.newInstance(actorId, actorGroup, capacity, overflow);
                } catch (Exception ex) {
                    throw new IllegalStateException("实例化 Actor 失败: " + actorClass.getName(), ex);
                }
            };
        } catch (RuntimeException ex) {
            throw ex;
        }
    }
}
