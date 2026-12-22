# 01. 节点生命周期、依赖注入与领域分层规范

## 1. 统一启动入口与节点生命周期

全集群 4 类节点共享单一可执行包（`server/server` 模块产出的 `server.jar`），由 `game.Application` 严格按 `--key=value` 格式（`--kind=<portal|game|center|insight> [--id=<N>] [--serverType=<normal|cross>]`）分发至唯一启动类：

- `PortalStart`、`GameStart`（同构支持 `normal` 本服与 `cross` 跨服）、`CenterStart`、`InsightStart`
- 统一底层基础设施初始化入口为 `CommonStart.start(kind, nodeId, serverType, servicePackages...)`：
  1. 初始化 `NodeContext`（节点类型、编号与进程名）
  2. 加载分层配置 `ConfigLoader`（内置 YAML -> Nacos 配置中心 -> 环境变量覆盖）
  3. 调用 `ServiceLifecycle.init(packages)` 自动扫描所有 `IService` 实现类，先全部登记至 `SingletonFactory`，再按 `EServiceOrder` 依次执行 `onInit()` 完成依赖字段绑定与基础初始化（天然支持多跳循环依赖）
  4. 初始化 Nacos、加载 Luban 配置表、启动 MongoDB（POJO Codec）、Redis（Lettuce 同步命令）与分布式逻辑时钟偏移
  5. 启动 Nacos 服务发现并调用 `ServiceLifecycle.start()` 执行全部组件的 `onAfterInit()`（含注册所有 `IActorHandler`）
- 停服阶段注册 JVM `ShutdownHook`，严格按业务上层 -> Actor 排空 -> 网络/RPC 关闭 -> `ServiceLifecycle.shutdown()`（逆序调用 `onShutdown()`）-> 关闭基础设施释放资源。

## 2. `SingletonFactory` 简洁依赖管理（`getIns()` + `onInit()` 字段绑定）

业务服务（`XxxService`）、管理器（`XxxManager`）、协议处理器（`MsgXxxHandler`）、HTTP 控制器（`XxxController`）、Actor 注册器（`XxxActorHandler`）与 gRPC 服务端（`XxxRpcImpl`）均实现 `IService`，**零 Spring/Guice、零注解、零反射黑盒**：

- **领域根 `XxxService` 与公共底座**提供一行静态入口 `getIns()`；**禁止业务 `manager/` 暴露 `public static getIns()`**：
  ```java
  public final class TeamProxyService implements IService {
      private TeamProxyManager teamProxyManager;

      public static TeamProxyService getIns() {
          return SingletonFactory.getInst(TeamProxyService.class);
      }

      @Override
      public void onInit() {
          teamProxyManager = SingletonFactory.getInst(TeamProxyManager.class);
      }

      public void handleTeamCreate(Player player, TeamCreateReq req) {
          teamProxyManager.handleTeamCreate(player, req);
      }
  }
  ```
- **所有托管业务组件完全统一（`Service` / `Manager` / `MsgXxxHandler` / `XxxController` / `XxxActorHandler` / `XxxRpcImpl`）**：一律在类顶部声明依赖字段（每条注入字段上方必须用 `// ...` 注释说明为何引入及用到了什么功能）、在 `onInit()` 中一次性绑定，业务方法体内只通过字段调用，禁止在 `onInit()` 之外散落调用 `.getIns()`：
  ```java
  public final class MsgTeamCreateHandler extends AbsPlayerRequestHandler<Player, TeamCreateReq> {
      // 转发跨服建队请求至 Center.TeamActor 并回发结果
      private TeamProxyService teamProxyService;

      @Override
      public void onInit() {
          teamProxyService = TeamProxyService.getIns();
      }

      @Override
      public void handlePlayerRequest(Player player, TeamCreateReq request) {
          teamProxyService.handleTeamCreate(player, request);
      }
  }
  ```
- **非托管入口（`CommonStart` / `GameStart` / `RpcServer` / 单测）**直接通过 `XxxService.getIns()` 获取组件。
- **单元测试**使用 `SingletonFactory.registerAndInit(services)` 一行完成注册与 `onInit()` 字段装配，测试结束调用 `SingletonFactory.clear()` 隔离状态。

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
3. `manager/` 只能被同领域 `XxxService` 或同领域兄弟 `manager` 依赖、禁止暴露 `public static getIns()` 且严禁 `manager` 回调本领域 `XxxService`（反射 + 源码双层校验）；
4. 禁止回退私有延迟 `SingletonFactory.getInst` getter 样板，并禁止托管组件在 `onInit()` 之外的业务方法体内直接调用 `.getIns()`；
5. 全集群 4 类节点扫描并执行 `SingletonFactory.registerAndInit(...)` 依赖闭环校验通过，且断言 `:common` 不含地图引擎/MapActor，非 `game` 节点绝不加载任何地图相关组件。
