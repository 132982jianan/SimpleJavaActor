package game.game.modules.gomoku;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.gomoku.manager.GomokuMatchManager;
import game.game.modules.gomoku.manager.GomokuReplayManager;
import game.game.modules.gomoku.manager.GomokuRoomProxyManager;
import game.game.modules.gomoku.manager.GomokuSettleManager;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import game.proto.ChatSendReq;
import game.proto.GomokuDrawRespondReq;
import game.proto.GomokuMoveReq;
import game.proto.GomokuReplayPlayReq;
import game.rpc.proto.GameGomokuMatchSuccessAsk;
import game.rpc.proto.GameGomokuSettleAnswer;
import game.rpc.proto.GameGomokuSettleAsk;

/*
 功能：Game 节点经典五子棋玩法领域唯一对外入口（匹配、对局转发、终局结算与 72 小时棋谱回放）。
 */
public final class GomokuService implements IService {
    // 处理五子棋匹配入队预扣费、取消退费与匹配成功绑定房间
    private GomokuMatchManager gomokuMatchManager;
    // 代理转发落子、认输、求和及房内聊天请求至目标 Room 节点
    private GomokuRoomProxyManager gomokuRoomProxyManager;
    // 处理五子棋在线与离线终局结算、战绩入账与榜单同步
    private GomokuSettleManager gomokuSettleManager;
    // 查询本人 72 小时棋谱摘要列表与单局完整棋谱回放动作
    private GomokuReplayManager gomokuReplayManager;

    public static GomokuService getIns() {
        return SingletonFactory.getInst(GomokuService.class);
    }

    @Override
    public void onInit() {
        gomokuMatchManager = SingletonFactory.getInst(GomokuMatchManager.class);
        gomokuRoomProxyManager = SingletonFactory.getInst(GomokuRoomProxyManager.class);
        gomokuSettleManager = SingletonFactory.getInst(GomokuSettleManager.class);
        gomokuReplayManager = SingletonFactory.getInst(GomokuReplayManager.class);
    }

    /*
     功能：处理玩家开始五子棋快速匹配请求。
     */
    public void handleGomokuMatchStart(Player player) {
        gomokuMatchManager.handleGomokuMatchStart(player);
    }

    /*
     功能：处理玩家取消五子棋快速匹配请求。
     */
    public void handleGomokuMatchCancel(Player player) {
        gomokuMatchManager.handleGomokuMatchCancel(player);
    }

    /*
     功能：绑定五子棋匹配成功的房间并推送对局信息。
     */
    public void applyGomokuMatchAssignment(PlayerActor actor, GameGomokuMatchSuccessAsk req) {
        gomokuMatchManager.applyGomokuMatchAssignment(actor, req);
    }

    /*
     功能：处理五子棋落子请求。
     */
    public void handleGomokuMove(Player player, GomokuMoveReq request) {
        gomokuRoomProxyManager.handleGomokuMove(player, request);
    }

    /*
     功能：处理五子棋认输请求。
     */
    public void handleGomokuResign(Player player) {
        gomokuRoomProxyManager.handleGomokuResign(player);
    }

    /*
     功能：处理五子棋发起求和请求。
     */
    public void handleGomokuDrawOffer(Player player) {
        gomokuRoomProxyManager.handleGomokuDrawOffer(player);
    }

    /*
     功能：处理五子棋回应求和请求。
     */
    public void handleGomokuDrawRespond(Player player, GomokuDrawRespondReq request) {
        gomokuRoomProxyManager.handleGomokuDrawRespond(player, request);
    }

    /*
     功能：处理读取五子棋房间聊天历史请求。
     */
    public void handleGomokuRoomChatHistory(Player player) {
        gomokuRoomProxyManager.handleGomokuRoomChatHistory(player);
    }

    /*
     功能：处理发送五子棋房间聊天消息请求。
     */
    public void handleGomokuRoomChatSend(Player player, ChatSendReq request) {
        gomokuRoomProxyManager.handleGomokuRoomChatSend(player, request);
    }

    /*
     功能：将在线五子棋对局终局结算计入玩家主档并同步榜单。
     */
    public GameGomokuSettleAnswer applyOnlineGomokuSettlement(PlayerActor actor, GameGomokuSettleAsk req) {
        return gomokuSettleManager.applyGomokuSettlement(actor, req);
    }

    /*
     功能：处理离线玩家五子棋对局终局结算兜底落库。
     */
    public GameGomokuSettleAnswer applyOfflineGomokuSettlement(GameGomokuSettleAsk req) {
        return gomokuSettleManager.applyOfflineGomokuSettlement(req);
    }

    /*
     功能：处理查询本人 72 小时五子棋棋谱摘要列表请求。
     */
    public void handleGomokuReplayList(Player player) {
        gomokuReplayManager.handleGomokuReplayList(player);
    }

    /*
     功能：处理拉取单局五子棋完整棋谱动作请求。
     */
    public void handleGomokuReplayPlay(Player player, GomokuReplayPlayReq request) {
        gomokuReplayManager.handleGomokuReplayPlay(player, request);
    }
}
