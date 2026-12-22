package game.robot.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.protobuf.MessageLite;
import game.common.concurrent.VirtualExecutors;
import game.common.netty.WebSocketFrameCodec;
import game.proto.ClientMsg;
import game.proto.HeartBeatReq;
import game.proto.MsgId;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.EventLoopGroup;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.http.DefaultHttpHeaders;
import io.netty.handler.codec.http.HttpClientCodec;
import io.netty.handler.codec.http.HttpObjectAggregator;
import io.netty.handler.codec.http.websocketx.WebSocketClientHandshaker;
import io.netty.handler.codec.http.websocketx.WebSocketClientHandshakerFactory;
import io.netty.handler.codec.http.websocketx.WebSocketClientProtocolHandler;
import io.netty.handler.codec.http.websocketx.WebSocketVersion;
import io.netty.handler.codec.protobuf.ProtobufDecoder;
import io.netty.handler.codec.protobuf.ProtobufEncoder;
import io.netty.handler.codec.protobuf.ProtobufVarint32FrameDecoder;
import io.netty.handler.codec.protobuf.ProtobufVarint32LengthFieldPrepender;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/*
 功能：压测机器人加密 WebSocket 长连接客户端，封装 Portal 选服、RSA/AES 握手、Proto 收发与虚拟线程 10 秒心跳保活。
 */
public final class RobotWsClient {
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private static final ObjectMapper JSON_MAPPER = new ObjectMapper();

    private final EventLoopGroup eventLoopGroup;
    private final Consumer<ClientMsg> onMessage;
    private final Consumer<Throwable> onDisconnect;
    private volatile Channel channel;
    private volatile ScheduledFuture<?> heartbeatFuture;

    public RobotWsClient(
            EventLoopGroup eventLoopGroup,
            Consumer<ClientMsg> onMessage,
            Consumer<Throwable> onDisconnect
    ) {
        this.eventLoopGroup = eventLoopGroup;
        this.onMessage = onMessage;
        this.onDisconnect = onDisconnect;
    }

    /*
     功能：向 Portal HTTP GET /servers 拉取全部在线区服（1服~5服）的 WebSocket 接入地址列表。
     */
    public static java.util.List<PortalServerItem> fetchOnlineServers(String portalBaseUrl) throws Exception {
        String baseUrl = portalBaseUrl.trim();
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/servers"))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        HttpResponse<String> httpResponse = HTTP_CLIENT.send(httpRequest, HttpResponse.BodyHandlers.ofString());
        if (httpResponse.statusCode() < 200 || httpResponse.statusCode() >= 300) {
            throw new IllegalStateException("请求 Portal /servers 失败: HTTP " + httpResponse.statusCode());
        }
        PortalServerListReply portalServerListReply =
                JSON_MAPPER.readValue(httpResponse.body(), PortalServerListReply.class);
        if (portalServerListReply.servers() == null || portalServerListReply.servers().isEmpty()) {
            throw new IllegalStateException("Portal /servers 返回为空");
        }
        return portalServerListReply.servers().stream()
                .filter(serverItem -> serverItem.online()
                        && serverItem.ip() != null
                        && !serverItem.ip().isBlank()
                        && serverItem.wsPort() > 0)
                .toList();
    }

    /*
     功能：按区服项拼装加密 WebSocket 接入地址。
     */
    public static String toWsUrl(PortalServerItem portalServerItem) {
        String host = (portalServerItem.ip().contains(":") && !portalServerItem.ip().startsWith("["))
                ? "[" + portalServerItem.ip() + "]"
                : portalServerItem.ip();
        return "ws://" + host + ":" + portalServerItem.wsPort() + "/ws";
    }

