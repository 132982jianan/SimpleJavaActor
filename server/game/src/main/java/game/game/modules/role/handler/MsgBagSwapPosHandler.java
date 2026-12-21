package game.game.modules.role.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.role.RoleGameplayService;
import game.proto.BagSwapPosReq;

/*
 功能：背包换位请求处理器（Owner=PlayerActor）。
 */
public final class MsgBagSwapPosHandler extends AbsPlayerRequestHandler<PlayerActor, BagSwapPosReq> {
    // 交换背包指定两个格位道具
    private RoleGameplayService roleGameplayService;

    @Override
    public void onInit() {
        roleGameplayService = RoleGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, BagSwapPosReq request) {
        roleGameplayService.handleBagSwapPos(actor, request);
    }
}
