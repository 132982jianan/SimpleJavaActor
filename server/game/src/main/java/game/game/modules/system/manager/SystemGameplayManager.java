package game.game.modules.system.manager;

import game.common.db.DbRole;
import game.common.db.model.MailDoc;
import game.common.db.model.QuestProgressDoc;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.service.IService;
import game.common.time.GameClock;
import game.common.xls.QuestConfig;
import game.common.xls.SignInConfig;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.MailClaimReq;
import game.proto.MailClaimResp;
import game.proto.MailDeleteReq;
import game.proto.MailDeleteResp;
import game.proto.MailListReq;
import game.proto.MailListResp;
import game.proto.QuestClaimReq;
import game.proto.QuestClaimResp;
import game.proto.SignInClaimReq;
import game.proto.SignInClaimResp;
import game.proto.TitleEquipReq;
import game.proto.TitleEquipResp;
import java.util.ArrayList;
import java.util.List;

/*
 功能：传奇成长系统管理器（主线/日常任务领奖、系统邮件附件领取/删除、跨天每日签到与称号佩戴）。
 */
public final class SystemGameplayManager implements IService {
    // 操作角色金币/经验/道具/称号并同步全量角色档案与地图实体
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    /*
     功能：处理玩家领取已完成任务的金币、经验、道具及称号奖励。
     */
    public void handleQuestClaim(PlayerActor actor, QuestClaimReq req) {
        // 1. 查找目标任务进度并校验配置与可领奖状态
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        QuestProgressDoc target = null;
        for (QuestProgressDoc q : role.getQuests()) {
            if (q.getQuestId() == req.getQuestId()) {
                target = q;
                break;
            }
        }
        QuestConfig cfg = LegendConfigModule.getQuest(req.getQuestId());
        if (target == null || cfg == null || target.getState() != 1) {
            playerService.postToClient(player, QuestClaimResp.newBuilder()
                    .setCode(ErrorCode.QuestNotCompleted)
                    .setQuestId(req.getQuestId())
                    .build());
            return;
        }

        // 2. 标记任务已领奖并发放金币、经验、道具与解锁称号
        target.setState(2);
        role.setGold(role.getGold() + cfg.rewardGold);
        boolean leveledUp = playerService.addExp(player, cfg.rewardExp);
        if (cfg.rewardItemId > 0 && cfg.rewardItemNum > 0) {
            playerService.addItemOrDeliverMail(player, cfg.rewardItemId, cfg.rewardItemNum, "任务奖励背包满补发");
        }
        if (cfg.unlockTitleId > 0) {
            playerService.unlockTitle(player, cfg.unlockTitleId);
        }

        // 3. 回包领奖成功并按需同步场景实体属性与外观
        playerService.postToClient(player, QuestClaimResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setQuestId(req.getQuestId())
                .build());
        playerService.syncFullPlayerState(player, leveledUp || cfg.unlockTitleId > 0);
    }

    /*
     功能：向玩家下发当前角色收件箱中的全部系统邮件列表。
     */
    public void handleMailList(PlayerActor actor, MailListReq req) {
        Player player = actor.getState().getPlayer();
        MailListResp.Builder builder = MailListResp.newBuilder().setCode(ErrorCode.ErrOk);
        for (MailDoc mail : player.getDbRole().getMails()) {
            builder.addMails(mail.toProto());
        }
        playerService.postToClient(player, builder.build());
    }

