package game.game.modules.mail.manager;

import game.common.db.DbRole;
import game.common.db.model.MailDoc;
import game.common.service.IService;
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
import java.util.ArrayList;
import java.util.List;

/*
 功能：系统邮件管理器（收件箱列表下发、单封或一键领取金币道具附件与删除邮件）。
 */
public final class MailManager implements IService {
    // 读写角色背包与金币、下发响应并同步全量角色档案
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    /*
     功能：向玩家下发当前角色收件箱中的全部系统邮件列表。
     */
    public void handleMailList(PlayerActor playerActor, MailListReq mailListReq) {
        Player player = playerActor.getState().getPlayer();
        MailListResp.Builder mailListRespBuilder = MailListResp.newBuilder().setCode(ErrorCode.ErrOk);
        for (MailDoc mail : player.getDbRole().getMails()) {
            mailListRespBuilder.addMails(mail.toProto());
        }
        playerService.postToClient(player, mailListRespBuilder.build());
    }

    /*
     功能：处理玩家单封或一键领取系统邮件中的金币与道具附件。
     */
    public void handleMailClaim(PlayerActor playerActor, MailClaimReq mailClaimReq) {
        // 1. 遍历未领取邮件，按单封或一键模式逐封校验背包空间并发放金币与道具附件
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        List<Long> claimedIds = new ArrayList<>();
        for (MailDoc mail : dbRole.getMails()) {
            if (mail.isClaimed()) {
                continue;
            }
            if (!mailClaimReq.getClaimAll() && mail.getMailId() != mailClaimReq.getMailId()) {
                continue;
            }
            if (mail.getGold() > 0) {
                dbRole.setGold(dbRole.getGold() + mail.getGold());
            }
            if (mail.getItemId() > 0 && mail.getItemNum() > 0) {
                if (playerService.findFreeBagIndex(dbRole) < 0 && !hasItemInBag(dbRole, mail.getItemId())) {
                    if (!mailClaimReq.getClaimAll()) {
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
            if (!mailClaimReq.getClaimAll()) {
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
    public void handleMailDelete(PlayerActor playerActor, MailDeleteReq mailDeleteReq) {
        Player player = playerActor.getState().getPlayer();
        boolean removed = player.getDbRole().getMails().removeIf(mail -> mail.getMailId() == mailDeleteReq.getMailId());
        playerService.postToClient(player, MailDeleteResp.newBuilder()
                .setCode(removed ? ErrorCode.ErrOk : ErrorCode.MailNotFound)
                .setMailId(mailDeleteReq.getMailId())
                .build());
        if (removed) {
            playerService.syncFullPlayerState(player, false);
        }
    }

    private static boolean hasItemInBag(DbRole dbRole, int itemId) {
        return dbRole.getBag().stream().anyMatch(bagSlot -> bagSlot.getItemId() == itemId);
    }
}
