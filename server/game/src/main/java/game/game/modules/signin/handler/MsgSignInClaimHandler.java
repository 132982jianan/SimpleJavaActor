package game.game.modules.signin.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.signin.SignInService;
import game.proto.SignInClaimReq;

/*
 功能：接收每日签到领奖请求。
 */
public final class MsgSignInClaimHandler extends AbsPlayerRequestHandler<PlayerActor, SignInClaimReq> {
    // 委托每日签到领域服务执行签到领奖
    private SignInService signInService;

    @Override
    public void onInit() {
        signInService = SignInService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, SignInClaimReq signInClaimReq) {
        signInService.handleSignInClaim(playerActor, signInClaimReq);
    }
}
