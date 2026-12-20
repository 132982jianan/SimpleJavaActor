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

    private GomokuReplayArchiveService gomokuReplayArchiveService() {
        return SingletonFactory.getInst(GomokuReplayArchiveService.class);
    }

    private GomokuReplayProtoManager gomokuReplayProtoManager() {
        return SingletonFactory.getInst(GomokuReplayProtoManager.class);
    }

    private PlayerService playerService() {
        return SingletonFactory.getInst(PlayerService.class);
    }

    /*
     功能：根据当前玩家 ID 查询未过期五子棋对局，向客户端发送按结束时间倒序的摘要。
     */
    public void handleGomokuReplayList(Player player) {
        GomokuReplayListResp response;
        try {
            response = gomokuReplayProtoManager().toListResponse(
                    gomokuReplayArchiveService().listForPlayer(player.getPlayerId())
            );
        } catch (Exception failure) {
            logger.error("读取五子棋对局历史失败: playerId={}", player.getPlayerId(), failure);
            response = GomokuReplayListResp.newBuilder().setCode(ErrorCode.ErrServerBusy).build();
        }
        playerService().postToClient(player, response);
    }

    /*
     功能：按五子棋棋谱 ID 校验参赛身份和有效期，向当前玩家发送动作序列。
     */
    public void handleGomokuReplayPlay(Player player, GomokuReplayPlayReq replayPlayRequest) {
        long replayId = replayPlayRequest.getReplayId();
        GomokuReplayPlayResp response;
        try {
            DbGomokuReplay dbReplay = gomokuReplayArchiveService().findForPlayer(player.getPlayerId(), replayId);
            if (dbReplay == null) {
                response = GomokuReplayPlayResp.newBuilder()
                        .setReplayId(replayId)
                        .setCode(ErrorCode.GomokuReplayUnavailable)
                        .build();
            } else {
                response = gomokuReplayProtoManager().toPlayResponse(dbReplay);
            }
        } catch (Exception failure) {
            logger.error("读取五子棋棋谱失败: replayId={}", replayId, failure);
            response = GomokuReplayPlayResp.newBuilder()
                    .setReplayId(replayId)
                    .setCode(ErrorCode.ErrServerBusy)
                    .build();
        }
        playerService().postToClient(player, response);
    }
}
