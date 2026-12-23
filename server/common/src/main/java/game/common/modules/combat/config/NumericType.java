package game.common.modules.combat.config;

import lombok.Getter;

/*
 功能：实体数值属性与控制状态位枚举（千分比属性以 1000=100% 表示，状态位采用引用计数并映射至 stateFlags 掩码）。
 */
@Getter
public enum NumericType {
    // 资源上限类
    HP_MAX(1, false, 0, true),
    MP_MAX(2, false, 0, true),

    // 攻防类
    ATTACK(10, false, 0, true),
    MAGIC_ATTACK(11, false, 0, true),
    ARMOR_P(12, false, 0, true),
    ARMOR_M(13, false, 0, true),
    ARMOR_PEN_PCT(14, false, 0, true),

    // 战斗修正类（千分比）
    HIT_RATE(20, false, 0, true),
    DODGE_RATE(21, false, 0, true),
    CRIT_RATE(22, false, 0, true),
    CRIT_DAMAGE(23, false, 0, true),

    // 增减伤与回复（千分比）
    DMG_INC_PCT(30, false, 0, true),
    DMG_RED_PCT(31, false, 0, true),
    HEAL_INC_PCT(32, false, 0, true),
    HEAL_RECV_PCT(33, false, 0, true),
    LIFESTEAL_PCT(34, false, 0, true),
    REFLECT_PCT(35, false, 0, true),

    // 机动与施法
    MOVE_SPEED(40, false, 0, true),
    CDR_PCT(41, false, 0, true),
    CAST_RANGE_ADD(42, false, 0, true),

    // 控制与特殊状态位（引用计数 >0 即生效）
    STATE_STUN(101, true, 1, false),
    STATE_SILENCE(102, true, 2, false),
    STATE_ROOT(103, true, 4, false),
    STATE_DISARM(104, true, 8, false),
    STATE_SUPER_ARMOR(105, true, 16, false),
    STATE_INVINCIBLE(106, true, 32, false),
    STATE_TAUNT(107, true, 64, false),
    STATE_STEALTH(108, true, 128, false);

    private final int code;
    private final boolean stateFlag;
    private final int stateBitMask;
    private final boolean panelStat;

    NumericType(int code, boolean stateFlag, int stateBitMask, boolean panelStat) {
        this.code = code;
        this.stateFlag = stateFlag;
        this.stateBitMask = stateBitMask;
        this.panelStat = panelStat;
    }
}
