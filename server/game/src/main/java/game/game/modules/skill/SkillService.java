package game.game.modules.skill;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.skill.manager.SkillManager;
import game.proto.SkillEquipReq;
import game.proto.SkillLearnReq;

/*
 功能：职业技能领域的唯一对外服务入口（技能学习与快捷技能栏装配）。
 */
public final class SkillService implements IService {
    // 执行职业技能学习与快捷栏装配的领域管理器
    private SkillManager skillManager;

    public static SkillService getIns() {
        return SingletonFactory.getInst(SkillService.class);
    }

    @Override
    public void onInit() {
        skillManager = SingletonFactory.getInst(SkillManager.class);
    }

    /*
     功能：处理玩家学习职业技能请求。
     */
    public void handleSkillLearn(PlayerActor playerActor, SkillLearnReq skillLearnReq) {
        skillManager.handleSkillLearn(playerActor, skillLearnReq);
    }

    /*
     功能：处理玩家装配快捷技能栏请求。
     */
    public void handleSkillEquip(PlayerActor playerActor, SkillEquipReq skillEquipReq) {
        skillManager.handleSkillEquip(playerActor, skillEquipReq);
    }
}
