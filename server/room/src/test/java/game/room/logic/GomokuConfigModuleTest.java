package game.room.logic;

import game.common.modules.config.config.GlobalConfigModule;
import game.common.modules.config.manager.ConfigManager;
import game.common.modules.gomoku.config.GomokuConfigModule;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/*
 功能：验证 Room 节点可直接从 common 加载 Luban 配置表并正确初始化 GomokuConfigModule。
 */
class GomokuConfigModuleTest {
    @Test
    void gomokuBoardSizeIsLoadedFromCommonWithoutScanningRoomNode() {
        new ConfigManager().load();
        assertEquals(GlobalConfigModule.getGlobal().boardSize, GomokuConfigModule.getBoardSize());
    }
}
