package game.common.modules.event.model;

import java.util.function.Consumer;

/*
 功能：已注册的事件监听器封装，保留订阅者类型用于防重与异常日志定位。
 */
public record EventListener(
        Class<?> subscriberClass,
        Consumer<IEventData> handler
) {
}
