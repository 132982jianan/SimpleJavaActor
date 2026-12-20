# SimpleJavaActor 服务端框架使用指南

本目录面向 `SimpleJavaActor`（纯 Java 25 LTS 虚拟线程 + `BlockingQueue` 分布式 Actor 游戏服）服务端开发同学，按专题说明各核心底座模块的设计、用法与架构规范：

1. [01-lifecycle-and-di.md](./01-lifecycle-and-di.md)：节点启停生命周期、`IService` 自动扫描与 `SingletonFactory` 依赖管理（`getIns()` + `onInit()` 字段绑定）、领域分层约束
2. [02-actor.md](./02-actor.md)：Java 25 虚拟线程 Actor 并发模型、`AbsActorHandler` 强类型注册与关闭窗口竞态防护
3. [03-cluster-rpc.md](./03-cluster-rpc.md)：Nacos 节点发现、跨进程 `Cluster.call`/`post`、一元同步 `RpcUnary.reply` 与全 Protobuf 透传
4. [04-network-and-protocol.md](./04-network-and-protocol.md)：Netty WebSocket、RSA/AES 混合加密编解码、`AbsPlayerRequestHandler` 强类型路由与协议命名约定
5. [05-http.md](./05-http.md)：基于 JDK 25 `HttpServer` + 虚拟线程的类型化 HTTP 契约框架（`portal` / `insight`）
6. [06-storage-mongo-redis-id.md](./06-storage-mongo-redis-id.md)：MongoDB POJO 集合封装、Redis ZSet 排行榜与在线快照、全局自增 ID 与 5 分钟脏存盘
7. [07-config-and-luban.md](./07-config-and-luban.md)：三层环境配置 `ConfigLoader` 与 Luban 4.11.0 策划表全集群热重载及失败回滚
8. [08-event-time-logging.md](./08-event-time-logging.md)：`EventService` 领域事件总线、上海时区分布式逻辑时钟 `GameClock`、虚拟线程 `CallOrigin` 与全链路结构化日志
