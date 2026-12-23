package game.common.modules.combat.config;

import java.util.ArrayList;
import java.util.List;

/*
 功能：EffectConfig 逗号分隔参数读取器，提供类型转换、分号列表解析与缺省值处理，出错时精确定位 effectId 与参数位置。
 */
public final class EffectParamReader {
    private final int effectId;
    private final List<String> params;

    public EffectParamReader(int effectId, List<String> params) {
        this.effectId = effectId;
        this.params = params != null ? params : List.of();
    }

    public int getEffectId() {
        return effectId;
    }

    public int size() {
        return params.size();
    }

    public String requireString(int index, String fieldName) {
        if (index >= params.size()) {
            throw new IllegalArgumentException("EffectConfig[" + effectId + "] 缺少必填参数[" + index + "]: " + fieldName);
        }
        String value = params.get(index) != null ? params.get(index).trim() : "";
        if (value.isEmpty()) {
            throw new IllegalArgumentException("EffectConfig[" + effectId + "] 必填参数[" + index + "]为空: " + fieldName);
        }
        return value;
    }

    public String optionalString(int index, String defaultValue) {
        if (index >= params.size()) {
            return defaultValue;
        }
        String value = params.get(index) != null ? params.get(index).trim() : "";
        return value.isEmpty() ? defaultValue : value;
    }

    public int requireInt(int index, String fieldName) {
        String raw = requireString(index, fieldName);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("EffectConfig[" + effectId + "] 参数[" + index + "] " + fieldName + " 非法整数: " + raw, ex);
        }
    }

    public int optionalInt(int index, int defaultValue) {
        if (index >= params.size()) {
            return defaultValue;
        }
        String raw = params.get(index) != null ? params.get(index).trim() : "";
        if (raw.isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("EffectConfig[" + effectId + "] 可选参数[" + index + "] 非法整数: " + raw, ex);
        }
    }

    public boolean optionalBoolInt(int index, boolean defaultValue) {
        int val = optionalInt(index, defaultValue ? 1 : 0);
        if (val != 0 && val != 1) {
            throw new IllegalArgumentException("EffectConfig[" + effectId + "] 布尔整数参数[" + index + "] 仅允许 0/1，实际: " + val);
        }
        return val == 1;
    }

    public <E extends Enum<E>> E requireEnum(int index, Class<E> enumClass, String fieldName) {
        String raw = requireString(index, fieldName).toUpperCase();
        try {
            return Enum.valueOf(enumClass, raw);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "EffectConfig[" + effectId + "] 参数[" + index + "] " + fieldName + " 非法枚举值: " + raw, ex
            );
        }
    }

    public <E extends Enum<E>> E optionalEnum(int index, Class<E> enumClass, E defaultValue) {
        String raw = optionalString(index, "");
        if (raw.isEmpty()) {
            return defaultValue;
        }
        try {
            return Enum.valueOf(enumClass, raw.toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "EffectConfig[" + effectId + "] 可选参数[" + index + "] 非法枚举值: " + raw, ex
            );
        }
    }

    public List<Integer> optionalIntList(int index) {
        String raw = optionalString(index, "");
        if (raw.isEmpty() || "0".equals(raw)) {
            return List.of();
        }
        String[] parts = raw.split(";");
        List<Integer> list = new ArrayList<>(parts.length);
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.isEmpty() || "0".equals(trimmed)) {
                continue;
            }
            try {
                list.add(Integer.parseInt(trimmed));
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException(
                        "EffectConfig[" + effectId + "] 列表参数[" + index + "] 包含非法整数: " + trimmed, ex
                );
            }
        }
        return List.copyOf(list);
    }

    public List<Integer> requireIntList(int index, String fieldName) {
        List<Integer> list = optionalIntList(index);
        if (list.isEmpty()) {
            throw new IllegalArgumentException("EffectConfig[" + effectId + "] 必填列表参数[" + index + "] " + fieldName + " 不能为空");
        }
        return list;
    }
}
