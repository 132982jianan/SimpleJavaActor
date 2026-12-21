package game.common.mapengine;

/*
 功能：分线 Actor 生命周期回调接口，由本服 LocalMapActorManager 与跨服 CrossMapActorManager 各自实现。
 */
public interface ISubLineLifecycleCallback {
    /*
     功能：幂等确保目标分线对应的 MapActor 已启动就绪。
     */
    boolean ensureMapActorStarted(int mapId, int lineId, long mapIndex);

    /*
     功能：通知关闭目标分线对应的 MapActor。
     */
    void shutdownMapActor(int mapId, int lineId, long mapIndex, String reason);
}
