package game.common.proto;

import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import game.proto.ClientMsg;
import game.proto.MsgId;

/*
 功能：ClientMsg 顶层业务包体快速封装工具。
 */
public final class ProtoHelper {
    private ProtoHelper() {
    }

    public static ClientMsg wrap(MsgId msgId, ByteString body) {
        return ClientMsg.newBuilder()
                .setMsgId(msgId)
                .setBody(body)
                .build();
    }

    public static ClientMsg wrap(Message message) {
        MsgId msgId = ClientMsgProtocol.resolveOutboundMsgId(message);
        return wrap(msgId, message.toByteString());
    }
}
