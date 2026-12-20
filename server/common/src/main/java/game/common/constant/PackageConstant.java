package game.common.constant;

/*
 功能：各服务模块单例扫描包路径常量，禁止使用字符串拼接。
 */
public final class PackageConstant {
    // Common 公共模块单例生命周期组件扫描包
    public static final String COMMON_SERVICES = "game.common";

    // Portal 入口服单例生命周期组件扫描包
    public static final String PORTAL_SERVICES = "game.portal";

    // Game 大厅服单例生命周期组件扫描包
    public static final String GAME_SERVICES = "game.game";

    // Center 中心服单例生命周期组件扫描包
    public static final String CENTER_SERVICES = "game.center";

    // Room 房间服单例生命周期组件扫描包
    public static final String ROOM_SERVICES = "game.room";

    // Insight 运维服单例生命周期组件扫描包
    public static final String INSIGHT_SERVICES = "game.insight";

    private PackageConstant() {
    }
}
