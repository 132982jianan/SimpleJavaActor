package game.game.modules.map.engine;

import game.common.modules.combat.config.NumericType;
import game.proto.MapEntity;
import game.proto.MapEntityType;
import lombok.Getter;

/*
 功能：战斗测试木桩实体（10 万血量、0 闪避、脱战 5 秒自动回满并结算 DPS，支持比奇城常驻木桩与 GM 临时木桩）。
 */
@Getter
public final class MapDummyEntity extends MapEntityBase {
    public static final int DUMMY_HP_MAX = 100_000;

    private final String name;
    private final boolean temporary;
    private final long expireAtMillis;
    private long lastDamagedAtMillis;

    public MapDummyEntity(
            int entityId,
            String name,
            double x,
            double y,
            boolean temporary,
            long expireAtMillis
    ) {
        super(entityId, MapEntityType.EntityDummy, x, y);
        this.name = name != null ? name : "战斗测试木桩";
        this.temporary = temporary;
        this.expireAtMillis = expireAtMillis;

        numeric.setBase(NumericType.HP_MAX, DUMMY_HP_MAX);
        numeric.setBase(NumericType.MP_MAX, 0);
        numeric.setBase(NumericType.ATTACK, 0);
        numeric.setBase(NumericType.MAGIC_ATTACK, 0);
        numeric.setBase(NumericType.ARMOR_P, 20);
        numeric.setBase(NumericType.ARMOR_M, 20);
        numeric.setBase(NumericType.HIT_RATE, 1000);
        numeric.setBase(NumericType.DODGE_RATE, 0);
        numeric.setBase(NumericType.CRIT_RATE, 0);
        numeric.setBase(NumericType.CRIT_DAMAGE, 0);
        numeric.setBase(NumericType.MOVE_SPEED, 0);
        numeric.clearDirty();

        this.hp = getHpMax();
        this.mp = 0;
    }

    public void markDamaged(long nowMillis) {
        this.lastDamagedAtMillis = nowMillis;
    }

    public void resetFull() {
        this.hp = getHpMax();
        this.lastDamagedAtMillis = 0L;
    }

    @Override
    public MapEntity toProto(long nowMillis) {
        return MapEntity.newBuilder()
                .setEntityId(entityId)
                .setType(MapEntityType.EntityDummy)
                .setX((int) Math.round(x))
                .setY((int) Math.round(y))
                .setName(name)
                .setLevel(10)
                .setHp(hp)
                .setHpMax(getHpMax())
                .setStunned(isStunned())
                .setShield(buffs.getTotalShield())
                .setShieldMax(buffs.getTotalShieldMax())
                .setStateFlags(numeric.getStateFlags())
                .setMoveSpeed(0)
                .addAllBuffs(buffs.toVisibleSnapshots())
                .build();
    }
}
