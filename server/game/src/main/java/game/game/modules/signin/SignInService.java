package game.game.modules.signin;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.signin.manager.SignInManager;
import game.proto.SignInClaimReq;

/*
 功能：每日签到领域的唯一对外服务入口（7 日循环跨天签到领奖）。
 */
public final class SignInService implements IService {
    // 执行每日签到校验与奖励发放的领域管理器
    private SignInManager signInManager;

    public static SignInService getIns() {
        return SingletonFactory.getInst(SignInService.class);
    }

    @Override
    public void onInit() {
        signInManager = SingletonFactory.getInst(SignInManager.class);
    }

    /*
     功能：处理玩家每日签到领奖请求。
     */
    public void handleSignInClaim(PlayerActor playerActor, SignInClaimReq signInClaimReq) {
        signInManager.handleSignInClaim(playerActor, signInClaimReq);
    }
}
