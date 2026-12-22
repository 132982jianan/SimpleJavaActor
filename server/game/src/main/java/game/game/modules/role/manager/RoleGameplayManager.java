package game.game.modules.role.manager;

import game.common.db.DbRole;
import game.common.db.model.BagItemDoc;
import game.common.db.model.QuickPotionDoc;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.modules.player.config.PlayerConfigModule;
import game.common.nacos.NodeId;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.xls.HeroConfig;
import game.common.xls.ItemConfig;
import game.common.xls.ShopConfig;
import game.common.xls.ShopItemConfig;
import game.common.modules.map.MapService;
import game.game.modules.map.MapProxyService;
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
import game.proto.GmCommandReq;
import game.proto.GmCommandResp;
import game.proto.ShopBuyReq;
import game.proto.ShopBuyResp;
import game.proto.SkillEquipReq;
import game.proto.SkillEquipResp;
import game.proto.SkillLearnReq;
import game.proto.SkillLearnResp;
import game.proto.UsePotionReq;
import game.proto.UsePotionResp;
import game.rpc.proto.MapActorDropItemAsk;
import game.rpc.proto.MapActorGmSpawnBossAnswer;
import game.rpc.proto.MapActorGmSpawnBossAsk;
import game.rpc.proto.MapActorUsePotionAnswer;
import game.rpc.proto.MapActorUsePotionAsk;
import java.util.List;
import java.util.Locale;

/*
 功能：角色养成玩法管理器（16 格背包换位/丢弃/销毁、5 槽装备穿戴、快捷红蓝药、技能学习/装配、NPC 商店与 GM 指令）。
 */
