# 04. 客户端网络加密、协议规范与强类型 Handler 分发

## 1. Netty WebSocket 加密管线

`GameWsServer` 监听 `/ws` 路径，ChannelPipeline 顺序如下：
1. `HttpServerCodec` + `HttpObjectAggregator` + `WebSocketServerProtocolHandler("/ws")`
2. `WebSocketFrameCodec`（BinaryWebSocketFrame <-> ByteBuf）
3. `ProtobufVarint32FrameDecoder` + `ProtobufVarint32LengthFieldPrepender`（防黏包/拆包）
4. `CryptServerCodec`：客户端握手首帧上传 >=1024-bit X.509 DER RSA 公钥 -> 服务端生成 128-bit AES 密钥并用 RSA 公钥加密下发 -> 后续全部业务帧使用 `AES/ECB/PKCS5Padding` 加解密；握手完成前拦截 `channelActive`/`channelInactive` 防止未加密连接污染会话层。
5. `ProtobufDecoder(ClientMsg)` + `ProtobufEncoder` -> `GameClientHandler`

## 2. Protobuf 协议命名硬性约定

- 客户端上行请求：`XxxReq`（`MsgId` 必须为**奇数**）
- 服务端对应响应：`XxxResp`（`MsgId` 必须为**偶数**，通过 `ErrorCode code` 返回错误码，不设通用 `MsgErrorPush`）
- 服务端主动推送：`XxxPush`（`MsgId` 必须为**偶数**）
- 服务端内部 gRPC / Actor：`XxxAsk` / `XxxAnswer`

## 3. `AbsPlayerRequestHandler<Owner, Request>` 强类型路由

客户端每个上行协议在所属领域的 `handler/` 下对应一个独立的 `MsgXxxHandler` 类，由 `SingletonFactory` 自动发现注册至 `PlayerRequestRegistry`：

- `Owner` 泛型直接限定该协议所属的串行执行阶段（`SessionActor` / `AccountActor` / `Player`）；
- `Request` 泛型自动解析对应 Protobuf `Parser` 与 `MsgId`；
- 业务处理签名固定仅 2 个参数 `(Owner owner, Request request)`：

```java
public final class MsgGomokuMoveHandler extends AbsPlayerRequestHandler<Player, GomokuMoveReq> {
    private GomokuService gomokuService() {
        return SingletonFactory.getInst(GomokuService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, GomokuMoveReq request) {
        gomokuService().handleGomokuMove(player, request);
    }
}
```

`ClientMsgRoutingTest` 在单测期强制验证每个奇数 `MsgId` 在 `game` 模块中有且仅有一个对应 Handler。
