package game.common.proto;

import com.google.protobuf.ByteString;
import com.google.protobuf.Descriptors;
import com.google.protobuf.DynamicMessage;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.Parser;
import game.proto.ClientMsg;
import game.proto.ErrorCode;
import game.proto.MsgId;
import java.lang.reflect.Method;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/*
 功能：客户端消息类型、协议号和非法请求回包的公共约定。
 */
public final class ClientMsgProtocol {
    private static final Map<String, MsgId> fullName2OutboundMsgIdMap = buildOutboundMsgIdMap();
    private static volatile Map<MsgId, Parser<? extends Message>> msgId2MessageParserMap;
    private static volatile Map<String, Descriptors.Descriptor> respName2DescriptorMap;

    private ClientMsgProtocol() {
    }

    private static Map<String, MsgId> buildOutboundMsgIdMap() {
        String protoPackage = MsgId.getDescriptor().getFile().getPackage();
        Map<String, MsgId> map = new HashMap<>();
        for (MsgId msgId : MsgId.values()) {
            if (msgId == MsgId.UNRECOGNIZED) {
                continue;
            }
            String name = msgId.name();
            if (name.endsWith("Resp") || name.endsWith("Push")) {
                String messageSimpleName = stripMsgPrefix(name);
                map.put(protoPackage + "." + messageSimpleName, msgId);
            }
        }
        return Collections.unmodifiableMap(map);
    }

    private static Map<MsgId, Parser<? extends Message>> getParserMap() {
        Map<MsgId, Parser<? extends Message>> existing = msgId2MessageParserMap;
        if (existing != null) {
            return existing;
        }
        String packageName = MsgId.class.getPackageName();
        Map<MsgId, Parser<? extends Message>> map = new HashMap<>();
        for (MsgId msgId : MsgId.values()) {
            if (msgId == MsgId.MsgNone || msgId == MsgId.UNRECOGNIZED) {
                continue;
            }
            String className = packageName + "." + stripMsgPrefix(msgId.name());
            try {
                Class<?> messageClass = Class.forName(className);
                Method getDefaultInstance = messageClass.getMethod("getDefaultInstance");
                Message defaultInstance = (Message) getDefaultInstance.invoke(null);
                map.put(msgId, defaultInstance.getParserForType());
            } catch (Exception ex) {
                throw new IllegalStateException("初始化客户端消息解析器失败: " + msgId + " -> " + className, ex);
            }
        }
        Map<MsgId, Parser<? extends Message>> unmodifiable = Collections.unmodifiableMap(map);
        msgId2MessageParserMap = unmodifiable;
        return unmodifiable;
    }

    private static Map<String, Descriptors.Descriptor> getRespDescriptorMap() {
        Map<String, Descriptors.Descriptor> existing = respName2DescriptorMap;
        if (existing != null) {
            return existing;
        }
        String packageName = MsgId.class.getPackageName();
        Map<String, Descriptors.Descriptor> map = new HashMap<>();
        for (MsgId msgId : fullName2OutboundMsgIdMap.values()) {
            if (!msgId.name().endsWith("Resp")) {
                continue;
            }
            String className = packageName + "." + stripMsgPrefix(msgId.name());
            try {
                Class<?> messageClass = Class.forName(className);
                Descriptors.Descriptor descriptor = (Descriptors.Descriptor) messageClass
                        .getMethod("getDescriptor")
                        .invoke(null);
                if (fullName2OutboundMsgIdMap.get(descriptor.getFullName()) != msgId) {
                    throw new IllegalStateException("消息号 " + msgId.name() + " 与响应类型 " + descriptor.getFullName() + " 不一致");
                }
                map.put(descriptor.getName(), descriptor);
            } catch (RuntimeException ex) {
                throw ex;
            } catch (Exception ex) {
                throw new IllegalStateException("初始化响应描述符失败: " + msgId + " -> " + className, ex);
            }
        }
        Map<String, Descriptors.Descriptor> unmodifiable = Collections.unmodifiableMap(map);
        respName2DescriptorMap = unmodifiable;
        return unmodifiable;
    }

    public static boolean isRequest(MsgId msgId) {
        return msgId != null && msgId != MsgId.UNRECOGNIZED && msgId.getNumber() % 2 == 1;
    }

    public static Message parseMessage(MsgId msgId, ByteString body) {
        Parser<? extends Message> parser = getParserMap().get(msgId);
        if (parser == null) {
            return null;
        }
        try {
            return parser.parseFrom(body);
        } catch (InvalidProtocolBufferException ex) {
            return null;
        }
    }

    public static MsgId resolveOutboundMsgId(Message message) {
        MsgId msgId = fullName2OutboundMsgIdMap.get(message.getDescriptorForType().getFullName());
        if (msgId == null) {
            throw new IllegalArgumentException("未注册的客户端下行消息 " + message.getDescriptorForType().getFullName());
        }
        return msgId;
    }

    public static ClientMsg buildInvalidRequestReply(MsgId requestMsgId) {
        return buildInvalidRequestReply(requestMsgId, null);
    }

    public static ClientMsg buildInvalidRequestReply(MsgId requestMsgId, Long remainBeans) {
        String rawName = stripMsgPrefix(requestMsgId.name());
        String respName = rawName.substring(0, rawName.length() - "Req".length()) + "Resp";
        Descriptors.Descriptor descriptor = getRespDescriptorMap().get(respName);
        if (descriptor == null) {
            throw new IllegalArgumentException("未找到对应的响应消息类型: " + requestMsgId);
        }
        DynamicMessage.Builder responseBuilder = DynamicMessage.newBuilder(descriptor);
        Descriptors.FieldDescriptor codeField = descriptor.findFieldByName("code");
        if (codeField != null) {
            responseBuilder.setField(codeField, ErrorCode.ErrInvalidParam.getValueDescriptor());
        }
        if (remainBeans != null) {
            Descriptors.FieldDescriptor remainBeansField = descriptor.findFieldByName("remainBeans");
            if (remainBeansField != null) {
                responseBuilder.setField(remainBeansField, remainBeans);
            }
        }
        return ProtoHelper.wrap(responseBuilder.build());
    }

    private static String stripMsgPrefix(String name) {
        if (name.startsWith("Msg")) {
            return name.substring(3);
        }
        return name;
    }
}
