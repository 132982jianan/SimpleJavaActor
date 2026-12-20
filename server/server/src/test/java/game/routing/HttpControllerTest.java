package game.routing;

import game.common.http.GameHttpServer;
import game.common.http.HttpCallContext;
import game.common.http.HttpEmpty;
import game.common.http.HttpEndpoint;
import game.common.http.HttpHandlerRegistry;
import game.common.http.HttpPath;
import game.common.http.HttpVerb;
import game.common.http.IResourceHandler;
import game.portal.modules.game.model.GameAddressResponse;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.LoggerConfig;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：HTTP 控制器集成测试——验证 Portal 扁平 JSON 序列化、重复路由启动 fail-fast、CORS 预检及结构化日志。
 */
class HttpControllerTest {
    @Test
    void portalReturnsFlatAddressAndOmitsNullFieldsWhileUnavailable() throws Exception {
        GameAddressResponse address = new GameAddressResponse("127.0.0.1", 20100);
        assertEquals("{\"ip\":\"127.0.0.1\",\"port\":20100}", HttpHandlerRegistry.HTTP_JSON.writeValueAsString(address));
        assertEquals("{}", HttpHandlerRegistry.HTTP_JSON.writeValueAsString(GameAddressResponse.empty()));
    }

    @HttpPath("/echo/{id}")
    public record Path(int id) {
    }

    public record Value(int value) {
    }

    @HttpEndpoint(HttpVerb.POST)
    public static final class EchoController implements IResourceHandler<Path, Value, List<Value>> {
        @Override
        public List<Value> handlerCall(HttpCallContext ctx, Path path, Value req) {
            return List.of(new Value(path.id() + req.value()));
        }
    }

    @HttpPath("/portal-mock")
    public record PortalMockPath() {
    }

    @HttpEndpoint(HttpVerb.GET)
    public static final class PortalMockController implements IResourceHandler<PortalMockPath, HttpEmpty, GameAddressResponse> {
        @Override
        public GameAddressResponse handlerCall(HttpCallContext ctx, PortalMockPath path, HttpEmpty req) {
            return new GameAddressResponse("127.0.0.1", 20100);
        }
    }

    @HttpPath("/fail-mock")
    public record FailMockPath() {
    }

    @HttpEndpoint(HttpVerb.GET)
    public static final class FailMockController implements IResourceHandler<FailMockPath, HttpEmpty, GameAddressResponse> {
        @Override
        public GameAddressResponse handlerCall(HttpCallContext ctx, FailMockPath path, HttpEmpty req) {
            throw new IllegalStateException("mock failure");
        }
    }

    @Test
    void registryDecodesPathAndJsonBodyRejectsDuplicatesAndLogsStructuredHttp() throws Exception {
        EchoController echo = new EchoController();
        GameHttpServer duplicateServer = new GameHttpServer("127.0.0.1", 0, List.of(echo, echo));
        assertThrows(IllegalArgumentException.class, duplicateServer::start);

        List<String> capturedHttpMessages = new CopyOnWriteArrayList<>();
        LoggerContext loggerContext = (LoggerContext) LogManager.getContext(false);
        LoggerConfig rootLoggerConfig = loggerContext.getConfiguration().getRootLogger();
        AbstractAppender testAppender = new AbstractAppender(
                "HttpLogTestAppender",
                null,
                null,
                true,
                Property.EMPTY_ARRAY
        ) {
            @Override
            public void append(LogEvent event) {
                if ("HttpMsg".equals(event.getLoggerName())) {
                    capturedHttpMessages.add(event.getMessage().getFormattedMessage());
                }
            }
        };
        testAppender.start();
        rootLoggerConfig.addAppender(testAppender, Level.INFO, null);
        loggerContext.updateLoggers();

        GameHttpServer server = new GameHttpServer(
                "127.0.0.1",
                0,
                List.of(echo, new PortalMockController(), new FailMockController())
        );
        server.start();
        try {
            int port = server.getResolvedPort();
            HttpClient client = HttpClient.newHttpClient();

            URI echoTarget = URI.create("http://127.0.0.1:" + port + "/echo/3");
            HttpRequest postRequest = HttpRequest.newBuilder(echoTarget)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"value\":4}"))
                    .build();
            HttpResponse<String> postResult = client.send(postRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, postResult.statusCode());
            assertEquals("[{\"value\":7}]", postResult.body());

            HttpRequest optionsRequest = HttpRequest.newBuilder(echoTarget)
                    .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<Void> preflight = client.send(optionsRequest, HttpResponse.BodyHandlers.discarding());
            assertEquals(204, preflight.statusCode());
            assertEquals(
                    "POST, OPTIONS",
                    preflight.headers().firstValue("Access-Control-Allow-Methods").orElse("")
            );

            HttpRequest portalRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/portal-mock?client=web"))
                    .GET()
                    .build();
            HttpResponse<String> portalResult = client.send(portalRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, portalResult.statusCode());
            assertEquals("{\"ip\":\"127.0.0.1\",\"port\":20100}", portalResult.body());

            HttpRequest failRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/fail-mock"))
                    .GET()
                    .build();
            HttpResponse<String> failResult = client.send(failRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(500, failResult.statusCode());

            long deadline = System.nanoTime() + 2_000_000_000L;
            while (capturedHttpMessages.size() < 3 && System.nanoTime() < deadline) {
                Thread.sleep(10L);
            }
            assertEquals(3, capturedHttpMessages.size());

            String postLog = capturedHttpMessages.stream()
                    .filter(msg -> msg.startsWith("[HTTP] POST /echo/3 status=200 cost="))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("缺少 POST /echo/3 日志: " + capturedHttpMessages));
            assertTrue(postLog.contains("req={\"path\":{\"id\":3},\"body\":{\"value\":4}}"));
            assertTrue(postLog.contains("resp=[{\"value\":7}]"));

            String portalLog = capturedHttpMessages.stream()
                    .filter(msg -> msg.startsWith("[HTTP] GET /portal-mock status=200 cost="))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("缺少 GET /portal-mock 日志: " + capturedHttpMessages));
            assertTrue(portalLog.contains("req={\"query\":{\"client\":\"web\"}}"));
            assertTrue(portalLog.contains("resp={\"ip\":\"127.0.0.1\",\"port\":20100}"));

            String failLog = capturedHttpMessages.stream()
                    .filter(msg -> msg.startsWith("[HTTP-ERR] GET /fail-mock status=500 cost="))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("缺少 GET /fail-mock 日志: " + capturedHttpMessages));
            assertTrue(failLog.contains("req={}"));
            assertTrue(failLog.contains("err=IllegalStateException: mock failure"));
        } finally {
            server.stop();
            rootLoggerConfig.removeAppender(testAppender.getName());
            testAppender.stop();
            loggerContext.updateLoggers();
        }
    }
}
