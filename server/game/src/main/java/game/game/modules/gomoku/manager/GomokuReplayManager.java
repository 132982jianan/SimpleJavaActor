package game.game.modules.gomoku.manager;

import game.common.db.DbGomokuReplay;
import game.common.modules.gomoku.GomokuReplayArchiveService;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.player.PlayerService;
import game.game.modules.player.model.Player;
import game.proto.ErrorCode;
import game.proto.GomokuReplayListResp;
import game.proto.GomokuReplayPlayReq;
import game.proto.GomokuReplayPlayResp;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：Game 侧五子棋 72 小时棋谱列表与播放查询管理器。
 */
public final class GomokuReplayManager implements IService {
    private static final Logger logger = LoggerFactory.getLogger(GomokuReplayManager.class);

    // 从 MongoDB 查询本人 72 逻辑小时内未过期的五子棋棋谱摘要与完整动作
    private GomokuReplayArchiveService gomokuReplayArchiveService;
    // 将棋谱文档实体转换为客户端列表与回放 Protobuf 响应
    private GomokuReplayProtoManager gomokuReplayProtoManager;
    // 将查询到的棋谱摘要列表或回放动作帧推送给客户端
    private PlayerService playerService;

    @Override
    public void onInit() {
        gomokuReplayArchiveService = GomokuReplayArchiveService.getIns();
        gomokuReplayProtoManager = SingletonFactory.getInst(GomokuReplayProtoManager.class);
        playerService = PlayerService.getIns();
    }

    /*
     功能：根据当前玩家 ID 查询未过期五子棋对局，向客户端发送按结束时间倒序的摘要。
     */
    public void handleGomokuReplayList(Player player) {
        GomokuReplayListResp response;
        try {
            response = gomokuReplayProtoManager.toListResponse(
                    gomokuReplayArchiveService.listForPlayer(player.getPlayerId())
            );
        } catch (Exception failure) {
            logger.error("读取五子棋对局历史失败: playerId={}", player.getPlayerId(), failure);
            response = GomokuReplayListResp.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }
        playerService.postToClient(player, response);
    }

    /*
     功能：按五子棋棋谱 ID 校验参赛身份和有效期，向当前玩家发送动作序列。
     */
    public void handleGomokuReplayPlay(Player player, GomokuReplayPlayReq replayPlayRequest) {
        long replayId = replayPlayRequest.getReplayId();
        GomokuReplayPlayResp response;
        try {
            DbGomokuReplay dbReplay = gomokuReplayArchiveService.findForPlayer(player.getPlayerId(), replayId);
            if (dbReplay == null) {
                response = GomokuReplayPlayResp.newBuilder()
                        .setReplayId(replayId)
                        .setCode(ErrorCode.GomokuReplayUnavailable)
                        .build();
            } else {
                response = gomokuReplayProtoManager.toPlayResponse(dbReplay);
            }
        } catch (Exception failure) {
            logger.error("读取五子棋棋谱失败: replayId={}", replayId, failure);
            response = GomokuReplayPlayResp.newBuilder()
                    .setReplayId(replayId)
                    .setCode(ErrorCode.ErrServerBusy)
                    .build();
        }
        playerService.postToClient(player, response);
    }
}
