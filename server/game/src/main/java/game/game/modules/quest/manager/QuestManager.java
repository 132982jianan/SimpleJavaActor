package game.game.modules.quest.manager;

import game.common.db.DbRole;
import game.common.db.quest.QuestProgressDoc;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.service.IService;
import game.common.xls.QuestConfig;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.QuestClaimReq;
import game.proto.QuestClaimResp;

/*
 功能：任务领奖管理器（校验任务完成态并发放金币、经验、道具与称号奖励）。
 */
public final class QuestManager implements IService {
    // 发放经验/道具/称号、下发回包并同步全量角色档案与地图实体
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    /*
     功能：处理玩家领取已完成任务的金币、经验、道具及称号奖励。
     */
    public void handleQuestClaim(PlayerActor playerActor, QuestClaimReq questClaimReq) {
        // 1. 查找目标任务进度并校验配置与可领奖状态
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        QuestProgressDoc targetQuestProgress = null;
        for (QuestProgressDoc questProgress : dbRole.getQuests()) {
            if (questProgress.getQuestId() == questClaimReq.getQuestId()) {
                targetQuestProgress = questProgress;
                break;
            }
        }
        QuestConfig questConfig = LegendConfigModule.getQuest(questClaimReq.getQuestId());
        if (targetQuestProgress == null || questConfig == null || targetQuestProgress.getState() != 1) {
            playerService.postToClient(player, QuestClaimResp.newBuilder()
                    .setCode(ErrorCode.QuestNotCompleted)
                    .setQuestId(questClaimReq.getQuestId())
                    .build());
            return;
        }

        // 2. 标记任务已领奖并发放金币、经验、道具与解锁称号
        targetQuestProgress.setState(2);
        dbRole.setGold(dbRole.getGold() + questConfig.rewardGold);
        boolean leveledUp = playerService.addExp(player, questConfig.rewardExp);
        if (questConfig.rewardItemId > 0 && questConfig.rewardItemNum > 0) {
            playerService.addItemOrDeliverMail(player, questConfig.rewardItemId, questConfig.rewardItemNum, "任务奖励背包满补发");
        }
        if (questConfig.unlockTitleId > 0) {
            playerService.unlockTitle(player, questConfig.unlockTitleId);
        }

        // 3. 回包领奖成功并按需同步场景实体属性与外观
        playerService.postToClient(player, QuestClaimResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setQuestId(questClaimReq.getQuestId())
                .build());
        playerService.syncFullPlayerState(player, leveledUp || questConfig.unlockTitleId > 0);
    }
}
