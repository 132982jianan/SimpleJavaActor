package game.robot;

import game.common.netty.CryptServerCodec;
import game.proto.ClientMsg;
import game.proto.HeartBeatReq;
import game.proto.HeartBeatResp;
import game.proto.MsgId;
import game.robot.client.CryptClientCodec;
import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.handler.codec.protobuf.ProtobufDecoder;
import io.netty.handler.codec.protobuf.ProtobufEncoder;
import io.netty.handler.codec.protobuf.ProtobufVarint32FrameDecoder;
import io.netty.handler.codec.protobuf.ProtobufVarint32LengthFieldPrepender;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：验证压测机器人 CryptClientCodec 与服务端 CryptServerCodec 的 RSA/AES 握手及双向 ClientMsg 加解密字节级一致性。
 */
class CryptCodecRoundTripTest {
    @Test
    void rsaAesHandshakeAndBidirectionalClientMsgRoundTrip() throws Exception {
        CompletableFuture<Void> handshakeFuture = new CompletableFuture<>();
        CryptClientCodec clientCodec = new CryptClientCodec(handshakeFuture);
        EmbeddedChannel clientChannel = new EmbeddedChannel(
                new ProtobufVarint32FrameDecoder(),
                new ProtobufVarint32LengthFieldPrepender(),
                clientCodec,
                new ProtobufDecoder(ClientMsg.getDefaultInstance()),
                new ProtobufEncoder()
        );
        EmbeddedChannel serverChannel = new EmbeddedChannel(
                new ProtobufVarint32FrameDecoder(),
                new ProtobufVarint32LengthFieldPrepender(),
                new CryptServerCodec(),
                new ProtobufDecoder(ClientMsg.getDefaultInstance()),
                new ProtobufEncoder()
        );

        clientCodec.sendRsaPublicKey(clientChannel.pipeline().context(clientCodec));
        ByteBuf pubKeyWire = clientChannel.readOutbound();
        assertNotNull(pubKeyWire);
        assertTrue(pubKeyWire.readableBytes() > 0);

        serverChannel.writeInbound(pubKeyWire);
        ByteBuf encryptedAesWire = serverChannel.readOutbound();
        assertNotNull(encryptedAesWire);
        assertTrue(encryptedAesWire.readableBytes() > 0);

        clientChannel.writeInbound(encryptedAesWire);
        assertTrue(handshakeFuture.isDone() && !handshakeFuture.isCompletedExceptionally());

        HeartBeatReq reqBody = HeartBeatReq.newBuilder().setClientTime(1760000000000L).build();
        ClientMsg reqPacket = ClientMsg.newBuilder()
                .setMsgId(MsgId.MsgHeartBeatReq)
                .setBody(reqBody.toByteString())
                .build();
        clientChannel.writeOutbound(reqPacket);
        ByteBuf clientEncryptedWire = clientChannel.readOutbound();
        assertNotNull(clientEncryptedWire);

        serverChannel.writeInbound(clientEncryptedWire);
        ClientMsg serverReceived = serverChannel.readInbound();
        assertEquals(MsgId.MsgHeartBeatReq, serverReceived.getMsgId());
        assertEquals(1760000000000L, HeartBeatReq.parseFrom(serverReceived.getBody()).getClientTime());

        HeartBeatResp respBody = HeartBeatResp.newBuilder().setServerTime(1760000000123L).build();
        ClientMsg respPacket = ClientMsg.newBuilder()
                .setMsgId(MsgId.MsgHeartBeatResp)
                .setBody(respBody.toByteString())
                .build();
        serverChannel.writeOutbound(respPacket);
        ByteBuf serverEncryptedWire = serverChannel.readOutbound();
        assertNotNull(serverEncryptedWire);

        clientChannel.writeInbound(serverEncryptedWire);
        ClientMsg clientReceived = clientChannel.readInbound();
        assertEquals(MsgId.MsgHeartBeatResp, clientReceived.getMsgId());
        assertEquals(1760000000123L, HeartBeatResp.parseFrom(clientReceived.getBody()).getServerTime());

        clientChannel.finishAndReleaseAll();
        serverChannel.finishAndReleaseAll();
    }
}
