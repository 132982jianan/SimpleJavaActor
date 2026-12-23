package game.game.modules.map.engine;

import game.common.modules.combat.config.NumericType;
import game.game.modules.map.engine.buff.BuffContainer;
import game.game.modules.map.engine.numeric.NumericContainer;
import game.game.modules.map.engine.skill.SkillRuntimeState;
import game.proto.MapEntity;
import game.proto.MapEntityType;
import game.proto.MapPoint;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

/*
 功能：地图场景实体基类（统一持有坐标、血蓝当前值、分层数值容器 NumericContainer、BuffContainer 与技能运行态）。
 */
@Getter
public abstract class MapEntityBase {
    // 场景内唯一实体 ID
    protected final int entityId;
    // 实体类型（玩家/怪物/掉落物/召唤物/测试木桩）
    protected final MapEntityType type;
    // 当前 X 像素坐标
    protected double x;
    // 当前 Y 像素坐标
    protected double y;
    // 当前生命值
    protected int hp;
    // 当前魔法值
    protected int mp;
    // 当前待执行移动路径拐点队列
    protected final List<MapPoint> path = new ArrayList<>();
    // 分层数值与状态位引用计数容器
    protected final NumericContainer numeric = new NumericContainer();
    // 实体 Buff 生命周期与护盾吸收容器
    protected final BuffContainer buffs;
    // 实体技能运行态（冷却/充能/连招/前摇引导句柄）
    protected final SkillRuntimeState skillState = new SkillRuntimeState();

    protected MapEntityBase(int entityId, MapEntityType type, double x, double y) {
        this.entityId = entityId;
        this.type = type;
        this.x = x;
        this.y = y;
        this.buffs = new BuffContainer(this);
        initDefaultCombatRates();
    }

    protected void initDefaultCombatRates() {
        numeric.setBase(NumericType.HIT_RATE, 1000);
        numeric.setBase(NumericType.DODGE_RATE, 80);
        numeric.setBase(NumericType.CRIT_RATE, 100);
        numeric.setBase(NumericType.CRIT_DAMAGE, 750);
    }

    public void setPosition(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public void setHp(int hp) {
        this.hp = Math.max(0, Math.min(getHpMax(), hp));
    }

    public int getHpMax() {
        return numeric.getFinal(NumericType.HP_MAX);
    }

    public void setMp(int mp) {
        this.mp = Math.max(0, Math.min(getMpMax(), mp));
    }

    public int getMpMax() {
        return numeric.getFinal(NumericType.MP_MAX);
    }

    public void clampHpMpToMax() {
        int maxHp = getHpMax();
        if (this.hp > maxHp) {
            this.hp = maxHp;
        }
        int maxMp = getMpMax();
        if (this.mp > maxMp) {
            this.mp = maxMp;
        }
    }

    public int getAttack() {
        return numeric.getFinal(NumericType.ATTACK);
    }

    public int getMagicAttack() {
        return numeric.getFinal(NumericType.MAGIC_ATTACK);
    }

    public int getMoveSpeed() {
        return numeric.getFinal(NumericType.MOVE_SPEED);
    }

    public boolean isDead() {
        return hp <= 0;
    }

    public boolean isStunned() {
        return numeric.hasState(NumericType.STATE_STUN);
    }

    public boolean isRooted() {
        return numeric.hasState(NumericType.STATE_ROOT);
    }

    public boolean isSilenced() {
        return numeric.hasState(NumericType.STATE_SILENCE);
    }

    public boolean isDisarmed() {
        return numeric.hasState(NumericType.STATE_DISARM);
    }

    public boolean canMove() {
        return !isDead() && !isStunned() && !isRooted() && getMoveSpeed() > 0;
    }

    public boolean advanceMovement(double dtSec) {
        int currentSpeed = getMoveSpeed();
        if (path.isEmpty() || currentSpeed <= 0 || !canMove()) {
            return false;
        }
        double moveDist = currentSpeed * dtSec;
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
