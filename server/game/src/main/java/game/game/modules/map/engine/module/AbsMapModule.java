package game.game.modules.map.engine.module;

import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;

/*
 功能：地图场景组件基类（参考商业 MMO 场景模块化设计），各场景按需挂载组件并由 MapWorldEngine 统一驱动生命周期与 200ms 心跳。
 */
public abstract class AbsMapModule {
    // 所属单图场景引擎实例
    protected final MapWorldEngine scene;

    protected AbsMapModule(MapWorldEngine scene) {
        this.scene = scene;
    }

    /*
     功能：场景构造完成后的组件初始化钩子（如刷出配置怪物）。
     */
    public void onInit(long nowMillis) {
    }

    /*
     功能：场景 200ms 心跳驱动钩子。
     */
    public void onTick(long nowMillis, int dtMillis) {
    }

    /*
     功能：玩家进入场景完成登记后的通知钩子。
     */
    public void onPlayerEnter(MapPlayerEntity player, long nowMillis) {
    }

    /*
     功能：玩家离开场景后的清理通知钩子。
     */
    public void onPlayerLeave(MapPlayerEntity player, long nowMillis) {
    }
}
