package game.map.modules.crossmap.actor;

import game.common.actor.ActorStateBase;
import game.common.mapengine.MapWorldEngine;

/*
 功能：跨服地图 Actor 独占运行时状态，持有共享 MapWorldEngine 实例。
 */
public final class CrossMapActorState implements ActorStateBase<CrossMapActorId> {
    private final MapWorldEngine engine;

    public CrossMapActorState(MapWorldEngine engine) {
        this.engine = engine;
    }

    public MapWorldEngine getEngine() {
        return engine;
    }
}
