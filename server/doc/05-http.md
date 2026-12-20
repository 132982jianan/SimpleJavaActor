# 05. 类型化 HTTP 契约框架（`game.common.http`）

`portal` 与 `insight` 共用纯标准库实现的轻量类型化 HTTP 框架（底层基于 JDK 25 `com.sun.net.httpserver.HttpServer` + `VirtualExecutors.taskExecutor()` + Jackson JSON），无需引入 Tomcat/Spring Web/Ktor：

## 1. 声明一个 HTTP 控制器

1. 定义路径记录类并标注 `@HttpPath("/echo/{id}")`（支持路径占位符与 Query 参数绑定，无参数时可用空 `record`）；
2. 实现 `IResourceHandler<Path, Req, Resp>`（无请求体时 `Req` 填 `HttpEmpty`）并标注 `@HttpEndpoint(HttpVerb.GET | POST)`；
3. 实现 `IService` 接口后即可被 `GameHttpServer` 自动扫描挂载。

```java
@HttpPath("/game")
public record GameAddressPath() {}

@HttpEndpoint(HttpVerb.GET)
public final class GameAddressController
        implements IResourceHandler<GameAddressController.Path, HttpEmpty, GameAddressResponse> {
    @HttpPath("/game")
    public record Path() {}

    // 轮询获取可用 Game 节点的公网 WebSocket 接入地址
    private GameRouteService gameRouteService;

    @Override
    public void onInit() {
        gameRouteService = GameRouteService.getIns();
    }

    @Override
    public GameAddressResponse handlerCall(HttpCallContext ctx, Path path, HttpEmpty req) {
        return gameRouteService.selectGameAddress();
    }
}
```

## 2. 内置保障

- **启动期 fail-fast 校验**：重复注册同一 `(HttpVerb, normalizedPath)` 或 `GET` 接口声明非 `HttpEmpty` 请求体时直接抛 `IllegalArgumentException`。
- **自动 CORS 与 `OPTIONS` 预检**：统一补齐 `Access-Control-Allow-Origin` / `Methods` / `Headers`，自动返回 `204 No Content`。
- **结构化日志与调用源注入**：所有请求自动写入 `CallOrigin` 上下文，并输出 `[HTTP]` / `[HTTP-ERR]` 含耗时、分组参数、响应摘要与超长截断日志（见 `HttpHandlerRegistryLogTest`、`HttpControllerTest`）。
