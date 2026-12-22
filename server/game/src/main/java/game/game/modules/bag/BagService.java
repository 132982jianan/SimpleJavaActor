package game.game.modules.bag;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.bag.manager.BagManager;
import game.game.modules.player.actor.PlayerActor;
import game.proto.BagDeleteItemReq;
import game.proto.BagDropItemReq;
import game.proto.BagEquipItemReq;
import game.proto.BagSwapPosReq;
import game.proto.UsePotionReq;

/*
 功能：背包与装备药水领域的唯一对外服务入口（16 格换位/丢弃/销毁、5 槽装备穿戴与快捷红蓝药水）。
 */
public final class BagService implements IService {
    // 执行背包操作、装备穿戴与快捷喝药的领域管理器
    private BagManager bagManager;

    public static BagService getIns() {
        return SingletonFactory.getInst(BagService.class);
    }

    @Override
    public void onInit() {
        bagManager = SingletonFactory.getInst(BagManager.class);
    }

    /*
     功能：处理背包槽位互换请求。
     */
    public void handleBagSwapPos(PlayerActor playerActor, BagSwapPosReq bagSwapPosReq) {
        bagManager.handleBagSwapPos(playerActor, bagSwapPosReq);
    }

    /*
     功能：处理穿戴装备或装配快捷药水请求。
     */
    public void handleBagEquipItem(PlayerActor playerActor, BagEquipItemReq bagEquipItemReq) {
        bagManager.handleBagEquipItem(playerActor, bagEquipItemReq);
    }

    /*
     功能：处理永久销毁背包指定槽位物品请求。
     */
    public void handleBagDeleteItem(PlayerActor playerActor, BagDeleteItemReq bagDeleteItemReq) {
        bagManager.handleBagDeleteItem(playerActor, bagDeleteItemReq);
    }

    /*
     功能：处理丢弃背包物品至地图地面请求。
     */
    public void handleBagDropItem(PlayerActor playerActor, BagDropItemReq bagDropItemReq) {
        bagManager.handleBagDropItem(playerActor, bagDropItemReq);
    }

    /*
     功能：处理快捷喝红蓝药水请求。
     */
    public void handleUsePotion(PlayerActor playerActor, UsePotionReq usePotionReq) {
        bagManager.handleUsePotion(playerActor, usePotionReq);
    }
}
