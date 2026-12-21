package game.game.modules.role.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.role.RoleGameplayService;
import game.proto.GmCommandReq;

/*
 功能：执行 GM 调试指令请求处理器（Owner=PlayerActor）。
 */
public final class MsgGmCommandHandler extends AbsPlayerRequestHandler<PlayerActor, GmCommandReq> {
    // 执行 addgold / addexp / additem / spawnboss / mail 等 GM 指令
    private RoleGameplayService roleGameplayService;

    @Override
    public void onInit() {
        roleGameplayService = RoleGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, GmCommandReq request) {
        roleGameplayService.handleGmCommand(actor, request);
    }
}
