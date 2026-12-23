package game.center.modules.crossmatch.actor;

import game.center.modules.crossmatch.model.MatchEntry;
import game.common.actor.ActorStateBase;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import lombok.Getter;

/*
 功能：Center 跨服副本匹配单例 Actor 独占内存状态，按 doorId 维护排队列表与角色排队索引。
 */
@Getter
public final class CrossMatchActorState implements ActorStateBase<CrossMatchActorId> {
    private final Map<Integer, List<MatchEntry>> doorId2QueueMap = new HashMap<>();
    private final Map<Long, Integer> roleId2DoorIdMap = new HashMap<>();

    public List<MatchEntry> getOrCreateQueue(int doorId) {
        return doorId2QueueMap.computeIfAbsent(doorId, ignored -> new LinkedList<>());
    }
}
