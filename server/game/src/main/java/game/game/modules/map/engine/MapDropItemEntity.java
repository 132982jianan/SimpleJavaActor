package game.game.modules.map.engine;

import game.proto.MapEntity;
import game.proto.MapEntityType;

/*
 功能：地图地面掉落物品实体（带过期自动销毁时间戳，支持玩家点击拾取）。
 */
public final class MapDropItemEntity extends MapEntityBase {
    // 掉落道具配置 ID
    private final int itemId;
    // 掉落道具堆叠数量
    private final int num;
    // 掉落道具显示名称
    private final String itemName;
    // 地面掉落物自动过期销毁时间戳（毫秒）
    private final long expireAtMillis;

    public MapDropItemEntity(int entityId, int itemId, int num, String itemName, double x, double y, long expireAtMillis) {
        super(entityId, MapEntityType.EntityDropItem, x, y);
        this.itemId = itemId;
        this.num = num;
        this.itemName = itemName != null ? itemName : "";
        this.expireAtMillis = expireAtMillis;
        this.hp = 1;
        this.hpMax = 1;
    }

    public int getItemId() {
        return itemId;
    }

    public int getNum() {
        return num;
    }

    public long getExpireAtMillis() {
        return expireAtMillis;
    }

    @Override
    public MapEntity toProto(long nowMillis) {
        return MapEntity.newBuilder()
                .setEntityId(entityId)
                .setType(MapEntityType.EntityDropItem)
                .setX((int) Math.round(x))
                .setY((int) Math.round(y))
                .setItemId(itemId)
                .setItemNum(num)
                .setName(itemName)
                .build();
    }
}
