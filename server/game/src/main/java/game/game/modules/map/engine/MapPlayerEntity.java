package game.game.modules.map.engine;

import game.common.modules.combat.config.NumericType;
import game.proto.EquipSlots;
import game.proto.MapEntity;
import game.proto.MapEntityType;
import game.rpc.proto.MapPlayerInit;
import game.rpc.proto.SavedBuffInfo;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

/*
 功能：地图场景中的玩家实体运行时状态（持有六职业属性、装备外观、已学技能与被动开关、持久 Buff 快照与复活冷却）。
 */
@Getter
public final class MapPlayerEntity extends MapEntityBase {
    // 玩家默认移动速度（像素/秒）
    public static final int PLAYER_MOVE_SPEED = 285;

    // 角色全局唯一 ID
    private final long roleId;
    // 角色所属区服 ID（用于跨服回调路由与区服展示）
    private final int sectorId;
    // 角色昵称
    private String nickname;
    // 职业配置 ID（1战士 2法师 3道士 4刺客 5游侠 6神官）
    private int heroId;
    // 当前角色等级
    private int level;
    // 当前角色综合战力
    private int power;
    // 当前佩戴的称号 ID
    private int equippedTitleId;
    // 当前所在跨服队伍 ID（无队伍为 0）
    private long teamId;
    // 当前穿戴的 5 槽装备外观快照
    private EquipSlots equip;
    // 已装配的 6 格快捷技能 ID 列表
    @Getter(AccessLevel.NONE)
    private final List<Integer> skillSlots = new ArrayList<>();
    // 已学习的本职业全部技能 ID 列表（支持技能面板一键直放与被动挂载）
    private final Set<Integer> learnedSkills = new HashSet<>();
    // 手动关闭的被动/光环技能 ID 集合
    @Getter(AccessLevel.NONE)
    private final Set<Integer> disabledPassives = new HashSet<>();
    // 进图时携带的长效持久化 Buff 快照
    private final List<SavedBuffInfo> initialSavedBuffs = new ArrayList<>();

    // 上一次向 Game 服回传坐标血蓝的时间戳（毫秒）
    @Setter
    private long lastSyncMillis;
    // 上一次回传时的坐标与血蓝基准值
    @Getter(AccessLevel.NONE)
    private int lastSyncX;
    @Getter(AccessLevel.NONE)
    private int lastSyncY;
    @Getter(AccessLevel.NONE)
    private int lastSyncHp;
    @Getter(AccessLevel.NONE)
    private int lastSyncMp;
    // 免费回城复活冷却就绪时间戳（毫秒）
    @Setter
    private long respawnReadyAtMillis;
    // 最近一次主动攻击目标实体 ID（供召唤物协战优先索敌）
    @Setter
    private int lastAttackTargetEntityId;

    public MapPlayerEntity(int entityId, MapPlayerInit init) {
        super(entityId, MapEntityType.EntityPlayer, init.getX(), init.getY());
        this.roleId = init.getRoleId();
        this.sectorId = init.getSectorId();
        this.initialSavedBuffs.addAll(init.getSavedBuffsList());
        applyInit(init, true);
        this.numeric.clearDirty();
        this.lastSyncX = (int) Math.round(x);
        this.lastSyncY = (int) Math.round(y);
        this.lastSyncHp = hp;
        this.lastSyncMp = mp;
    }

