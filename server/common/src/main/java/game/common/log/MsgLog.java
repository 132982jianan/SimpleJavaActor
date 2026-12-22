package game.common.log;

import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import com.google.protobuf.MessageLite;
import com.google.protobuf.MessageOrBuilder;
import game.common.proto.ClientMsgProtocol;
import game.common.proto.ProtoJson;
import game.proto.MsgId;
import io.grpc.Status;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.event.Level;

/*
 功能：统一的客户端协议收发（[RECV]/[SEND]）、HTTP 接口（[HTTP]/[HTTP-ERR]）、节点间 gRPC（[RPC-SEND]/[RPC-RECV]/[RPC-ERR]）与 Actor 流向（[ACTOR-RECV]/[ACTOR-SEND]）日志工具。
 */
public final class MsgLog {
    private static final String EMPTY_IDENTITY = "-";
    private static final int MAX_DETAIL_LOG_BYTES = 4096;

    private static final Logger clientMsgLogger = LoggerFactory.getLogger("ClientMsg");
    private static final Logger httpMsgLogger = LoggerFactory.getLogger("HttpMsg");
    private static final Logger rpcMsgLogger = LoggerFactory.getLogger("RpcMsg");
    private static final Logger actorMsgLogger = LoggerFactory.getLogger("ActorMsg");

    private MsgLog() {
    }

    public static Level resolveClientMsgLogLevel(MsgId msgId) {
        return switch (msgId) {
            case MsgHeartBeatReq, MsgHeartBeatResp, MsgNone, UNRECOGNIZED -> Level.TRACE;
            default -> Level.INFO;
        };
    }

    public static Level resolveRpcLogLevel(String shortMethodName) {
        if ("DaemonRpcService/NodeStatus".equals(shortMethodName)) {
            return Level.DEBUG;
        }
        return Level.INFO;
    }

    public static Level resolveActorLogLevel(String protoName) {
        return switch (protoName) {
            case "SessionClientMsgAsk", "GameClientMsgAsk", "PlayerClientMsgAsk", "SessionPushAsk" -> Level.TRACE;
            case "SessionConnectedAsk", "SessionDisconnectedAsk", "PlayerSaveProfileAsk" -> Level.DEBUG;
            default -> Level.INFO;
        };
    }

    public static void logClientRecv(String accountId, Long playerId, MsgId msgId, Message message) {
        logClientRecv(accountId, playerId, msgId, message, message.getSerializedSize());
    }

    public static void logClientRecv(String accountId, Long playerId, MsgId msgId, Message message, int bodySize) {
        Level logLevel = resolveClientMsgLogLevel(msgId);
        if (!clientMsgLogger.isEnabledForLevel(logLevel)) {
            return;
        }
        logAtLevel(clientMsgLogger, logLevel, formatClientMessageLine("RECV", accountId, playerId, msgId, message, bodySize));
    }

    public static void logClientRecvBytes(String accountId, Long playerId, MsgId msgId, ByteString body) {
        Level logLevel = resolveClientMsgLogLevel(msgId);
        if (!clientMsgLogger.isEnabledForLevel(logLevel)) {
            return;
        }
        int bodySize = body.size();
        Message parsedMessage = bodySize <= MAX_DETAIL_LOG_BYTES
                ? ClientMsgProtocol.parseMessage(msgId, body)
                : null;
        logAtLevel(clientMsgLogger, logLevel, formatClientMessageLine("RECV", accountId, playerId, msgId, parsedMessage, bodySize));
    }

    public static void logClientRecvInvalid(String accountId, Long playerId, MsgId msgId, int bodySize) {
        clientMsgLogger.warn(
                "[RECV][{}][{}] {} size={} (invalid_proto)",
                formatAccountTag(accountId),
                formatPlayerTag(playerId),
                msgId,
                bodySize
        );
    }

    public static void logClientSend(String accountId, Long playerId, MsgId msgId, Message message) {
        logClientSend(accountId, playerId, msgId, message, message.getSerializedSize());
    }

    public static void logClientSend(String accountId, Long playerId, MsgId msgId, Message message, int bodySize) {
        if (msgId == MsgId.MsgNone) {
            return;
        }
        Level logLevel = resolveClientMsgLogLevel(msgId);
        if (!clientMsgLogger.isEnabledForLevel(logLevel)) {
            return;
        }
        logAtLevel(clientMsgLogger, logLevel, formatClientMessageLine("SEND", accountId, playerId, msgId, message, bodySize));
    }

