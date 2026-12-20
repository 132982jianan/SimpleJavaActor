package game.common.proto;

import com.google.protobuf.MessageOrBuilder;
import com.google.protobuf.util.JsonFormat;

/*
 功能：Protobuf 单行紧凑 JSON 序列化工具，供日志打印使用。
 */
public final class ProtoJson {
    private static final JsonFormat.Printer COMPACT_PRINTER = JsonFormat.printer()
            .omittingInsignificantWhitespace();

    private ProtoJson() {
    }

    public static String printSafe(MessageOrBuilder message) {
        if (message == null) {
            return "{}";
        }
        try {
            return COMPACT_PRINTER.print(message);
        } catch (Exception ex) {
            return "{\"_error\":\"proto_json_failed\"}";
        }
    }
}
