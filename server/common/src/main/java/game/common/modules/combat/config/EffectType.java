package game.common.modules.combat.config;

/*
 功能：22 种原子战斗效果类型枚举（与 EffectConfig.effectType 一一对应）。
 */
public enum EffectType {
    MODIFY_NUMERIC,
    SET_STATE_FLAG,
    DAMAGE_CALC,
    DAMAGE_PERCENT_HP,
    DAMAGE_BY_TARGET_BUFF,
    HEAL_CALC,
    MODIFY_MP,
    ADD_SHIELD,
    ADD_BUFF,
    DISPEL_BUFF,
    TELEPORT,
    DASH_CHARGE,
    KNOCKBACK,
    PULL_GATHER,
    SPAWN_DOT_ZONE,
    SPAWN_TRAP,
    CHAIN_BOUNCE,
    SUMMON_UNIT,
    REDUCE_COOLDOWN,
    TAUNT,
    AURA_PULSE,
    REGISTER_TRIGGER
}
