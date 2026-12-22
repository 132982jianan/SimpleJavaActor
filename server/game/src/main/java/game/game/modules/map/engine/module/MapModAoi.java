package game.game.modules.map.engine.module;

import com.google.protobuf.Message;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapGrid;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.game.modules.map.engine.TowerAOI;
import game.proto.ChatMessage;
import game.proto.ChatMessagePush;
import game.proto.ErrorCode;
import game.proto.MapEntityChangePush;
import game.proto.MapEntityStatPush;
import game.proto.MapPoint;
import java.util.Collection;
import java.util.List;

/*
 功能：场景 AOI 视野管理、广播与网格寻路组件（封装 MapGrid 与 TowerAOI）。
 */
public final class MapModAoi extends AbsMapModule {
    // 地图行走网格与 A* 寻路数据
    private final MapGrid grid;
    // 灯塔 AOI 视野索引（维护观察者与被观察对象视野关系）
    private final TowerAOI towerAOI;

    public MapModAoi(MapWorldEngine scene, String gridFile) {
        super(scene);
        this.grid = MapGrid.load(gridFile);
        this.towerAOI = new TowerAOI(grid.getWidth(), grid.getHeight(), 320, 160, 2);
    }

    /*
     功能：获取地图行走网格。
     */
    public MapGrid getGrid() {
        return grid;
    }

    /*
     功能：将 X 坐标钳制在地图有效边界内。
     */
    public int clampX(double x) {
        return grid.clampX(x);
    }

    /*
     功能：将 Y 坐标钳制在地图有效边界内。
     */
    public int clampY(double y) {
        return grid.clampY(y);
    }

    /*
     功能：在行走网格上执行 A* 寻路。
     */
    public List<MapPoint> findPath(double startX, double startY, double targetX, double targetY) {
        return grid.findPath(startX, startY, targetX, targetY);
    }

    /*
     功能：将实体加入灯塔被观察者集合，返回当前可见该实体的周边玩家列表。
     */
    public List<MapPlayerEntity> addObject(MapEntityBase entity) {
        return towerAOI.addObject(entity);
    }

    /*
     功能：将实体移出灯塔被观察者集合，返回原可见该实体的周边玩家列表。
     */
    public List<MapPlayerEntity> removeObject(MapEntityBase entity) {
        return towerAOI.removeObject(entity);
    }

    /*
     功能：将玩家注册为视野观察者并返回其首帧可见实体列表。
     */
    public List<MapEntityBase> addWatcher(MapPlayerEntity player) {
        return towerAOI.addWatcher(player);
    }

    /*
     功能：移除玩家的视野观察者登记。
     */
    public void removeWatcher(MapPlayerEntity player) {
        towerAOI.removeWatcher(player);
    }

    /*
     功能：查询指定中心点与半径范围内的候选实体集合。
     */
    public List<MapEntityBase> getObjectsAround(double centerX, double centerY, int radius) {
        return towerAOI.getObjectsAround(centerX, centerY, radius);
    }

    /*
     功能：实体移动后刷新其灯塔 AOI 归属，并向玩家与周边观察者增量推送视野增删实体。
     */
    public void updateEntityAoi(MapEntityBase entity, long nowMillis) {
        // 1. 玩家跨灯塔格子时更新其观察者视野并下发视野增删实体差分
        if (entity instanceof MapPlayerEntity player) {
            TowerAOI.EntityDiff watcherDiff = towerAOI.updateWatcher(player);
            if (!watcherDiff.added().isEmpty() || !watcherDiff.removed().isEmpty()) {
                MapEntityChangePush.Builder diffBuilder = MapEntityChangePush.newBuilder();
                for (MapEntityBase added : watcherDiff.added()) {
                    diffBuilder.addAddEntities(added.toProto(nowMillis));
                }
                diffBuilder.addAllDelEntityIds(watcherDiff.removed());
                scene.getTransport().sendToPlayer(player.getRoleId(), player.getSectorId(), diffBuilder.build());
            }
        }

        // 2. 更新实体作为被观察对象的灯塔归属，向新进/离开视野的周边玩家推送增删通知
        TowerAOI.WatcherDiff objectDiff = towerAOI.updateObject(entity);
        long excludeRoleId = (entity instanceof MapPlayerEntity playerEntity) ? playerEntity.getRoleId() : 0L;
        if (!objectDiff.addedWatchers().isEmpty()) {
            sendToWatchers(objectDiff.addedWatchers(), MapEntityChangePush.newBuilder()
                    .addAddEntities(entity.toProto(nowMillis))
                    .build(), excludeRoleId);
        }
        if (!objectDiff.removedWatchers().isEmpty()) {
            sendToWatchers(objectDiff.removedWatchers(), MapEntityChangePush.newBuilder()
                    .addDelEntityIds(entity.getEntityId())
                    .build(), excludeRoleId);
        }
    }

    /*
     功能：向实体所在灯塔 AOI 视野内全部观察者广播状态更新（血蓝、等级、称号与武器外观）。
     */
    public void broadcastEntityStat(MapEntityBase entity) {
        // 1. 组装基础血蓝数值，玩家实体额外附带等级、称号与武器外观
        MapEntityStatPush.Builder statPushBuilder = MapEntityStatPush.newBuilder()
                .setEntityId(entity.getEntityId())
                .setHp(entity.getHp())
                .setHpMax(entity.getHpMax())
                .setMp(entity.getMp())
                .setMpMax(entity.getMpMax());
        if (entity instanceof MapPlayerEntity player) {
            statPushBuilder.setLevel(player.getLevel())
                    .setTitleId(player.getEquippedTitleId())
                    .setWeaponId(player.getEquip() != null ? player.getEquip().getWeapon() : 0);
        }

        // 2. 向 AOI 视野内观察者广播实体状态更新
        sendToAoi(entity, statPushBuilder.build());
    }

    /*
     功能：向同图所有在线玩家广播当前地图频道聊天消息。
     */
    public ErrorCode broadcastMapChat(ChatMessage message, Collection<MapPlayerEntity> players) {
        ChatMessagePush push = ChatMessagePush.newBuilder().setMessage(message).build();
        for (MapPlayerEntity player : players) {
            scene.getTransport().sendToPlayer(player.getRoleId(), player.getSectorId(), push);
        }
        return ErrorCode.ErrOk;
    }

    /*
     功能：向目标实体所在 AOI 视野内全部玩家推送下行协议。
     */
    public void sendToAoi(MapEntityBase entity, Message push) {
        List<MapPlayerEntity> watchers = towerAOI.getWatchersForEntity(entity);
        for (MapPlayerEntity watcher : watchers) {
            scene.getTransport().sendToPlayer(watcher.getRoleId(), watcher.getSectorId(), push);
        }
    }

    /*
     功能：向指定观察者列表推送下行协议，可按角色 ID 排除发起者本人。
     */
    public void sendToWatchers(List<MapPlayerEntity> watchers, Message push, long excludeRoleId) {
        for (MapPlayerEntity watcher : watchers) {
            if (watcher.getRoleId() != excludeRoleId) {
                scene.getTransport().sendToPlayer(watcher.getRoleId(), watcher.getSectorId(), push);
            }
        }
    }
}
