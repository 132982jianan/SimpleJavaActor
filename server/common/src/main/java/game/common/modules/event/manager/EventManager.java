package game.common.modules.event.manager;

import game.common.modules.event.model.EventListener;
import game.common.modules.event.model.IEventData;
import game.common.service.EServiceOrder;
import game.common.service.IService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：按注册顺序在发布者虚拟线程中串行执行事件，采用不可变监听快照避免锁内执行业务回调。
 */
public final class EventManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(EventManager.class);

    private final ReentrantLock registryLock = new ReentrantLock();
    private final Map<Class<? extends IEventData>, List<EventListener>> eventClass2ListenerListMap = new HashMap<>();

    @Override
    public EServiceOrder getOrder() {
        return EServiceOrder.EVENT_SERVICE;
    }

    @Override
    public void onAfterInit() {
        int listenerCount = 0;
        registryLock.lock();
        try {
            for (List<EventListener> listeners : eventClass2ListenerListMap.values()) {
                listenerCount += listeners.size();
            }
        } finally {
            registryLock.unlock();
        }
        logger.info("事件注册完成：监听数量={}", listenerCount);
    }

    @Override
    public void onShutdown() {
        registryLock.lock();
        try {
            eventClass2ListenerListMap.clear();
        } finally {
            registryLock.unlock();
        }
    }

    /*
     功能：登记强类型事件监听，拒绝同一订阅者类型重复订阅同一事件。
     */
    public <T extends IEventData> void register(Class<T> eventClass, Object subscriber, Consumer<T> handler) {
        registryLock.lock();
        try {
            // 1. 校验同一订阅者类不重复注册相同事件
            List<EventListener> existing = eventClass2ListenerListMap.getOrDefault(eventClass, List.of());
            for (EventListener listener : existing) {
                if (listener.subscriberClass() == subscriber.getClass()) {
                    throw new IllegalStateException(
                            "事件重复注册：事件=" + eventClass.getName() + "，订阅者=" + subscriber.getClass().getName()
                    );
                }
            }

            // 2. 写时复制构造新的不可变监听快照并替换映射
            List<EventListener> updated = new ArrayList<>(existing.size() + 1);
            updated.addAll(existing);
            updated.add(new EventListener(subscriber.getClass(), event -> handler.accept(eventClass.cast(event))));
            eventClass2ListenerListMap.put(eventClass, Collections.unmodifiableList(updated));
        } finally {
            registryLock.unlock();
        }
    }

    /*
     功能：按注册顺序串行分发事件；默认传播异常，指定 onListenerFailure 时记录并继续执行后续监听。
     */
    public void sendEventData(IEventData event, BiConsumer<Class<?>, Exception> onListenerFailure) {
        // 1. 短暂持锁读取当前事件的不可变监听列表快照
        List<EventListener> listeners;
        registryLock.lock();
        try {
            listeners = eventClass2ListenerListMap.getOrDefault(event.getClass(), List.of());
        } finally {
            registryLock.unlock();
        }

        // 2. 在锁外按注册顺序串行触发各监听器并按策略处理异常
        for (EventListener listener : listeners) {
            try {
                listener.handler().accept(event);
            } catch (Exception failure) {
                logger.error(
                        "事件监听失败：事件={}，订阅者={}",
                        event.getClass().getName(),
                        listener.subscriberClass().getName(),
                        failure
                );
                if (onListenerFailure == null) {
                    throw failure;
                }
                onListenerFailure.accept(listener.subscriberClass(), failure);
            }
        }
    }
}
