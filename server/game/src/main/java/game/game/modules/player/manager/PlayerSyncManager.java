package game.game.modules.player.manager;

import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import game.common.db.DbRole;
import game.common.modules.event.EventService;
import game.common.modules.rank.RankRedisService;
import game.common.nacos.NodeId;
import game.common.proto.ClientMsgProtocol;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.event.model.PlayerLoginEventData;
import game.game.modules.localmap.LocalMapService;
import game.game.modules.player.model.Player;
import game.game.modules.session.SessionService;
import game.proto.MsgId;
import game.proto.PlayerDayChangedPush;
import game.proto.PlayerInfoPush;
import game.rpc.proto.CenterPlayerUpdateAsk;
import game.rpc.proto.MapActorSyncPlayerAsk;
import game.rpc.proto.SessionPushAsk;

/*
 功能：角色全量档案推送、在线跨天通知、分服排行榜刷新、Center 状态同步与场景实体外观同步管理器。
 */
public final class PlayerSyncManager implements IService {
    // 通过玩家绑定的 SessionActor 将下行 Protobuf 字节写出至客户端连接
    private SessionService sessionService;
    // 订阅玩家跨天事件以在在线跨天时自动向客户端推送最新签到与角色状态
    private EventService eventService;
    // 组装全量 PlayerDetail 与地图实体快照 MapPlayerInit
    private PlayerProtoManager playerProtoManager;
    // 实时更新本服战力榜/等级榜/财富榜 Redis ZSet
    private RankRedisService rankRedisService;
    // 同步本服场景中玩家实体的属性/装备/称号/队伍变化
    private LocalMapService localMapService;

    @Override
    public void onInit() {
        sessionService = SessionService.getIns();
        eventService = EventService.getIns();
        playerProtoManager = SingletonFactory.getInst(PlayerProtoManager.class);
        rankRedisService = SingletonFactory.findInst(RankRedisService.class);
        localMapService = SingletonFactory.findInst(LocalMapService.class);
        eventService.register(PlayerLoginEventData.class, this, this::onPlayerLogin);
    }

    private void onPlayerLogin(PlayerLoginEventData event) {
        if (!event.login()) {
            PlayerDayChangedPush push = PlayerDayChangedPush.newBuilder()
                    .setServerTime(event.nowMillis())
                    .setPlayer(playerProtoManager.buildPlayerDetail(event.player()))
                    .build();
            postToClient(event.player(), push);
        }
    }

    /*
     功能：向客户端推送最新全量角色信息，并同步刷新分服排行榜、Center 索引与当前地图实体属性。
     */
    public void syncFullPlayerState(Player player, boolean syncMapEntity) {
        var detail = playerProtoManager.buildPlayerDetail(player);
        postToClient(player, PlayerInfoPush.newBuilder().setPlayer(detail).build());

        DbRole role = player.getDbRole();
        if (rankRedisService != null) {
            try {
                rankRedisService.syncRoleRankings(
                        role.getSectorId(),
                        role.getId(),
                        role.getNickname(),
                        role.getHeroId(),
                        role.getLevel(),
                        role.getPower(),
                        role.getGold(),
                        role.getEquippedTitleId()
                );
            } catch (Exception ignored) {
                // 测试无 Redis 环境忽略
            }
        }
        Cluster.postCenter(stub -> stub.playerUpdate(CenterPlayerUpdateAsk.newBuilder()
                .setRoleId(role.getId())
                .setSectorId(role.getSectorId())
                .setLevel(role.getLevel())
                .setPower(role.getPower())
                .setMapId(role.getMapId())
                .setLineId(player.getCurrentLineId())
                .build()));

        if (syncMapEntity && player.isEnteredMap()) {
            MapActorSyncPlayerAsk syncAsk = MapActorSyncPlayerAsk.newBuilder()
                    .setMapIndex(player.getCurrentMapIndex())
                    .setPlayer(playerProtoManager.buildMapPlayerInit(player))
                    .build();
            if (player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0) {
                Cluster.postMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.syncPlayerSnapshot(syncAsk));
            } else if (localMapService != null) {
                localMapService.postSyncPlayer(syncAsk);
            }
        }
    }

    public void postToClient(Player player, Message message) {
        postBytesToClient(player, ClientMsgProtocol.resolveOutboundMsgId(message), message.toByteString());
    }

    public void postBytesToClient(Player player, MsgId msgId, ByteString body) {
        sessionService.postSessionActorPush(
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