    public static void logClientSendBytes(String accountId, Long playerId, MsgId msgId, ByteString body) {
        if (msgId == MsgId.MsgNone) {
            return;
        }
        Level logLevel = resolveClientMsgLogLevel(msgId);
        if (!clientMsgLogger.isEnabledForLevel(logLevel)) {
            return;
        }
        int bodySize = body.size();
        Message parsedMessage = bodySize <= MAX_DETAIL_LOG_BYTES
                ? ClientMsgProtocol.parseMessage(msgId, body)
                : null;
        logAtLevel(clientMsgLogger, logLevel, formatClientMessageLine("SEND", accountId, playerId, msgId, parsedMessage, bodySize));
    }

    public static boolean isHttpInfoEnabled() {
        return httpMsgLogger.isInfoEnabled();
    }

    public static void logHttp(
            String httpMethod,
            String requestPath,
            int statusCode,
            long costMillis,
            String requestParameters,
            String responseBody
    ) {
        if (!httpMsgLogger.isInfoEnabled()) {
            return;
        }
        httpMsgLogger.info(formatHttpLine(httpMethod, requestPath, statusCode, costMillis, requestParameters, responseBody));
    }

    public static void logHttpError(
            String httpMethod,
            String requestPath,
            int statusCode,
            long costMillis,
            String requestParameters,
            Throwable exception
    ) {
        httpMsgLogger.warn(formatHttpErrorLine(httpMethod, requestPath, statusCode, costMillis, requestParameters, exception));
    }

    public static String formatHttpLine(
            String httpMethod,
            String requestPath,
            int statusCode,
            long costMillis,
            String requestParameters,
            String responseBody
    ) {
        return "[HTTP] " + httpMethod + " " + requestPath
                + " status=" + statusCode
                + " cost=" + costMillis + "ms"
                + " req=" + truncateHttpPayload(requestParameters)
                + " resp=" + truncateHttpPayload(responseBody);
    }

    public static String formatHttpErrorLine(
            String httpMethod,
            String requestPath,
            int statusCode,
            long costMillis,
            String requestParameters,
            Throwable exception
    ) {
        String errorClassName = exception.getClass().getSimpleName();
        if (errorClassName.isEmpty()) {
            errorClassName = "Throwable";
        }
        String errorMessage = exception.getMessage();
        String errorDetail = (errorMessage == null || errorMessage.isBlank())
                ? errorClassName
                : errorClassName + ": " + errorMessage;
        return "[HTTP-ERR] " + httpMethod + " " + requestPath
                + " status=" + statusCode
                + " cost=" + costMillis + "ms"
                + " req=" + truncateHttpPayload(requestParameters)
                + " err=" + errorDetail;
    }

    public static void logRpcSend(Level logLevel, String fromOrigin, String toEndpoint, Object payload, Long costMillis) {
        if (!rpcMsgLogger.isEnabledForLevel(logLevel)) {
            return;
        }
        logAtLevel(rpcMsgLogger, logLevel, formatFlowLine("RPC-SEND", fromOrigin, toEndpoint, payload, costMillis, true));
    }

    public static void logRpcRecv(Level logLevel, String fromOrigin, String toEndpoint, Object payload, Long costMillis) {
        if (!rpcMsgLogger.isEnabledForLevel(logLevel)) {
            return;
        }
        logAtLevel(rpcMsgLogger, logLevel, formatFlowLine("RPC-RECV", fromOrigin, toEndpoint, payload, costMillis, true));
    }

    public static void logRpcError(String fromOrigin, String toEndpoint, long costMillis, Status status) {
        String statusDescription = status.getDescription();
        String detailSuffix = (statusDescription == null || statusDescription.isBlank())
                ? ""
                : " desc=" + statusDescription;
        rpcMsgLogger.warn(
                "[RPC-ERR][{} -> {}] cost={}ms status={}{}",
                formatOriginTag(fromOrigin),
                formatOriginTag(toEndpoint),
                costMillis,
                status.getCode(),
                detailSuffix
        );
    }

