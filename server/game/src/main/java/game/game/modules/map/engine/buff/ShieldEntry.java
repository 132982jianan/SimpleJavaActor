package game.game.modules.map.engine.buff;

import lombok.Getter;

/*
 功能：Buff 关联的护盾吸收条目（按剩余到期时间升序优先消耗，耗尽后自动移除对应护盾 Buff 并触发破碎效果）。
 */
@Getter
public final class ShieldEntry {
    private final int buffInstanceId;
    private final int initialAmount;
    private int remainingAmount;
    private final long expireAtMillis;

    public ShieldEntry(int buffInstanceId, int amount, long expireAtMillis) {
        this.buffInstanceId = buffInstanceId;
        this.initialAmount = Math.max(0, amount);
        this.remainingAmount = this.initialAmount;
        this.expireAtMillis = expireAtMillis;
    }

    public int absorb(int incomingDamage) {
        if (incomingDamage <= 0 || remainingAmount <= 0) {
            return 0;
        }
        int absorbed = Math.min(remainingAmount, incomingDamage);
        remainingAmount -= absorbed;
        return absorbed;
    }

    public boolean isDepleted() {
        return remainingAmount <= 0;
    }
}
