package game.common.netty;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelHandlerContext;
import io.netty.handler.codec.MessageToMessageCodec;
import java.security.KeyFactory;
import java.security.SecureRandom;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.List;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：服务端混合加密编解码器（RSA 交换 128 位 AES 密钥 + AES/ECB/PKCS5Padding 全帧加解密）。
 */
public final class CryptServerCodec extends MessageToMessageCodec<ByteBuf, ByteBuf> {
    private static final Logger logger = LoggerFactory.getLogger(CryptServerCodec.class);
    private static final int MIN_RSA_KEY_BITS = 1024;
    private static final int MAX_RSA_KEY_BITS = 4096;

    private SecretKey aesKey;
    private final Cipher aesEncryptor;
    private final Cipher aesDecryptor;

    public CryptServerCodec() {
        try {
            this.aesEncryptor = Cipher.getInstance("AES/ECB/PKCS5Padding");
            this.aesDecryptor = Cipher.getInstance("AES/ECB/PKCS5Padding");
        } catch (Exception exception) {
            throw new IllegalStateException("初始化 AES Cipher 失败", exception);
        }
    }

    @Override
    public void channelActive(ChannelHandlerContext channelHandlerContext) {
        // 握手完成前抑制 channelActive，避免尚未完成密钥交换就创建 SessionActor
    }

    @Override
    public void channelInactive(ChannelHandlerContext channelHandlerContext) throws Exception {
        if (aesKey == null) {
            return;
        }
        super.channelInactive(channelHandlerContext);
    }

    @Override
    protected void decode(ChannelHandlerContext channelHandlerContext, ByteBuf byteBuf, List<Object> output) throws Exception {
        byte[] bytes = new byte[byteBuf.readableBytes()];
        byteBuf.readBytes(bytes);
        if (bytes.length == 0) {
            return;
        }
        if (aesKey == null) {
            handleHandshake(channelHandlerContext, bytes);
            return;
        }
        byte[] decryptedBytes = aesDecryptor.doFinal(bytes);
        output.add(Unpooled.wrappedBuffer(decryptedBytes));
    }

    @Override
    protected void encode(ChannelHandlerContext channelHandlerContext, ByteBuf byteBuf, List<Object> output) throws Exception {
        if (aesKey == null) {
            logger.error("AES 密钥尚未初始化，丢弃下行帧: channel={}", channelHandlerContext.channel().id().asShortText());
            return;
        }
        byte[] plainBytes = new byte[byteBuf.readableBytes()];
        byteBuf.readBytes(plainBytes);
        byte[] encryptedBytes = aesEncryptor.doFinal(plainBytes);
        output.add(Unpooled.wrappedBuffer(encryptedBytes));
    }

    private void handleHandshake(ChannelHandlerContext channelHandlerContext, byte[] rsaPublicKeyBytes) {
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance("AES");
            SecureRandom secureRandom = SecureRandom.getInstance("SHA1PRNG");
            keyGenerator.init(128, secureRandom);
            byte[] rawAesKey = keyGenerator.generateKey().getEncoded();
            SecretKey secretKey = new SecretKeySpec(rawAesKey, "AES");

            aesDecryptor.init(Cipher.DECRYPT_MODE, secretKey);
            aesEncryptor.init(Cipher.ENCRYPT_MODE, secretKey);

            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            RSAPublicKey rsaPublicKey = (RSAPublicKey) keyFactory.generatePublic(new X509EncodedKeySpec(rsaPublicKeyBytes));
            int keyBits = rsaPublicKey.getModulus().bitLength();
            if (keyBits < MIN_RSA_KEY_BITS || keyBits > MAX_RSA_KEY_BITS) {
                throw new IllegalArgumentException("非法的 RSA 公钥长度: " + keyBits + "bits");
            }
            Cipher rsaCipher = Cipher.getInstance("RSA/ECB/PKCS1Padding");
            rsaCipher.init(Cipher.ENCRYPT_MODE, rsaPublicKey);
            byte[] encryptedAesKey = rsaCipher.doFinal(rawAesKey);

            this.aesKey = secretKey;
            channelHandlerContext.writeAndFlush(Unpooled.wrappedBuffer(encryptedAesKey));
            channelHandlerContext.fireChannelActive();
            logger.debug("RSA/AES 密钥交换完成: channel={}", channelHandlerContext.channel().id().asShortText());
        } catch (Exception exception) {
            logger.warn("RSA/AES 握手失败，关闭连接: channel={}", channelHandlerContext.channel().id().asShortText(), exception);
            channelHandlerContext.close();
        }
    }
}
