package game.game.modules.player;

import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import game.common.db.DbRole;
import game.common.db.mail.MailDoc;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.manager.PlayerActorManager;
import game.game.modules.player.manager.PlayerProtoManager;
import game.game.modules.player.manager.PlayerSyncManager;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.MsgId;
import game.proto.PlayerDetail;
import game.rpc.proto.GameBroadcastAnswer;
import game.rpc.proto.GameBroadcastAsk;
import game.rpc.proto.GameMapCallbackAnswer;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.GamePushPlayerAnswer;
import game.rpc.proto.GamePushPlayerAsk;
import game.rpc.proto.GameTeamOrMatchNotifyAnswer;
import game.rpc.proto.GameTeamOrMatchNotifyAsk;
import game.rpc.proto.MapPlayerInit;
import game.rpc.proto.PlayerClientMsgAsk;
import game.rpc.proto.PlayerCrossKickAnswer;
import game.rpc.proto.PlayerCrossKickAsk;
import game.rpc.proto.PlayerLoginAnswer;
import game.rpc.proto.PlayerLoginAsk;
import game.rpc.proto.PlayerLogoutAsk;
import game.rpc.proto.PlayerTransferLoginAnswer;
import game.rpc.proto.PlayerTransferLoginAsk;

/*
 功能：传奇角色领域服务唯一入口，对外封装 PlayerActor 调度、直连跨服迁入迁出、档案同步与经验/背包/邮件/任务/称号操作原语。
 */
public final class PlayerService implements IService {
    // 托管 PlayerActor 生命周期、直连跨服迁移、战斗回调结算与通用角色变更原语
    private PlayerActorManager playerActorManager;
    // 组装全量角色档案 PlayerDetail 与地图实体快照 MapPlayerInit
    private PlayerProtoManager playerProtoManager;
    // 下发客户端推送、刷新分服排行榜与同步当前场景实体属性
    private PlayerSyncManager playerSyncManager;

    public static PlayerService getIns() {
        return SingletonFactory.getInst(PlayerService.class);
    }

    @Override
    public void onInit() {
        playerActorManager = SingletonFactory.getInst(PlayerActorManager.class);
        playerProtoManager = SingletonFactory.getInst(PlayerProtoManager.class);
        playerSyncManager = SingletonFactory.getInst(PlayerSyncManager.class);
    }

    /*
     功能：触发指定角色的本服 PlayerActor 登录初始化。
     */
    public PlayerLoginAnswer callPlayerActorLogin(long roleId, PlayerLoginAsk playerLoginAsk) {
        return playerActorManager.callPlayerActorLogin(roleId, playerLoginAsk);
    }

    /*
     功能：触发跨服或回服直连令牌接入的 PlayerActor 创建与初始化。
     */
    public PlayerTransferLoginAnswer callPlayerActorTransferLogin(
            long roleId,
            PlayerTransferLoginAsk playerTransferLoginAsk
    ) {
        return playerActorManager.callPlayerActorTransferLogin(roleId, playerTransferLoginAsk);
    }

    /*
     功能：跨服中被本服顶号时强踢跨服 PlayerActor 并回收最新角色快照。
     */
    public PlayerCrossKickAnswer callPlayerActorCrossKick(long roleId, PlayerCrossKickAsk playerCrossKickAsk) {
        return playerActorManager.callPlayerActorCrossKick(roleId, playerCrossKickAsk);
    }

    /*
     功能：同步执行角色离图、下线通知与强制落库或跨服回传。
     */
    public void callPlayerActorLogout(long roleId, PlayerLogoutAsk playerLogoutAsk) {
        playerActorManager.callPlayerActorLogout(roleId, playerLogoutAsk);
    }

    /*
     功能：异步转发客户端上行业务消息至 PlayerActor。
     */
    public void postPlayerActorClientMsg(long roleId, PlayerClientMsgAsk playerClientMsgAsk) {
        playerActorManager.postPlayerActorClientMsg(roleId, playerClientMsgAsk);
    }

    /*
     功能：异步投递分钟心跳至 PlayerActor。
     */
    public void postPlayerActorHeartbeat(long roleId) {
        playerActorManager.postPlayerActorHeartbeat(roleId);
    }

    /*
     功能：向在线玩家异步推送客户端下行消息。
     */
    public GamePushPlayerAnswer postPlayerActorPush(GamePushPlayerAsk gamePushPlayerAsk) {
        return playerActorManager.postPlayerActorPush(gamePushPlayerAsk);
    }

