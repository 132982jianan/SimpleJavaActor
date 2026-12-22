package game.game.modules.transfer.model;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import game.common.db.DbRole;

/*
 功能：完整 DbRole 跨服快照 Jackson JSON 编解码工具（按字段序列化，支持 Instant/LocalDate，零漏字段）。
 */
public final class RoleSnapshotCodec {
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.NONE)
            .setVisibility(PropertyAccessor.FIELD, JsonAutoDetect.Visibility.ANY);

    private RoleSnapshotCodec() {
    }

    public static byte[] encode(DbRole role) {
        try {
            return MAPPER.writeValueAsBytes(role);
        } catch (Exception exception) {
            throw new IllegalStateException("序列化 DbRole 跨服快照失败: roleId=" + (role != null ? role.getId() : null), exception);
        }
    }

    public static DbRole decode(byte[] jsonBytes) {
        if (jsonBytes == null || jsonBytes.length == 0) {
            throw new IllegalArgumentException("DbRole 跨服快照字节为空");
        }
        try {
            return MAPPER.readValue(jsonBytes, DbRole.class);
        } catch (Exception exception) {
            throw new IllegalStateException("反序列化 DbRole 跨服快照失败", exception);
        }
    }
}
