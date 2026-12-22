package game.game.modules.map.engine;

import game.proto.EquipSlots;
import game.proto.MapEntity;
import game.proto.MapEntityType;
import game.rpc.proto.MapPlayerInit;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/*
 功能：地图场景中的玩家实体运行时状态（持有战法道属性、装备外观、技能冷却、死亡复活冷却与定期同步基准）。
 */
public final class MapPlayerEntity extends MapEntityBase {
    // 玩家默认移动速度（像素/秒）
    public static final double PLAYER_MOVE_SPEED = 285.0;

    // 角色全局唯一 ID
    private final long roleId;
    // 角色所属区服 ID（用于跨服回调路由与区服展示）
    private final int sectorId;
    // 角色昵称
    private String nickname;
    // 职业配置 ID（1=战士 2=法师 3=道士）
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
    // 已装配的快捷技能 ID 列表
    private final List<Integer> skillSlots = new ArrayList<>();
    // 技能 ID 到冷却结束时间戳（毫秒）的映射
    private final Map<Integer, Long> skillId2CdEndMillisMap = new HashMap<>();

    // 上一次向 Game 服回传坐标血蓝的时间戳（毫秒）
    private long lastSyncMillis;
    // 上一次回传时的 X 坐标基准值
    private int lastSyncX;
    // 上一次回传时的 Y 坐标基准值
    private int lastSyncY;
    // 上一次回传时的血量基准值
    private int lastSyncHp;
    // 上一次回传时的蓝量基准值
    private int lastSyncMp;
    // 免费回城复活冷却就绪时间戳（毫秒）
    private long respawnReadyAtMillis;

    public MapPlayerEntity(int entityId, MapPlayerInit init) {
        super(entityId, MapEntityType.EntityPlayer, init.getX(), init.getY());
        this.roleId = init.getRoleId();
        this.sectorId = init.getSectorId();
        this.speed = PLAYER_MOVE_SPEED;
        applyInit(init, true);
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
        this.hpMax = Math.max(1, init.getHpMax());
        this.mpMax = Math.max(1, init.getMpMax());
        if (overwriteHpMp) {
            this.hp = Math.max(1, Math.min(this.hpMax, init.getHp() > 0 ? init.getHp() : this.hpMax));
            this.mp = Math.max(0, Math.min(this.mpMax, init.getMp()));
        } else {
            this.hp = Math.min(this.hp, this.hpMax);
            this.mp = Math.min(this.mp, this.mpMax);
        }
        this.attack = Math.max(1, init.getAttack());
        this.physDamageFactor = Math.max(0.15, 1.0 - init.getArmorP() / 100.0);
        this.magicDamageFactor = Math.max(0.15, 1.0 - init.getArmorM() / 100.0);
        this.equippedTitleId = init.getEquippedTitleId();
        this.teamId = init.getTeamId();
        this.equip = init.hasEquip() ? init.getEquip() : EquipSlots.getDefaultInstance();
        this.skillSlots.clear();
        this.skillSlots.addAll(init.getSkillSlotsList());
    }

    public long getRoleId() {
        return roleId;
    }

    public int getSectorId() {
        return sectorId;
    }

    public String getNickname() {
        return nickname;
    }

    public int getHeroId() {
        return heroId;
    }

    public int getLevel() {
        return level;
    }

    public int getPower() {
        return power;
    }

    public int getEquippedTitleId() {
        return equippedTitleId;
    }

    public long getTeamId() {
        return teamId;
    }

    public EquipSlots getEquip() {
        return equip;
    }

    public void clearWeaponEquip() {
        this.equip = equip.toBuilder().setWeapon(0).build();
    }

    public boolean hasEquippedSkill(int skillId) {
        return skillSlots.contains(skillId);
    }

    public long getSkillCdEnd(int skillId) {
        return skillId2CdEndMillisMap.getOrDefault(skillId, 0L);
    }

    public void setSkillCdEnd(int skillId, long cdEndMillis) {
        skillId2CdEndMillisMap.put(skillId, cdEndMillis);
    }

    public long getLastSyncMillis() {
        return lastSyncMillis;
    }

    public void setLastSyncMillis(long lastSyncMillis) {
        this.lastSyncMillis = lastSyncMillis;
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

    public long getRespawnReadyAtMillis() {
        return respawnReadyAtMillis;
    }

    public void setRespawnReadyAtMillis(long respawnReadyAtMillis) {
        this.respawnReadyAtMillis = respawnReadyAtMillis;
    }

    public void reviveFull(double rx, double ry) {
        this.x = rx;
        this.y = ry;
        this.hp = this.hpMax;
        this.mp = this.mpMax;
        this.path.clear();
        this.stunUntilMillis = 0L;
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
                .setHpMax(hpMax)
                .setTitleId(equippedTitleId)
                .setWeaponId(equip != null ? equip.getWeapon() : 0)
                .setTeamId(teamId)
                .setStunned(isStunned(nowMillis))
                .build();
    }
}