    public static void logActorRecv(String fromOrigin, String targetActorOrigin, MessageLite ask, boolean includeBody) {
        String protoName = ask.getClass().getSimpleName();
        Level logLevel = resolveActorLogLevel(protoName);
        if (!actorMsgLogger.isEnabledForLevel(logLevel)) {
            return;
        }
        logAtLevel(actorMsgLogger, logLevel, formatFlowLine("ACTOR-RECV", fromOrigin, targetActorOrigin, ask, null, includeBody));
    }

    public static void logActorSend(
            String actorOrigin,
            String callerOrigin,
            String askName,
            MessageLite answer,
            long costMillis,
            boolean includeBody
    ) {
        Level logLevel = resolveActorLogLevel(askName);
        if (!actorMsgLogger.isEnabledForLevel(logLevel)) {
            return;
        }
        logAtLevel(actorMsgLogger, logLevel, formatFlowLine("ACTOR-SEND", actorOrigin, callerOrigin, answer, costMillis, includeBody));
    }

    public static String formatClientMessageLine(
            String directionTag,
            String accountId,
            Long playerId,
            MsgId msgId,
            MessageOrBuilder message,
            int bodySize
    ) {
        String prefix = "[" + directionTag + "][" + formatAccountTag(accountId) + "][" + formatPlayerTag(playerId)
                + "] " + msgId + " size=" + bodySize;
        if (message == null || bodySize > MAX_DETAIL_LOG_BYTES) {
            return prefix;
        }
        return prefix + " msg=" + ProtoJson.printSafe(message);
    }

    public static String formatFlowLine(
            String directionTag,
            String fromOrigin,
            String toOrigin,
            Object payload,
            Long costMillis,
            boolean includeBody
    ) {
        StringBuilder builder = new StringBuilder();
        builder.append('[')
                .append(directionTag)
                .append("][")
                .append(formatOriginTag(fromOrigin))
                .append(" -> ")
                .append(formatOriginTag(toOrigin))
                .append(']');
        if (payload != null) {
            String payloadName = payload.getClass().getSimpleName();
            if (!payloadName.isEmpty()) {
                builder.append(' ').append(payloadName);
            }
        }
        if (costMillis != null) {
            builder.append(" cost=").append(costMillis).append("ms");
        }
        appendPayloadDetail(builder, payload, includeBody);
        return builder.toString();
    }

    private static void appendPayloadDetail(StringBuilder builder, Object payload, boolean includeBody) {
        if (payload == null) {
            return;
        }
        if (payload instanceof MessageOrBuilder messageOrBuilder) {
            int payloadSize = (payload instanceof MessageLite messageLite) ? messageLite.getSerializedSize() : -1;
            if (payloadSize >= 0) {
                builder.append(" size=").append(payloadSize);
            }
            if (includeBody && payloadSize >= 0 && payloadSize <= MAX_DETAIL_LOG_BYTES) {
                builder.append(" msg=").append(ProtoJson.printSafe(messageOrBuilder));
            }
            return;
        }
        if (includeBody) {
            builder.append(" payload=").append(payload);
        }
    }

    private static void logAtLevel(Logger targetLogger, Level level, String message) {
        switch (level) {
            case TRACE -> targetLogger.trace(message);
            case DEBUG -> targetLogger.debug(message);
            case INFO -> targetLogger.info(message);
            case WARN -> targetLogger.warn(message);
            case ERROR -> targetLogger.error(message);
        }
    }

    private static String formatAccountTag(String accountId) {
        if (accountId == null || accountId.isBlank()) {
            return EMPTY_IDENTITY;
        }
        return accountId;
    }

    private static String formatPlayerTag(Long playerId) {
        if (playerId == null || playerId <= 0L) {
            return EMPTY_IDENTITY;
        }
        return String.valueOf(playerId);
    }

    private static String formatOriginTag(String origin) {
        if (origin == null || origin.isBlank()) {
            return EMPTY_IDENTITY;
        }
        return origin;
    }

    private static String truncateHttpPayload(String rawPayload) {
        if (rawPayload == null) {
            return "";
        }
        if (rawPayload.length() <= MAX_DETAIL_LOG_BYTES) {
            return rawPayload;
        }
        return rawPayload.substring(0, MAX_DETAIL_LOG_BYTES) + "...(truncated,len=" + rawPayload.length() + ")";
    }
}
