package game.game.modules.system.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.system.SystemGameplayService;
import game.proto.TitleEquipReq;

/*
 功能：佩戴或隐藏称号请求处理器（Owner=PlayerActor）。
 */
public final class MsgTitleEquipHandler extends AbsPlayerRequestHandler<PlayerActor, TitleEquipReq> {
    // 切换当前佩戴称号并同步头顶与战力
    private SystemGameplayService systemGameplayService;

    @Override
    public void onInit() {
        systemGameplayService = SystemGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, TitleEquipReq request) {
        systemGameplayService.handleTitleEquip(actor, request);
    }
}
