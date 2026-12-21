package game.game.modules.role.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.role.RoleGameplayService;
import game.proto.SkillEquipReq;

/*
 功能：装配技能到快捷栏请求处理器（Owner=PlayerActor）。
 */
public final class MsgSkillEquipHandler extends AbsPlayerRequestHandler<PlayerActor, SkillEquipReq> {
    // 装配已学技能到 0~3 快捷栏槽位
    private RoleGameplayService roleGameplayService;

    @Override
    public void onInit() {
        roleGameplayService = RoleGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, SkillEquipReq request) {
        roleGameplayService.handleSkillEquip(actor, request);
    }
}
