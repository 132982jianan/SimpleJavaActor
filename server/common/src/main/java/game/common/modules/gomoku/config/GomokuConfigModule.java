package game.common.modules.gomoku.config;

import game.common.modules.config.model.IConfigModule;
import game.common.xls.GlobalConfig;
import game.common.xls.Tables;

/*
 功能：经典五子棋棋盘尺寸、匹配入场费与对局结算规则配置模块。
 */
public final class GomokuConfigModule implements IConfigModule {
    private static volatile int boardSize = 15;
    private static volatile long matchEntryFee = 50L;
    private static volatile long winRewardBeans = 0L;
    private static volatile long drawRefundBeans = 0L;
    private static volatile int scoreWinDelta = 10;
    private static volatile int scoreLoseDelta = -10;
    private static volatile int scoreDrawDelta = 0;

    public static int getBoardSize() {
        return boardSize;
    }

    public static long getMatchEntryFee() {
        return matchEntryFee;
    }

    public static long getWinRewardBeans() {
        return winRewardBeans;
    }

    public static long getDrawRefundBeans() {
        return drawRefundBeans;
    }

    public static int getScoreWinDelta() {
        return scoreWinDelta;
    }

    public static int getScoreLoseDelta() {
        return scoreLoseDelta;
    }

    public static int getScoreDrawDelta() {
        return scoreDrawDelta;
    }

    @Override
    public void loadConfig(Tables tables) {
        GlobalConfig globalConfig = tables.getTbGlobalConfig().data();
        int boardSizeTmp = globalConfig.boardSize;
        long matchEntryFeeTmp = globalConfig.matchEntryFee;
        long winRewardBeansTmp = globalConfig.winRewardBeans;
        long drawRefundBeansTmp = globalConfig.drawRefundBeans;
        int scoreWinDeltaTmp = globalConfig.scoreWinDelta;
        int scoreLoseDeltaTmp = globalConfig.scoreLoseDelta;
        int scoreDrawDeltaTmp = globalConfig.scoreDrawDelta;
        if (boardSizeTmp <= 0) {
            throw new IllegalArgumentException("棋盘边长必须大于零: " + boardSizeTmp);
        }
        if (matchEntryFeeTmp < 0L) {
            throw new IllegalArgumentException("匹配入场费不能为负: " + matchEntryFeeTmp);
        }
        boardSize = boardSizeTmp;
        matchEntryFee = matchEntryFeeTmp;
        winRewardBeans = winRewardBeansTmp;
        drawRefundBeans = drawRefundBeansTmp;
        scoreWinDelta = scoreWinDeltaTmp;
        scoreLoseDelta = scoreLoseDeltaTmp;
        scoreDrawDelta = scoreDrawDeltaTmp;
    }
}