    /*
     功能：向 Portal HTTP GET /game 拉取可用 Game 节点的 WebSocket 接入地址。
     */
    public static String fetchGameWsUrl(String portalBaseUrl) throws Exception {
        String baseUrl = portalBaseUrl.trim();
        while (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/game"))
                .timeout(Duration.ofSeconds(5))
                .GET()
                .build();
        HttpResponse<String> httpResponse = HTTP_CLIENT.send(httpRequest, HttpResponse.BodyHandlers.ofString());
        if (httpResponse.statusCode() < 200 || httpResponse.statusCode() >= 300) {
            throw new IllegalStateException("请求 Portal 失败: HTTP " + httpResponse.statusCode());
        }
        PortalAddressReply portalAddressReply = JSON_MAPPER.readValue(httpResponse.body(), PortalAddressReply.class);
        if (portalAddressReply.ip() == null || portalAddressReply.ip().isBlank() || portalAddressReply.port() <= 0) {
            throw new IllegalStateException("Portal 未返回可用 Game 节点: " + httpResponse.body());
        }
        String host = (portalAddressReply.ip().contains(":") && !portalAddressReply.ip().startsWith("["))
                ? "[" + portalAddressReply.ip() + "]"
                : portalAddressReply.ip();
        return "ws://" + host + ":" + portalAddressReply.port() + "/ws";
    }

    /*
     功能：连接指定 WebSocket 地址并在虚拟线程上同步等待 RSA/AES 密钥交换完成。
     */
    public void connect(String wsUrl, long timeoutMillis) throws Exception {
        URI uri = URI.create(wsUrl);
        int port;
        if (uri.getPort() > 0) {
            port = uri.getPort();
        } else if ("wss".equalsIgnoreCase(uri.getScheme())) {
            port = 443;
        } else {
            port = 80;
        }
        CompletableFuture<Void> handshakeFuture = new CompletableFuture<>();
        WebSocketClientHandshaker handshaker = WebSocketClientHandshakerFactory.newHandshaker(
                uri,
                WebSocketVersion.V13,
                null,
                true,
                new DefaultHttpHeaders(),
                2 * 1024 * 1024
        );

        Bootstrap bootstrap = new Bootstrap()
                .group(eventLoopGroup)
                .channel(NioSocketChannel.class)
                .handler(new ChannelInitializer<SocketChannel>() {
                    @Override
                    protected void initChannel(SocketChannel socketChannel) {
                        ChannelPipeline channelPipeline = socketChannel.pipeline();
                        channelPipeline.addLast(new HttpClientCodec());
                        channelPipeline.addLast(new HttpObjectAggregator(65536));
                        channelPipeline.addLast(new WebSocketClientProtocolHandler(handshaker));
                        channelPipeline.addLast(new WebSocketFrameCodec());
                        channelPipeline.addLast(new ProtobufVarint32FrameDecoder());
                        channelPipeline.addLast(new ProtobufVarint32LengthFieldPrepender());
                        channelPipeline.addLast(new CryptClientCodec(handshakeFuture));
                        channelPipeline.addLast(new ProtobufDecoder(ClientMsg.getDefaultInstance()));
                        channelPipeline.addLast(new ProtobufEncoder());
                        channelPipeline.addLast(new SimpleChannelInboundHandler<ClientMsg>() {
                            @Override
                            protected void channelRead0(ChannelHandlerContext channelHandlerContext, ClientMsg clientMsg) {
                                onMessage.accept(clientMsg);
                            }

                            @Override
                            public void channelInactive(ChannelHandlerContext channelHandlerContext) throws Exception {
                                onDisconnect.accept(null);
                                super.channelInactive(channelHandlerContext);
                            }

                            @Override
                            public void exceptionCaught(ChannelHandlerContext channelHandlerContext, Throwable cause) {
                                if (!handshakeFuture.isDone()) {
                                    handshakeFuture.completeExceptionally(cause);
                                }
                                onDisconnect.accept(cause);
                                channelHandlerContext.close();
                            }
                        });
                    }
                });

        CompletableFuture<Channel> connectedFuture = new CompletableFuture<>();
        ChannelFuture connectFuture = bootstrap.connect(uri.getHost(), port);
        connectFuture.addListener((ChannelFuture channelFuture) -> {
            if (channelFuture.isSuccess()) {
                connectedFuture.complete(channelFuture.channel());
            } else {
                Throwable cause = channelFuture.cause() != null
                        ? channelFuture.cause()
                        : new IllegalStateException("连接失败: " + wsUrl);
                connectedFuture.completeExceptionally(cause);
            }
        });

        Channel connectedChannel = connectedFuture.get(timeoutMillis, TimeUnit.MILLISECONDS);
        this.channel = connectedChannel;
        handshakeFuture.get(timeoutMillis, TimeUnit.MILLISECONDS);
        startHeartbeat();
    }

    /*
     功能：封装并发送加密后的 ClientMsg 业务请求。
     */
    public void sendProto(MsgId msgId, MessageLite body) {
        Channel currentChannel = this.channel;
        if (currentChannel == null || !currentChannel.isActive()) {
            return;
        }
        ClientMsg clientMsg = ClientMsg.newBuilder()
                .setMsgId(msgId)
                .setBody(body.toByteString())
                .build();
        currentChannel.writeAndFlush(clientMsg);
    }

    /*
     功能：返回底层连接是否活跃。
     */
    public boolean isConnected() {
        Channel currentChannel = this.channel;
        return currentChannel != null && currentChannel.isActive();
    }

    /*
     功能：停止虚拟线程心跳并关闭底层 Netty 通道。
     */
    public void close() {
        ScheduledFuture<?> currentHeartbeatFuture = this.heartbeatFuture;
        this.heartbeatFuture = null;
        if (currentHeartbeatFuture != null) {
            currentHeartbeatFuture.cancel(false);
        }
        Channel currentChannel = this.channel;
        this.channel = null;
        if (currentChannel != null && currentChannel.isOpen()) {
            currentChannel.close();
        }
    }

    private void startHeartbeat() {
        ScheduledFuture<?> previousHeartbeatFuture = this.heartbeatFuture;
        if (previousHeartbeatFuture != null) {
            previousHeartbeatFuture.cancel(false);
        }
        this.heartbeatFuture = VirtualExecutors.scheduleAtFixedRate(() -> {
            if (!isConnected()) {
                return;
            }
            sendProto(
                    MsgId.MsgHeartBeatReq,
                    HeartBeatReq.newBuilder().setClientTime(System.currentTimeMillis()).build()
            );
        }, 10_000L, 10_000L, TimeUnit.MILLISECONDS);
    }
}
