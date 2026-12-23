package game.game.modules.skill.manager;

import game.common.db.DbRole;
import game.common.modules.combat.config.CombatConfigModule;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.service.IService;
import game.common.xls.HeroConfig;
import game.common.xls.SkillConfig;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.SkillEquipBatchReq;
import game.proto.SkillEquipBatchResp;
import game.proto.SkillEquipReq;
import game.proto.SkillEquipResp;
import game.proto.SkillLearnReq;
import game.proto.SkillLearnResp;
import game.proto.SkillTogglePassiveReq;
import game.proto.SkillTogglePassiveResp;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/*
 功能：职业技能管理器（出生全学本职业 6 技能、单页 6 槽快捷栏装配与批量保存、被动/光环开关切换）。
 */
public final class SkillManager implements IService {
    // 读写角色技能列表与被动开关、下发响应并同步至地图战斗实体
    private PlayerService playerService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
    }

    /*
     功能：幂等兼容技能学习请求（角色出生即学会本职业全部 6 技能，本接口仅作补齐并直接返回成功）。
     */
    public void handleSkillLearn(PlayerActor playerActor, SkillLearnReq skillLearnReq) {
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        HeroConfig heroConfig = LegendConfigModule.getHero(dbRole.getHeroId());
        if (heroConfig == null || !heroConfig.skills.contains(skillLearnReq.getSkillId())) {
            playerService.postToClient(player, SkillLearnResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        LegendConfigModule.ensureHeroSkillsInitialized(dbRole, false);
        playerService.postToClient(player, SkillLearnResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setSkillId(skillLearnReq.getSkillId())
                .build());
        playerService.syncFullPlayerState(player, true);
    }

    /*
     功能：处理玩家将已学主动技能装配到单页 6 槽快捷栏（slotIndex 0~5）。
     */
    public void handleSkillEquip(PlayerActor playerActor, SkillEquipReq skillEquipReq) {
        // 1. 校验槽位索引范围（0~5）、技能已学且为主动技能（category 1/2）
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        int slotIndex = skillEquipReq.getSlotIndex();
        int skillId = skillEquipReq.getSkillId();
        if (slotIndex < 0 || slotIndex >= 6) {
            playerService.postToClient(player, SkillEquipResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        if (skillId != 0) {
            SkillConfig skillConfig = CombatConfigModule.getSkill(skillId);
            if (skillConfig == null || !dbRole.getLearnedSkills().contains(skillId)
                    || (skillConfig.category != 1 && skillConfig.category != 2)) {
                playerService.postToClient(player, SkillEquipResp.newBuilder().setCode(ErrorCode.SkillNotUnlocked).build());
                return;
            }
        }

        // 2. 去重后写入目标槽位，回包并同步至地图实体
        List<Integer> skillSlots = dbRole.getSkillSlots();
        if (skillId != 0) {
            int oldSlotIndex = skillSlots.indexOf(skillId);
            if (oldSlotIndex >= 0) {
                skillSlots.set(oldSlotIndex, 0);
            }
        }
        skillSlots.set(slotIndex, skillId);
        playerService.postToClient(player, SkillEquipResp.newBuilder().setCode(ErrorCode.ErrOk).build());
        playerService.syncFullPlayerState(player, true);
    }

    /*
     功能：批量保存单页 6 槽快捷技能栏配置。
     */
    public void handleSkillEquipBatch(PlayerActor playerActor, SkillEquipBatchReq req) {
        // 1. 校验并清洗 6 格技能槽（自动去重，仅保留本职业已学的主动技能）
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        List<Integer> rawSlots = req.getSkillSlotsList();
        if (rawSlots.size() > 6) {
            playerService.postToClient(player, SkillEquipBatchResp.newBuilder().setCode(ErrorCode.ErrInvalidParam).build());
            return;
        }
        List<Integer> sanitized = new ArrayList<>(6);
        Set<Integer> seen = new LinkedHashSet<>();
        for (int i = 0; i < 6; i++) {
            int sid = i < rawSlots.size() ? rawSlots.get(i) : 0;
            if (sid == 0) {
                sanitized.add(0);
                continue;
            }
            SkillConfig cfg = CombatConfigModule.getSkill(sid);
            if (cfg == null || !dbRole.getLearnedSkills().contains(sid) || (cfg.category != 1 && cfg.category != 2)) {
                playerService.postToClient(player, SkillEquipBatchResp.newBuilder().setCode(ErrorCode.SkillNotUnlocked).build());
                return;
            }
            if (!seen.add(sid)) {
                sanitized.add(0);
            } else {
                sanitized.add(sid);
            }
        }

        // 2. 保存最新 6 槽技能栏并同步至客户端与地图实体
        dbRole.setSkillSlots(sanitized);
        playerService.postToClient(player, SkillEquipBatchResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .addAllSkillSlots(dbRole.getSkillSlots())
                .build());
        playerService.syncFullPlayerState(player, true);
    }

    /*
     功能：开启或关闭指定被动/光环技能（category=3/4），并触发地图实体实时挂载或卸载对应被动 Buff。
     */
    public void handleSkillTogglePassive(PlayerActor playerActor, SkillTogglePassiveReq req) {
        // 1. 校验目标技能已学且为被动或开关光环技能
        Player player = playerActor.getState().getPlayer();
        DbRole dbRole = player.getDbRole();
        int skillId = req.getSkillId();
        SkillConfig skillConfig = CombatConfigModule.getSkill(skillId);
        if (skillConfig == null || !dbRole.getLearnedSkills().contains(skillId)) {
            playerService.postToClient(player, SkillTogglePassiveResp.newBuilder()
                    .setCode(ErrorCode.SkillNotUnlocked)
                    .setSkillId(skillId)
                    .build());
            return;
        }
        if (skillConfig.category != 3 && skillConfig.category != 4) {
            playerService.postToClient(player, SkillTogglePassiveResp.newBuilder()
                    .setCode(ErrorCode.SkillNotPassive)
                    .setSkillId(skillId)
                    .build());
            return;
        }

        // 2. 更新 disabledPassives 并通过 syncFullPlayerState(true) 实时驱动场景增删被动 Buff
        if (req.getEnable()) {
            dbRole.getDisabledPassives().removeIf(id -> id == skillId);
        } else if (!dbRole.getDisabledPassives().contains(skillId)) {
            dbRole.getDisabledPassives().add(skillId);
        }
        playerService.postToClient(player, SkillTogglePassiveResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setSkillId(skillId)
                .setEnable(req.getEnable())
                .build());
        playerService.syncFullPlayerState(player, true);
    }
}
