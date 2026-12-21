package game.game.modules.role.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.role.RoleGameplayService;
import game.proto.UsePotionReq;

/*
 功能：快捷喝红/蓝药水请求处理器（Owner=PlayerActor）。
 */
public final class MsgUsePotionHandler extends AbsPlayerRequestHandler<PlayerActor, UsePotionReq> {
    // 扣除快捷药水并恢复地图实体血蓝
    private RoleGameplayService roleGameplayService;

    @Override
    public void onInit() {
        roleGameplayService = RoleGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, UsePotionReq request) {
        roleGameplayService.handleUsePotion(actor, request);
    }
}
