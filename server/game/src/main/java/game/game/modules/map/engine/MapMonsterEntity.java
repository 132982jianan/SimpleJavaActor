package game.game.modules.map.engine;

import game.common.modules.combat.config.NumericType;
import game.common.xls.MapMonsterConfig;
import game.common.xls.MonsterConfig;
import game.proto.MapEntity;
import game.proto.MapEntityType;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

/*
 功能：地图怪物与世界 Boss 运行时实体（接入 NumericContainer/BuffContainer、嘲讽强制仇恨与 Boss 伤害统计）。
 */
@Getter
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

    public static final int MONSTER_MOVE_SPEED = 240;
    public static final int BOSS_MOVE_SPEED = 210;

    private final int spawnId;
    private final int monsterId;
    private final String name;
    private final boolean worldBoss;
    private final int chaseRange;
    private final int expReward;
    private final List<Integer> skillIds;
    private final double homeX;
    private final double homeY;
    private final double patrolX;
    private final double patrolY;

    @Setter
    private AiState aiState = AiState.IDLE;
    @Setter
    private int targetEntityId;
    @Getter(AccessLevel.NONE)
    private int tauntTargetEntityId;
    @Getter(AccessLevel.NONE)
    private long tauntUntilMillis;
    @Setter
    private long nextActionMillis;
    @Setter
    private long reviveAtMillis;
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

        numeric.setBase(NumericType.HP_MAX, Math.max(1, monsterCfg.hp));
        numeric.setBase(NumericType.MP_MAX, Math.max(0, monsterCfg.mp));
        numeric.setBase(NumericType.ATTACK, Math.max(1, monsterCfg.attack));
        numeric.setBase(NumericType.MAGIC_ATTACK, Math.max(1, monsterCfg.attack));
        numeric.setBase(NumericType.ARMOR_P, Math.max(0, monsterCfg.armorP));
        numeric.setBase(NumericType.ARMOR_M, Math.max(0, monsterCfg.armorM));
        numeric.setBase(NumericType.HIT_RATE, 1000);
        numeric.setBase(NumericType.DODGE_RATE, 80);
        numeric.setBase(NumericType.CRIT_RATE, 100);
        numeric.setBase(NumericType.CRIT_DAMAGE, 750);
        numeric.setBase(NumericType.MOVE_SPEED, this.worldBoss ? BOSS_MOVE_SPEED : MONSTER_MOVE_SPEED);
        numeric.clearDirty();

        this.hp = getHpMax();
        this.mp = getMpMax();
        this.nextActionMillis = nowMillis + 3_000L;
    }

    public void applyTaunt(int taunterEntityId, long untilMillis) {
        this.tauntTargetEntityId = taunterEntityId;
        this.tauntUntilMillis = untilMillis;
        this.targetEntityId = taunterEntityId;
        if (this.aiState != AiState.DEAD) {
            this.aiState = AiState.ATTACK;
        }
    }

    public int resolveEffectiveTarget(long nowMillis) {
        if (tauntTargetEntityId > 0 && nowMillis < tauntUntilMillis) {
            return tauntTargetEntityId;
        }
        tauntTargetEntityId = 0;
        tauntUntilMillis = 0L;
        return targetEntityId;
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

    public void resetForRevive(long nowMillis) {
        this.x = homeX;
        this.y = homeY;
        this.hp = getHpMax();
        this.mp = getMpMax();
        this.targetEntityId = 0;
        this.tauntTargetEntityId = 0;
        this.tauntUntilMillis = 0L;
        this.path.clear();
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
                .setHpMax(getHpMax())
                .setStunned(isStunned())
                .setShield(buffs.getTotalShield())
                .setShieldMax(buffs.getTotalShieldMax())
                .setStateFlags(numeric.getStateFlags())
                .setMoveSpeed(getMoveSpeed())
                .addAllBuffs(buffs.toVisibleSnapshots())
                .build();
    }
}
