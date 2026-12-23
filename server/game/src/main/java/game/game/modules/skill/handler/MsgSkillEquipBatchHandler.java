package game.game.modules.skill.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.skill.SkillService;
import game.proto.SkillEquipBatchReq;

/*
 功能：客户端批量保存单页 6 槽快捷技能栏请求处理器。
 */
public final class MsgSkillEquipBatchHandler extends AbsPlayerRequestHandler<PlayerActor, SkillEquipBatchReq> {
    // 委托 SkillService 批量保存单页 6 槽快捷技能栏
    private SkillService skillService;

    @Override
    public void onInit() {
        skillService = SkillService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor owner, SkillEquipBatchReq request) {
        skillService.handleSkillEquipBatch(owner, request);
    }
}
