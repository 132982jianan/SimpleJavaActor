package game.game.modules.role;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.role.manager.RoleGameplayManager;
import game.proto.BagDeleteItemReq;
import game.proto.BagDropItemReq;
import game.proto.BagEquipItemReq;
import game.proto.BagSwapPosReq;
import game.proto.GmCommandReq;
import game.proto.ShopBuyReq;
import game.proto.SkillEquipReq;
import game.proto.SkillLearnReq;
import game.proto.UsePotionReq;

/*
 功能：角色背包、装备、药水、技能、商店与 GM 领域服务唯一入口。
 */
public final class RoleGameplayService implements IService {
    // 处理 16 格背包、5 槽装备、红蓝药、技能、商店与 GM 业务
    private RoleGameplayManager roleGameplayManager;

    public static RoleGameplayService getIns() {
        return SingletonFactory.getInst(RoleGameplayService.class);
    }

    @Override
    public void onInit() {
        roleGameplayManager = SingletonFactory.getInst(RoleGameplayManager.class);
    }

    /*
     功能：交换背包两个格位道具。
     */
    public void handleBagSwapPos(PlayerActor actor, BagSwapPosReq req) {
        roleGameplayManager.handleBagSwapPos(actor, req);
    }

    /*
     功能：穿戴装备或装载红蓝药快捷槽。
     */
    public void handleBagEquipItem(PlayerActor actor, BagEquipItemReq req) {
        roleGameplayManager.handleBagEquipItem(actor, req);
    }

    /*
     功能：销毁背包指定格位道具。
     */
    public void handleBagDeleteItem(PlayerActor actor, BagDeleteItemReq req) {
        roleGameplayManager.handleBagDeleteItem(actor, req);
    }

    /*
     功能：将背包道具丢弃至当前地图地面。
     */
    public void handleBagDropItem(PlayerActor actor, BagDropItemReq req) {
        roleGameplayManager.handleBagDropItem(actor, req);
    }

    /*
     功能：快捷喝红药或蓝药。
     */
    public void handleUsePotion(PlayerActor actor, UsePotionReq req) {
        roleGameplayManager.handleUsePotion(actor, req);
    }

    /*
     功能：学习新职业技能。
     */
    public void handleSkillLearn(PlayerActor actor, SkillLearnReq req) {
        roleGameplayManager.handleSkillLearn(actor, req);
    }

    /*
     功能：装配已学技能至 4 格快捷技能栏。
     */
    public void handleSkillEquip(PlayerActor actor, SkillEquipReq req) {
        roleGameplayManager.handleSkillEquip(actor, req);
    }

    /*
     功能：在当前所在地图的 NPC 商店购买物品。
     */
    public void handleShopBuy(PlayerActor actor, ShopBuyReq req) {
        roleGameplayManager.handleShopBuy(actor, req);
    }

    /*
     功能：执行 GM 调试指令。
     */
    public void handleGmCommand(PlayerActor actor, GmCommandReq req) {
        roleGameplayManager.handleGmCommand(actor, req);
    }
}
