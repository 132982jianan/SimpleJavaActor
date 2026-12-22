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

    /*
     功能：判断 gRPC 方法是否为健康检查或反射等免日志系统方法。
     */
    public static boolean isIgnoredMethod(String fullMethodName) {
        return fullMethodName.startsWith("grpc.health.") || fullMethodName.startsWith("grpc.reflection.");
    }

    /*
     功能：裁剪 gRPC 完整方法名前置 rpc. 包名用于简洁日志展示。
     */
    public static String formatMethodName(String fullMethodName) {
        if (fullMethodName.startsWith("rpc.")) {
            return fullMethodName.substring(4);
        }
        return fullMethodName;
    }

    /*
     功能：从 gRPC 完整方法名中提取业务服务名前缀（去除 RpcService 后缀）。
     */
    public static String extractServicePrefix(String fullMethodName) {
        String formatted = formatMethodName(fullMethodName);
        int slashIndex = formatted.indexOf('/');
        String serviceName = slashIndex >= 0 ? formatted.substring(0, slashIndex) : formatted;
        if (serviceName.endsWith("RpcService")) {
            return serviceName.substring(0, serviceName.length() - "RpcService".length());
        }
        return null;
    }

    /*
     功能：拼接节点名与短方法名生成日志展示用的端点标识。
     */
    public static String formatEndpoint(String nodeName, String shortMethodName) {
        if (nodeName == null || nodeName.isBlank() || "-".equals(nodeName)) {
            return shortMethodName;
        }
        return nodeName + "." + shortMethodName;
    }

    /*
     功能：获取当前进程在调用链日志中的节点名称。
     */
    public static String currentNodeName() {
        return CallOrigin.currentNodeName();
    }
}
