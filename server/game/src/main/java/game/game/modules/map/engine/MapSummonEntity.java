package game.game.modules.map.engine;

import game.common.modules.combat.config.NumericType;
import game.common.xls.SummonConfig;
import game.proto.MapEntity;
import game.proto.MapEntityType;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

/*
 功能：独立召唤物实体（继承主人一定比例攻血，复用完整 NumericContainer/BuffContainer/SkillPipeline 与跟随协战 AI）。
 */
@Getter
public final class MapSummonEntity extends MapEntityBase {
    private final int summonConfigId;
    private final String name;
    private final int ownerEntityId;
    private final long ownerRoleId;
    private final int ownerSectorId;
    private final long ownerTeamId;
    private final int attackRange;
    private final List<Integer> skillIds;
    private final long expireAtMillis;
    @Setter
    private long nextAiActionMillis;

    public MapSummonEntity(
            int entityId,
            SummonConfig config,
            MapEntityBase owner,
            int inheritAtkPct,
            int inheritHpPct,
            int durationMs,
            double spawnX,
            double spawnY,
            long nowMillis
    ) {
        super(entityId, MapEntityType.EntitySummon, spawnX, spawnY);
        this.summonConfigId = config.id;
        this.name = config.name;
        this.ownerEntityId = owner.getEntityId();
        if (owner instanceof MapPlayerEntity ownerPlayer) {
            this.ownerRoleId = ownerPlayer.getRoleId();
            this.ownerSectorId = ownerPlayer.getSectorId();
            this.ownerTeamId = ownerPlayer.getTeamId();
        } else {
            this.ownerRoleId = 0L;
            this.ownerSectorId = 0;
            this.ownerTeamId = 0L;
        }
        this.attackRange = Math.max(80, config.attackRange);
        this.skillIds = List.copyOf(config.skills);
        int effectiveDuration = durationMs > 0 ? durationMs : config.durationMs;
        this.expireAtMillis = effectiveDuration > 0 ? nowMillis + effectiveDuration : 0L;
        this.nextAiActionMillis = nowMillis + 400L;

        int atkPct = inheritAtkPct > 0 ? inheritAtkPct : config.inheritAtkPct;
        int hpPct = inheritHpPct > 0 ? inheritHpPct : config.inheritHpPct;
        int baseAtk = Math.max(1, (owner.getAttack() * atkPct) / 1000);
        int baseHp = Math.max(50, (owner.getHpMax() * hpPct) / 1000);
        int baseSpeed = config.baseSpeed > 0 ? config.baseSpeed : 260;

        numeric.setBase(NumericType.HP_MAX, baseHp);
        numeric.setBase(NumericType.MP_MAX, 100);
        numeric.setBase(NumericType.ATTACK, baseAtk);
        numeric.setBase(NumericType.MAGIC_ATTACK, baseAtk);
        numeric.setBase(NumericType.ARMOR_P, 10);
        numeric.setBase(NumericType.ARMOR_M, 10);
        numeric.setBase(NumericType.HIT_RATE, 1000);
        numeric.setBase(NumericType.DODGE_RATE, 50);
        numeric.setBase(NumericType.CRIT_RATE, 100);
        numeric.setBase(NumericType.CRIT_DAMAGE, 750);
        numeric.setBase(NumericType.MOVE_SPEED, baseSpeed);
        numeric.clearDirty();

        this.hp = getHpMax();
        this.mp = getMpMax();
    }

    @Override
    public MapEntity toProto(long nowMillis) {
        return MapEntity.newBuilder()
                .setEntityId(entityId)
                .setType(MapEntityType.EntitySummon)
                .setX((int) Math.round(x))
                .setY((int) Math.round(y))
                .addAllPath(path)
                .setName(name)
                .setLevel(1)
                .setHp(hp)
                .setHpMax(getHpMax())
                .setTeamId(ownerTeamId)
                .setOwnerEntityId(ownerEntityId)
                .setSummonId(summonConfigId)
                .setStunned(isStunned())
                .setShield(buffs.getTotalShield())
                .setShieldMax(buffs.getTotalShieldMax())
                .setStateFlags(numeric.getStateFlags())
                .setMoveSpeed(getMoveSpeed())
                .addAllBuffs(buffs.toVisibleSnapshots())
                .build();
    }
}
