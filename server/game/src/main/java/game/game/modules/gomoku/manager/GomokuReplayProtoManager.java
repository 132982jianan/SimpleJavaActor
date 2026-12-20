package game.game.modules.gomoku.manager;

import game.common.db.DbGomokuReplay;
import game.common.db.model.GomokuRecordedAction;
import game.common.db.model.GomokuReplayParticipant;
import game.common.modules.gomoku.GomokuReplayArchiveService;
import game.common.service.IService;
import game.proto.GomokuReplayAction;
import game.proto.GomokuReplayListResp;
import game.proto.GomokuReplayPlayResp;
import game.proto.GomokuReplaySeat;
import game.proto.GomokuReplaySummary;
import java.util.List;

/*
 功能：组装五子棋对局摘要和回放动作对应的客户端协议。
 */
public final class GomokuReplayProtoManager implements IService {
    /*
     功能：将当前玩家可查看的五子棋棋谱摘要组装成历史列表响应。
     */
    public GomokuReplayListResp toListResponse(List<DbGomokuReplay> playerReplays) {
        GomokuReplayListResp.Builder builder = GomokuReplayListResp.newBuilder();
        for (DbGomokuReplay replay : playerReplays) {
            builder.addGames(toSummary(replay));
        }
        return builder.build();
    }

    /*
     功能：按落子和其他动作在对局中的原始顺序组装五子棋播放响应。
     */
    public GomokuReplayPlayResp toPlayResponse(DbGomokuReplay dbReplay) {
        GomokuReplayPlayResp.Builder builder = GomokuReplayPlayResp.newBuilder()
                .setReplayId(dbReplay.getId());
        for (GomokuRecordedAction recordedAction : dbReplay.getActions()) {
            builder.addActions(
                    GomokuReplayAction.newBuilder()
                            .setKindValue(recordedAction.getKind())
                            .setColorValue(recordedAction.getColor())
                            .setX(recordedAction.getX())
                            .setY(recordedAction.getY())
                            .build()
            );
        }
        return builder.build();
    }

    private static GomokuReplaySummary toSummary(DbGomokuReplay dbReplay) {
        long endedAtMillis = dbReplay.getEndedAt().toEpochMilli();
        long expiresAtMillis = dbReplay.getEndedAt().plus(GomokuReplayArchiveService.RETENTION).toEpochMilli();
        GomokuReplaySummary.Builder builder = GomokuReplaySummary.newBuilder()
                .setReplayId(dbReplay.getId())
                .setBoardSize(dbReplay.getBoardSize())
                .setEndedAt(endedAtMillis)
                .setExpiresAt(expiresAtMillis)
                .setMoveCount(dbReplay.getMoveCount())
                .setWinnerValue(dbReplay.getWinnerColor())
                .setReasonValue(dbReplay.getEndReason());
        for (GomokuReplayParticipant participant : dbReplay.getPlayers()) {
            builder.addPlayers(
                    GomokuReplaySeat.newBuilder()
                            .setPlayerId(participant.getPlayerId())
                            .setNickname(participant.getNickname())
                            .setColorValue(participant.getColor())
                            .build()
            );
        }
        return builder.build();
    }
}
