package game.common.db.bag;

import game.proto.QuickPotionSlot;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 功能：快捷红/蓝药水槽内嵌文档。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public final class QuickPotionDoc {
    private int itemId;
    private int num;

    public QuickPotionDoc copy() {
        return new QuickPotionDoc(itemId, num);
    }

    public QuickPotionSlot toProto() {
        return QuickPotionSlot.newBuilder()
                .setItemId(itemId)
                .setNum(num)
                .build();
    }
}
