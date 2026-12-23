package game.common.db.bag;

import game.proto.EquipSlots;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 功能：角色 5 槽装备内嵌文档（武器/物抗/魔抗/血上限/蓝上限）。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public final class EquipSlotsDoc {
    private int weapon;
    private int armorPhysical;
    private int armorMagic;
    private int hpAdd;
    private int mpAdd;

    public int getByType(int itemType) {
        return switch (itemType) {
            case 1 -> weapon;
            case 2 -> armorPhysical;
            case 3 -> armorMagic;
            case 4 -> hpAdd;
            case 5 -> mpAdd;
            default -> 0;
        };
    }

    public void setByType(int itemType, int itemId) {
        switch (itemType) {
            case 1 -> weapon = itemId;
            case 2 -> armorPhysical = itemId;
            case 3 -> armorMagic = itemId;
            case 4 -> hpAdd = itemId;
            case 5 -> mpAdd = itemId;
            default -> {
            }
        }
    }

    public EquipSlotsDoc copy() {
        return new EquipSlotsDoc(weapon, armorPhysical, armorMagic, hpAdd, mpAdd);
    }

    public EquipSlots toProto() {
        return EquipSlots.newBuilder()
                .setWeapon(weapon)
                .setArmorPhysical(armorPhysical)
                .setArmorMagic(armorMagic)
                .setHpAdd(hpAdd)
                .setMpAdd(mpAdd)
                .build();
    }
}
