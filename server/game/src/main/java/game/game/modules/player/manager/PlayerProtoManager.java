package game.game.modules.player.manager;

import game.common.db.DbRole;
import game.common.db.model.BagItemDoc;
import game.common.db.model.MailDoc;
import game.common.db.model.QuestProgressDoc;
import game.common.modules.account.config.AccountConfigModule;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.service.IService;
import game.common.xls.HeroLvConfig;
import game.game.modules.player.model.Player;
import game.proto.PlayerDetail;
import game.rpc.proto.MapPlayerInit;

/*
 功能：角色领域 Protobuf 组装管理器（统一构建 PlayerDetail 与 MapPlayerInit 快照）。
 */
public final class PlayerProtoManager implements IService {
    /*
     功能：构建推送给客户端的完整传奇角色档案 PlayerDetail。
     */
    public PlayerDetail buildPlayerDetail(Player player) {
        DbRole role = player.getDbRole();
        LegendConfigModule.ComputedRoleStats stats = LegendConfigModule.computeRoleStats(role);
        role.setPower(stats.power());
        if (role.getHp() > stats.hpMax()) {
            role.setHp(stats.hpMax());
        }
        if (role.getMp() > stats.mpMax()) {
            role.setMp(stats.mpMax());
        }
        HeroLvConfig lvCfg = LegendConfigModule.getHeroLv(role.getHeroId(), role.getLevel());
        int nextLvExp = lvCfg != null ? lvCfg.exp : -1;

        int unreadMailCount = 0;
        for (MailDoc mail : role.getMails()) {
            if (!mail.isClaimed()) {
                unreadMailCount++;
            }
        }

        PlayerDetail.Builder builder = PlayerDetail.newBuilder()
                .setRoleId(role.getId())
                .setSectorId(role.getSectorId())
                .setSectorName(AccountConfigModule.formatSectorName(role.getSectorId()))
                .setNickname(role.getNickname())
                .setHeroId(role.getHeroId())
                .setLevel(role.getLevel())
                .setExp(role.getExp())
                .setNextLevelExp(nextLvExp)
                .setGold(role.getGold())
                .setPower(stats.power())
                .setHp(role.getHp())
                .setHpMax(stats.hpMax())
                .setMp(role.getMp())
                .setMpMax(stats.mpMax())
                .setAttack(stats.attack())
                .setArmorP(stats.armorP())
                .setArmorM(stats.armorM())
                .setMapId(role.getMapId())
                .setMapIndex(player.getCurrentMapIndex())
                .setIsCrossMap(player.isCurrentCrossMap())
                .setX(role.getX())
                .setY(role.getY())
                .setEquip(role.getEquip().toProto())
                .addAllLearnedSkills(role.getLearnedSkills())
                .addAllSkillSlots(role.getSkillSlots())
                .setHpSlot(role.getHpSlot().toProto())
                .setMpSlot(role.getMpSlot().toProto())
                .setEquippedTitleId(role.getEquippedTitleId())
                .addAllUnlockedTitles(role.getUnlockedTitles())
                .setSignIn(role.getSignIn().toProto())
                .setUnreadMailCount(unreadMailCount)
                .setTeamId(player.getTeamId());
        for (BagItemDoc item : role.getBag()) {
            builder.addBag(item.toProto());
        }
        for (QuestProgressDoc q : role.getQuests()) {
            builder.addQuests(q.toProto());
        }
        return builder.build();
    }

    /*
     功能：构建同步给 LocalMapActor 或跨服 CrossMapActor 的玩家战斗快照。
     */
    public MapPlayerInit buildMapPlayerInit(Player player) {
        DbRole role = player.getDbRole();
        LegendConfigModule.ComputedRoleStats stats = LegendConfigModule.computeRoleStats(role);
        role.setPower(stats.power());
        return MapPlayerInit.newBuilder()
                .setRoleId(role.getId())
                .setSectorId(role.getSectorId())
                .setNickname(role.getNickname())
                .setHeroId(role.getHeroId())
                .setLevel(role.getLevel())
                .setPower(stats.power())
                .setX(role.getX())
                .setY(role.getY())
                .setHp(role.getHp())
                .setHpMax(stats.hpMax())
                .setMp(role.getMp())
                .setMpMax(stats.mpMax())
                .setAttack(stats.attack())
                .setArmorP(stats.armorP())
                .setArmorM(stats.armorM())
                .addAllSkillSlots(role.getSkillSlots())
                .setEquip(role.getEquip().toProto())
                .setEquippedTitleId(role.getEquippedTitleId())
                .setTeamId(player.getTeamId())
                .build();
    }
}
