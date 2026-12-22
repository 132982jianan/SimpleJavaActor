package game.robot.client;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageCodec;
import io.netty.handler.codec.http.websocketx.WebSocketClientProtocolHandler;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

/*
 功能：客户端侧 RSA/AES 混合加密编解码器，字节级对齐服务端 CryptServerCodec。
 1. WebSocket 握手完成后发送 X.509 DER 编码的 1024 位 RSA 公钥；
 2. 收到首帧 RSA/ECB/PKCS1Padding 加密的 128 位 AES 密钥后用私钥解密并完成握手；
 3. 握手完成后全部上下行帧使用 AES/ECB/PKCS5Padding 加解密。
 */
public final class CryptClientCodec extends MessageToMessageCodec<ByteBuf, ByteBuf> {
    private final CompletableFuture<Void> handshakeFuture;
    private final KeyPair rsaKeyPair;
    private volatile SecretKey aesKey;
    private final Cipher aesEncryptor;
    private final Cipher aesDecryptor;

    public CryptClientCodec(CompletableFuture<Void> handshakeFuture) {
        this.handshakeFuture = handshakeFuture;
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(1024);
            this.rsaKeyPair = generator.generateKeyPair();
            this.aesEncryptor = Cipher.getInstance("AES/ECB/PKCS5Padding");
            this.aesDecryptor = Cipher.getInstance("AES/ECB/PKCS5Padding");
        } catch (Exception exception) {
            throw new IllegalStateException("初始化客户端加密组件失败", exception);
        }
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext channelHandlerContext, Object event) throws Exception {
        if (event == WebSocketClientProtocolHandler.ClientHandshakeStateEvent.HANDSHAKE_COMPLETE) {
            sendRsaPublicKey(channelHandlerContext);
        }
        super.userEventTriggered(channelHandlerContext, event);
    }

    /*
     功能：主动写入 RSA X.509 公钥字节，供通道激活或单元测试直接触发握手。
     */
    public void sendRsaPublicKey(ChannelHandlerContext channelHandlerContext) {
        byte[] publicKeyBytes = rsaKeyPair.getPublic().getEncoded();
        channelHandlerContext.writeAndFlush(Unpooled.wrappedBuffer(publicKeyBytes));
    }

    @Override
    protected void decode(ChannelHandlerContext channelHandlerContext, ByteBuf byteBuf, List<Object> output) throws Exception {
        byte[] bytes = new byte[byteBuf.readableBytes()];
        byteBuf.readBytes(bytes);
        if (bytes.length == 0) {
            return;
        }
        if (aesKey == null) {
            try {
                Cipher rsaCipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
                rsaCipher.init(Cipher.DECRYPT_MODE, rsaKeyPair.getPrivate());
                byte[] rawAesKey = rsaCipher.doFinal(bytes);
                SecretKey secretKey = new SecretKeySpec(rawAesKey, "AES");
                aesEncryptor.init(Cipher.ENCRYPT_MODE, secretKey);
                aesDecryptor.init(Cipher.DECRYPT_MODE, secretKey);
                this.aesKey = secretKey;
                handshakeFuture.complete(null);
            } catch (Exception exception) {
                handshakeFuture.completeExceptionally(exception);
                channelHandlerContext.close();
            }
            return;
        }
        byte[] decryptedBytes = aesDecryptor.doFinal(bytes);
        output.add(Unpooled.wrappedBuffer(decryptedBytes));
    }

    @Override
    protected void encode(ChannelHandlerContext channelHandlerContext, ByteBuf byteBuf, List<Object> output) throws Exception {
        if (aesKey == null) {
            output.add(byteBuf.retain());
            return;
        }
        byte[] plainBytes = new byte[byteBuf.readableBytes()];
        byteBuf.readBytes(plainBytes);
        byte[] encryptedBytes = aesEncryptor.doFinal(plainBytes);
        output.add(Unpooled.wrappedBuffer(encryptedBytes));
    }

    @Override
    public void channelInactive(ChannelHandlerContext channelHandlerContext) throws Exception {
        if (!handshakeFuture.isDone()) {
            handshakeFuture.completeExceptionally(new IllegalStateException("WebSocket 在 RSA/AES 握手完成前断开"));
        }
        super.channelInactive(channelHandlerContext);
    }
}
