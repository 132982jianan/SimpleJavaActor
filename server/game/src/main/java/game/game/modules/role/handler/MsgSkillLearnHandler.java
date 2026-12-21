package game.game.modules.role.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.role.RoleGameplayService;
import game.proto.SkillLearnReq;

/*
 功能：学习职业技能请求处理器（Owner=PlayerActor）。
 */
public final class MsgSkillLearnHandler extends AbsPlayerRequestHandler<PlayerActor, SkillLearnReq> {
    // 校验解锁等级并学习职业技能
    private RoleGameplayService roleGameplayService;

    @Override
    public void onInit() {
        roleGameplayService = RoleGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, SkillLearnReq request) {
        roleGameplayService.handleSkillLearn(actor, request);
    }
}
