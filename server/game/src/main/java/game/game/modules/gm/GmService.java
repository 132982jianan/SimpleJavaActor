package game.game.modules.gm;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.gm.manager.GmManager;
import game.game.modules.player.actor.PlayerActor;
import game.proto.GmCommandReq;

/*
 功能：调试 GM 指令领域的唯一对外服务入口（资源发放、召唤 Boss、测试邮件与分线调试）。
 */
public final class GmService implements IService {
    // 解析并执行玩家调试 GM 命令的领域管理器
    private GmManager gmManager;

    public static GmService getIns() {
        return SingletonFactory.getInst(GmService.class);
    }

    @Override
    public void onInit() {
        gmManager = SingletonFactory.getInst(GmManager.class);
    }

    /*
     功能：处理玩家调试 GM 指令请求。
     */
    public void handleGmCommand(PlayerActor playerActor, GmCommandReq gmCommandReq) {
        gmManager.handleGmCommand(playerActor, gmCommandReq);
    }
}
