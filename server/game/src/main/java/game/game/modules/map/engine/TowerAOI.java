package game.game.modules.map.engine;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/*
 功能：灯塔九宫格 AOI 视野同步组件（借鉴 lordofmydog TowerAOI，按灯塔格高效维护实体与观察者集合及进出视野增量）。
 */
public final class TowerAOI {
    public record EntityDiff(List<MapEntityBase> added, List<Integer> removed) {
    }

    public record WatcherDiff(List<MapPlayerEntity> addedWatchers, List<MapPlayerEntity> removedWatchers) {
    }

    // 单座灯塔格子像素宽度
    private final int towerWidth;
    // 单座灯塔格子像素高度
    private final int towerHeight;
    // 最大灯塔列索引
    private final int maxCol;
    // 最大灯塔行索引
    private final int maxRow;
    // 观察者向四周扩展订阅的灯塔半径格数
    private final int watcherRange;

    // 灯塔键到当前落在该灯塔内的实体集合映射
    private final Map<Long, Set<MapEntityBase>> towerKey2EntitiesMap = new HashMap<>();
    // 灯塔键到正在订阅该灯塔视野的观察者玩家集合映射
    private final Map<Long, Set<MapPlayerEntity>> towerKey2WatchersMap = new HashMap<>();
    // 实体 ID 到当前所在灯塔键的反向索引
    private final Map<Integer, Long> entityId2TowerKeyMap = new HashMap<>();
    // 观察者实体 ID 到当前中心灯塔键的反向索引
    private final Map<Integer, Long> watcherEntityId2TowerKeyMap = new HashMap<>();

    public TowerAOI(int mapWidth, int mapHeight, int towerWidth, int towerHeight, int watcherRange) {
        this.towerWidth = Math.max(64, towerWidth);
        this.towerHeight = Math.max(64, towerHeight);
        this.maxCol = Math.max(0, (mapWidth - 1) / this.towerWidth);
        this.maxRow = Math.max(0, (mapHeight - 1) / this.towerHeight);
        this.watcherRange = Math.max(1, watcherRange);
    }

    public List<MapPlayerEntity> addObject(MapEntityBase entity) {
        long key = toTowerKey(entity.getX(), entity.getY());
        towerKey2EntitiesMap.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add(entity);
        entityId2TowerKeyMap.put(entity.getEntityId(), key);
        return getWatchersAtTower(key);
    }

    public List<MapPlayerEntity> removeObject(MapEntityBase entity) {
        Long key = entityId2TowerKeyMap.remove(entity.getEntityId());
        if (key == null) {
            return List.of();
        }
        Set<MapEntityBase> bucket = towerKey2EntitiesMap.get(key);
        if (bucket != null) {
            bucket.remove(entity);
            if (bucket.isEmpty()) {
                towerKey2EntitiesMap.remove(key);
            }
        }
        return getWatchersAtTower(key);
    }

    public WatcherDiff updateObject(MapEntityBase entity) {
        Long oldKey = entityId2TowerKeyMap.get(entity.getEntityId());
        long newKey = toTowerKey(entity.getX(), entity.getY());
        if (oldKey == null) {
            return new WatcherDiff(addObject(entity), List.of());
        }
        if (oldKey == newKey) {
            return new WatcherDiff(List.of(), List.of());
        }
        Set<MapEntityBase> oldBucket = towerKey2EntitiesMap.get(oldKey);
        if (oldBucket != null) {
            oldBucket.remove(entity);
            if (oldBucket.isEmpty()) {
                towerKey2EntitiesMap.remove(oldKey);
            }
        }
        towerKey2EntitiesMap.computeIfAbsent(newKey, ignored -> new LinkedHashSet<>()).add(entity);
        entityId2TowerKeyMap.put(entity.getEntityId(), newKey);

        Set<MapPlayerEntity> oldWatchers = new HashSet<>(getWatchersAtTower(oldKey));
        Set<MapPlayerEntity> newWatchers = new HashSet<>(getWatchersAtTower(newKey));
        List<MapPlayerEntity> added = new ArrayList<>();
        for (MapPlayerEntity watcher : newWatchers) {
            if (!oldWatchers.contains(watcher)) {
                added.add(watcher);
            }
        }
        List<MapPlayerEntity> removed = new ArrayList<>();
        for (MapPlayerEntity watcher : oldWatchers) {
            if (!newWatchers.contains(watcher)) {
                removed.add(watcher);
            }
        }
        return new WatcherDiff(added, removed);
    }

    public List<MapEntityBase> addWatcher(MapPlayerEntity watcher) {
        long centerKey = toTowerKey(watcher.getX(), watcher.getY());
        watcherEntityId2TowerKeyMap.put(watcher.getEntityId(), centerKey);
        List<MapEntityBase> visible = new ArrayList<>();
        for (long key : rangeKeys(centerKey)) {
            towerKey2WatchersMap.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add(watcher);
            Set<MapEntityBase> objs = towerKey2EntitiesMap.get(key);
            if (objs != null) {
                visible.addAll(objs);
            }
        }
        return visible;
    }

