package game.game.modules.role.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.role.RoleGameplayService;
import game.proto.BagDropItemReq;

/*
 功能：背包丢弃道具至地面请求处理器（Owner=PlayerActor）。
 */
public final class MsgBagDropItemHandler extends AbsPlayerRequestHandler<PlayerActor, BagDropItemReq> {
    // 从背包移除道具并投递到当前地图地面
    private RoleGameplayService roleGameplayService;

    @Override
    public void onInit() {
        roleGameplayService = RoleGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, BagDropItemReq request) {
        roleGameplayService.handleBagDropItem(actor, request);
    }
}
