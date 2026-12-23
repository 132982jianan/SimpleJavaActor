package game.game.modules.map.engine.event;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/*
 功能：场景内实体级同步战斗事件总线（按实体 ID + 事件类型 O(1) 分发，支持快照遍历避免回调中增删监听器并发修改异常）。
 */
public final class CombatEventBus {
    private final Map<Integer, EnumMap<CombatEventType, List<ICombatEventListener>>> entityId2ListenersMap = new HashMap<>();

    /*
     功能：为指定实体注册同步战斗事件监听器，返回注销句柄供 Buff 回滚自动解绑。
     */
    public Runnable register(int ownerEntityId, CombatEventType eventType, ICombatEventListener listener) {
        EnumMap<CombatEventType, List<ICombatEventListener>> typeMap =
                entityId2ListenersMap.computeIfAbsent(ownerEntityId, ignored -> new EnumMap<>(CombatEventType.class));
        List<ICombatEventListener> list = typeMap.computeIfAbsent(eventType, ignored -> new ArrayList<>());
        list.add(listener);
        return () -> unregister(ownerEntityId, eventType, listener);
    }

    /*
     功能：注销指定实体的单个战斗事件监听器。
     */
    public void unregister(int ownerEntityId, CombatEventType eventType, ICombatEventListener listener) {
        EnumMap<CombatEventType, List<ICombatEventListener>> typeMap = entityId2ListenersMap.get(ownerEntityId);
        if (typeMap == null) {
            return;
        }
        List<ICombatEventListener> list = typeMap.get(eventType);
        if (list != null) {
            list.remove(listener);
            if (list.isEmpty()) {
                typeMap.remove(eventType);
            }
        }
        if (typeMap.isEmpty()) {
            entityId2ListenersMap.remove(ownerEntityId);
        }
    }

    /*
     功能：向指定实体派发同步战斗事件（按注册顺序触发，快照拷贝避免触发器增删 Buff 导致并发修改）。
     */
    public void dispatch(int ownerEntityId, CombatEvent event) {
        EnumMap<CombatEventType, List<ICombatEventListener>> typeMap = entityId2ListenersMap.get(ownerEntityId);
        if (typeMap == null) {
            return;
        }
        List<ICombatEventListener> list = typeMap.get(event.getType());
        if (list == null || list.isEmpty()) {
            return;
        }
        List<ICombatEventListener> snapshot = new ArrayList<>(list);
        for (ICombatEventListener listener : snapshot) {
            boolean triggered = listener.onEvent(event);
            if (triggered && event.getType() == CombatEventType.ON_BEFORE_FATAL) {
                event.preventFatal();
                break;
            }
        }
    }

    /*
     功能：清理离场或销毁实体的全部事件监听。
     */
    public void clearEntity(int ownerEntityId) {
        entityId2ListenersMap.remove(ownerEntityId);
    }
}
