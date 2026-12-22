package game.game.modules.map.engine.module;

import game.game.modules.map.engine.MapDropItemEntity;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapMonsterEntity;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.xls.ItemConfig;
import game.proto.MapEntityChangePush;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/*
 功能：场景实体与对象索引管理组件（参考 SModObjs + SModSUID），统一维护场景实体 ID 分配、玩家/怪物/掉落物集合与掉落物过期回收。
 */
public final class MapModObjs extends AbsMapModule {
    // 地面掉落物默认存活时长（毫秒）
    private static final long DROP_LIFETIME_MILLIS = 30_000L;

    // 场景内自增实体唯一 ID 计数器
    private int nextEntityId = 1;
    // 实体 ID 到场景实体的全量索引（含玩家、怪物与掉落物）
    private final Map<Integer, MapEntityBase> entityId2EntityMap = new HashMap<>();
    // 角色 ID 到在线玩家实体的索引
    private final Map<Long, MapPlayerEntity> roleId2PlayerMap = new HashMap<>();
    // 当前场景内全部怪物实体列表
    private final List<MapMonsterEntity> monsters = new ArrayList<>();
    // 当前场景内全部地面掉落实体列表
    private final List<MapDropItemEntity> dropItems = new ArrayList<>();

    public MapModObjs(MapWorldEngine scene) {
        super(scene);
    }

    /*
     功能：分配本场景内唯一递增实体 ID。
     */
    public int allocateEntityId() {
        return nextEntityId++;
    }

    /*
     功能：按实体 ID 查找场景实体。
     */
    public MapEntityBase getEntity(int entityId) {
        return entityId2EntityMap.get(entityId);
    }

    /*
     功能：按角色 ID 查找在线玩家实体。
     */
    public MapPlayerEntity getPlayer(long roleId) {
        return roleId2PlayerMap.get(roleId);
    }

    /*
     功能：获取场景内全部在线玩家实体集合。
     */
    public Collection<MapPlayerEntity> getAllPlayers() {
        return roleId2PlayerMap.values();
    }

    /*
     功能：获取场景内当前在线玩家人数。
     */
    public int getOnlinePlayerCount() {
        return roleId2PlayerMap.size();
    }

    /*
     功能：判断场景内是否已无在线玩家。
     */
    public boolean isPlayersEmpty() {
        return roleId2PlayerMap.isEmpty();
    }

    /*
     功能：获取场景内全部怪物实体列表。
     */
    public List<MapMonsterEntity> getMonsters() {
        return monsters;
    }

    /*
     功能：登记新入场玩家实体到实体索引与角色索引。
     */
    public void addPlayer(MapPlayerEntity player) {
        entityId2EntityMap.put(player.getEntityId(), player);
        roleId2PlayerMap.put(player.getRoleId(), player);
    }

    /*
     功能：从角色索引与实体索引中移除离场玩家。
     */
    public MapPlayerEntity removePlayer(long roleId) {
        MapPlayerEntity player = roleId2PlayerMap.remove(roleId);
        if (player != null) {
            entityId2EntityMap.remove(player.getEntityId());
        }
        return player;
    }

    /*
     功能：登记刷出的怪物实体到实体索引与怪物列表。
     */
    public void addMonster(MapMonsterEntity monster) {
        entityId2EntityMap.put(monster.getEntityId(), monster);
        monsters.add(monster);
    }

    /*
     功能：在指定坐标生成带存活倒计时的地面掉落物，并向周边 AOI 玩家广播现身。
     */
    public void spawnDropItem(int itemId, int num, double x, double y, long nowMillis) {
        // 1. 解析道具名并创建带 30 秒存活期的地面掉落实体登记至索引表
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

        // 2. 加入灯塔 AOI 并向周边玩家广播新掉落物出现
        List<MapPlayerEntity> watchers = scene.getModAoi().addObject(drop);
        if (!watchers.isEmpty()) {
            scene.getModAoi().sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addAddEntities(drop.toProto(nowMillis))
                    .build(), 0L);
        }
    }

    /*
     功能：移除指定地面掉落物并向周边 AOI 玩家广播销毁。
     */
    public void removeDropItem(MapDropItemEntity drop) {
        // 1. 从掉落物列表与场景实体索引移除目标掉落
        dropItems.remove(drop);
        entityId2EntityMap.remove(drop.getEntityId());

        // 2. 从灯塔 AOI 移除并向周边玩家广播实体消失
        List<MapPlayerEntity> watchers = scene.getModAoi().removeObject(drop);
        if (!watchers.isEmpty()) {
            scene.getModAoi().sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addDelEntityIds(drop.getEntityId())
                    .build(), 0L);
        }
    }

    /*
     功能：200ms 场景心跳——推进在线玩家移动插值与每 10 秒脏同步，并清理超时地面掉落物。
     */
    @Override
    public void onTick(long nowMillis, int deltaMillis) {
        // 1. 推进存活且未眩晕玩家的路径移动插值、刷新 AOI 并每 10 秒定期回传坐标血蓝
        double deltaSeconds = Math.max(0.05, deltaMillis / 1000.0);
        for (MapPlayerEntity player : roleId2PlayerMap.values()) {
            if (!player.isDead() && !player.isStunned(nowMillis)) {
                if (player.advanceMovement(deltaSeconds)) {
                    scene.getModAoi().updateEntityAoi(player, nowMillis);
                }
            }
            if (nowMillis - player.getLastSyncMillis() >= 10_000L && player.isDirtyForSync()) {
                scene.syncPlayerStateToGame(player, nowMillis, false);
            }
        }

        // 2. 扫描并销毁超过存活期的地面掉落物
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
