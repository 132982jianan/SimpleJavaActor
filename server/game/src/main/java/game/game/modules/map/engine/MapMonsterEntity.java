package game.game.modules.map.engine;

import game.common.xls.MapMonsterConfig;
import game.common.xls.MonsterConfig;
import game.proto.MapEntity;
import game.proto.MapEntityType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/*
 功能：地图怪物与世界 Boss 运行时实体（含巡逻/追击/攻击/回位/死亡复活状态机与 Boss 伤害统计）。
 */
public final class MapMonsterEntity extends MapEntityBase {
    public enum AiState {
        IDLE,
        PATROL,
        FOLLOW,
        ATTACK,
        RETURN_HOME,
        DEAD
    }

    public record BossDamageRecord(long roleId, int sectorId, String nickname, long damage) {
    }

    // 普通怪物默认移动速度（像素/秒）
    public static final double MONSTER_MOVE_SPEED = 240.0;

    // 刷怪点配置唯一 ID
    private final int spawnId;
    // 怪物模板配置 ID
    private final int monsterId;
    // 怪物显示名称
    private final String name;
    // 是否为世界/跨服 Boss
    private final boolean worldBoss;
    // 脱离出生点的最大追击半径（像素）
    private final int chaseRange;
    // 击杀后提供的经验值奖励
    private final int expReward;
    // 怪物可释放的技能 ID 列表
    private final List<Integer> skillIds;
    // 出生点 X 坐标
    private final double homeX;
    // 出生点 Y 坐标
    private final double homeY;
    // 巡逻目标点 X 坐标
    private final double patrolX;
    // 巡逻目标点 Y 坐标
    private final double patrolY;

    // 当前怪物 AI 状态机阶段
    private AiState aiState = AiState.IDLE;
    // 当前仇恨锁定的目标实体 ID
    private int targetEntityId;
    // 下一次 AI 巡逻或攻击决策时间戳（毫秒）
    private long nextActionMillis;
    // 死亡后的刷新复活时间戳（毫秒）
    private long reviveAtMillis;
    // 角色 ID 到对本 Boss 累计伤害记录的映射表
    private final Map<Long, BossDamageRecord> roleId2BossDamageMap = new HashMap<>();

    public MapMonsterEntity(int entityId, MapMonsterConfig spawnCfg, MonsterConfig monsterCfg, long nowMillis) {
        super(
                entityId,
                MapEntityType.EntityMonster,
                MapGrid.doorCellCenter(spawnCfg.x),
                MapGrid.doorCellCenter(spawnCfg.y)
        );
        this.spawnId = spawnCfg.id;
        this.monsterId = monsterCfg.id;
        this.name = monsterCfg.name;
        this.worldBoss = monsterCfg.isBoss == 1;
        this.chaseRange = monsterCfg.range;
        this.expReward = monsterCfg.exp;
        this.skillIds = List.copyOf(monsterCfg.skills);
        this.homeX = this.x;
        this.homeY = this.y;
        this.patrolX = MapGrid.doorCellCenter(spawnCfg.x2);
        this.patrolY = MapGrid.doorCellCenter(spawnCfg.y2);

        this.hpMax = monsterCfg.hp;
        this.mpMax = monsterCfg.mp;
        this.hp = this.hpMax;
        this.mp = this.mpMax;
        this.attack = monsterCfg.attack;
        this.physDamageFactor = Math.max(0.15, 1.0 - monsterCfg.armorP / 100.0);
        this.magicDamageFactor = Math.max(0.15, 1.0 - monsterCfg.armorM / 100.0);
        this.speed = this.worldBoss ? 210.0 : MONSTER_MOVE_SPEED;
        this.nextActionMillis = nowMillis + 3_000L;
    }

    public int getSpawnId() {
        return spawnId;
    }

    public int getMonsterId() {
        return monsterId;
    }

    public String getName() {
        return name;
    }

    public boolean isWorldBoss() {
        return worldBoss;
    }

    public int getChaseRange() {
        return chaseRange;
    }

    public int getExpReward() {
        return expReward;
    }

    public List<Integer> getSkillIds() {
        return skillIds;
    }

    public double getHomeX() {
        return homeX;
    }

    public double getHomeY() {
        return homeY;
    }

    public double getPatrolX() {
        return patrolX;
    }

    public double getPatrolY() {
        return patrolY;
    }

    public AiState getAiState() {
        return aiState;
    }

    public void setAiState(AiState aiState) {
        this.aiState = aiState;
    }

    public int getTargetEntityId() {
        return targetEntityId;
    }

    public void setTargetEntityId(int targetEntityId) {
        this.targetEntityId = targetEntityId;
    }

    public long getNextActionMillis() {
        return nextActionMillis;
    }

    public void setNextActionMillis(long nextActionMillis) {
        this.nextActionMillis = nextActionMillis;
    }

    public long getReviveAtMillis() {
        return reviveAtMillis;
    }

    public void setReviveAtMillis(long reviveAtMillis) {
        this.reviveAtMillis = reviveAtMillis;
    }

    public void recordBossDamage(MapPlayerEntity attacker, int damage) {
        if (!worldBoss || attacker == null || damage <= 0) {
            return;
        }
        BossDamageRecord prev = roleId2BossDamageMap.get(attacker.getRoleId());
        long total = (prev != null ? prev.damage() : 0L) + damage;
        roleId2BossDamageMap.put(
                attacker.getRoleId(),
                new BossDamageRecord(attacker.getRoleId(), attacker.getSectorId(), attacker.getNickname(), total)
        );
    }

    public Map<Long, BossDamageRecord> getRoleId2BossDamageMap() {
        return roleId2BossDamageMap;
    }

    public void resetForRevive(long nowMillis) {
        this.x = homeX;
        this.y = homeY;
        this.hp = hpMax;
        this.mp = mpMax;
        this.targetEntityId = 0;
        this.path.clear();
        this.stunUntilMillis = 0L;
        this.reviveAtMillis = 0L;
        this.aiState = AiState.IDLE;
        this.nextActionMillis = nowMillis + 3_000L;
        this.roleId2BossDamageMap.clear();
    }

    @Override
    public MapEntity toProto(long nowMillis) {
        return MapEntity.newBuilder()
                .setEntityId(entityId)
                .setType(MapEntityType.EntityMonster)
                .setX((int) Math.round(x))
                .setY((int) Math.round(y))
                .addAllPath(path)
                .setMonsterId(monsterId)
                .setName(name)
                .setLevel(worldBoss ? 10 : monsterId * 2)
                .setHp(hp)
                .setHpMax(hpMax)
                .setStunned(isStunned(nowMillis))
                .build();
    }
}
