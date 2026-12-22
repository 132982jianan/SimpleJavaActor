package game.game.netty;

import game.common.log.CallOrigin;
import game.common.modules.id.model.IdGroup;
import game.game.modules.session.SessionService;
import game.game.modules.session.actor.SessionActorState;
import game.proto.ClientMsg;
import game.rpc.proto.SessionClientMsgAsk;
import game.rpc.proto.SessionConnectedAsk;
import game.rpc.proto.SessionDisconnectedAsk;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.handler.timeout.ReadTimeoutException;
import io.netty.handler.timeout.WriteTimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Netty 业务入站处理器，经构造函数注入 SessionService 与进程内会话发号器，将连接事件与业务包投递至 SessionActor。
 */
public final class GameClientHandler extends SimpleChannelInboundHandler<ClientMsg> {
    private static final Logger logger = LoggerFactory.getLogger(GameClientHandler.class);

    private final SessionService sessionService;
    private final IdGroup sessionIdGroup;
    private long sessionId;

    public GameClientHandler(SessionService sessionService, IdGroup sessionIdGroup) {
        this.sessionService = sessionService;
        this.sessionIdGroup = sessionIdGroup;
    }

    @Override
    public void channelActive(ChannelHandlerContext channelHandlerContext) {
        this.sessionId = sessionIdGroup.genId();
        CallOrigin.runWithComponentOrigin("GameClientHandler.channelActive", () ->
                sessionService.postSessionActorConnected(
                        sessionId,
                        SessionConnectedAsk.getDefaultInstance(),
                        new SessionActorState(channelHandlerContext.channel())
                )
        );
    }

    @Override
    protected void channelRead0(ChannelHandlerContext channelHandlerContext, ClientMsg clientMsg) {
        if (sessionId <= 0L) {
            return;
        }
        CallOrigin.runWithComponentOrigin("GameClientHandler.channelRead0", () ->
                sessionService.postSessionActorClientMsg(
                        sessionId,
                        SessionClientMsgAsk.newBuilder()
                                .setMsgId(clientMsg.getMsgId())
                                .setBody(clientMsg.getBody())
                                .build()
                )
        );
    }

    @Override
    public void channelInactive(ChannelHandlerContext channelHandlerContext) {
        if (sessionId <= 0L) {
            return;
        }
        long closingSessionId = this.sessionId;
        this.sessionId = 0L;
        CallOrigin.runWithComponentOrigin("GameClientHandler.channelInactive", () ->
                sessionService.postSessionActorDisconnected(
                        closingSessionId,
                        SessionDisconnectedAsk.newBuilder().setReason("WebSocket 连接断开").build()
                )
        );
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext channelHandlerContext, Throwable cause) {
        if (cause instanceof ReadTimeoutException || cause instanceof WriteTimeoutException) {
            logger.debug("客户端连接读写超时，关闭连接: sessionId={}, reason={}",
                    sessionId, cause.getClass().getSimpleName());
        } else {
            logger.warn("客户端连接通道异常，关闭连接: sessionId={}", sessionId, cause);
        }
        channelHandlerContext.close();
    }
}
