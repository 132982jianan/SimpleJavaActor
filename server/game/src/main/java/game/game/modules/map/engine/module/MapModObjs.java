package game.game.modules.map.engine.module;

import game.common.modules.legend.config.LegendConfigModule;
import game.common.xls.ItemConfig;
import game.game.modules.map.engine.MapDropItemEntity;
import game.game.modules.map.engine.MapDummyEntity;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapMonsterEntity;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapSummonEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.proto.MapEntityChangePush;
import game.proto.MapEntityType;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/*
 功能：场景实体与对象索引管理组件，统一维护玩家/怪物/召唤物/测试木桩/掉落物索引、50ms 移动推进与掉落物过期回收。
 */
public final class MapModObjs extends AbsMapModule {
    private static final long DROP_LIFETIME_MILLIS = 30_000L;

    private int nextEntityId = 1;
    private final Map<Integer, MapEntityBase> entityId2EntityMap = new HashMap<>();
    private final Map<Long, MapPlayerEntity> roleId2PlayerMap = new HashMap<>();
    private final List<MapMonsterEntity> monsters = new ArrayList<>();
    private final List<MapDropItemEntity> dropItems = new ArrayList<>();

    public MapModObjs(MapWorldEngine scene) {
        super(scene);
    }

    public int allocateEntityId() {
        return nextEntityId++;
    }

    public MapEntityBase getEntity(int entityId) {
        return entityId2EntityMap.get(entityId);
    }

    public MapPlayerEntity getPlayer(long roleId) {
        return roleId2PlayerMap.get(roleId);
    }

    public Collection<MapPlayerEntity> getAllPlayers() {
        return roleId2PlayerMap.values();
    }

    public int getOnlinePlayerCount() {
        return roleId2PlayerMap.size();
    }

    public boolean isPlayersEmpty() {
        return roleId2PlayerMap.isEmpty();
    }

    public List<MapMonsterEntity> getMonsters() {
        return monsters;
    }

    /*
     功能：返回场景内所有可战斗实体（玩家、怪物、召唤物、测试木桩，排除地面掉落物）。
     */
    public List<MapEntityBase> getAllCombatEntities() {
        List<MapEntityBase> list = new ArrayList<>(entityId2EntityMap.size());
        for (MapEntityBase entity : entityId2EntityMap.values()) {
            if (entity.getType() != MapEntityType.EntityDropItem) {
                list.add(entity);
            }
        }
        return list;
    }

    public void addPlayer(MapPlayerEntity player) {
        entityId2EntityMap.put(player.getEntityId(), player);
        roleId2PlayerMap.put(player.getRoleId(), player);
    }

    public MapPlayerEntity removePlayer(long roleId) {
        MapPlayerEntity player = roleId2PlayerMap.remove(roleId);
        if (player != null) {
            entityId2EntityMap.remove(player.getEntityId());
        }
        return player;
    }

    public void addMonster(MapMonsterEntity monster) {
        entityId2EntityMap.put(monster.getEntityId(), monster);
        monsters.add(monster);
    }

    public void addSummon(MapSummonEntity summon) {
        entityId2EntityMap.put(summon.getEntityId(), summon);
    }

    public void removeSummon(MapSummonEntity summon) {
        entityId2EntityMap.remove(summon.getEntityId());
    }

    public void addDummy(MapDummyEntity dummy) {
        entityId2EntityMap.put(dummy.getEntityId(), dummy);
    }

    public void removeDummy(MapDummyEntity dummy) {
        entityId2EntityMap.remove(dummy.getEntityId());
    }

    public void spawnDropItem(int itemId, int num, double x, double y, long nowMillis) {
        ItemConfig itemConfig = LegendConfigModule.getItem(itemId);
        String name = itemConfig != null ? itemConfig.name : ("道具" + itemId);
        MapDropItemEntity drop = new MapDropItemEntity(
                allocateEntityId(),
                itemId,
                num,
                name,
                scene.getModAoi().clampX(x),
                scene.getModAoi().clampY(y),
                nowMillis + DROP_LIFETIME_MILLIS
        );
        entityId2EntityMap.put(drop.getEntityId(), drop);
        dropItems.add(drop);

        List<MapPlayerEntity> watchers = scene.getModAoi().addObject(drop);
        if (!watchers.isEmpty()) {
            scene.getModAoi().sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addAddEntities(drop.toProto(nowMillis))
                    .build(), 0L);
        }
    }

    public void removeDropItem(MapDropItemEntity drop) {
        dropItems.remove(drop);
        entityId2EntityMap.remove(drop.getEntityId());

        List<MapPlayerEntity> watchers = scene.getModAoi().removeObject(drop);
        if (!watchers.isEmpty()) {
            scene.getModAoi().sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addDelEntityIds(drop.getEntityId())
                    .build(), 0L);
        }
    }

    /*
     功能：50ms 场景心跳——平滑推进玩家路径移动插值、每 10 秒定期回传坐标血蓝并回收超时掉落物。
     */
    @Override
    public void onTick(long nowMillis, int deltaMillis) {
        double deltaSeconds = Math.max(0.01, deltaMillis / 1000.0);
        for (MapPlayerEntity player : roleId2PlayerMap.values()) {
            if (player.canMove()) {
                if (player.advanceMovement(deltaSeconds)) {
                    scene.getModAoi().updateEntityAoi(player, nowMillis);
                }
            }
            if (nowMillis - player.getLastSyncMillis() >= 10_000L && player.isDirtyForSync()) {
                scene.syncPlayerStateToGame(player, nowMillis, false);
            }
        }

        if (!dropItems.isEmpty()) {
            List<MapDropItemEntity> expired = new ArrayList<>();
            for (MapDropItemEntity drop : dropItems) {
                if (nowMillis >= drop.getExpireAtMillis()) {
                    expired.add(drop);
                }
            }
            for (MapDropItemEntity drop : expired) {
                removeDropItem(drop);
            }
        }
    }
}
