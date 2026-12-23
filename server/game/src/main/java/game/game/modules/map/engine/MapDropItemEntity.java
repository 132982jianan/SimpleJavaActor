package game.game.modules.map.engine;

import game.common.modules.combat.config.NumericType;
import game.proto.MapEntity;
import game.proto.MapEntityType;
import lombok.Getter;

/*
 功能：地图地面掉落物品实体（带过期自动销毁时间戳，支持玩家点击拾取）。
 */
@Getter
public final class MapDropItemEntity extends MapEntityBase {
    private final int itemId;
    private final int num;
    private final String itemName;
    private final long expireAtMillis;

    public MapDropItemEntity(int entityId, int itemId, int num, String itemName, double x, double y, long expireAtMillis) {
        super(entityId, MapEntityType.EntityDropItem, x, y);
        this.itemId = itemId;
        this.num = num;
        this.itemName = itemName != null ? itemName : "";
        this.expireAtMillis = expireAtMillis;
        this.numeric.setBase(NumericType.HP_MAX, 1);
        this.numeric.clearDirty();
        this.hp = 1;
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
