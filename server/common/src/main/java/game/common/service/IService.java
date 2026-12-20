package game.common.service;

/*
 功能：服务端所有单例组件（Service / Manager / ActorHandler / Controller / ClientHandler）的统一生命周期接口。
 */
public interface IService {
    default EServiceOrder getOrder() {
        return EServiceOrder.DEFAULT;
    }

    /*
     功能：装配当前组件依赖的其他单例引用并执行初始化（全部单例均已登记到 SingletonFactory 后按 EServiceOrder 依次执行）。
     */
    default void onInit() {
    }

    /*
     功能：公共基础设施（Nacos/Luban/MongoDB/Redis/时钟）全部就绪后的启动钩子。
     */
    default void onAfterInit() {
    }

    default void onShutdown() {
    }
}
