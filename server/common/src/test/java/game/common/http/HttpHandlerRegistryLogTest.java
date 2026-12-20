package game.common.http;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：验证类型化 HTTP 框架（GameHttpServer + HttpHandlerRegistry）的路径解析、JSON 编解码、CORS 预检与 [HTTP]/[HTTP-ERR] 日志记录。
 */
class HttpHandlerRegistryLogTest {
    @HttpPath("/echo/{id}")
    public record EchoPath(int id) {
    }

    public record EchoBody(int value) {
    }

    @HttpEndpoint(HttpVerb.POST)
    public static final class EchoController implements IResourceHandler<EchoPath, EchoBody, List<EchoBody>> {
        @Override
        public List<EchoBody> handlerCall(HttpCallContext ctx, EchoPath path, EchoBody req) {
            return List.of(new EchoBody(path.id() + req.value()));
        }
    }

    @HttpPath("/game-mock")
    public record GameMockPath() {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record GameMockResponse(String ip, Integer port) {
    }

    @HttpEndpoint(HttpVerb.GET)
    public static final class GameMockController implements IResourceHandler<GameMockPath, HttpEmpty, GameMockResponse> {
        @Override
        public GameMockResponse handlerCall(HttpCallContext ctx, GameMockPath path, HttpEmpty req) {
            return new GameMockResponse("127.0.0.1", 20100);
        }
    }

    @HttpPath("/fail-mock")
    public record FailMockPath() {
    }

    @HttpEndpoint(HttpVerb.GET)
    public static final class FailMockController implements IResourceHandler<FailMockPath, HttpEmpty, GameMockResponse> {
        @Override
        public GameMockResponse handlerCall(HttpCallContext ctx, FailMockPath path, HttpEmpty req) {
            throw new IllegalStateException("mock failure");
        }
    }

    @Test
    void httpHandlerRegistryLogsGroupedRouteParamsResponseCostAndErrors() throws Exception {
        List<String> capturedHttpMessages = new CopyOnWriteArrayList<>();
        LoggerContext loggerContext = (LoggerContext) LogManager.getContext(false);
        LoggerConfig rootLoggerConfig = loggerContext.getConfiguration().getRootLogger();
        AbstractAppender testAppender = new AbstractAppender(
                "CommonHttpLogTestAppender",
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
                List.of(new EchoController(), new GameMockController(), new FailMockController())
        );
        server.start();
        try {
            int port = server.getResolvedPort();
            HttpClient httpClient = HttpClient.newHttpClient();

            HttpRequest postRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/echo/3"))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"value\":4}"))
                    .build();
            HttpResponse<String> postResponse = httpClient.send(postRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, postResponse.statusCode());
            assertEquals("[{\"value\":7}]", postResponse.body());

            HttpRequest optionsRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/echo/3"))
                    .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                    .build();
            HttpResponse<Void> preflightResponse = httpClient.send(optionsRequest, HttpResponse.BodyHandlers.discarding());
            assertEquals(204, preflightResponse.statusCode());

            HttpRequest getRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/game-mock?client=web"))
                    .GET()
                    .build();
            HttpResponse<String> getResponse = httpClient.send(getRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(200, getResponse.statusCode());
            assertEquals("{\"ip\":\"127.0.0.1\",\"port\":20100}", getResponse.body());

            HttpRequest failRequest = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/fail-mock"))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> failResponse = httpClient.send(failRequest, HttpResponse.BodyHandlers.ofString());
            assertEquals(500, failResponse.statusCode());

            long deadline = System.nanoTime() + Duration.ofSeconds(2).toNanos();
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

            String getLog = capturedHttpMessages.stream()
                    .filter(msg -> msg.startsWith("[HTTP] GET /game-mock status=200 cost="))
                    .findFirst()
                    .orElseThrow(() -> new AssertionError("缺少 GET /game-mock 日志: " + capturedHttpMessages));
            assertTrue(getLog.contains("req={\"query\":{\"client\":\"web\"}}"));
            assertTrue(getLog.contains("resp={\"ip\":\"127.0.0.1\",\"port\":20100}"));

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
