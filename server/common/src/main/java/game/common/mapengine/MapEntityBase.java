package game.common.mapengine;

import game.proto.MapEntity;
import game.proto.MapEntityType;
import game.proto.MapPoint;
import java.util.ArrayList;
import java.util.List;

/*
 功能：地图场景实体基类（玩家、怪物、地面掉落物品的公共坐标与移动状态）。
 */
public abstract class MapEntityBase {
    protected final int entityId;
    protected final MapEntityType type;
    protected double x;
    protected double y;
    protected int hp;
    protected int hpMax;
    protected int mp;
    protected int mpMax;
    protected int attack;
    protected double physDamageFactor = 1.0;
    protected double magicDamageFactor = 1.0;
    protected double speed;
    protected final List<MapPoint> path = new ArrayList<>();
    protected long stunUntilMillis;
    protected long shieldUntilMillis;
    protected long poisonUntilMillis;

    protected MapEntityBase(int entityId, MapEntityType type, double x, double y) {
        this.entityId = entityId;
        this.type = type;
        this.x = x;
        this.y = y;
    }

    public int getEntityId() {
        return entityId;
    }

    public MapEntityType getType() {
        return type;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public int getHp() {
        return hp;
    }

    public int getHpMax() {
        return hpMax;
    }

    public int getMp() {
        return mp;
    }

    public int getMpMax() {
        return mpMax;
    }

    public int getAttack() {
        return attack;
    }

    public double getPhysDamageFactor() {
        return physDamageFactor;
    }

    public double getMagicDamageFactor() {
        return magicDamageFactor;
    }

    public List<MapPoint> getPath() {
        return path;
    }

    public boolean isDead() {
        return hp <= 0;
    }

    public boolean isStunned(long nowMillis) {
        return stunUntilMillis > nowMillis;
    }

    public long getStunUntilMillis() {
        return stunUntilMillis;
    }

    public void setStunUntilMillis(long stunUntilMillis) {
        this.stunUntilMillis = stunUntilMillis;
    }

    public boolean hasShield(long nowMillis) {
        return shieldUntilMillis > nowMillis;
    }

    public void setShieldUntilMillis(long shieldUntilMillis) {
        this.shieldUntilMillis = shieldUntilMillis;
    }

    public boolean isPoisoned(long nowMillis) {
        return poisonUntilMillis > nowMillis;
    }

    public void setPoisonUntilMillis(long poisonUntilMillis) {
        this.poisonUntilMillis = poisonUntilMillis;
    }

    public boolean advanceMovement(double dtSec) {
        if (path.isEmpty() || speed <= 0) {
            return false;
        }
        double moveDist = speed * dtSec;
        double curX = x;
        double curY = y;
        int consumed = 0;
        for (int i = 0; i < path.size(); i++) {
            MapPoint next = path.get(i);
            double dx = next.getX() - curX;
            double dy = next.getY() - curY;
            double segLen = Math.hypot(dx, dy);
            if (segLen <= 1e-4 || moveDist >= segLen) {
                moveDist -= segLen;
                curX = next.getX();
                curY = next.getY();
                consumed = i + 1;
            } else {
                double ratio = moveDist / segLen;
                curX = curX + dx * ratio;
                curY = curY + dy * ratio;
                break;
            }
        }
        if (consumed > 0) {
            path.subList(0, consumed).clear();
        }
        this.x = curX;
        this.y = curY;
        return true;
    }

    public abstract MapEntity toProto(long nowMillis);
}