    public void removeWatcher(MapPlayerEntity watcher) {
        Long centerKey = watcherEntityId2TowerKeyMap.remove(watcher.getEntityId());
        if (centerKey == null) {
            return;
        }
        for (long key : rangeKeys(centerKey)) {
            Set<MapPlayerEntity> watchers = towerKey2WatchersMap.get(key);
            if (watchers != null) {
                watchers.remove(watcher);
                if (watchers.isEmpty()) {
                    towerKey2WatchersMap.remove(key);
                }
            }
        }
    }

    public EntityDiff updateWatcher(MapPlayerEntity watcher) {
        Long oldCenter = watcherEntityId2TowerKeyMap.get(watcher.getEntityId());
        long newCenter = toTowerKey(watcher.getX(), watcher.getY());
        if (oldCenter == null) {
            return new EntityDiff(addWatcher(watcher), List.of());
        }
        if (oldCenter == newCenter) {
            return new EntityDiff(List.of(), List.of());
        }
        watcherEntityId2TowerKeyMap.put(watcher.getEntityId(), newCenter);
        Set<Long> oldKeys = new HashSet<>(rangeKeys(oldCenter));
        Set<Long> newKeys = new HashSet<>(rangeKeys(newCenter));

        List<MapEntityBase> added = new ArrayList<>();
        for (long key : newKeys) {
            if (!oldKeys.contains(key)) {
                towerKey2WatchersMap.computeIfAbsent(key, ignored -> new LinkedHashSet<>()).add(watcher);
                Set<MapEntityBase> objs = towerKey2EntitiesMap.get(key);
                if (objs != null) {
                    added.addAll(objs);
                }
            }
        }

        List<Integer> removed = new ArrayList<>();
        for (long key : oldKeys) {
            if (!newKeys.contains(key)) {
                Set<MapPlayerEntity> watchers = towerKey2WatchersMap.get(key);
                if (watchers != null) {
                    watchers.remove(watcher);
                    if (watchers.isEmpty()) {
                        towerKey2WatchersMap.remove(key);
                    }
                }
                Set<MapEntityBase> objs = towerKey2EntitiesMap.get(key);
                if (objs != null) {
                    for (MapEntityBase obj : objs) {
                        removed.add(obj.getEntityId());
                    }
                }
            }
        }
        return new EntityDiff(added, removed);
    }

    public List<MapPlayerEntity> getWatchersForEntity(MapEntityBase entity) {
        Long key = entityId2TowerKeyMap.get(entity.getEntityId());
        if (key == null) {
            key = toTowerKey(entity.getX(), entity.getY());
        }
        return getWatchersAtTower(key);
    }

    public List<MapEntityBase> getObjectsAround(double x, double y, int pixelRadius) {
        int colRange = Math.max(1, (pixelRadius / towerWidth) + 1);
        int rowRange = Math.max(1, (pixelRadius / towerHeight) + 1);
        int cx = clampCol((int) (x / towerWidth));
        int cy = clampRow((int) (y / towerHeight));
        List<MapEntityBase> result = new ArrayList<>();
        for (int r = Math.max(0, cy - rowRange); r <= Math.min(maxRow, cy + rowRange); r++) {
            for (int c = Math.max(0, cx - colRange); c <= Math.min(maxCol, cx + colRange); c++) {
                Set<MapEntityBase> bucket = towerKey2EntitiesMap.get(pack(c, r));
                if (bucket != null) {
                    result.addAll(bucket);
                }
            }
        }
        return result;
    }

    private List<MapPlayerEntity> getWatchersAtTower(long key) {
        Set<MapPlayerEntity> watchers = towerKey2WatchersMap.get(key);
        if (watchers == null || watchers.isEmpty()) {
            return List.of();
        }
        return new ArrayList<>(watchers);
    }

    private List<Long> rangeKeys(long centerKey) {
        int cx = unpackCol(centerKey);
        int cy = unpackRow(centerKey);
        List<Long> keys = new ArrayList<>();
        for (int r = Math.max(0, cy - watcherRange); r <= Math.min(maxRow, cy + watcherRange); r++) {
            for (int c = Math.max(0, cx - watcherRange); c <= Math.min(maxCol, cx + watcherRange); c++) {
                keys.add(pack(c, r));
            }
        }
        return keys;
    }

    private long toTowerKey(double x, double y) {
        int col = clampCol((int) Math.floor(x / towerWidth));
        int row = clampRow((int) Math.floor(y / towerHeight));
        return pack(col, row);
    }

    private int clampCol(int col) {
        return Math.max(0, Math.min(maxCol, col));
    }

    private int clampRow(int row) {
        return Math.max(0, Math.min(maxRow, row));
    }

    private static long pack(int col, int row) {
        return (((long) col) << 32) | (row & 0xFFFFFFFFL);
    }

    private static int unpackCol(long key) {
        return (int) (key >> 32);
    }

    private static int unpackRow(long key) {
        return (int) key;
    }
}
