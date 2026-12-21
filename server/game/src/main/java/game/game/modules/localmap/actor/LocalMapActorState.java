package game.game.modules.localmap.actor;

import game.common.actor.ActorStateBase;
import game.common.mapengine.MapWorldEngine;

/*
 功能：本服大世界地图 Actor 独占运行时状态，持有共享 MapWorldEngine 实例。
 */
public final class LocalMapActorState implements ActorStateBase<LocalMapActorId> {
    private final MapWorldEngine engine;

    public LocalMapActorState(MapWorldEngine engine) {
        this.engine = engine;
    }

    public MapWorldEngine getEngine() {
        return engine;
    }
}
