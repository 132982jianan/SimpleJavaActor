package game.game.modules.chat.manager;

import game.common.db.DbRole;
import game.common.modules.chat.config.ChatConfigModule;
import game.common.modules.id.IdService;
import game.common.modules.legend.util.LegendTextUtil;
import game.common.modules.map.MapService;
import game.common.nacos.NodeId;
import game.common.rpc.Cluster;
import game.common.service.IService;
import game.common.time.GameClock;
import game.game.modules.player.PlayerService;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ChatChannel;
import game.proto.ChatHistoryReq;
import game.proto.ChatHistoryResp;
import game.proto.ChatMessage;
import game.proto.ChatMessagePush;
import game.proto.ChatSendReq;
import game.proto.ChatSendResp;
import game.proto.ErrorCode;
import game.proto.MsgId;
import game.rpc.proto.CenterTeamActionAnswer;
import game.rpc.proto.CenterTeamActionAsk;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.MapActorChatAnswer;
import game.rpc.proto.MapActorChatAsk;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

/*
 功能：多频道聊天管理器（支持本服世界频道、本服/跨服当前地图频道与跨服队伍频道，带敏感词过滤与频率限制）。
 */
public final class ChatChannelManager implements IService {
    private static final long CHAT_COOLDOWN_MILLIS = 800L;

    private final ReentrantLock historyLock = new ReentrantLock();
    private final Deque<ChatMessage> worldHistory = new ArrayDeque<>();

    // 读取玩家档案、推送聊天响应与全服世界频道广播
    private PlayerService playerService;
    // 生成节点内递增聊天消息 ID
    private IdService idService;
    // 转发本服地图频道聊天至当前 MapActor
    private MapService mapService;

    @Override
    public void onInit() {
        playerService = PlayerService.getIns();
        idService = IdService.getIns();
        mapService = MapService.getIns();
    }

