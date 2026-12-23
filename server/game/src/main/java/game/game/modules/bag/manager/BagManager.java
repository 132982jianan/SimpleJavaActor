package game.game.modules.bag.manager;

import game.common.db.DbRole;
import game.common.db.bag.BagItemDoc;
import game.common.db.bag.QuickPotionDoc;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.modules.player.config.PlayerConfigModule;
import game.common.service.IService;
import game.common.xls.ItemConfig;
import game.game.modules.map.MapService;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.BagDeleteItemReq;
import game.proto.BagDeleteItemResp;
import game.proto.BagDropItemReq;
import game.proto.BagDropItemResp;
import game.proto.BagEquipItemReq;
import game.proto.BagEquipItemResp;
import game.proto.BagSwapPosReq;
import game.proto.BagSwapPosResp;
import game.proto.ErrorCode;
import game.proto.UsePotionReq;
import game.proto.UsePotionResp;
import game.rpc.proto.MapActorDropItemAsk;
import game.rpc.proto.MapActorUsePotionAnswer;
import game.rpc.proto.MapActorUsePotionAsk;

/*
 功能：背包与装备药水管理器（16 格背包换位/丢弃/销毁、5 槽装备穿戴、屠龙称号触发与快捷红蓝药水结算）。
 */
public final class BagManager implements IService {
    // 读写角色档案、下发响应、推进穿戴任务、解锁称号与同步全量状态
    private PlayerService playerService;
    // 同进程地图丢弃地面道具与喝药回血回蓝结算
    private MapService mapService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
        mapService = MapService.getIns();
    }

    /*
     功能：处理玩家交换或移动背包中两个槽位的物品位置。
     */
    public void handleBagSwapPos(PlayerActor playerActor, BagSwapPosReq bagSwapPosReq) {
        // 1. 校验两个背包索引范围合法且不相同
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        int bagCapacity = PlayerConfigModule.getBagCapacity();
        int sourceIndex = bagSwapPosReq.getIndex1();
        int targetIndex = bagSwapPosReq.getIndex2();
        if (sourceIndex < 0 || sourceIndex >= bagCapacity || targetIndex < 0 || targetIndex >= bagCapacity
                || sourceIndex == targetIndex) {
            playerService.postToClient(player, BagSwapPosResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }

        // 2. 查找源槽位物品并与目标槽位互换索引位置
        BagItemDoc sourceItem = findBagSlot(dbRole, sourceIndex);
        if (sourceItem == null) {
            playerService.postToClient(player, BagSwapPosResp.newBuilder().setCode(ErrorCode.ItemNotFound).build());
            return;
        }
        BagItemDoc targetItem = findBagSlot(dbRole, targetIndex);
        sourceItem.setIndex(targetIndex);
        if (targetItem != null) {
            targetItem.setIndex(sourceIndex);
        }

        // 3. 回包成功并推送全量角色档案
        playerService.postToClient(player, BagSwapPosResp.newBuilder().setCode(ErrorCode.ErrOk).build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：处理玩家穿戴背包装备或将红蓝药水装配至快捷药槽并同步属性与外观。
     */
    public void handleBagEquipItem(PlayerActor playerActor, BagEquipItemReq bagEquipItemReq) {
        // 1. 查找目标背包槽位并校验道具配置与请求类型匹配
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        BagItemDoc bagSlot = findBagSlot(dbRole, bagEquipItemReq.getIndex());
        if (bagSlot == null) {
            playerService.postToClient(player, BagEquipItemResp.newBuilder().setCode(ErrorCode.ItemNotFound).build());
            return;
        }
        ItemConfig itemConfig = LegendConfigModule.getItem(bagSlot.getItemId());
        if (itemConfig == null || (bagEquipItemReq.getItemType() > 0 && itemConfig.type != bagEquipItemReq.getItemType())) {
            playerService.postToClient(player, BagEquipItemResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }

        // 2. 装备类道具（type 1~5）：替换对应装备槽、旧装备回背包、推进穿戴任务与屠龙称号并同步地图外观
        if (itemConfig.type >= 1 && itemConfig.type <= 5) {
            int oldEquipId = dbRole.getEquip().getByType(itemConfig.type);
            dbRole.getEquip().setByType(itemConfig.type, itemConfig.id);
            bagSlot.setNum(bagSlot.getNum() - 1);
            int vacatedIndex = bagSlot.getIndex();
            if (bagSlot.getNum() <= 0) {
                dbRole.getBag().remove(bagSlot);
            }
            if (oldEquipId > 0) {
                BagItemDoc existingOld = findBagByItemId(dbRole, oldEquipId);
                if (existingOld != null) {
                    long stackedCount = (long) existingOld.getNum() + 1L;
                    existingOld.setNum((int) Math.min(Integer.MAX_VALUE, stackedCount));
                } else {
                    int targetIndex = findBagSlot(dbRole, vacatedIndex) == null
                            ? vacatedIndex
                            : playerService.findFreeBagIndex(dbRole);
                    if (targetIndex >= 0) {
                        dbRole.getBag().add(new BagItemDoc(targetIndex, oldEquipId, 1));
                    }
                }
            }
            playerService.recordQuestProgress(player, 3, itemConfig.id, 1);
            if (itemConfig.id == LegendConfigModule.getGlobal().dropWeaponOnDeathItemId) {
                playerService.unlockTitle(player, 3);
            }
            playerService.postToClient(player, BagEquipItemResp.newBuilder().setCode(ErrorCode.ErrOk).build());
            playerService.syncFullPlayerState(player, true);
            return;
        }

        // 3. 红蓝药水类道具（type 6~7）：叠加或替换快捷药槽并将旧药水退回背包
        if (itemConfig.type == 6 || itemConfig.type == 7) {
            QuickPotionDoc targetQuickSlot = (itemConfig.type == 6) ? dbRole.getHpSlot() : dbRole.getMpSlot();
            int addedCount = bagSlot.getNum();
            int oldSlotIndex = bagSlot.getIndex();
            dbRole.getBag().remove(bagSlot);
            if (targetQuickSlot.getItemId() == itemConfig.id) {
                long stackedCount = (long) targetQuickSlot.getNum() + addedCount;
                targetQuickSlot.setNum((int) Math.min(Integer.MAX_VALUE, stackedCount));
            } else {
                int oldItemId = targetQuickSlot.getItemId();
                int oldItemCount = targetQuickSlot.getNum();
                targetQuickSlot.setItemId(itemConfig.id);
                targetQuickSlot.setNum(addedCount);
                if (oldItemId > 0 && oldItemCount > 0) {
                    BagItemDoc existingBagItem = findBagByItemId(dbRole, oldItemId);
                    if (existingBagItem != null) {
                        long stackedCount = (long) existingBagItem.getNum() + oldItemCount;
                        existingBagItem.setNum((int) Math.min(Integer.MAX_VALUE, stackedCount));
                    } else {
                        dbRole.getBag().add(new BagItemDoc(oldSlotIndex, oldItemId, oldItemCount));
                    }
                }
            }
            playerService.postToClient(player, BagEquipItemResp.newBuilder().setCode(ErrorCode.ErrOk).build());
            playerService.syncFullPlayerState(player, false);
            return;
        }

        // 4. 其余不可穿戴类型返回参数非法错误
        playerService.postToClient(player, BagEquipItemResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
    }

    /*
     功能：处理玩家永久销毁背包指定槽位的物品。
     */
    public void handleBagDeleteItem(PlayerActor playerActor, BagDeleteItemReq bagDeleteItemReq) {
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        BagItemDoc bagSlot = findBagSlot(dbRole, bagDeleteItemReq.getIndex());
        if (bagSlot == null) {
            playerService.postToClient(player, BagDeleteItemResp.newBuilder().setCode(ErrorCode.ItemNotFound).build());
            return;
        }
        dbRole.getBag().remove(bagSlot);
        playerService.postToClient(player, BagDeleteItemResp.newBuilder().setCode(ErrorCode.ErrOk).build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：处理玩家将背包指定物品丢弃到当前所在本服或跨服地图地面。
     */
    public void handleBagDropItem(PlayerActor playerActor, BagDropItemReq bagDropItemReq) {
        // 1. 校验目标槽位存在并从角色背包移除该道具
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        BagItemDoc bagSlot = findBagSlot(dbRole, bagDropItemReq.getIndex());
        if (bagSlot == null) {
            playerService.postToClient(player, BagDropItemResp.newBuilder().setCode(ErrorCode.ItemNotFound).build());
            return;
        }
        int itemId = bagSlot.getItemId();
        int itemCount = bagSlot.getNum();
        dbRole.getBag().remove(bagSlot);

        // 2. 异步通知同进程地图在玩家脚下生成地面掉落物
        MapActorDropItemAsk mapActorDropItemAsk = MapActorDropItemAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setItemId(itemId)
                .setNum(itemCount)
                .build();
        mapService.postMapActorDropItem(mapActorDropItemAsk);

        // 3. 回包成功并推送全量角色状态
        playerService.postToClient(player, BagDropItemResp.newBuilder().setCode(ErrorCode.ErrOk).build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：处理玩家快捷喝红蓝药水，通知当前地图回血回蓝并扣减药槽数量。
     */
    public void handleUsePotion(PlayerActor playerActor, UsePotionReq usePotionReq) {
        // 1. 校验对应红/蓝快捷药槽是否有可用药水
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        QuickPotionDoc quickPotion = usePotionReq.getIsHp() ? dbRole.getHpSlot() : dbRole.getMpSlot();
        if (quickPotion.getItemId() <= 0 || quickPotion.getNum() <= 0) {
            playerService.postToClient(player, UsePotionResp.newBuilder().setCode(ErrorCode.ItemNotFound).build());
            return;
        }

        // 2. 同进程直调当前地图执行喝药回血回蓝结算
        int itemId = quickPotion.getItemId();
        MapActorUsePotionAsk mapActorUsePotionAsk = MapActorUsePotionAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setItemId(itemId)
                .build();
        MapActorUsePotionAnswer mapActorUsePotionAnswer = mapService.callMapActorUsePotion(mapActorUsePotionAsk);
        if (mapActorUsePotionAnswer == null || mapActorUsePotionAnswer.getCode() != ErrorCode.ErrOk) {
            ErrorCode errorCode = mapActorUsePotionAnswer != null
                    ? mapActorUsePotionAnswer.getCode()
                    : ErrorCode.MapNotFound;
            playerService.postToClient(player, UsePotionResp.newBuilder().setCode(errorCode).build());
            return;
        }

        // 3. 扣减药槽数量（用尽清零），回包恢复量并同步全量状态
        quickPotion.setNum(quickPotion.getNum() - 1);
        if (quickPotion.getNum() <= 0) {
            quickPotion.setItemId(0);
            quickPotion.setNum(0);
        }
        playerService.postToClient(player, UsePotionResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRecover(mapActorUsePotionAnswer.getRecover())
                .build());
        playerService.syncFullPlayerState(player, false);
    }

    private static BagItemDoc findBagSlot(DbRole dbRole, int index) {
        for (BagItemDoc bagItem : dbRole.getBag()) {
            if (bagItem.getIndex() == index) {
                return bagItem;
            }
        }
        return null;
    }

    private static BagItemDoc findBagByItemId(DbRole dbRole, int itemId) {
        for (BagItemDoc bagItem : dbRole.getBag()) {
            if (bagItem.getItemId() == itemId) {
                return bagItem;
            }
        }
        return null;
    }
}
