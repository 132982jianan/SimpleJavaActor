package game.game.modules.map.engine.buff;

/*
 功能：Buff 移除原因枚举（区分 TIMEOUT 自然到期与 DISPEL/MANUAL/OVERLAY/DEATH/SHIELD_BROKEN/MAX_LAYER）。
 */
public enum BuffRemoveReason {
    MANUAL,
    TIMEOUT,
    OVERLAY,
    DISPEL,
    DEATH,
    SHIELD_BROKEN,
    MAX_LAYER
}
