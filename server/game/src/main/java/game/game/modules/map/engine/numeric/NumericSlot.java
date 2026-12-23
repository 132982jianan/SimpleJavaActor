package game.game.modules.map.engine.numeric;

import game.common.modules.combat.config.NumericLayer;
import lombok.Getter;

/*
 功能：单个数值属性的五层计算单元（Base / Add / Pct / FinalAdd / FinalPct -> Final），支持可逆增减零漂移。
 */
public final class NumericSlot {
    @Getter
    private long base;
    @Getter
    private long add;
    @Getter
    private long pct;
    @Getter
    private long finalAdd;
    @Getter
    private long finalPct;
    private int cachedFinal;

    public int setBase(int value) {
        this.base = value;
        return recalculate();
    }

    public int modify(NumericLayer layer, int delta) {
        switch (layer) {
            case BASE -> this.base += delta;
            case ADD -> this.add += delta;
            case PCT -> this.pct += delta;
            case FINAL_ADD -> this.finalAdd += delta;
            case FINAL_PCT -> this.finalPct += delta;
        }
        return recalculate();
    }

    public int resetModifiers() {
        this.add = 0L;
        this.pct = 0L;
        this.finalAdd = 0L;
        this.finalPct = 0L;
        return recalculate();
    }

    public int getFinal() {
        return cachedFinal;
    }

    private int recalculate() {
        long basePlusAdd = base + add;
        long afterPct = Math.floorDiv(basePlusAdd * (1000L + pct), 1000L);
        long afterFinalAdd = afterPct + finalAdd;
        long result = Math.floorDiv(afterFinalAdd * (1000L + finalPct), 1000L);
        if (result > Integer.MAX_VALUE) {
            cachedFinal = Integer.MAX_VALUE;
        } else if (result < Integer.MIN_VALUE) {
            cachedFinal = Integer.MIN_VALUE;
        } else {
            cachedFinal = (int) result;
        }
        return cachedFinal;
    }

    public String formatDetail() {
        return "base=" + base
                + ", add=" + add
                + ", pct=" + pct
                + ", fAdd=" + finalAdd
                + ", fPct=" + finalPct
                + " -> " + cachedFinal;
    }
}
