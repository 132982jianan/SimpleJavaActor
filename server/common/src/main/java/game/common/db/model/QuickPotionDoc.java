package game.common.db.model;

import game.proto.QuickPotionSlot;
import java.util.Objects;

/*
 功能：快捷红/蓝药水槽内嵌文档。
 */
public final class QuickPotionDoc {
    private int itemId;
    private int num;

    public QuickPotionDoc() {
    }

    public QuickPotionDoc(int itemId, int num) {
        this.itemId = itemId;
        this.num = num;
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

    public QuickPotionDoc copy() {
        return new QuickPotionDoc(itemId, num);
    }

    public QuickPotionSlot toProto() {
        return QuickPotionSlot.newBuilder()
                .setItemId(itemId)
                .setNum(num)
                .build();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof QuickPotionDoc that)) {
            return false;
        }
        return itemId == that.itemId && num == that.num;
    }

    @Override
    public int hashCode() {
        return Objects.hash(itemId, num);
    }
}
