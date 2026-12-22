package game.game.modules.map.engine;

import game.common.xls.MapConfig;

/*
 功能：静态地图分线实例 ID 编解码工具（沿用 rj_server 位移编码：高 32 位为 lineId，低 32 位为 mapId），与动态副本发号彻底隔离。
 */
public final class MapLineIdCodec {
    // 静态分线起始线号
    public static final int LINE_START = 1;

    private MapLineIdCodec() {
    }

    /*
     功能：将静态地图 ID 与分线号编码为全局唯一 mapIndex。
     */
    public static long encodeStaticMapIndex(int mapId, int lineId) {
        int safeLine = Math.max(LINE_START, lineId);
        return (((long) safeLine) << 32) | (mapId & 0xFFFFFFFFL);
    }

    /*
     功能：从静态分线 mapIndex 中解析出地图配置 ID。
     */
    public static int extractMapId(long mapIndex) {
        return (int) (mapIndex & 0xFFFFFFFFL);
    }

    /*
     功能：从静态分线 mapIndex 中解析出分线号。
     */
    public static int extractLineId(long mapIndex) {
        return (int) (mapIndex >>> 32);
    }

    /*
     功能：判断地图配置是否支持静态分线系统。
     */
    public static boolean supportsSubLine(MapConfig cfg) {
        return cfg != null && cfg.isCopy == 0 && cfg.maxLines > 0;
    }

    /*
     功能：解析启动预开基础分线数量（限制在 1..maxLines 之间）。
     */
    public static int resolveInitLines(MapConfig cfg) {
        if (!supportsSubLine(cfg)) {
            return 1;
        }
        int max = Math.max(1, cfg.maxLines);
        int init = Math.max(1, cfg.initLines);
        return Math.min(init, max);
    }

    /*
     功能：解析地图允许开启的最大分线数上限。
     */
    public static int resolveMaxLines(MapConfig cfg) {
        if (!supportsSubLine(cfg)) {
            return 1;
        }
        return Math.max(1, cfg.maxLines);
    }

    /*
     功能：解析单条分线的满载人数阈值。
     */
    public static int resolveLineMaxPlayers(MapConfig cfg) {
        if (cfg == null || cfg.lineMaxPlayers <= 0) {
            return 50;
        }
        return cfg.lineMaxPlayers;
    }
}
