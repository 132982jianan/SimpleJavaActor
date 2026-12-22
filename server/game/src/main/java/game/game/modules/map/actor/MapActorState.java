package game.game.modules.map.actor;

import game.common.actor.ActorStateBase;
import game.game.modules.map.engine.MapWorldEngine;

/*
 功能：统一地图 Actor 独占运行时状态，持有该地图实例的单线程 MapWorldEngine 场景引擎。
 */
public final class MapActorState implements ActorStateBase<MapActorId> {
    // 当前地图 Actor 独占的场景与战斗引擎实例
    private final MapWorldEngine engine;

    public MapActorState(MapWorldEngine engine) {
        this.engine = engine;
    }

    /*
     功能：获取当前地图 Actor 持有的场景引擎实例。
     */
    public MapWorldEngine getEngine() {
        return engine;
    }
}
