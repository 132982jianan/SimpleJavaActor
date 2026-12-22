package game.game.modules.skill.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.skill.SkillService;
import game.proto.SkillLearnReq;

/*
 功能：接收学习职业技能请求。
 */
public final class MsgSkillLearnHandler extends AbsPlayerRequestHandler<PlayerActor, SkillLearnReq> {
    // 委托技能领域服务执行技能学习
    private SkillService skillService;

    @Override
    public void onInit() {
        skillService = SkillService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, SkillLearnReq skillLearnReq) {
        skillService.handleSkillLearn(playerActor, skillLearnReq);
    }
}