    /*
     功能：处理玩家单封或一键领取系统邮件中的金币与道具附件。
     */
    public void handleMailClaim(PlayerActor actor, MailClaimReq req) {
        // 1. 遍历未领取邮件，按单封或一键模式逐封校验背包空间并发放金币与道具附件
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        List<Long> claimedIds = new ArrayList<>();
        for (MailDoc mail : role.getMails()) {
            if (mail.isClaimed()) {
                continue;
            }
            if (!req.getClaimAll() && mail.getMailId() != req.getMailId()) {
                continue;
            }
            if (mail.getGold() > 0) {
                role.setGold(role.getGold() + mail.getGold());
            }
            if (mail.getItemId() > 0 && mail.getItemNum() > 0) {
                if (playerService.findFreeBagIndex(role) < 0 && !hasItemInBag(role, mail.getItemId())) {
                    if (!req.getClaimAll()) {
                        playerService.postToClient(player, MailClaimResp.newBuilder()
                                .setCode(ErrorCode.BagFull)
                                .build());
                        return;
                    }
                    continue;
                }
                playerService.addItemOrDeliverMail(player, mail.getItemId(), mail.getItemNum(), "邮件附件补发");
            }
            mail.setClaimed(true);
            claimedIds.add(mail.getMailId());
            if (!req.getClaimAll()) {
                break;
            }
        }

        // 2. 若没有任何邮件成功领取则返回未找到错误码
        if (claimedIds.isEmpty()) {
            playerService.postToClient(player, MailClaimResp.newBuilder()
                    .setCode(ErrorCode.MailNotFound)
                    .build());
            return;
        }

        // 3. 回包已领取邮件 ID 列表并同步全量角色档案
        playerService.postToClient(player, MailClaimResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .addAllClaimedIds(claimedIds)
                .build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：处理玩家删除指定邮件 ID 的系统邮件。
     */
    public void handleMailDelete(PlayerActor actor, MailDeleteReq req) {
        Player player = actor.getState().getPlayer();
        boolean removed = player.getDbRole().getMails().removeIf(m -> m.getMailId() == req.getMailId());
        playerService.postToClient(player, MailDeleteResp.newBuilder()
                .setCode(removed ? ErrorCode.ErrOk : ErrorCode.MailNotFound)
                .setMailId(req.getMailId())
                .build());
        if (removed) {
            playerService.syncFullPlayerState(player, false);
        }
    }

    /*
     功能：处理玩家每日签到（7 日循环），发放当日金币与道具奖励并记录业务日。
     */
    public void handleSignInClaim(PlayerActor actor, SignInClaimReq req) {
        // 1. 校验当日是否已经完成签到
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        if (role.getSignIn().isSignedToday()) {
            playerService.postToClient(player, SignInClaimResp.newBuilder()
                    .setCode(ErrorCode.SignInAlreadyDone)
                    .setSignIn(role.getSignIn().toProto())
                    .build());
            return;
        }

        // 2. 计算 7 日循环签到天数、记录业务日并发放对应金币与道具奖励
        int nextDay = (role.getSignIn().getTotalDays() % 7) + 1;
        SignInConfig cfg = LegendConfigModule.getSignIn(nextDay);
        role.getSignIn().setTotalDays(nextDay);
        role.getSignIn().setLastSignDay(GameClock.currentDayKey());
        if (cfg != null) {
            role.setGold(role.getGold() + cfg.rewardGold);
            if (cfg.rewardItemId > 0 && cfg.rewardItemNum > 0) {
                playerService.addItemOrDeliverMail(player, cfg.rewardItemId, cfg.rewardItemNum, "每日签到补发");
            }
        }

        // 3. 回包签到结果并同步全量角色状态
        playerService.postToClient(player, SignInClaimResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRewardDay(nextDay)
                .setSignIn(role.getSignIn().toProto())
                .build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：处理玩家佩戴已解锁称号或卸下当前称号并同步场景实体展示。
     */
    public void handleTitleEquip(PlayerActor actor, TitleEquipReq req) {
        // 1. 校验待佩戴称号是否已解锁（0 表示卸下称号）
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        int targetTitleId = req.getTitleId();
        if (targetTitleId != 0 && !role.getUnlockedTitles().contains(targetTitleId)) {
            playerService.postToClient(player, TitleEquipResp.newBuilder()
                    .setCode(ErrorCode.TitleNotUnlocked)
                    .setTitleId(role.getEquippedTitleId())
                    .build());
            return;
        }

        // 2. 更新当前佩戴称号、回包并同步至场景实体展示
        role.setEquippedTitleId(targetTitleId);
        playerService.postToClient(player, TitleEquipResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setTitleId(targetTitleId)
                .build());
        playerService.syncFullPlayerState(player, true);
    }

    private static boolean hasItemInBag(DbRole role, int itemId) {
        return role.getBag().stream().anyMatch(slot -> slot.getItemId() == itemId);
    }
}
