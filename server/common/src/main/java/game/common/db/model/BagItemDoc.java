package game.common.db.model;

import game.proto.BagItem;
import java.util.Objects;

/*
 功能：背包单格道具内嵌文档。
 */
public final class BagItemDoc {
    private int index;
    private int itemId;
    private int num;

    public BagItemDoc() {
    }

    public BagItemDoc(int index, int itemId, int num) {
        this.index = index;
        this.itemId = itemId;
        this.num = num;
    }

    public int getIndex() {
        return index;
    }

    public void setIndex(int index) {
        this.index = index;
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public int getNum() {
        return num;
    }

    public void setNum(int num) {
        this.num = num;
    }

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

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof BagItemDoc that)) {
            return false;
        }
        return index == that.index && itemId == that.itemId && num == that.num;
    }

    @Override
    public int hashCode() {
        return Objects.hash(index, itemId, num);
    }
}
