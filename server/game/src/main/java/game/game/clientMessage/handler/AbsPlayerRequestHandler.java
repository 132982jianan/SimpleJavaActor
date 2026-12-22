package game.game.clientMessage.handler;

import com.google.protobuf.ByteString;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Message;
import com.google.protobuf.Parser;
import game.common.log.MsgLog;
import game.common.service.IService;
import game.proto.MsgId;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;

/*
 功能：Game 客户端请求入口基类。Owner 泛型决定在哪个 Actor 邮箱执行，Request 泛型同时确定解析器和协议号。
 */
public abstract class AbsPlayerRequestHandler<Owner, Request extends Message> implements IService {
    private final Class<Owner> ownerClass;
    private final Class<Request> requestClass;
    private final Parser<Request> requestParser;
    private final MsgId msgId;

    @SuppressWarnings("unchecked")
    protected AbsPlayerRequestHandler() {
        ParameterizedType superType = resolveSuperType(getClass());
        Type[] typeArguments = superType.getActualTypeArguments();
        this.ownerClass = (Class<Owner>) rawClassOf(typeArguments[0]);
        this.requestClass = (Class<Request>) rawClassOf(typeArguments[1]);
        try {
            Request defaultRequest = (Request) requestClass.getMethod("getDefaultInstance").invoke(null);
            this.requestParser = (Parser<Request>) defaultRequest.getParserForType();
            this.msgId = MsgId.valueOf("Msg" + defaultRequest.getDescriptorForType().getName());
        } catch (Exception exception) {
            throw new IllegalStateException("初始化客户端请求处理器失败: " + getClass().getName(), exception);
        }
    }

    public final Class<Owner> getOwnerClass() {
        return ownerClass;
    }

    public final Class<Request> getRequestClass() {
        return requestClass;
    }

    public final MsgId getMsgId() {
        return msgId;
    }

    public boolean allowInCrossServer() {
        return true;
    }

    public final boolean dispatchPlayerRequest(Owner owner, ByteString body, String accountId, Long playerId) {
        Request request;
        try {
            request = requestParser.parseFrom(body);
        } catch (InvalidProtocolBufferException invalidProtocolBufferException) {
            MsgLog.logClientRecvInvalid(accountId, playerId, msgId, body.size());
            return false;
        }
        MsgLog.logClientRecv(accountId, playerId, msgId, request, body.size());
        handlePlayerRequest(owner, request);
        return true;
    }

    public abstract void handlePlayerRequest(Owner owner, Request request);

    private static ParameterizedType resolveSuperType(Class<?> handlerClass) {
        Type currentType = handlerClass.getGenericSuperclass();
        while (currentType != null) {
            if (currentType instanceof ParameterizedType parameterizedType
                    && parameterizedType.getRawType() == AbsPlayerRequestHandler.class) {
                return parameterizedType;
            }
            if (currentType instanceof Class<?> currentClass) {
                currentType = currentClass.getGenericSuperclass();
            } else if (currentType instanceof ParameterizedType parameterizedType
                    && parameterizedType.getRawType() instanceof Class<?> rawClass) {
                currentType = rawClass.getGenericSuperclass();
            } else {
                break;
            }
        }
        throw new IllegalStateException("无法解析 AbsPlayerRequestHandler 泛型参数: " + handlerClass.getName());
    }

    private static Class<?> rawClassOf(Type type) {
        if (type instanceof Class<?> targetClass) {
            return targetClass;
        }
        if (type instanceof ParameterizedType parameterizedType
                && parameterizedType.getRawType() instanceof Class<?> rawClass) {
            return rawClass;
        }
        throw new IllegalArgumentException("AbsPlayerRequestHandler 泛型参数必须为具体类型: " + type);
    }
}
