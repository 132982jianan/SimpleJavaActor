package game.common.actor;

/*
 功能：有界 Actor 邮箱溢出策略枚举（有界容量不支持 SUSPEND，启动期 fail-fast 校验）。
 */
public enum BufferOverflow {
    SUSPEND,
    DROP_OLDEST,
    DROP_LATEST
}
