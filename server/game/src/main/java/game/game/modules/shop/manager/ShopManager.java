package game.game.modules.shop.manager;

import game.common.db.DbRole;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.service.IService;
import game.common.xls.ShopConfig;
import game.common.xls.ShopItemConfig;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.ShopBuyReq;
import game.proto.ShopBuyResp;

/*
 功能：NPC 商店管理器（同地图商店校验、金币扣费、背包/邮件发货与购买任务进度推进）。
 */
public final class ShopManager implements IService {
    // 扣减金币、发放道具、推进购买任务并同步全量角色状态
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    /*
     功能：处理玩家在当前地图 NPC 商店消耗金币购买道具并记录购买任务进度。
     */
    public void handleShopBuy(PlayerActor playerActor, ShopBuyReq shopBuyReq) {
        // 1. 校验商品配置与所属商店是否在玩家当前所在地图
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        ShopItemConfig shopItemConfig = LegendConfigModule.getShopItem(shopBuyReq.getShopItemId());
        if (shopItemConfig == null) {
            playerService.postToClient(player, ShopBuyResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        ShopConfig shopConfig = LegendConfigModule.getShop(shopItemConfig.shopId);
        if (shopConfig == null || shopConfig.mapId != dbRole.getMapId()) {
            playerService.postToClient(player, ShopBuyResp.newBuilder().setCode(ErrorCode.ShopNotInSameMap).build());
            return;
        }

        // 2. 计算总价并校验角色金币余额充足
        int count = Math.max(1, Math.min(99, shopBuyReq.getCount()));
        long totalCost = (long) shopItemConfig.gold * count;
        if (dbRole.getGold() < totalCost) {
            playerService.postToClient(player, ShopBuyResp.newBuilder().setCode(ErrorCode.GoldNotEnough).build());
            return;
        }

        // 3. 扣款发道具、推进商店购买任务进度并同步全量状态
        dbRole.setGold(dbRole.getGold() - totalCost);
        playerService.addItemOrDeliverMail(player, shopItemConfig.itemId, count, "商店购买补发");
        playerService.recordQuestProgress(player, 4, shopItemConfig.itemId, count);
        playerService.postToClient(player, ShopBuyResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setGoldLeft(dbRole.getGold())
                .build());
        playerService.syncFullPlayerState(player, false);
    }
}
