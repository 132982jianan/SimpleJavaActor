package game.common.rpc;

import game.common.log.CallOrigin;
import io.grpc.Metadata;

/*
 功能：节点间 gRPC 日志共享元数据键与方法名/服务前缀格式化辅助。
 */
public final class RpcLogHeaders {
    public static final Metadata.Key<String> SOURCE_ORIGIN_KEY =
            Metadata.Key.of("x-source-origin", Metadata.ASCII_STRING_MARSHALLER);

    private RpcLogHeaders() {
    }

    public static boolean isIgnoredMethod(String fullMethodName) {
        return fullMethodName.startsWith("grpc.health.") || fullMethodName.startsWith("grpc.reflection.");
    }

    public static String formatMethodName(String fullMethodName) {
        if (fullMethodName.startsWith("rpc.")) {
            return fullMethodName.substring(4);
        }
        return fullMethodName;
    }

    public static String extractServicePrefix(String fullMethodName) {
        String formatted = formatMethodName(fullMethodName);
        int slashIndex = formatted.indexOf('/');
        String serviceName = slashIndex >= 0 ? formatted.substring(0, slashIndex) : formatted;
        if (serviceName.endsWith("RpcService")) {
            return serviceName.substring(0, serviceName.length() - "RpcService".length());
        }
        return null;
    }

    public static String formatEndpoint(String nodeName, String shortMethodName) {
        if (nodeName == null || nodeName.isBlank() || "-".equals(nodeName)) {
            return shortMethodName;
        }
        return nodeName + "." + shortMethodName;
    }

    public static String currentNodeName() {
        return CallOrigin.currentNodeName();
    }
}
