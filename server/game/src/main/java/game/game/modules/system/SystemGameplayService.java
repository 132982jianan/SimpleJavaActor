package game.game.modules.system;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.system.manager.SystemGameplayManager;
import game.proto.MailClaimReq;
import game.proto.MailDeleteReq;
import game.proto.MailListReq;
import game.proto.QuestClaimReq;
import game.proto.SignInClaimReq;
import game.proto.TitleEquipReq;

/*
 功能：传奇成长系统（任务/邮件/签到/称号）领域服务唯一入口。
 */
public final class SystemGameplayService implements IService {
    // 执行任务领奖、邮件附件领取/删除、跨日每日签到与称号佩戴
    private SystemGameplayManager systemGameplayManager;

    public static SystemGameplayService getIns() {
        return SingletonFactory.getInst(SystemGameplayService.class);
    }

    @Override
    public void onInit() {
        systemGameplayManager = SingletonFactory.getInst(SystemGameplayManager.class);
    }

    /*
     功能：领取已完成任务奖励。
     */
    public void handleQuestClaim(PlayerActor actor, QuestClaimReq req) {
        systemGameplayManager.handleQuestClaim(actor, req);
    }

    /*
     功能：拉取角色邮件列表。
     */
    public void handleMailList(PlayerActor actor, MailListReq req) {
        systemGameplayManager.handleMailList(actor, req);
    }

    /*
     功能：领取单封或全部邮件附件。
     */
    public void handleMailClaim(PlayerActor actor, MailClaimReq req) {
        systemGameplayManager.handleMailClaim(actor, req);
    }

    /*
     功能：删除指定邮件。
     */
    public void handleMailDelete(PlayerActor actor, MailDeleteReq req) {
        systemGameplayManager.handleMailDelete(actor, req);
    }

    /*
     功能：执行每日签到并领取当日七日循环奖励。
     */
    public void handleSignInClaim(PlayerActor actor, SignInClaimReq req) {
        systemGameplayManager.handleSignInClaim(actor, req);
    }

    /*
     功能：佩戴或隐藏称号并刷新头顶展示与战力。
     */
    public void handleTitleEquip(PlayerActor actor, TitleEquipReq req) {
        systemGameplayManager.handleTitleEquip(actor, req);
    }
}