    /*
     功能：向本节点全部在线玩家广播消息。
     */
    public GameBroadcastAnswer broadcastOnlinePlayers(GameBroadcastAsk gameBroadcastAsk) {
        return playerActorManager.broadcastOnlinePlayers(gameBroadcastAsk);
    }

    /*
     功能：向在线 PlayerActor 投递来自同进程 MapActor 的结算回调。
     */
    public GameMapCallbackAnswer postPlayerActorMapCallback(GameMapCallbackAsk gameMapCallbackAsk) {
        return playerActorManager.postPlayerActorMapCallback(gameMapCallbackAsk);
    }

    /*
     功能：向在线 PlayerActor 投递来自 Center 的队伍或跨服副本匹配通知。
     */
    public GameTeamOrMatchNotifyAnswer postPlayerActorTeamOrMatchNotify(
            GameTeamOrMatchNotifyAsk gameTeamOrMatchNotifyAsk
    ) {
        return playerActorManager.postPlayerActorTeamOrMatchNotify(gameTeamOrMatchNotifyAsk);
    }

    /*
     功能：PlayerActor 邮箱内执行本服角色登录上线。
     */
    public PlayerLoginAnswer handlePlayerLogin(PlayerActor playerActor, PlayerLoginAsk playerLoginAsk) {
        return playerActorManager.handleLogin(playerActor, playerLoginAsk);
    }

    /*
     功能：PlayerActor 邮箱内执行跨服或回服令牌直连上线。
     */
    public PlayerTransferLoginAnswer handlePlayerTransferLogin(
            PlayerActor playerActor,
            PlayerTransferLoginAsk playerTransferLoginAsk
    ) {
        return playerActorManager.handleTransferLogin(playerActor, playerTransferLoginAsk);
    }

    /*
     功能：PlayerActor 邮箱内执行跨服顶号强踢并回收最新快照。
     */
    public PlayerCrossKickAnswer handlePlayerCrossKick(
            PlayerActor playerActor,
            PlayerCrossKickAsk playerCrossKickAsk
    ) {
        return playerActorManager.handleCrossKick(playerActor, playerCrossKickAsk);
    }

    /*
     功能：PlayerActor 邮箱内执行角色下线清理。
     */
    public void handlePlayerLogout(PlayerActor playerActor, PlayerLogoutAsk playerLogoutAsk) {
        playerActorManager.handleLogout(playerActor, playerLogoutAsk);
    }

    /*
     功能：PlayerActor 邮箱内分发客户端请求。
     */
    public void handlePlayerClientMsg(PlayerActor playerActor, PlayerClientMsgAsk playerClientMsgAsk) {
        playerActorManager.handleClientMsg(playerActor, playerClientMsgAsk);
    }

    /*
     功能：PlayerActor 邮箱内处理心跳事件。
     */
    public void handlePlayerHeartbeat(PlayerActor playerActor) {
        playerActorManager.handleHeartbeat(playerActor);
    }

    /*
     功能：PlayerActor 邮箱内检查业务日期跨天。
     */
    public void handlePlayerCheckDay(PlayerActor playerActor) {
        playerActorManager.handleCheckDay(playerActor);
    }

    /*
     功能：PlayerActor 邮箱内定时脏存盘检查。
     */
    public void handlePlayerSaveProfile(PlayerActor playerActor) {
        playerActorManager.handleSaveProfile(playerActor);
    }

    /*
     功能：PlayerActor 邮箱内转发下行推送字节。
     */
    public void handlePlayerPush(PlayerActor playerActor, GamePushPlayerAsk gamePushPlayerAsk) {
        playerActorManager.handlePushToPlayer(playerActor, gamePushPlayerAsk);
    }

    /*
     功能：PlayerActor 邮箱内接收广播消息。
     */
    public void handlePlayerBroadcast(PlayerActor playerActor, GameBroadcastAsk gameBroadcastAsk) {
        playerActorManager.handleBroadcastOnline(playerActor, gameBroadcastAsk);
    }

    /*
     功能：PlayerActor 邮箱内结算地图回调。
     */
    public void handlePlayerMapCallback(PlayerActor playerActor, GameMapCallbackAsk gameMapCallbackAsk) {
        playerActorManager.handleMapCallback(playerActor, gameMapCallbackAsk);
    }

    /*
     功能：PlayerActor 邮箱内受理队伍/副本匹配通知。
     */
    public void handlePlayerTeamOrMatchNotify(
            PlayerActor playerActor,
            GameTeamOrMatchNotifyAsk gameTeamOrMatchNotifyAsk
    ) {
        playerActorManager.handleTeamOrMatchNotify(playerActor, gameTeamOrMatchNotifyAsk);
    }

