package game.game.modules.skill.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.skill.SkillService;
import game.proto.SkillEquipReq;

/*
 功能：接收装配快捷技能槽位请求。
 */
public final class MsgSkillEquipHandler extends AbsPlayerRequestHandler<PlayerActor, SkillEquipReq> {
    // 委托技能领域服务执行技能槽位装配
    private SkillService skillService;

    @Override
    public void onInit() {
        skillService = SkillService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, SkillEquipReq skillEquipReq) {
        skillService.handleSkillEquip(playerActor, skillEquipReq);
    }
}
