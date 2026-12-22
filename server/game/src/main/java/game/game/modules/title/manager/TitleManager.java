package game.game.modules.title.manager;

import game.common.db.DbRole;
import game.common.service.IService;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.TitleEquipReq;
import game.proto.TitleEquipResp;

/*
 功能：称号管理器（校验已解锁称号、更新佩戴状态并同步地图实体头顶展示）。
 */
public final class TitleManager implements IService {
    // 读写角色称号状态、下发回包并同步至地图场景实体
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    /*
     功能：处理玩家佩戴已解锁称号或卸下当前称号并同步场景实体展示。
     */
    public void handleTitleEquip(PlayerActor playerActor, TitleEquipReq titleEquipReq) {
        // 1. 校验待佩戴称号是否已解锁（0 表示卸下称号）
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        int targetTitleId = titleEquipReq.getTitleId();
        if (targetTitleId != 0 && !dbRole.getUnlockedTitles().contains(targetTitleId)) {
            playerService.postToClient(player, TitleEquipResp.newBuilder()
                    .setCode(ErrorCode.TitleNotUnlocked)
                    .setTitleId(dbRole.getEquippedTitleId())
                    .build());
            return;
        }

        // 2. 更新当前佩戴称号、回包并同步至场景实体展示
        dbRole.setEquippedTitleId(targetTitleId);
        playerService.postToClient(player, TitleEquipResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setTitleId(targetTitleId)
                .build());
        playerService.syncFullPlayerState(player, true);
    }
}
