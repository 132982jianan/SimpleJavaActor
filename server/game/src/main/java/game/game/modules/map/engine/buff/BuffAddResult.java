package game.game.modules.map.engine.buff;

/*
 功能：施加 Buff 的结果枚举（成功新增/刷新叠层、被免疫、被互斥或共存规则拒绝）。
 */
public enum BuffAddResult {
    ADDED,
    UPDATED,
    IMMUNE,
    REJECTED
}
