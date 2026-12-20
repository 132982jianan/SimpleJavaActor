package game.common.modules.player.config;

import game.common.modules.config.model.IConfigModule;
import game.common.xls.GlobalConfig;
import game.common.xls.Tables;

/*
 功能：玩家初始资产（初始豆子与初始积分）配置模块。
 */
public final class PlayerConfigModule implements IConfigModule {
    private static volatile long initBeans = 1000L;
    private static volatile int initScore = 1000;

    public static long getInitBeans() {
        return initBeans;
    }

    public static int getInitScore() {
        return initScore;
    }

    @Override
    public void loadConfig(Tables tables) {
        GlobalConfig globalConfig = tables.getTbGlobalConfig().data();
        long initBeansTmp = globalConfig.initBeans;
        int initScoreTmp = globalConfig.initScore;
        if (initBeansTmp < 0L || initScoreTmp < 0) {
            throw new IllegalArgumentException("玩家初始豆数、初始积分不能为负");
        }
        initBeans = initBeansTmp;
        initScore = initScoreTmp;
    }
}
