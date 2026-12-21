package game.common.modules.chat.config;

import game.common.modules.config.model.IConfigModule;
import game.common.xls.GlobalConfig;
import game.common.xls.Tables;

/*
 功能：多频道聊天容量与长度限制配置模块。
 */
public final class ChatConfigModule implements IConfigModule {
    private static volatile int historyLimit = 50;
    private static volatile int maxContentLen = 200;

    public static int getHistoryLimit() {
        return historyLimit;
    }

    public static int getMaxContentLen() {
        return maxContentLen;
    }

    @Override
    public void loadConfig(Tables tables) {
        GlobalConfig global = tables.getTbGlobalConfig().data();
        if (global.chatHistoryLimit <= 0 || global.chatMaxContentLen <= 0) {
            throw new IllegalArgumentException("ChatConfigModule 配置非法");
        }
        historyLimit = global.chatHistoryLimit;
        maxContentLen = global.chatMaxContentLen;
    }
}
