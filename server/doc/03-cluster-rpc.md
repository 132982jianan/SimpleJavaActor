# 03. 跨进程 `Cluster` 门面与一元同步 gRPC

## 1. 服务发现与连接池

- 各节点启动就绪后通过 `NacosClient` 注册 `NodeKind + NodeId + serverType(game) + privateIp + privateRpcPort + publicIp + publicPort`。
- `NodeSubscriber` 订阅集群节点变更，节点下线或地址变更时自动清理旧 `ManagedChannel`；`RpcClient` 为每个目标节点维护复用通道并挂载 `RpcClientLoggingInterceptor`。
- 服务端 `RpcServer` 使用 `VirtualExecutors.taskExecutor()` 处理所有入站 RPC 请求，默认挂载 `DaemonRpcImpl`、`HealthStatusManager`、`ProtoReflectionService` 与 `RpcServerLoggingInterceptor`。

## 2. `Cluster.call` / `Cluster.post` 统一门面

业务层不直接操作 `ManagedChannel` 或手动构造 Stub，统一通过 `Cluster` 门面发起远程调用：

- **同步等待返回**：`Cluster.callCenter(stub -> stub.teamAction(ask))`、`Cluster.callGame(gameNodeId, stub -> ...)`（本服 `normal` 与跨服 `cross` 统一走 `GameRpcService`，自动附加默认 Deadline 超时）。
- **异步投递（不阻塞当前 Actor）**：`Cluster.postCenter(...)`、`Cluster.postGame(...)`、`Cluster.postAllNormalGame(...)`、`Cluster.postAllCrossGame(...)`、`Cluster.postAllGame(...)`（通过虚拟线程串行分片通道异步发出并透传调用源 `CallOrigin`）。
- **全集群广播**：`Cluster.callAllDaemon(...)` 供 `Insight` 并行采集节点状态、广播逻辑时钟同步与 Luban 配置热重载。

## 3. 零 `StreamObserver` 样板的一元同步实现：`RpcUnary.reply`

为了与 Kotlin 协程版同步直观的编写体验保持一致，所有 `XxxRpcImpl` 均使用 `RpcUnary.reply` 封装 `onNext`/`onCompleted`/`onError`，并在虚拟线程中直接同步求值返回 Protobuf：

```java
@Override
public void prepareTransferIn(GameTransferInAsk request, StreamObserver<GameTransferInAnswer> responseObserver) {
    RpcUnary.reply(responseObserver, () -> transferService.handlePrepareTransferIn(request));
}
```
