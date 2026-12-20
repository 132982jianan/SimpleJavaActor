package game.common.modules.config.config;

import game.common.modules.config.annotation.ConfigModule;
import game.common.modules.config.model.IConfigModule;
import game.common.xls.GlobalConfig;
import game.common.xls.Tables;

/*
 功能：全局竖表常量配置模块（order = 0，最先加载），直接暴露 Luban 生成的 GlobalConfig。
 */
@ConfigModule(order = 0)
public final class GlobalConfigModule implements IConfigModule {
    private static volatile GlobalConfig global;

    public static GlobalConfig getGlobal() {
        GlobalConfig current = global;
        if (current == null) {
            throw new IllegalStateException("GlobalConfigModule 尚未加载");
        }
        return current;
    }

    @Override
    public void loadConfig(Tables tables) {
        GlobalConfig globalTmp = tables.getTbGlobalConfig().data();
        if (globalTmp == null) {
            throw new IllegalStateException("GlobalConfig 竖表配置为空");
        }
        global = globalTmp;
    }
}
