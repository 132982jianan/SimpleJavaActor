package game.common.http;

import com.sun.net.httpserver.HttpServer;
import game.common.concurrent.VirtualExecutors;
import game.common.service.SingletonFactory;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：基于 JDK 21 HttpServer 与虚拟线程执行器的轻量 HTTP 服务端封装，供 Portal 与 Insight 共用。
 */
public final class GameHttpServer {
    private static final Logger logger = LoggerFactory.getLogger(GameHttpServer.class);

    private final String host;
    private final int port;
    private final List<? extends IResourceHandler<?, ?, ?>> explicitControllers;
    private HttpServer httpServer;

    public GameHttpServer(int port) {
        this("0.0.0.0", port, null);
    }

    public GameHttpServer(String host, int port, List<? extends IResourceHandler<?, ?, ?>> controllers) {
        this.host = host;
        this.port = port;
        this.explicitControllers = controllers;
    }

    @SuppressWarnings("rawtypes")
    public void start() {
        List<? extends IResourceHandler<?, ?, ?>> controllers;
        if (explicitControllers != null) {
            controllers = explicitControllers;
        } else {
            List<IResourceHandler> discovered = SingletonFactory.getInstancesOfType(IResourceHandler.class);
            @SuppressWarnings("unchecked")
            List<IResourceHandler<?, ?, ?>> typed = (List<IResourceHandler<?, ?, ?>>) (List<?>) discovered;
            controllers = typed;
        }

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(host, port), 0);
            server.setExecutor(VirtualExecutors.taskExecutor());
            HttpHandlerRegistry.install(server, controllers);
            server.start();
            this.httpServer = server;
            logger.info("HTTP Server 已启动监听: {}:{}, controllers={}", host, getResolvedPort(), controllers.size());
        } catch (IOException ioException) {
            throw new IllegalStateException("启动 HTTP Server 失败: " + host + ":" + port, ioException);
        }
    }

    public int getResolvedPort() {
        if (httpServer == null) {
            return port;
        }
        return httpServer.getAddress().getPort();
    }

    public void stop() {
        HttpServer current = this.httpServer;
        if (current != null) {
            this.httpServer = null;
            current.stop(1);
            logger.info("HTTP Server 已停止: {}:{}", host, port);
        }
    }
}
