package game.game.modules.skill;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.skill.manager.SkillManager;
import game.proto.SkillEquipBatchReq;
import game.proto.SkillEquipReq;
import game.proto.SkillLearnReq;
import game.proto.SkillTogglePassiveReq;

/*
 功能：职业技能领域的唯一对外服务入口（技能学习、6 槽快捷栏单槽/批量装配与被动/光环开关）。
 */
public final class SkillService implements IService {
    // 执行职业技能学习、快捷栏装配与被动开关的领域管理器
    private SkillManager skillManager;

    public static SkillService getIns() {
        return SingletonFactory.getInst(SkillService.class);
    }

    @Override
    public void onInit() {
        skillManager = SingletonFactory.getInst(SkillManager.class);
    }

    /*
     功能：处理玩家学习职业技能请求（幂等兼容）。
     */
    public void handleSkillLearn(PlayerActor playerActor, SkillLearnReq skillLearnReq) {
        skillManager.handleSkillLearn(playerActor, skillLearnReq);
    }

    /*
     功能：处理玩家单槽装配快捷技能栏请求。
     */
    public void handleSkillEquip(PlayerActor playerActor, SkillEquipReq skillEquipReq) {
        skillManager.handleSkillEquip(playerActor, skillEquipReq);
    }

    /*
     功能：处理玩家批量保存 6 槽快捷技能栏请求。
     */
    public void handleSkillEquipBatch(PlayerActor playerActor, SkillEquipBatchReq req) {
        skillManager.handleSkillEquipBatch(playerActor, req);
    }

    /*
     功能：处理玩家开启或关闭被动/光环技能请求。
     */
    public void handleSkillTogglePassive(PlayerActor playerActor, SkillTogglePassiveReq req) {
        skillManager.handleSkillTogglePassive(playerActor, req);
    }
}
