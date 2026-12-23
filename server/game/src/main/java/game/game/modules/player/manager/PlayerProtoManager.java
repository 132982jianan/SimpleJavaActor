package game.game.modules.player.manager;

import game.common.db.DbRole;
import game.common.db.bag.BagItemDoc;
import game.common.db.combat.SavedBuffDoc;
import game.common.db.mail.MailDoc;
import game.common.db.quest.QuestProgressDoc;
import game.common.modules.account.config.AccountConfigModule;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.service.IService;
import game.common.xls.HeroLvConfig;
import game.game.modules.player.model.Player;
import game.proto.PlayerDetail;
import game.rpc.proto.MapPlayerInit;
import game.rpc.proto.SavedBuffInfo;

/*
 功能：角色领域 Protobuf 组装管理器（统一构建 PlayerDetail 与 MapPlayerInit 快照）。
 */
public final class PlayerProtoManager implements IService {
    /*
     功能：构建推送给客户端的完整传奇角色档案 PlayerDetail。
     */
    public PlayerDetail buildPlayerDetail(Player player) {
        // 1. 重算角色战斗属性与战力，并将当前血蓝钳制在上限范围内
        DbRole dbRole = player.getDbRole();
        LegendConfigModule.ComputedRoleStats stats = LegendConfigModule.computeRoleStats(dbRole);
        dbRole.setPower(stats.power());
        if (dbRole.getHp() > stats.hpMax()) {
            dbRole.setHp(stats.hpMax());
        }
        if (dbRole.getMp() > stats.mpMax()) {
            dbRole.setMp(stats.mpMax());
        }

        // 2. 查询升级经验需求并统计未领取系统邮件数
        HeroLvConfig heroLvConfig = LegendConfigModule.getHeroLv(dbRole.getHeroId(), dbRole.getLevel());
        int nextLevelExp = heroLvConfig != null ? heroLvConfig.exp : -1;

        int unreadMailCount = 0;
        for (MailDoc mail : dbRole.getMails()) {
            if (!mail.isClaimed()) {
                unreadMailCount++;
            }
        }

        // 3. 组装全量 PlayerDetail 协议体（含装备、技能、药槽、称号、签到、背包与任务列表）
        PlayerDetail.Builder playerDetailBuilder = PlayerDetail.newBuilder()
                .setRoleId(dbRole.getId())
                .setSectorId(dbRole.getSectorId())
                .setSectorName(AccountConfigModule.formatSectorName(dbRole.getSectorId()))
                .setNickname(dbRole.getNickname())
                .setHeroId(dbRole.getHeroId())
                .setLevel(dbRole.getLevel())
                .setExp(dbRole.getExp())
                .setNextLevelExp(nextLevelExp)
                .setGold(dbRole.getGold())
                .setPower(stats.power())
                .setHp(dbRole.getHp())
                .setHpMax(stats.hpMax())
                .setMp(dbRole.getMp())
                .setMpMax(stats.mpMax())
                .setAttack(stats.attack())
                .setArmorP(stats.armorP())
                .setArmorM(stats.armorM())
                .setMapId(dbRole.getMapId())
                .setMapIndex(player.getCurrentMapIndex())
                .setIsCrossMap(player.isCurrentCrossMap())
                .setX(dbRole.getX())
                .setY(dbRole.getY())
                .setEquip(dbRole.getEquip().toProto())
                .addAllLearnedSkills(dbRole.getLearnedSkills())
                .addAllSkillSlots(dbRole.getSkillSlots())
                .addAllDisabledPassives(dbRole.getDisabledPassives())
                .setHpSlot(dbRole.getHpSlot().toProto())
                .setMpSlot(dbRole.getMpSlot().toProto())
                .setEquippedTitleId(dbRole.getEquippedTitleId())
                .addAllUnlockedTitles(dbRole.getUnlockedTitles())
                .setSignIn(dbRole.getSignIn().toProto())
                .setUnreadMailCount(unreadMailCount)
                .setTeamId(player.getTeamId());
        for (BagItemDoc bagItem : dbRole.getBag()) {
            playerDetailBuilder.addBag(bagItem.toProto());
        }
        for (QuestProgressDoc questProgress : dbRole.getQuests()) {
            playerDetailBuilder.addQuests(questProgress.toProto());
        }
        return playerDetailBuilder.build();
    }

    /*
     功能：构建同步给本服或跨服 MapActor 的玩家战斗快照。
     */
    public MapPlayerInit buildMapPlayerInit(Player player) {
        // 1. 重算角色当前战斗属性并同步最新战力值
        DbRole dbRole = player.getDbRole();
        LegendConfigModule.ComputedRoleStats stats = LegendConfigModule.computeRoleStats(dbRole);
        dbRole.setPower(stats.power());

        // 2. 构建用于地图世界引擎初始化或刷新的玩家战斗与外观快照（含已学技能、被动开关与长效持久化 Buff）
        MapPlayerInit.Builder initBuilder = MapPlayerInit.newBuilder()
                .setRoleId(dbRole.getId())
                .setSectorId(dbRole.getSectorId())
                .setNickname(dbRole.getNickname())
                .setHeroId(dbRole.getHeroId())
                .setLevel(dbRole.getLevel())
                .setPower(stats.power())
                .setX(dbRole.getX())
                .setY(dbRole.getY())
                .setHp(dbRole.getHp())
                .setHpMax(stats.hpMax())
                .setMp(dbRole.getMp())
                .setMpMax(stats.mpMax())
                .setAttack(stats.attack())
                .setArmorP(stats.armorP())
                .setArmorM(stats.armorM())
                .addAllSkillSlots(dbRole.getSkillSlots())
                .addAllLearnedSkills(dbRole.getLearnedSkills())
                .addAllDisabledPassives(dbRole.getDisabledPassives())
                .setEquip(dbRole.getEquip().toProto())
                .setEquippedTitleId(dbRole.getEquippedTitleId())
                .setTeamId(player.getTeamId());
        for (SavedBuffDoc saved : dbRole.getSavedBuffs()) {
            initBuilder.addSavedBuffs(SavedBuffInfo.newBuilder()
                    .setBuffConfigId(saved.getBuffConfigId())
                    .setLayer(saved.getLayer())
                    .setRemainMillis(saved.getRemainMillis())
                    .setExpireAtMillis(saved.getExpireAtMillis())
                    .setSourceRoleId(saved.getSourceRoleId())
                    .build());
        }
        return initBuilder.build();
    }
}
