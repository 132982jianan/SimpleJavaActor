package game.common.modules.event;

import game.common.modules.event.manager.EventManager;
import game.common.modules.event.model.IEventData;
import game.common.service.EServiceOrder;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/*
 功能：通用领域事件总线对外唯一入口服务，委托 EventManager 维护订阅与串行分发。
 */
public final class EventService implements IService {
    // 维护领域事件监听器注册表并执行串行事件分发
    private EventManager eventManager;

    public static EventService getIns() {
        return SingletonFactory.getInst(EventService.class);
    }

    @Override
    public EServiceOrder getOrder() {
        return EServiceOrder.EVENT_SERVICE;
    }

    @Override
    public void onInit() {
        eventManager = SingletonFactory.getInst(EventManager.class);
    }

    /*
     功能：注册事件监听器。
     */
    public <T extends IEventData> void register(Class<T> eventClass, Object subscriber, Consumer<T> handler) {
        eventManager.register(eventClass, subscriber, handler);
    }

    /*
     功能：串行发布领域事件（异常默认向上传播）。
     */
    public void sendEventData(IEventData event) {
        eventManager.sendEventData(event, null);
    }

    /*
     功能：串行发布领域事件（允许调用方自定义单监听器失败回调）。
     */
    public void sendEventData(IEventData event, BiConsumer<Class<?>, Exception> onListenerFailure) {
        eventManager.sendEventData(event, onListenerFailure);
    }
}
