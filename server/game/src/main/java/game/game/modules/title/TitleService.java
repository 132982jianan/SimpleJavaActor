package game.game.modules.title;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.title.manager.TitleManager;
import game.proto.TitleEquipReq;

/*
 功能：称号领域的唯一对外服务入口（已解锁称号佩戴与卸下）。
 */
public final class TitleService implements IService {
    // 执行称号佩戴校验与地图外观同步的领域管理器
    private TitleManager titleManager;

    public static TitleService getIns() {
        return SingletonFactory.getInst(TitleService.class);
    }

    @Override
    public void onInit() {
        titleManager = SingletonFactory.getInst(TitleManager.class);
    }

    /*
     功能：处理玩家佩戴或卸下称号请求。
     */
    public void handleTitleEquip(PlayerActor playerActor, TitleEquipReq titleEquipReq) {
        titleManager.handleTitleEquip(playerActor, titleEquipReq);
    }
}
