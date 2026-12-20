package game.common.modules.chat.config;

import game.common.modules.config.model.IConfigModule;
import game.common.xls.GlobalConfig;
import game.common.xls.Tables;

/*
 功能：房间聊天消息长度和内存保留历史条数配置模块。
 */
public final class ChatConfigModule implements IConfigModule {
    private static volatile int chatHistoryLimit = 50;
    private static volatile int chatMaxContentLen = 200;

    public static int getChatHistoryLimit() {
        return chatHistoryLimit;
    }

    public static int getChatMaxContentLen() {
        return chatMaxContentLen;
    }

    @Override
    public void loadConfig(Tables tables) {
        GlobalConfig globalConfig = tables.getTbGlobalConfig().data();
        int chatHistoryLimitTmp = globalConfig.chatHistoryLimit;
        int chatMaxContentLenTmp = globalConfig.chatMaxContentLen;
        if (chatMaxContentLenTmp < 0 || chatHistoryLimitTmp < 0) {
            throw new IllegalArgumentException("聊天长度和历史条数不能为负");
        }
        chatHistoryLimit = chatHistoryLimitTmp;
        chatMaxContentLen = chatMaxContentLenTmp;
    }
}
