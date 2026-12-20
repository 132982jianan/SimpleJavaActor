package game.center.modules.gomokumatch.actor;

import game.center.modules.gomokumatch.model.GomokuMatchEntry;
import game.common.actor.ActorStateBase;
import java.util.LinkedHashMap;
import java.util.Map;

/*
 功能：GomokuMatchActor 纯内存 FIFO 匹配排队状态（使用 LinkedHashMap 保持先入先出顺序）。
 */
public final class GomokuMatchActorState implements ActorStateBase<GomokuMatchActorId> {
    private final Map<Long, GomokuMatchEntry> playerId2MatchEntryMap = new LinkedHashMap<>();

    public Map<Long, GomokuMatchEntry> getPlayerId2MatchEntryMap() {
        return playerId2MatchEntryMap;
    }
}
