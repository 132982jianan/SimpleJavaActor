package game.game.modules.skill.manager;

import game.common.db.DbRole;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.service.IService;
import game.common.xls.HeroConfig;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.SkillEquipReq;
import game.proto.SkillEquipResp;
import game.proto.SkillLearnReq;
import game.proto.SkillLearnResp;
import java.util.List;

/*
 功能：职业技能管理器（职业技能解锁学习与 4 槽快捷技能栏装配）。
 */
public final class SkillManager implements IService {
    // 读写角色技能列表、下发响应并同步至地图战斗实体
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    /*
     功能：处理玩家学习已达解锁等级的职业技能并自动填入首个空闲快捷技能槽。
     */
    public void handleSkillLearn(PlayerActor playerActor, SkillLearnReq skillLearnReq) {
        // 1. 校验职业配置、技能归属以及角色等级是否满足解锁条件
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        HeroConfig heroConfig = LegendConfigModule.getHero(dbRole.getHeroId());
        if (heroConfig == null) {
            playerService.postToClient(player, SkillLearnResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        int skillIndex = heroConfig.skills.indexOf(skillLearnReq.getSkillId());
        if (skillIndex < 0 || skillIndex >= heroConfig.skillUnlockLvs.size()) {
            playerService.postToClient(player, SkillLearnResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        if (dbRole.getLevel() < heroConfig.skillUnlockLvs.get(skillIndex)) {
            playerService.postToClient(player, SkillLearnResp.newBuilder().setCode(ErrorCode.SkillNotUnlocked).build());
            return;
        }

        // 2. 记录已学技能并自动填入首个空闲快捷技能槽
        if (!dbRole.getLearnedSkills().contains(skillLearnReq.getSkillId())) {
            dbRole.getLearnedSkills().add(skillLearnReq.getSkillId());
            List<Integer> skillSlots = dbRole.getSkillSlots();
            if (!skillSlots.contains(skillLearnReq.getSkillId())) {
                for (int i = 0; i < skillSlots.size(); i++) {
                    if (skillSlots.get(i) == 0) {
                        skillSlots.set(i, skillLearnReq.getSkillId());
                        break;
                    }
                }
            }
        }

        // 3. 回包学习成功并同步最新技能栏至客户端与地图实体
        playerService.postToClient(player, SkillLearnResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setSkillId(skillLearnReq.getSkillId())
                .build());
        playerService.syncFullPlayerState(player, true);
    }

    /*
     功能：处理玩家将已学技能装配到指定快捷技能槽位。
     */
    public void handleSkillEquip(PlayerActor playerActor, SkillEquipReq skillEquipReq) {
        // 1. 校验技能槽位索引合法且该技能已学习
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        int slotIndex = skillEquipReq.getSlotIndex();
        if (slotIndex < 0 || slotIndex >= 4 || !dbRole.getLearnedSkills().contains(skillEquipReq.getSkillId())) {
            playerService.postToClient(player, SkillEquipResp.newBuilder().setCode(ErrorCode.SkillNotUnlocked).build());
            return;
        }

        // 2. 清除原槽位去重并写入新目标槽位，回包并同步至地图实体
        List<Integer> skillSlots = dbRole.getSkillSlots();
        int oldSlotIndex = skillSlots.indexOf(skillEquipReq.getSkillId());
        if (oldSlotIndex >= 0) {
            skillSlots.set(oldSlotIndex, 0);
        }
        skillSlots.set(slotIndex, skillEquipReq.getSkillId());
        playerService.postToClient(player, SkillEquipResp.newBuilder().setCode(ErrorCode.ErrOk).build());
        playerService.syncFullPlayerState(player, true);
    }
}
