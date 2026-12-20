package game.portal.modules.game;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.portal.modules.game.manager.GameRouteManager;
import game.portal.modules.game.model.GameAddressResponse;
import game.portal.modules.game.model.HealthResponse;

/*
 功能：Portal 入口路由领域服务唯一入口。
 */
public final class GameRouteService implements IService {
    // 统计核心节点健康状态并轮询选择可用 Game WebSocket 接入地址
    private GameRouteManager gameRouteManager;

    public static GameRouteService getIns() {
        return SingletonFactory.getInst(GameRouteService.class);
    }

    @Override
    public void onInit() {
        gameRouteManager = SingletonFactory.getInst(GameRouteManager.class);
    }

    /*
     功能：获取集群健康检查状态。
     */
    public HealthResponse getHealthStatus() {
        return gameRouteManager.getHealthStatus();
    }

    /*
     功能：轮询返回一个可用的 Game WebSocket 接入地址（不可用时返回空对象）。
     */
    public GameAddressResponse selectGameAddress() {
        return gameRouteManager.selectGameAddress();
    }
}
