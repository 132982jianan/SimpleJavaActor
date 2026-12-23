package game.game.modules.gm;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.manager.GmManager;
import game.game.modules.player.actor.PlayerActor;
import game.proto.GmCommandReq;
import game.proto.GmListReq;

/*
 功能：调试 GM 指令领域的唯一对外服务入口（分类命令注册、命令执行与可视化列表查询）。
 */
public final class GmService implements IService {
    // 托管 GM 命令注册表、参数解析与命令分发
    private GmManager gmManager;

    public static GmService getIns() {
        return SingletonFactory.getInst(GmService.class);
    }

    @Override
    public void onInit() {
        gmManager = SingletonFactory.getInst(GmManager.class);
    }

    /*
     功能：供各 AbsGmCommand 子类在 onAfterInit 阶段自动注册。
     */
    public void registerCommand(AbsGmCommand command) {
        gmManager.gmRegister(command);
    }

    /*
     功能：处理玩家调试 GM 指令执行请求。
     */
    public void handleGmCommand(PlayerActor playerActor, GmCommandReq gmCommandReq) {
        gmManager.handleGmCommand(playerActor, gmCommandReq);
    }

    /*
     功能：处理客户端拉取分类 GM 命令列表请求。
     */
    public void handleGmList(PlayerActor playerActor, GmListReq gmListReq) {
        gmManager.handleGmList(playerActor, gmListReq);
    }
}
