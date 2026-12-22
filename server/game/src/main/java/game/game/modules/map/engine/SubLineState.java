package game.game.modules.map.engine;

/*
 功能：静态地图单条分线生命周期状态枚举（杜绝 rj_server 复活正在销毁场景的竞态缺陷）。
 */
public enum SubLineState {
    ACTIVE,
    INACTIVE,
    DESTROYING
}