public final class RoleGameplayManager implements IService {
    // 读取与变更角色档案、下发响应、推进任务进度、解锁称号与同步全量状态
    private PlayerService playerService;
    // 本服地图丢弃道具、喝药与 GM 召唤世界 Boss 路由
    private MapService mapService;
    // 执行 GM 分线查询与切线指令
    private MapProxyService mapProxyService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
        mapService = MapService.getIns();
        mapProxyService = MapProxyService.getIns();
    }

    /*
     功能：处理玩家交换或移动背包中两个槽位的物品位置。
     */
    public void handleBagSwapPos(PlayerActor actor, BagSwapPosReq req) {
        // 1. 校验两个背包索引范围合法且不相同
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        int cap = PlayerConfigModule.getBagCapacity();
        int idx1 = req.getIndex1();
        int idx2 = req.getIndex2();
        if (idx1 < 0 || idx1 >= cap || idx2 < 0 || idx2 >= cap || idx1 == idx2) {
            playerService.postToClient(player, BagSwapPosResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        // 2. 查找源槽位物品并与目标槽位互换索引位置
        BagItemDoc item1 = findBagSlot(role, idx1);
        if (item1 == null) {
            playerService.postToClient(player, BagSwapPosResp.newBuilder().setCode(ErrorCode.ItemNotFound).build());
            return;
        }
        BagItemDoc item2 = findBagSlot(role, idx2);
        item1.setIndex(idx2);
        if (item2 != null) {
            item2.setIndex(idx1);
        }
        // 3. 回包成功并推送全量角色档案
        playerService.postToClient(player, BagSwapPosResp.newBuilder().setCode(ErrorCode.ErrOk).build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：处理玩家穿戴背包装备或将红蓝药水装配至快捷药槽并同步属性与外观。
     */
    public void handleBagEquipItem(PlayerActor actor, BagEquipItemReq req) {
        // 1. 查找目标背包槽位并校验道具配置与请求类型匹配
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        BagItemDoc slot = findBagSlot(role, req.getIndex());
        if (slot == null) {
            playerService.postToClient(player, BagEquipItemResp.newBuilder().setCode(ErrorCode.ItemNotFound).build());
            return;
        }
        ItemConfig cfg = LegendConfigModule.getItem(slot.getItemId());
        if (cfg == null || (req.getItemType() > 0 && cfg.type != req.getItemType())) {
            playerService.postToClient(player, BagEquipItemResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }

        // 2. 装备类道具（type 1~5）：替换对应装备槽、旧装备回背包、推进穿戴任务与屠龙称号并同步地图外观
        if (cfg.type >= 1 && cfg.type <= 5) {
            int oldEquipId = role.getEquip().getByType(cfg.type);
            role.getEquip().setByType(cfg.type, cfg.id);
            slot.setNum(slot.getNum() - 1);
            int vacatedIdx = slot.getIndex();
            if (slot.getNum() <= 0) {
                role.getBag().remove(slot);
            }
            if (oldEquipId > 0) {
                BagItemDoc existingOld = findBagByItemId(role, oldEquipId);
                if (existingOld != null) {
                    existingOld.setNum(existingOld.getNum() + 1);
                } else {
                    int targetIdx = findBagSlot(role, vacatedIdx) == null ? vacatedIdx : playerService.findFreeBagIndex(role);
                    if (targetIdx >= 0) {
                        role.getBag().add(new BagItemDoc(targetIdx, oldEquipId, 1));
                    }
                }
            }
            playerService.recordQuestProgress(player, 3, cfg.id, 1);
            if (cfg.id == LegendConfigModule.getGlobal().dropWeaponOnDeathItemId) {
                playerService.unlockTitle(player, 3);
            }
            playerService.postToClient(player, BagEquipItemResp.newBuilder().setCode(ErrorCode.ErrOk).build());
            playerService.syncFullPlayerState(player, true);
            return;
        }

        // 3. 红蓝药水类道具（type 6~7）：叠加或替换快捷药槽并将旧药水退回背包
        if (cfg.type == 6 || cfg.type == 7) {
            QuickPotionDoc targetQuick = (cfg.type == 6) ? role.getHpSlot() : role.getMpSlot();
            int addNum = slot.getNum();
            int oldSlotIdx = slot.getIndex();
            role.getBag().remove(slot);
            if (targetQuick.getItemId() == cfg.id) {
                targetQuick.setNum(targetQuick.getNum() + addNum);
            } else {
                int oldId = targetQuick.getItemId();
                int oldNum = targetQuick.getNum();
                targetQuick.setItemId(cfg.id);
                targetQuick.setNum(addNum);
                if (oldId > 0 && oldNum > 0) {
                    BagItemDoc merge = findBagByItemId(role, oldId);
                    if (merge != null) {
                        merge.setNum(merge.getNum() + oldNum);
                    } else {
                        role.getBag().add(new BagItemDoc(oldSlotIdx, oldId, oldNum));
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
    public void handleBagDeleteItem(PlayerActor actor, BagDeleteItemReq req) {
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        BagItemDoc slot = findBagSlot(role, req.getIndex());
        if (slot == null) {
            playerService.postToClient(player, BagDeleteItemResp.newBuilder().setCode(ErrorCode.ItemNotFound).build());
            return;
        }
        role.getBag().remove(slot);
        playerService.postToClient(player, BagDeleteItemResp.newBuilder().setCode(ErrorCode.ErrOk).build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：处理玩家将背包指定物品丢弃到当前所在本服或跨服地图地面。
     */
    public void handleBagDropItem(PlayerActor actor, BagDropItemReq req) {
        // 1. 校验目标槽位存在并从角色背包移除该道具
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        BagItemDoc slot = findBagSlot(role, req.getIndex());
        if (slot == null) {
            playerService.postToClient(player, BagDropItemResp.newBuilder().setCode(ErrorCode.ItemNotFound).build());
            return;
        }
        int itemId = slot.getItemId();
        int num = slot.getNum();
        role.getBag().remove(slot);

        // 2. 异步通知当前本服或跨服地图在玩家脚下生成地面掉落物
        MapActorDropItemAsk dropAsk = MapActorDropItemAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setItemId(itemId)
                .setNum(num)
                .build();
        if (player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0) {
            Cluster.postMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.dropItem(dropAsk));
        } else {
            mapService.postDropItem(dropAsk);
        }
        // 3. 回包成功并推送全量角色状态
        playerService.postToClient(player, BagDropItemResp.newBuilder().setCode(ErrorCode.ErrOk).build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：处理玩家快捷喝红蓝药水，通知当前地图回血回蓝并扣减药槽数量。
     */
    public void handleUsePotion(PlayerActor actor, UsePotionReq req) {
        // 1. 校验对应红/蓝快捷药槽是否有可用药水
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        QuickPotionDoc quick = req.getIsHp() ? role.getHpSlot() : role.getMpSlot();
        if (quick.getItemId() <= 0 || quick.getNum() <= 0) {
            playerService.postToClient(player, UsePotionResp.newBuilder().setCode(ErrorCode.ItemNotFound).build());
            return;
        }
        // 2. 路由调用当前本服或跨服地图执行喝药回血回蓝结算
        int itemId = quick.getItemId();
        MapActorUsePotionAsk potionAsk = MapActorUsePotionAsk.newBuilder()
                .setMapIndex(player.getCurrentMapIndex())
                .setRoleId(player.getPlayerId())
                .setItemId(itemId)
                .build();
        MapActorUsePotionAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.usePotion(potionAsk))
                : mapService.usePotion(potionAsk);
        if (ans == null || ans.getCode() != ErrorCode.ErrOk) {
            ErrorCode err = ans != null ? ans.getCode() : ErrorCode.MapNotFound;
            playerService.postToClient(player, UsePotionResp.newBuilder().setCode(err).build());
            return;
        }
        // 3. 扣减药槽数量（用尽清零），回包恢复量并同步全量状态
        quick.setNum(quick.getNum() - 1);
        if (quick.getNum() <= 0) {
            quick.setItemId(0);
            quick.setNum(0);
        }
        playerService.postToClient(player, UsePotionResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRecover(ans.getRecover())
                .build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：处理玩家学习已达解锁等级的职业技能并自动填入首个空闲快捷技能槽。
     */
    public void handleSkillLearn(PlayerActor actor, SkillLearnReq req) {
        // 1. 校验职业配置、技能归属以及角色等级是否满足解锁条件
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        HeroConfig heroCfg = LegendConfigModule.getHero(role.getHeroId());
        if (heroCfg == null) {
            playerService.postToClient(player, SkillLearnResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        int idx = heroCfg.skills.indexOf(req.getSkillId());
        if (idx < 0 || idx >= heroCfg.skillUnlockLvs.size()) {
            playerService.postToClient(player, SkillLearnResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        if (role.getLevel() < heroCfg.skillUnlockLvs.get(idx)) {
            playerService.postToClient(player, SkillLearnResp.newBuilder().setCode(ErrorCode.SkillNotUnlocked).build());
            return;
        }
        // 2. 记录已学技能并自动填入首个空闲快捷技能槽
        if (!role.getLearnedSkills().contains(req.getSkillId())) {
            role.getLearnedSkills().add(req.getSkillId());
            List<Integer> slots = role.getSkillSlots();
            if (!slots.contains(req.getSkillId())) {
                for (int i = 0; i < slots.size(); i++) {
                    if (slots.get(i) == 0) {
                        slots.set(i, req.getSkillId());
                        break;
                    }
                }
            }
        }
        // 3. 回包学习成功并同步最新技能栏至客户端与地图实体
        playerService.postToClient(player, SkillLearnResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setSkillId(req.getSkillId())
                .build());
        playerService.syncFullPlayerState(player, true);
    }

    /*
     功能：处理玩家将已学技能装配到指定快捷技能槽位。
     */
    public void handleSkillEquip(PlayerActor actor, SkillEquipReq req) {
        // 1. 校验技能槽位索引合法且该技能已学习
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        int slotIdx = req.getSlotIndex();
        if (slotIdx < 0 || slotIdx >= 4 || !role.getLearnedSkills().contains(req.getSkillId())) {
            playerService.postToClient(player, SkillEquipResp.newBuilder().setCode(ErrorCode.SkillNotUnlocked).build());
            return;
        }
        // 2. 清除原槽位去重并写入新目标槽位，回包并同步至地图实体
        List<Integer> slots = role.getSkillSlots();
        int oldIdx = slots.indexOf(req.getSkillId());
        if (oldIdx >= 0) {
            slots.set(oldIdx, 0);
        }
        slots.set(slotIdx, req.getSkillId());
        playerService.postToClient(player, SkillEquipResp.newBuilder().setCode(ErrorCode.ErrOk).build());
        playerService.syncFullPlayerState(player, true);
    }

    /*
     功能：处理玩家在当前地图 NPC 商店消耗金币购买道具并记录购买任务进度。
     */
    public void handleShopBuy(PlayerActor actor, ShopBuyReq req) {
        // 1. 校验商品配置与所属商店是否在玩家当前所在地图
        Player player = actor.getState().getPlayer();
        DbRole role = player.getDbRole();
        ShopItemConfig shopItem = LegendConfigModule.getShopItem(req.getShopItemId());
        if (shopItem == null) {
            playerService.postToClient(player, ShopBuyResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        ShopConfig shop = LegendConfigModule.getShop(shopItem.shopId);
        if (shop == null || shop.mapId != role.getMapId()) {
            playerService.postToClient(player, ShopBuyResp.newBuilder().setCode(ErrorCode.ShopNotInSameMap).build());
            return;
        }
        // 2. 计算总价并校验角色金币余额充足
        int count = Math.max(1, Math.min(99, req.getCount()));
        long totalCost = (long) shopItem.gold * count;
        if (role.getGold() < totalCost) {
            playerService.postToClient(player, ShopBuyResp.newBuilder().setCode(ErrorCode.GoldNotEnough).build());
            return;
        }
        // 3. 扣款发道具、推进商店购买任务进度并同步全量状态
        role.setGold(role.getGold() - totalCost);
        playerService.addItemOrDeliverMail(player, shopItem.itemId, count, "商店购买补发");
        playerService.recordQuestProgress(player, 4, shopItem.itemId, count);
        playerService.postToClient(player, ShopBuyResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setGoldLeft(role.getGold())
                .build());
        playerService.syncFullPlayerState(player, false);
    }

    /*
     功能：执行调试 GM 指令（addgold / addexp / additem / spawnboss / mail / line / sublines）。
     */
    public void handleGmCommand(PlayerActor actor, GmCommandReq req) {
        // 1. 清洗并拆分 GM 命令行，空指令直接返回用法提示
        Player player = actor.getState().getPlayer();
        String raw = req.getCommand() != null ? req.getCommand().trim() : "";
        if (raw.isEmpty()) {
            playerService.postToClient(player, GmCommandResp.newBuilder()
                    .setCode(ErrorCode.ErrInvalidParam)
                    .setOutput("用法: addgold 500 | addexp 100 | additem 1107 1 | spawnboss | mail | line 2 | sublines")
                    .build());
            return;
        }
        if (raw.startsWith("/")) {
            raw = raw.substring(1).trim();
        }
        String[] parts = raw.split("\\s+");
        String cmd = parts[0].toLowerCase(Locale.ROOT);
        // 2. 按指令名分发执行资源发放、召唤 Boss、测试邮件或分线调试
        String output;
        boolean syncMap = false;
        switch (cmd) {
            case "addgold" -> {
                long amount = parts.length > 1 ? parseLong(parts[1], 500L) : 500L;
                player.getDbRole().setGold(Math.max(0L, player.getDbRole().getGold() + amount));
                output = "金币已调整: " + (amount >= 0 ? "+" : "") + amount + "，当前金币=" + player.getDbRole().getGold();
            }
            case "addexp" -> {
                int exp = parts.length > 1 ? (int) parseLong(parts[1], 50L) : 50;
                syncMap = playerService.addExp(player, Math.max(1, exp));
                output = "获得经验 +" + exp + "，当前等级 Lv." + player.getDbRole().getLevel();
            }
            case "additem" -> {
                int itemId = parts.length > 1 ? (int) parseLong(parts[1], 1107L) : 1107;
                int num = parts.length > 2 ? (int) parseLong(parts[2], 1L) : 1;
                ItemConfig itemCfg = LegendConfigModule.getItem(itemId);
                if (itemCfg == null) {
                    output = "未知道具 ID: " + itemId;
                } else {
                    playerService.addItemOrDeliverMail(player, itemId, Math.max(1, num), "GM 发放道具");
                    output = "已发放【" + itemCfg.name + "】x" + Math.max(1, num);
                }
            }
            case "spawnboss" -> {
                MapActorGmSpawnBossAsk spawnAsk = MapActorGmSpawnBossAsk.newBuilder()
                        .setMapIndex(player.getCurrentMapIndex())
                        .build();
                MapActorGmSpawnBossAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                        ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.gmSpawnBoss(spawnAsk))
                        : mapService.gmSpawnBoss(spawnAsk);
                output = ans != null ? ans.getMessage() : "召唤 Boss 失败";
            }
            case "mail" -> {
                playerService.deliverMail(player, "GM 传奇补给邮件", "沙巴克城主赐予测试补给包！", 300L, 1105, 1);
                output = "已发送一封带附件的测试邮件";
            }
            case "line" -> {
                int targetLineId = parts.length > 1 ? (int) parseLong(parts[1], 1L) : 1;
                output = mapProxyService.executeGmSwitchLine(actor, targetLineId);
            }
            case "sublines" -> output = mapProxyService.formatGmSubLineSummary(actor);
            default -> output = "不支持的 GM 指令: " + cmd + "（支持 addgold / addexp / additem / spawnboss / mail / line / sublines）";
        }
        // 3. 回包执行结果文本并按需同步最新角色状态
        playerService.postToClient(player, GmCommandResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setOutput(output)
                .build());
        playerService.syncFullPlayerState(player, syncMap);
    }

    private static BagItemDoc findBagSlot(DbRole role, int index) {
        for (BagItemDoc item : role.getBag()) {
            if (item.getIndex() == index) {
                return item;
            }
        }
        return null;
    }

    private static BagItemDoc findBagByItemId(DbRole role, int itemId) {
        for (BagItemDoc item : role.getBag()) {
            if (item.getItemId() == itemId) {
                return item;
            }
        }
        return null;
    }

    private static long parseLong(String text, long fallback) {
        try {
            return Long.parseLong(text.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
