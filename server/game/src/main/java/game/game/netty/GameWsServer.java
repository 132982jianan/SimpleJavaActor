package game.game.netty;

import game.common.context.NodeContext;
import game.common.modules.id.model.IdGroup;
import game.common.netty.CryptServerCodec;
import game.common.netty.WebSocketFrameCodec;
import game.game.modules.session.SessionService;
import game.proto.ClientMsg;
import io.netty.bootstrap.ServerBootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.HttpServerCodec;
import io.netty.handler.codec.http.websocketx.WebSocketServerProtocolHandler;
import io.netty.handler.codec.protobuf.ProtobufDecoder;
import io.netty.handler.codec.protobuf.ProtobufEncoder;
import io.netty.handler.codec.protobuf.ProtobufVarint32FrameDecoder;
import io.netty.handler.codec.protobuf.ProtobufVarint32LengthFieldPrepender;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Game 节点 Netty WebSocket (/ws) 接入服务器，完整装配 RSA/AES 加密编解码与 Protobuf ClientMsg 流水线。
 */
public final class GameWsServer {
    private static final Logger logger = LoggerFactory.getLogger(GameWsServer.class);

    private final int port;
    private final SessionService sessionService;
    private final IdGroup sessionIdGroup;

    private EventLoopGroup bossGroup;
    private EventLoopGroup workerGroup;
    private Channel serverChannel;

    public GameWsServer(int port, SessionService sessionService) {
        this.port = port;
        this.sessionService = sessionService;
        int nodeGroupId = NodeContext.isNodeInfoInitialized() ? NodeContext.getNodeId().id() : 1;
        this.sessionIdGroup = new IdGroup(nodeGroupId);
    }

    public void start() {
        this.bossGroup = new NioEventLoopGroup(1);
        this.workerGroup = new NioEventLoopGroup();
        try {
            ServerBootstrap bootstrap = new ServerBootstrap()
                    .group(bossGroup, workerGroup)
                    .channel(NioServerSocketChannel.class)
                    .option(ChannelOption.SO_BACKLOG, 1024)
                    .childOption(ChannelOption.TCP_NODELAY, true)
                    .childOption(ChannelOption.SO_KEEPALIVE, true)
                    .childHandler(new ChannelInitializer<SocketChannel>() {
                        @Override
                        protected void initChannel(SocketChannel socketChannel) {
                            socketChannel.pipeline()
                                    .addLast(new HttpServerCodec())
                                    .addLast(new HttpObjectAggregator(65536))
                                    .addLast(new WebSocketServerProtocolHandler("/ws", null, true, 65536))
                                    .addLast(new WebSocketFrameCodec())
                                    .addLast(new ReadTimeoutHandler(30, TimeUnit.SECONDS))
                                    .addLast(new WriteTimeoutHandler(20, TimeUnit.SECONDS))
                                    .addLast(new ProtobufVarint32FrameDecoder())
                                    .addLast(new ProtobufVarint32LengthFieldPrepender())
                                    .addLast(new CryptServerCodec())
                                    .addLast(new ProtobufDecoder(ClientMsg.getDefaultInstance()))
                                    .addLast(new ProtobufEncoder())
                                    .addLast(new GameClientHandler(sessionService, sessionIdGroup));
                        }
                    });
            this.serverChannel = bootstrap.bind(port).sync().channel();
            logger.info("Game WebSocket Server 已启动监听端口: {}/ws", port);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("启动 Game WebSocket Server 被中断", exception);
        }
    }

    public void stop() {
        try {
            if (serverChannel != null) {
                serverChannel.close().syncUninterruptibly();
                serverChannel = null;
            }
        } finally {
            if (bossGroup != null) {
                bossGroup.shutdownGracefully().syncUninterruptibly();
                bossGroup = null;
            }
            if (workerGroup != null) {
                workerGroup.shutdownGracefully().syncUninterruptibly();
                workerGroup = null;
            }
            logger.info("Game WebSocket Server 已停止（端口 {}）", port);
        }
    }
}
