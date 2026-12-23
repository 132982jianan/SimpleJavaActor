package game.game.modules.map.engine.numeric;

import game.common.modules.combat.config.NumericLayer;
import game.common.modules.combat.config.NumericType;
import game.proto.NumericValue;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import lombok.Getter;

/*
 功能：实体分层数值属性容器与控制状态位引用计数管理器（附带 AOI / 自身面板脏同步标记）。
 */
public final class NumericContainer {
    private final EnumMap<NumericType, NumericSlot> type2SlotMap = new EnumMap<>(NumericType.class);
    private final EnumMap<NumericType, Integer> stateType2RefCountMap = new EnumMap<>(NumericType.class);
    @Getter
    private boolean aoiDirty;
    @Getter
    private boolean panelDirty;

    public NumericContainer() {
        for (NumericType type : NumericType.values()) {
            if (type.isStateFlag()) {
                stateType2RefCountMap.put(type, 0);
            } else {
                type2SlotMap.put(type, new NumericSlot());
            }
        }
    }

    /*
     功能：设置属性基础层（Base）数值。
     */
    public void setBase(NumericType type, int value) {
        if (type.isStateFlag()) {
            throw new IllegalArgumentException("状态位不支持 setBase: " + type);
        }
        NumericSlot slot = type2SlotMap.get(type);
        int oldFinal = getFinal(type);
        slot.setBase(value);
        int newFinal = getFinal(type);
        if (oldFinal != newFinal) {
            markDirtyForType(type);
        }
    }

    /*
     功能：按层级增减属性值（支持正负增量，Buff 移除时传相反数即可精确回滚）。
     */
    public void modify(NumericType type, NumericLayer layer, int delta) {
        if (delta == 0) {
            return;
        }
        if (type.isStateFlag()) {
            addStateRef(type, delta);
            return;
        }
        NumericSlot slot = type2SlotMap.get(type);
        int oldFinal = getFinal(type);
        slot.modify(layer, delta);
        int newFinal = getFinal(type);
        if (oldFinal != newFinal) {
            markDirtyForType(type);
        }
    }

    /*
     功能：增减控制/特殊状态位引用计数（>0 即生效，多个控制叠加互不提前解控）。
     */
    public int addStateRef(NumericType stateType, int delta) {
        if (!stateType.isStateFlag()) {
            throw new IllegalArgumentException("非状态位枚举: " + stateType);
        }
        int before = stateType2RefCountMap.getOrDefault(stateType, 0);
        int after = Math.max(0, before + delta);
        stateType2RefCountMap.put(stateType, after);
        if ((before > 0) != (after > 0)) {
            aoiDirty = true;
            panelDirty = true;
        }
        return after;
    }

    /*
     功能：判断指定控制/特殊状态位是否处于生效状态。
     */
    public boolean hasState(NumericType stateType) {
        return stateType2RefCountMap.getOrDefault(stateType, 0) > 0;
    }

    /*
     功能：获取状态位当前引用计数。
     */
    public int getStateRefCount(NumericType stateType) {
        return stateType2RefCountMap.getOrDefault(stateType, 0);
    }

    /*
     功能：计算下发客户端的状态位掩码（STUN=1 SILENCE=2 ROOT=4 DISARM=8 SUPER_ARMOR=16 INVINCIBLE=32 TAUNT=64 STEALTH=128）。
     */
    public int getStateFlags() {
        int flags = 0;
        for (var entry : stateType2RefCountMap.entrySet()) {
            if (entry.getValue() > 0) {
                flags |= entry.getKey().getStateBitMask();
            }
        }
        return flags;
    }

    /*
     功能：读取经合法上下界钳制后的属性终值。
     */
    public int getFinal(NumericType type) {
        if (type.isStateFlag()) {
            return stateType2RefCountMap.getOrDefault(type, 0);
        }
        int raw = type2SlotMap.get(type).getFinal();
        return switch (type) {
            case HP_MAX, ATTACK, MAGIC_ATTACK -> Math.max(1, raw);
            case MP_MAX, ARMOR_P, ARMOR_M, MOVE_SPEED, LIFESTEAL_PCT, REFLECT_PCT, ARMOR_PEN_PCT -> Math.max(0, raw);
            case DODGE_RATE -> Math.max(0, Math.min(600, raw));
            case CDR_PCT -> Math.max(0, Math.min(500, raw));
            case CRIT_RATE -> Math.max(0, Math.min(1000, raw));
            case HIT_RATE -> Math.max(100, raw);
            default -> raw;
        };
    }

    /*
     功能：读取未经上下界钳制的原始公式计算终值。
     */
    public int getRawFinal(NumericType type) {
        if (type.isStateFlag()) {
            return stateType2RefCountMap.getOrDefault(type, 0);
        }
        return type2SlotMap.get(type).getFinal();
    }

    public NumericSlot getSlot(NumericType type) {
        return type2SlotMap.get(type);
    }

    public void markAoiDirty() {
        this.aoiDirty = true;
    }

    public void markPanelDirty() {
        this.panelDirty = true;
    }

    public void clearDirty() {
        this.aoiDirty = false;
        this.panelDirty = false;
    }

    /*
     功能：组装下发给本人的战斗属性面板列表。
     */
    public List<NumericValue> buildPanelProto() {
        List<NumericValue> list = new ArrayList<>();
        for (NumericType type : NumericType.values()) {
            if (type.isPanelStat()) {
                list.add(NumericValue.newBuilder()
                        .setName(type.name())
                        .setValue(getFinal(type))
                        .build());
            }
        }
        return list;
    }

    /*
     功能：格式化全部五层属性明细与状态位引用计数（供 GM 查看战斗属性命令使用）。
     */
    public String formatDebugSummary() {
        StringBuilder sb = new StringBuilder();
        for (NumericType type : NumericType.values()) {
            if (!type.isStateFlag()) {
                NumericSlot slot = type2SlotMap.get(type);
                if (slot.getBase() != 0 || slot.getAdd() != 0 || slot.getPct() != 0
                        || slot.getFinalAdd() != 0 || slot.getFinalPct() != 0) {
                    sb.append(type.name()).append(": ").append(slot.formatDetail());
                    int clamped = getFinal(type);
                    if (clamped != slot.getFinal()) {
                        sb.append(" (clamped=").append(clamped).append(")");
                    }
                    sb.append("\n");
                }
            }
        }
        sb.append("StateFlags=").append(getStateFlags()).append(" [");
        boolean first = true;
        for (var entry : stateType2RefCountMap.entrySet()) {
            if (entry.getValue() > 0) {
                if (!first) {
                    sb.append(", ");
                }
                sb.append(entry.getKey().name()).append("=").append(entry.getValue());
                first = false;
            }
        }
        sb.append("]");
        return sb.toString();
    }

    private void markDirtyForType(NumericType type) {
        panelDirty = true;
        if (type == NumericType.MOVE_SPEED || type == NumericType.HP_MAX || type == NumericType.MP_MAX) {
            aoiDirty = true;
        }
    }
}
