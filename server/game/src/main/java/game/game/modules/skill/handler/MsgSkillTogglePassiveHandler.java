package game.game.modules.skill.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.skill.SkillService;
import game.proto.SkillTogglePassiveReq;

/*
 功能：客户端开启/关闭被动或光环技能请求处理器。
 */
public final class MsgSkillTogglePassiveHandler extends AbsPlayerRequestHandler<PlayerActor, SkillTogglePassiveReq> {
    // 委托 SkillService 切换被动/光环技能开关
    private SkillService skillService;

    @Override
    public void onInit() {
        skillService = SkillService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor owner, SkillTogglePassiveReq request) {
        skillService.handleSkillTogglePassive(owner, request);
    }
}