    public void applyInit(MapPlayerInit init, boolean overwriteHpMp) {
        this.nickname = init.getNickname();
        this.heroId = init.getHeroId();
        this.level = Math.max(1, init.getLevel());
        this.power = init.getPower();
        this.equippedTitleId = init.getEquippedTitleId();
        this.teamId = init.getTeamId();
        this.equip = init.hasEquip() ? init.getEquip() : EquipSlots.getDefaultInstance();

        int baseHpMax = Math.max(1, init.getHpMax());
        int baseMpMax = Math.max(0, init.getMpMax());
        int baseAttack = Math.max(1, init.getAttack());
        int baseArmorP = Math.max(0, init.getArmorP());
        int baseArmorM = Math.max(0, init.getArmorM());
        int baseCrit = 180;
        if (this.equip != null && this.equip.getWeapon() == 1107) {
            baseCrit += 180;
        }

        numeric.setBase(NumericType.HP_MAX, baseHpMax);
        numeric.setBase(NumericType.MP_MAX, baseMpMax);
        numeric.setBase(NumericType.ATTACK, baseAttack);
        numeric.setBase(NumericType.MAGIC_ATTACK, baseAttack);
        numeric.setBase(NumericType.ARMOR_P, baseArmorP);
        numeric.setBase(NumericType.ARMOR_M, baseArmorM);
        numeric.setBase(NumericType.HIT_RATE, 1000);
        numeric.setBase(NumericType.DODGE_RATE, 80);
        numeric.setBase(NumericType.CRIT_RATE, baseCrit);
        numeric.setBase(NumericType.CRIT_DAMAGE, 750);
        numeric.setBase(NumericType.MOVE_SPEED, PLAYER_MOVE_SPEED);

        if (overwriteHpMp) {
            this.hp = Math.max(1, Math.min(getHpMax(), init.getHp() > 0 ? init.getHp() : getHpMax()));
            this.mp = Math.max(0, Math.min(getMpMax(), init.getMp()));
        } else {
            clampHpMpToMax();
        }

        this.skillSlots.clear();
        this.skillSlots.addAll(init.getSkillSlotsList());
        this.learnedSkills.clear();
        this.learnedSkills.addAll(init.getLearnedSkillsList());
        for (int slotSkillId : this.skillSlots) {
            if (slotSkillId > 0) {
                this.learnedSkills.add(slotSkillId);
            }
        }
        this.disabledPassives.clear();
        this.disabledPassives.addAll(init.getDisabledPassivesList());
    }

    public void clearWeaponEquip() {
        this.equip = equip.toBuilder().setWeapon(0).build();
        numeric.setBase(NumericType.CRIT_RATE, 180);
    }

    public boolean hasSkillAvailable(int skillId) {
        return learnedSkills.contains(skillId) || skillSlots.contains(skillId);
    }

    public boolean isPassiveDisabled(int skillId) {
        return disabledPassives.contains(skillId);
    }

    public boolean isDirtyForSync() {
        int ix = (int) Math.round(x);
        int iy = (int) Math.round(y);
        return ix != lastSyncX || iy != lastSyncY || hp != lastSyncHp || mp != lastSyncMp;
    }

    public void markSynced(long nowMillis) {
        this.lastSyncMillis = nowMillis;
        this.lastSyncX = (int) Math.round(x);
        this.lastSyncY = (int) Math.round(y);
        this.lastSyncHp = hp;
        this.lastSyncMp = mp;
    }

    public void reviveFull(double rx, double ry) {
        this.x = rx;
        this.y = ry;
        this.hp = getHpMax();
        this.mp = getMpMax();
        this.path.clear();
        this.respawnReadyAtMillis = 0L;
    }

    @Override
    public MapEntity toProto(long nowMillis) {
        return MapEntity.newBuilder()
                .setEntityId(entityId)
                .setType(MapEntityType.EntityPlayer)
                .setX((int) Math.round(x))
                .setY((int) Math.round(y))
                .addAllPath(path)
                .setRoleId(roleId)
                .setSectorId(sectorId)
                .setHeroId(heroId)
                .setName(nickname != null ? nickname : "")
                .setLevel(level)
                .setHp(hp)
                .setHpMax(getHpMax())
                .setTitleId(equippedTitleId)
                .setWeaponId(equip != null ? equip.getWeapon() : 0)
                .setTeamId(teamId)
                .setStunned(isStunned())
                .setShield(buffs.getTotalShield())
                .setShieldMax(buffs.getTotalShieldMax())
                .setStateFlags(numeric.getStateFlags())
                .setMoveSpeed(getMoveSpeed())
                .addAllBuffs(buffs.toVisibleSnapshots())
                .build();
    }
}
