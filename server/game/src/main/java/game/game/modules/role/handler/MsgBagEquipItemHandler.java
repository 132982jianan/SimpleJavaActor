package game.game.modules.role.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.role.RoleGameplayService;
import game.proto.BagEquipItemReq;

/*
 功能：装备穿戴或红蓝快捷栏装载请求处理器（Owner=PlayerActor）。
 */
public final class MsgBagEquipItemHandler extends AbsPlayerRequestHandler<PlayerActor, BagEquipItemReq> {
    // 执行穿戴装备或装载快捷药水栏
    private RoleGameplayService roleGameplayService;

    @Override
    public void onInit() {
        roleGameplayService = RoleGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, BagEquipItemReq request) {
        roleGameplayService.handleBagEquipItem(actor, request);
    }
}
