package game;

import game.common.nacos.GameServerType;
import game.common.nacos.NodeId;
import game.common.nacos.NodeKind;
import game.common.nacos.NodeInfo;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/*
 功能：Application 启动参数解析测试——验证仅支持 --key=value 格式、默认参数、cross 跨服模式及非法参数 fail-fast 拒绝。
 */
class ApplicationArgsTest {
    @Test
    void parsesNormalAndCrossGameArgsStrictly() {
        Application.LaunchOptions defaultGame = Application.parseArgs(new String[]{"--kind=game", "--id=2"});
        assertEquals(NodeKind.game, defaultGame.kind());
        assertEquals(new NodeId(2), defaultGame.nodeId());
        assertEquals(GameServerType.normal, defaultGame.serverType());
        assertEquals("game2", NodeInfo.resolveProcessName(defaultGame.kind(), defaultGame.nodeId(), defaultGame.serverType()));

        Application.LaunchOptions crossGame = Application.parseArgs(new String[]{
                "--kind=game",
                "--id=101",
                "--serverType=cross"
        });
        assertEquals(NodeKind.game, crossGame.kind());
        assertEquals(new NodeId(101), crossGame.nodeId());
        assertEquals(GameServerType.cross, crossGame.serverType());
        assertEquals("cross1", NodeInfo.resolveProcessName(crossGame.kind(), crossGame.nodeId(), crossGame.serverType()));

        Application.LaunchOptions portal = Application.parseArgs(new String[]{"--kind=portal"});
        assertEquals(NodeKind.portal, portal.kind());
        assertEquals(new NodeId(1), portal.nodeId());
        assertNull(portal.serverType());
    }

    @Test
    void rejectsSpaceSeparatedAndUnsupportedArgs() {
        assertThrows(IllegalArgumentException.class, () -> Application.parseArgs(new String[]{"--kind", "game"}));
        assertThrows(IllegalArgumentException.class, () -> Application.parseArgs(new String[]{"--kind=map", "--id=1"}));
        assertThrows(IllegalArgumentException.class, () -> Application.parseArgs(new String[]{"--kind=portal", "--serverType=normal"}));
        assertThrows(IllegalArgumentException.class, () -> Application.parseArgs(new String[]{"--kind=center", "--serverType=cross"}));
        assertThrows(IllegalArgumentException.class, () -> Application.parseArgs(new String[]{"--kind=game", "--serverType=unknown"}));
        assertThrows(IllegalArgumentException.class, () -> Application.parseArgs(new String[]{"--kind=game", "--id=0"}));
        assertThrows(IllegalArgumentException.class, () -> Application.parseArgs(new String[]{"--kind=game", "--unknown=1"}));
        assertThrows(IllegalArgumentException.class, () -> Application.parseArgs(new String[]{}));
    }
}
