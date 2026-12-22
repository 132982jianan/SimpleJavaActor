package game.routing;

import game.common.proto.ClientMsgProtocol;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.common.service.registry.ServiceRegistry;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.clientMessage.registry.PlayerRequestRegistry;
import game.game.modules.account.actor.AccountActor;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.session.actor.SessionActor;
import game.proto.ClientMsg;
import game.proto.ErrorCode;
import game.proto.MapUseSkillResp;
import game.proto.MsgId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

/*
 功能：客户端上行协议全覆盖路由校验——确保每个奇数 Req 协议在 Game 有且仅有一个强类型 Handler，并校验非法请求统一回包。
 */
class ClientMsgRoutingTest {
    @Test
    void everyClientRequestHasExactlyOneEntryInGame() {
        List<IService> components = ServiceRegistry.scan("game.common", "game.game");
        SingletonFactory.registerAndInit(components);
        try {
            List<AbsPlayerRequestHandler<?, ?>> handlers = new ArrayList<>();
            for (IService component : components) {
                if (component instanceof AbsPlayerRequestHandler<?, ?> handler) {
                    handlers.add(handler);
                }
            }
            List<MsgId> requests = Arrays.stream(MsgId.values())
                    .filter(ClientMsgProtocol::isRequest)
                    .toList();

            Set<MsgId> handlerMsgIds = handlers.stream()
                    .map(AbsPlayerRequestHandler::getMsgId)
                    .collect(Collectors.toSet());
            assertEquals(Set.copyOf(requests), handlerMsgIds);
            assertEquals(requests.size(), handlers.size());

            PlayerRequestRegistry registry = PlayerRequestRegistry.getIns();
            for (MsgId id : requests) {
                if (id == MsgId.MsgHeartBeatReq
                        || id == MsgId.MsgAccountLoginReq
                        || id == MsgId.MsgTransferLoginReq) {
                    assertNotNull(registry.find(id, SessionActor.class), "缺少 SessionActor Handler: " + id);
                } else if (id == MsgId.MsgRoleCreateReq
                        || id == MsgId.MsgRoleDeleteReq
                        || id == MsgId.MsgRoleRandomNameReq
                        || id == MsgId.MsgPlayerLoginReq) {
                    assertNotNull(registry.find(id, AccountActor.class), "缺少 AccountActor Handler: " + id);
                } else {
                    assertNotNull(registry.find(id, PlayerActor.class), "缺少 PlayerActor Handler: " + id);
                }
            }
            assertNull(registry.find(MsgId.MsgPlayerLoginReq, PlayerActor.class));
        } finally {
            SingletonFactory.clear();
        }
    }

    @Test
    void invalidRequestKeepsResponseTypeAndErrorCode() throws Exception {
        ClientMsg reply = ClientMsgProtocol.buildInvalidRequestReply(MsgId.MsgMapUseSkillReq);
        assertEquals(MsgId.MsgMapUseSkillResp, reply.getMsgId());
        MapUseSkillResp resp = MapUseSkillResp.parseFrom(reply.getBody());
        assertEquals(ErrorCode.ErrInvalidParam, resp.getCode());
    }
}
