package game.common.service;

/*
 功能：各节点 Actor 消息处理器注册接口，在生命周期 onAfterInit 阶段统一向 ActorManagerService 注册邮箱消息。
 */
public interface IActorHandler extends IService {
    void registerHandlers();

    @Override
    default void onAfterInit() {
        registerHandlers();
    }
}
