package game.game.modules.system.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.system.SystemGameplayService;
import game.proto.SignInClaimReq;

/*
 功能：每日签到领奖请求处理器（Owner=PlayerActor）。
 */
public final class MsgSignInClaimHandler extends AbsPlayerRequestHandler<PlayerActor, SignInClaimReq> {
    // 校验逻辑业务日并发放签到奖励
    private SystemGameplayService systemGameplayService;

    @Override
    public void onInit() {
        systemGameplayService = SystemGameplayService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, SignInClaimReq request) {
        systemGameplayService.handleSignInClaim(actor, request);
    }
}
