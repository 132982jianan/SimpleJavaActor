package game.game.modules.player.manager;

import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import game.common.db.DbPlayer;
import game.common.modules.event.EventService;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.event.model.PlayerLoginAfterSyncEventData;
import game.game.modules.event.model.PlayerLoginEventData;
import game.game.modules.player.model.Player;
import game.game.modules.session.SessionService;
import game.proto.MsgId;
import game.proto.PlayerDayChangedPush;
import game.proto.PlayerInfoPush;
import game.rpc.proto.CenterUpdateBriefAsk;
import game.rpc.proto.SessionPushAsk;

/*
 功能：玩家客户端下行推送、在线跨天通知与 Center 简要资料同步管理器。
 */
public final class PlayerSyncManager implements IService {
    private SessionService sessionService() {
        return SingletonFactory.getInst(SessionService.class);
    }

    private EventService eventService() {
        return SingletonFactory.getInst(EventService.class);
    }

    @Override
    public void onInit() {
        EventService bus = eventService();
        bus.register(PlayerLoginEventData.class, this, this::onPlayerLogin);
        bus.register(PlayerLoginAfterSyncEventData.class, this, this::onPlayerLoginAfterSync);
    }

    private void onPlayerLogin(PlayerLoginEventData event) {
        if (!event.login()) {
            PlayerDayChangedPush push = PlayerDayChangedPush.newBuilder()
                    .setServerTime(event.nowMillis())
                    .setPlayer(event.player().getDbPlayer().toBrief(true))
                    .build();
            postToClient(event.player(), push);
            postPlayerInfoSync(event.player());
        }
    }

    private void onPlayerLoginAfterSync(PlayerLoginAfterSyncEventData event) {
        if (!event.login()) {
            postCenterUpdatePlayerBrief(event.player().getDbPlayer(), true);
        }
    }

    /*
     功能：将玩家简要资料和在线状态同步给 Center。
     */
    public void postCenterUpdatePlayerBrief(DbPlayer dbPlayer, boolean online) {
        Cluster.postCenter(stub -> stub.updatePlayerBrief(
                CenterUpdateBriefAsk.newBuilder()
                        .setBrief(dbPlayer.toBrief(online))
                        .build()
        ));
    }

    /*
     功能：向当前客户端推送最新的玩家资料与资产。
     */
    public void postPlayerInfoSync(Player player) {
        postToClient(
                player,
                PlayerInfoPush.newBuilder()
                        .setPlayer(player.getDbPlayer().toBrief(true))
                        .build()
        );
    }

    /*
     功能：将业务响应或推送发送给玩家当前绑定的客户端连接。
     */
    public void postToClient(Player player, Message message) {
        postBytesToClient(player, ClientMsgProtocol.resolveOutboundMsgId(message), message.toByteString());
    }

    /*
     功能：将已编码的跨节点消息按原协议号转发给客户端。
     */
    public void postBytesToClient(Player player, MsgId msgId, ByteString body) {
        sessionService().postSessionActorPush(
                SessionPushAsk.newBuilder()
                        .setSessionId(player.getSessionId())
                        .setMsgId(msgId)
                        .setBody(body)
                        .setAccountId(player.getAccountId())
                        .setPlayerId(player.getPlayerId())
                        .build()
        );
    }
}