    // ==================== 供同进程各业务领域在 PlayerActor 邮箱内调用的安全服务方法 ====================

    /*
     功能：发起带数据直连切入目标跨服 Game 节点（流程 A）。
     */
    public ErrorCode callCrossGameInitiateTransfer(
            PlayerActor playerActor,
            int crossNodeId,
            int targetMapId,
            long targetMapIndex,
            int targetLineId,
            int spawnX,
            int spawnY,
            long reservationToken,
            Message preResponse
    ) {
        return playerActorManager.callCrossGameInitiateTransfer(
                playerActor,
                crossNodeId,
                targetMapId,
                targetMapIndex,
                targetLineId,
                spawnX,
                spawnY,
                reservationToken,
                preResponse
        );
    }

    /*
     功能：发起带数据直连切回归属本服 Game 节点（流程 B）。
     */
    public ErrorCode callHomeGameInitiateTransferBack(
            PlayerActor playerActor,
            int targetMapId,
            int preferredLineId,
            int spawnX,
            int spawnY,
            Message preResponse
    ) {
        return playerActorManager.callHomeGameInitiateTransferBack(
                playerActor,
                targetMapId,
                preferredLineId,
                spawnX,
                spawnY,
                preResponse
        );
    }

    /*
     功能：向指定在线玩家推送 Protobuf 响应或通知。
     */
    public void postToClient(Player player, Message message) {
        playerSyncManager.postToClient(player, message);
    }

    /*
     功能：按协议号直接推送字节载荷给指定在线玩家。
     */
    public void postBytesToClient(Player player, MsgId msgId, ByteString body) {
        playerSyncManager.postBytesToClient(player, msgId, body);
    }

    /*
     功能：推送最新全量角色数据并同步排行榜、Center 与当前场景实体。
     */
    public void syncFullPlayerState(Player player, boolean syncMapEntity) {
        playerSyncManager.syncFullPlayerState(player, syncMapEntity);
    }

    /*
     功能：构建最新 PlayerDetail 快照。
     */
    public PlayerDetail buildPlayerDetail(Player player) {
        return playerProtoManager.buildPlayerDetail(player);
    }

    /*
     功能：构建最新 MapPlayerInit 战斗快照。
     */
    public MapPlayerInit buildMapPlayerInit(Player player) {
        return playerProtoManager.buildMapPlayerInit(player);
    }

    /*
     功能：使玩家安全离开当前同进程地图。
     */
    public void callMapActorLeaveCurrent(Player player) {
        playerActorManager.callMapActorLeaveCurrent(player);
    }

    /*
     功能：为角色增加经验并自动升级回满血蓝。
     */
    public boolean addExp(Player player, int delta) {
        return playerActorManager.addExp(player, delta);
    }

    /*
     功能：向背包发放道具或金币；背包已满时自动转为系统邮件补发。
     */
    public boolean addItemOrDeliverMail(Player player, int itemId, int itemCount, String mailFallbackReason) {
        return playerActorManager.addItemOrDeliverMail(player, itemId, itemCount, mailFallbackReason);
    }

    /*
     功能：查找背包首个空闲格位（满则返回 -1）。
     */
    public int findFreeBagIndex(DbRole dbRole) {
        return playerActorManager.findFreeBagIndex(dbRole);
    }

    /*
     功能：向角色投递一封系统/奖励邮件并推送红点通知。
     */
    public MailDoc deliverMail(Player player, String title, String content, long gold, int itemId, int itemCount) {
        return playerActorManager.deliverMail(player, title, content, gold, itemId, itemCount);
    }

    /*
     功能：推进指定目标类型的任务进度。
     */
    public void recordQuestProgress(Player player, int goalType, int targetId, int amountOrLevel) {
        playerActorManager.recordQuestProgress(player, goalType, targetId, amountOrLevel);
    }

    /*
     功能：解锁指定称号（若当前未佩戴称号则自动佩戴）。
     */
    public void unlockTitle(Player player, int titleId) {
        playerActorManager.unlockTitle(player, titleId);
    }

    /*
     功能：切换当前角色职业并重学本职业全部 6 技能与 6 槽快捷栏（供 GM 切换职业调试使用）。
     */
    public String switchRoleHero(Player player, int newHeroId) {
        return playerActorManager.switchRoleHero(player, newHeroId);
    }
}
