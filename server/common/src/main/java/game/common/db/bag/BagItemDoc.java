package game.common.db.bag;

import game.proto.BagItem;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 功能：背包单格道具内嵌文档。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public final class BagItemDoc {
    private int index;
    private int itemId;
    private int num;

    public BagItemDoc copy() {
        return new BagItemDoc(index, itemId, num);
    }

    public BagItem toProto() {
        return BagItem.newBuilder()
                .setIndex(index)
                .setItemId(itemId)
                .setNum(num)
                .build();
    }
}
