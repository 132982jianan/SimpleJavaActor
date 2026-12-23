package game.game.modules.map.engine;

import game.common.modules.combat.config.NumericLayer;
import game.common.modules.combat.config.NumericType;
import game.game.modules.map.engine.numeric.NumericContainer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：分层数值系统与状态位引用计数单元测试（五层叠加与精确回滚、多眩晕不提前解控、上下界钳制）。
 */
class NumericContainerTest {
    @Test
    void fiveLayerFormulaStacksAndRevertsWithoutDrift() {
        NumericContainer numeric = new NumericContainer();
        numeric.setBase(NumericType.ATTACK, 100);
        assertEquals(100, numeric.getFinal(NumericType.ATTACK));

        // Base=100, Add=+20, Pct=+250 (25%), FinalAdd=+10, FinalPct=+100 (10%)
        // ((100 + 20) * 1.25 + 10) * 1.1 = (150 + 10) * 1.1 = 176
        numeric.modify(NumericType.ATTACK, NumericLayer.ADD, 20);
        numeric.modify(NumericType.ATTACK, NumericLayer.PCT, 250);
        numeric.modify(NumericType.ATTACK, NumericLayer.FINAL_ADD, 10);
        numeric.modify(NumericType.ATTACK, NumericLayer.FINAL_PCT, 100);
        assertEquals(176, numeric.getFinal(NumericType.ATTACK));

        // 乱序回滚后必须精确归位至 Base=100
        numeric.modify(NumericType.ATTACK, NumericLayer.PCT, -250);
        numeric.modify(NumericType.ATTACK, NumericLayer.FINAL_PCT, -100);
        numeric.modify(NumericType.ATTACK, NumericLayer.ADD, -20);
        numeric.modify(NumericType.ATTACK, NumericLayer.FINAL_ADD, -10);
        assertEquals(100, numeric.getFinal(NumericType.ATTACK));
    }

    @Test
    void controlStateRefCountPreventsPrematureUnlock() {
        NumericContainer numeric = new NumericContainer();
        assertFalse(numeric.hasState(NumericType.STATE_STUN));
        assertEquals(0, numeric.getStateFlags());

        // 两次眩晕叠加：计数=2
        numeric.addStateRef(NumericType.STATE_STUN, 1);
        numeric.addStateRef(NumericType.STATE_STUN, 1);
        assertTrue(numeric.hasState(NumericType.STATE_STUN));
        assertEquals(2, numeric.getStateRefCount(NumericType.STATE_STUN));
        assertEquals(1, numeric.getStateFlags());

        // 第一次眩晕到期减 1：计数=1，仍处于眩晕
        numeric.addStateRef(NumericType.STATE_STUN, -1);
        assertTrue(numeric.hasState(NumericType.STATE_STUN));
        assertEquals(1, numeric.getStateFlags());

        // 第二次眩晕到期减 1：计数=0，正式解除
        numeric.addStateRef(NumericType.STATE_STUN, -1);
        assertFalse(numeric.hasState(NumericType.STATE_STUN));
        assertEquals(0, numeric.getStateFlags());
    }

    @Test
    void capsAreEnforcedForDodgeAndCdr() {
        NumericContainer numeric = new NumericContainer();
        numeric.setBase(NumericType.DODGE_RATE, 80);
        numeric.modify(NumericType.DODGE_RATE, NumericLayer.ADD, 900);
        assertEquals(600, numeric.getFinal(NumericType.DODGE_RATE));

        numeric.modify(NumericType.CDR_PCT, NumericLayer.ADD, 800);
        assertEquals(500, numeric.getFinal(NumericType.CDR_PCT));
    }
}
