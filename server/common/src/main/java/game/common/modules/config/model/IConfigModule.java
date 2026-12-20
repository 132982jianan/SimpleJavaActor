package game.common.modules.config.model;

import game.common.xls.Tables;

/*
 功能：领域 Luban 配置模块接口，由 ConfigManager 在启动与热重载时统一调用。
 */
public interface IConfigModule {
    void loadConfig(Tables tables);
}
