package game.common.db.model;

import game.proto.EquipSlots;
import java.util.Objects;

/*
 功能：角色 5 槽装备内嵌文档（武器/物抗/魔抗/血上限/蓝上限）。
 */
public final class EquipSlotsDoc {
    private int weapon;
    private int armorPhysical;
    private int armorMagic;
    private int hpAdd;
    private int mpAdd;

    public EquipSlotsDoc() {
    }

    public EquipSlotsDoc(int weapon, int armorPhysical, int armorMagic, int hpAdd, int mpAdd) {
        this.weapon = weapon;
        this.armorPhysical = armorPhysical;
        this.armorMagic = armorMagic;
        this.hpAdd = hpAdd;
        this.mpAdd = mpAdd;
    }

    public int getWeapon() {
        return weapon;
    }

    public void setWeapon(int weapon) {
        this.weapon = weapon;
    }

    public int getArmorPhysical() {
        return armorPhysical;
    }

    public void setArmorPhysical(int armorPhysical) {
        this.armorPhysical = armorPhysical;
    }

    public int getArmorMagic() {
        return armorMagic;
    }

    public void setArmorMagic(int armorMagic) {
        this.armorMagic = armorMagic;
    }

    public int getHpAdd() {
        return hpAdd;
    }

    public void setHpAdd(int hpAdd) {
        this.hpAdd = hpAdd;
    }

    public int getMpAdd() {
        return mpAdd;
    }

    public void setMpAdd(int mpAdd) {
        this.mpAdd = mpAdd;
    }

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

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof EquipSlotsDoc that)) {
            return false;
        }
        return weapon == that.weapon
                && armorPhysical == that.armorPhysical
                && armorMagic == that.armorMagic
                && hpAdd == that.hpAdd
                && mpAdd == that.mpAdd;
    }

    @Override
    public int hashCode() {
        return Objects.hash(weapon, armorPhysical, armorMagic, hpAdd, mpAdd);
    }
}
