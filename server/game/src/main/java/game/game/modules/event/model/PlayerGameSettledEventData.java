package game.game.modules.event.model;

import game.game.modules.player.model.Player;
import game.proto.GameType;
import game.rpc.proto.GameGomokuSettleAsk;

/*
 功能：玩家单局五子棋终局结算领域事件。
 */
public record PlayerGameSettledEventData(
        Player player,
        GameType gameType,
        long roomId,
        long replayId,
        int outcome,
        long beansDelta,
        int scoreDelta,
        int moveCount,
        long endedAtMillis,
        long nowMillis
) implements IPlayerEventData {
    @Override
    public Player getPlayer() {
        return player;
    }

    public static PlayerGameSettledEventData fromGomoku(Player player, GameGomokuSettleAsk settlement, long nowMillis) {
        return new PlayerGameSettledEventData(
                player,
                GameType.GameGomoku,
                settlement.getRoomId(),
                settlement.getReplayId(),
                settlement.getOutcome(),
                settlement.getBeansDelta(),
                settlement.getScoreDelta(),
                settlement.getMoveCount(),
                settlement.getEndedAtMillis(),
                nowMillis
        );
    }
}
