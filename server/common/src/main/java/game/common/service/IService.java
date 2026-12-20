package game.common.service;

/*
 功能：服务端所有单例组件（Service / Manager / ActorHandler / Controller / ClientHandler）的统一生命周期接口。
 */
public interface IService {
    default EServiceOrder getOrder() {
        return EServiceOrder.DEFAULT;
    }

    default void onInit() {
    }

    default void onAfterInit() {
    }

    default void onShutdown() {
    }
}
