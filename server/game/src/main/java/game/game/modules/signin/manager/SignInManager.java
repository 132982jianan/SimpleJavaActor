package game.game.modules.signin.manager;

import game.common.db.DbRole;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.service.IService;
import game.common.time.GameClock;
import game.common.xls.SignInConfig;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.SignInClaimReq;
import game.proto.SignInClaimResp;

/*
 功能：每日签到管理器（7 日循环签到、业务日防重复与金币道具发放）。
 */
public final class SignInManager implements IService {
    // 发放签到道具、下发响应并同步全量角色状态
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    /*
     功能：处理玩家每日签到（7 日循环），发放当日金币与道具奖励并记录业务日。
     */
    public void handleSignInClaim(PlayerActor playerActor, SignInClaimReq signInClaimReq) {
        // 1. 校验当日是否已经完成签到
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        if (dbRole.getSignIn().isSignedToday()) {
            playerService.postToClient(player, SignInClaimResp.newBuilder()
                    .setCode(ErrorCode.SignInAlreadyDone)
                    .setSignIn(dbRole.getSignIn().toProto())
                    .build());
            return;
        }

        // 2. 计算 7 日循环签到天数、记录业务日并发放对应金币与道具奖励
        int nextDay = (dbRole.getSignIn().getTotalDays() % 7) + 1;
        SignInConfig signInConfig = LegendConfigModule.getSignIn(nextDay);
        dbRole.getSignIn().setTotalDays(nextDay);
        dbRole.getSignIn().setLastSignDay(GameClock.currentDayKey());
        if (signInConfig != null) {
            dbRole.setGold(dbRole.getGold() + signInConfig.rewardGold);
            if (signInConfig.rewardItemId > 0 && signInConfig.rewardItemNum > 0) {
                playerService.addItemOrDeliverMail(player, signInConfig.rewardItemId, signInConfig.rewardItemNum, "每日签到补发");
            }
        }

        // 3. 回包签到结果并同步全量角色状态
        playerService.postToClient(player, SignInClaimResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRewardDay(nextDay)
                .setSignIn(dbRole.getSignIn().toProto())
                .build());
        playerService.syncFullPlayerState(player, false);
    }
}
