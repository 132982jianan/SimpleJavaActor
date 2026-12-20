# 01. 节点生命周期、依赖注入与领域分层规范

## 1. 统一启动入口与节点生命周期

全集群 5 类节点共享单一可执行包（`server/server` 模块产出的 `server.jar`），由 `game.Application` 按 `--kind=<portal|game|center|room|insight> --id=<N>` 分发至唯一启动类：

- `PortalStart`、`GameStart`、`CenterStart`、`RoomStart`、`InsightStart`
- 统一底层基础设施初始化入口为 `CommonStart.start(kind, nodeId, servicePackages...)`：
  1. 初始化 `NodeContext`（节点类型、编号与进程名）
  2. 加载分层配置 `ConfigLoader`（内置 YAML -> Nacos 配置中心 -> 环境变量覆盖）
  3. 启动 MongoDB（POJO Codec）、Redis（Lettuce 同步命令）与 Nacos 服务发现
  4. 调用 `ServiceLifecycle.init(packages)` 自动扫描所有 `IService` 实现类并按 `EServiceOrder` 顺序注册至 `SingletonFactory`
  5. 依次执行 `onInit()` -> 加载 Luban 配置表 -> 注册所有 `IActorHandler` -> `onAfterInit()`
- 停服阶段注册 JVM `ShutdownHook`，严格按业务上层 -> Actor 排空 -> 网络/RPC 关闭 -> `ServiceLifecycle.shutdown()`（逆序调用 `onShutdown()`）-> 关闭基础设施释放资源。

## 2. `SingletonFactory` 延迟依赖注入

业务服务（`XxxService`）、管理器（`XxxManager`）、协议处理器（`MsgXxxHandler`）与 Actor 注册器（`XxxActorHandler`）均实现 `IService`，**无需手写 Spring/Guice 容器**，通过延迟方法获取依赖：

```java
public final class GomokuService implements IService {
    private GomokuMatchManager gomokuMatchManager() {
        return SingletonFactory.getInst(GomokuMatchManager.class);
    }
}
```

## 3. 领域分层与自动化边界守卫

所有业务按 `modules/<领域>/` 组织：
- 领域根包仅保留唯一 `XxxService` 作为跨领域对外入口；
- 领域内部子功能放在 `manager/`；
- 客户端协议处理器放在 `handler/`；HTTP 控制器放在 `controller/`；
- Actor 三件套（`XxxActor` / `XxxActorId` / `XxxActorState`）独立放在 `actor/` 包；
- 所有 `IActorHandler` 统一放在本节点 `modules/actorHandler/` 包。

`DomainServiceBoundaryTest` 在每次 `gradlew test` 时自动校验：
1. 所有 `IConfigModule` 必须归属 `game.common.modules.*`；
2. 所有 `IActorHandler` 必须归属 `game.<node>.modules.actorHandler`；
3. `manager/` 只能被同领域 `XxxService` 或同领域兄弟 `manager` 依赖，且严禁 `manager` 回调本领域 `XxxService`。
