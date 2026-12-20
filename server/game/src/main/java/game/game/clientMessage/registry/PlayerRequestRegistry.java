package game.game.clientMessage.registry;

import game.common.proto.ClientMsgProtocol;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.proto.MsgId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/*
 功能：同一个客户端协议在整个 Game 只允许一个入口，启动期强校验重复注册或缺失入口，登录阶段由 Handler 的 Owner 泛型确定。
 */
public final class PlayerRequestRegistry implements IService {
    private volatile Map<MsgId, AbsPlayerRequestHandler<?, ?>> msgId2PlayerRequestHandlerMap = Map.of();

    public static PlayerRequestRegistry getIns() {
        return SingletonFactory.getInst(PlayerRequestRegistry.class);
    }

    @Override
    @SuppressWarnings("rawtypes")
    public void onInit() {
        Map<MsgId, AbsPlayerRequestHandler<?, ?>> registeredMsgId2HandlerMap = new EnumMap<>(MsgId.class);
        List<AbsPlayerRequestHandler> handlers = SingletonFactory.getInstancesOfType(AbsPlayerRequestHandler.class);
        for (AbsPlayerRequestHandler<?, ?> handler : handlers) {
            AbsPlayerRequestHandler<?, ?> previous = registeredMsgId2HandlerMap.put(handler.getMsgId(), handler);
            if (previous != null) {
                throw new IllegalArgumentException(
                        "重复的玩家协议 " + handler.getMsgId() + "，"
                                + previous.getClass().getName() + " 与 " + handler.getClass().getName()
                );
            }
        }
        List<MsgId> missingRequestMsgIds = new ArrayList<>();
        for (MsgId msgId : MsgId.values()) {
            if (ClientMsgProtocol.isRequest(msgId) && !registeredMsgId2HandlerMap.containsKey(msgId)) {
                missingRequestMsgIds.add(msgId);
            }
        }
        if (!missingRequestMsgIds.isEmpty()) {
            throw new IllegalArgumentException("以下客户端请求缺少 Game Handler：" + missingRequestMsgIds);
        }
        this.msgId2PlayerRequestHandlerMap = Collections.unmodifiableMap(registeredMsgId2HandlerMap);
    }

    @SuppressWarnings("unchecked")
    public <Owner> AbsPlayerRequestHandler<Owner, ?> find(MsgId msgId, Class<Owner> ownerClass) {
        AbsPlayerRequestHandler<?, ?> handler = msgId2PlayerRequestHandlerMap.get(msgId);
        if (handler != null && handler.getOwnerClass() == ownerClass) {
            return (AbsPlayerRequestHandler<Owner, ?>) handler;
        }
        return null;
    }
}