    /*
     功能：处理玩家发送聊天消息，完成敏感词与冷却校验后按队伍、地图或世界频道分发。
     */
    public void handleChatSend(PlayerActor actor, ChatSendReq req) {
        // 1. 校验消息非空、长度上限与发言冷却时间
        Player player = actor.getState().getPlayer();
        String raw = req.getContent() != null ? req.getContent().trim() : "";
        if (raw.isEmpty()) {
            playerService.postToClient(player, ChatSendResp.newBuilder().setCode(ErrorCode.ChatEmptyContent).build());
            return;
        }
        if (raw.length() > ChatConfigModule.getMaxContentLen()) {
            playerService.postToClient(player, ChatSendResp.newBuilder().setCode(ErrorCode.ChatTooLong).build());
            return;
        }
        long nowMillis = GameClock.nowMillis();
        if (nowMillis - player.getLastChatMillis() < CHAT_COOLDOWN_MILLIS) {
            playerService.postToClient(player, ChatSendResp.newBuilder().setCode(ErrorCode.ChatRateLimited).build());
            return;
        }
        player.setLastChatMillis(nowMillis);

        // 2. 执行敏感词过滤并确定目标频道
        String filtered = LegendTextUtil.filterSensitiveWords(raw);
        DbRole role = player.getDbRole();
        ChatChannel channel = req.getChannel() == ChatChannel.ChatUnknown ? ChatChannel.ChatWorld : req.getChannel();

        // 3. 队伍频道交由 Center 跨服队伍模块广播给所有队员
        if (channel == ChatChannel.ChatTeam) {
            if (player.getTeamId() <= 0) {
                playerService.postToClient(player, ChatSendResp.newBuilder().setCode(ErrorCode.ChatNotInTeam).build());
                return;
            }
            CenterTeamActionAnswer ans = Cluster.callCenter(stub -> stub.teamAction(CenterTeamActionAsk.newBuilder()
                    .setActionType(9)
                    .setRoleId(role.getId())
                    .setSectorId(role.getSectorId())
                    .setNickname(role.getNickname())
                    .setHeroId(role.getHeroId())
                    .setSenderTitleId(role.getEquippedTitleId())
                    .setChatContent(filtered)
                    .build()));
            if (ans == null || ans.getCode() != ErrorCode.ErrOk) {
                ErrorCode err = ans != null ? ans.getCode() : ErrorCode.ErrServerBusy;
                playerService.postToClient(player, ChatSendResp.newBuilder().setCode(err).build());
                return;
            }
            playerService.postToClient(player, ChatSendResp.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setMessage(ans.getChatMsg())
                    .build());
            return;
        }

        // 4. 构造带发送者快照的标准聊天消息体
        ChatMessage msg = ChatMessage.newBuilder()
                .setMessageId(idService.newChatId())
                .setChannel(channel)
                .setSenderId(role.getId())
                .setSenderSectorId(role.getSectorId())
                .setSenderName(role.getNickname())
                .setSenderHeroId(role.getHeroId())
                .setSenderTitleId(role.getEquippedTitleId())
                .setContent(filtered)
                .setSentAtMillis(nowMillis)
                .build();

        // 5. 地图频道路由至当前本服或跨服地图节点广播
        if (channel == ChatChannel.ChatMap) {
            MapActorChatAsk chatAsk = MapActorChatAsk.newBuilder()
                    .setMapIndex(player.getCurrentMapIndex())
                    .setRoleId(role.getId())
                    .setMsg(msg)
                    .build();
            MapActorChatAnswer ans = player.isCurrentCrossMap() && player.getCurrentMapNodeId() > 0
                    ? Cluster.callMap(new NodeId(player.getCurrentMapNodeId()), stub -> stub.mapChat(chatAsk))
                    : mapService.mapChat(chatAsk);
            ErrorCode code = ans != null ? ans.getCode() : ErrorCode.MapNotFound;
            playerService.postToClient(player, ChatSendResp.newBuilder()
                    .setCode(code)
                    .setMessage(msg)
                    .build());
            return;
        }

        // 6. 世界频道追加本服历史缓存并广播全体在线玩家
        appendWorldHistory(msg);
        ChatMessagePush push = ChatMessagePush.newBuilder().setMessage(msg).build();
        playerService.broadcastOnlinePlayers(GameBroadcastAsk.newBuilder()
                .setMsgId(MsgId.MsgChatMessagePush)
                .setBody(push.toByteString())
                .build());
        playerService.postToClient(player, ChatSendResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMessage(msg)
                .build());
    }

    /*
     功能：查询并下发指定聊天频道的近期历史记录快照。
     */
    public void handleChatHistory(PlayerActor actor, ChatHistoryReq req) {
        // 1. 计算本次查询条数上限
        Player player = actor.getState().getPlayer();
        int limit = req.getLimit() > 0
                ? Math.min(req.getLimit(), ChatConfigModule.getHistoryLimit())
                : ChatConfigModule.getHistoryLimit();
        // 2. 加锁截取世界频道最近 N 条历史快照
        List<ChatMessage> snapshot = new ArrayList<>();
        if (req.getChannel() == ChatChannel.ChatWorld || req.getChannel() == ChatChannel.ChatUnknown) {
            historyLock.lock();
            try {
                int skip = Math.max(0, worldHistory.size() - limit);
                int idx = 0;
                for (ChatMessage msg : worldHistory) {
                    if (idx++ >= skip) {
                        snapshot.add(msg);
                    }
                }
            } finally {
                historyLock.unlock();
            }
        }
        // 3. 回包下发聊天历史记录
        playerService.postToClient(player, ChatHistoryResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setChannel(req.getChannel())
                .addAllMessages(snapshot)
                .build());
    }

    private void appendWorldHistory(ChatMessage msg) {
        int max = Math.max(10, ChatConfigModule.getHistoryLimit());
        historyLock.lock();
        try {
            worldHistory.addLast(msg);
            while (worldHistory.size() > max) {
                worldHistory.removeFirst();
            }
        } finally {
            historyLock.unlock();
        }
    }
}
