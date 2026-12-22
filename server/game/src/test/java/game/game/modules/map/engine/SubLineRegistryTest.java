package game.game.modules.map.engine;

import game.common.modules.config.manager.ConfigManager;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.MapConfig;
import game.proto.ErrorCode;
import game.proto.MapLineInfo;
import game.proto.MapLineLoad;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：静态地图分线调度与回收引擎核心单测（覆盖基础线初始化、并发原子预占防超载、自动扩线、查询零副作用、禁止复活销毁中分线及动态分线回收）。
 */
class SubLineRegistryTest {
    @BeforeAll
    static void initConfigs() {
        new ConfigManager().load();
    }

    /*
     功能：验证位移编码与解码静态分线实例 ID 准确无冲突。
     */
    @Test
    void codecShouldEncodeAndDecodeStaticMapIndex() {
        long mapIndex = MapLineIdCodec.encodeStaticMapIndex(4, 12);
        assertEquals(4, MapLineIdCodec.extractMapId(mapIndex));
        assertEquals(12, MapLineIdCodec.extractLineId(mapIndex));
    }

    /*
     功能：验证基础线初始化、只读查询零副作用（修复 rj_server 查线误关无人 2 线 Bug）以及负载分级与 Boss 状态上报。
     */
    @Test
    void queryActiveLinesShouldBePureReadOnlyAndReportLoadAndBoss() {
        Set<Long> started = ConcurrentHashMap.newKeySet();
        SubLineRegistry registry = new SubLineRegistry(new ISubLineLifecycleCallback() {
            @Override
            public boolean ensureMapActorStarted(int mapId, int lineId, long mapIndex) {
                started.add(mapIndex);
                return true;
            }

            @Override
            public void shutdownMapActor(int mapId, int lineId, long mapIndex, String reason) {
                started.remove(mapIndex);
            }
        });

        MapConfig map2 = LegendConfigModule.getMap(2);
        registry.initBaseLines(map2);
        assertEquals(3, started.size());

        // 连续多次查询无人分线列表，2线/3线必须仍保持活跃（绝不出现 rj_server 查询关闭分线副作用）
        List<MapLineInfo> firstQuery = registry.queryActiveLines(2);
        List<MapLineInfo> secondQuery = registry.queryActiveLines(2);
        assertEquals(3, firstQuery.size());
        assertEquals(3, secondQuery.size());

        // 模拟 1 线负载达到繁忙（>=60%）且 Boss 存活
        registry.updateRuntimeState(2, 1, 25, true, true, "赤月恶魔", 0L);
        // 模拟 2 线达到满载（40/40）且 Boss 冷却中
        registry.updateRuntimeState(2, 2, 40, true, false, "赤月恶魔", 999999L);

        List<MapLineInfo> queried = registry.queryActiveLines(2);
        assertEquals(MapLineLoad.LineLoadHeavy, queried.get(0).getLoad());
        assertTrue(queried.get(0).getHasBoss());
        assertTrue(queried.get(0).getBossAlive());

        assertEquals(MapLineLoad.LineLoadFull, queried.get(1).getLoad());
        assertFalse(queried.get(1).getBossAlive());
        assertEquals(999999L, queried.get(1).getBossRespawnAtMillis());

        assertEquals(MapLineLoad.LineLoadLight, queried.get(2).getLoad());
    }

    /*
     功能：验证基础线全满时自动扩出第 4 线，且并发预占不会突破单线容量阈值（修复 rj_server TOCTOU 竞态）。
     */
    @Test
    void concurrentRouteShouldAutoExpandWithoutOvershoot() throws Exception {
        Set<Long> started = ConcurrentHashMap.newKeySet();
        SubLineRegistry registry = new SubLineRegistry(new ISubLineLifecycleCallback() {
            @Override
            public boolean ensureMapActorStarted(int mapId, int lineId, long mapIndex) {
                started.add(mapIndex);
                return true;
            }

            @Override
            public void shutdownMapActor(int mapId, int lineId, long mapIndex, String reason) {
                started.remove(mapIndex);
            }
        });

        MapConfig map2 = LegendConfigModule.getMap(2); // initLines=3, maxLines=10, lineMaxPlayers=40
        registry.initBaseLines(map2);
        // 填满 1/2/3 线至 39/40，总共仅剩 3 个空位，随后应自动扩出第 4 线
        registry.updateRuntimeState(2, 1, 39, false, false, "", 0L);
        registry.updateRuntimeState(2, 2, 39, false, false, "", 0L);
        registry.updateRuntimeState(2, 3, 39, false, false, "", 0L);

        List<SubLineRouteResult> results = new CopyOnWriteArrayList<>();
        try (ExecutorService pool = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> futures = new ArrayList<>();
            for (int i = 0; i < 10; i++) {
                futures.add(pool.submit(() -> results.add(registry.routeAndReserve(2, 0, false, false))));
            }
            for (Future<?> f : futures) {
                f.get();
            }
        }

        assertEquals(10, results.size());
        long line1Picked = results.stream().filter(r -> r.isOk() && r.lineId() == 1).count();
        long line2Picked = results.stream().filter(r -> r.isOk() && r.lineId() == 2).count();
        long line3Picked = results.stream().filter(r -> r.isOk() && r.lineId() == 3).count();
        long line4Picked = results.stream().filter(r -> r.isOk() && r.lineId() == 4).count();

        assertEquals(1, line1Picked);
        assertEquals(1, line2Picked);
        assertEquals(1, line3Picked);
        assertEquals(7, line4Picked);
        assertEquals(4, registry.queryActiveLines(2).size());
    }

    /*
     功能：验证动态分线在预占期间不被误回收、空闲超时后正确回收、销毁中绝不复活（修复 rj_server 回收与销毁竞态 Bug）。
     */
    @Test
    void recycleShouldRespectReservationsProtectTimeAndDestroyingState() {
        List<Integer> shutdownLines = new ArrayList<>();
        SubLineRegistry registry = new SubLineRegistry(new ISubLineLifecycleCallback() {
            @Override
            public boolean ensureMapActorStarted(int mapId, int lineId, long mapIndex) {
                return true;
            }

            @Override
            public void shutdownMapActor(int mapId, int lineId, long mapIndex, String reason) {
                shutdownLines.add(lineId);
            }
        });

        MapConfig map1 = LegendConfigModule.getMap(1); // initLines=3, lineMaxPlayers=50
        registry.initBaseLines(map1);
        registry.updateRuntimeState(1, 1, 50, false, false, "", 0L);
        registry.updateRuntimeState(1, 2, 50, false, false, "", 0L);
        registry.updateRuntimeState(1, 3, 50, false, false, "", 0L);

        // 触发自动扩出第 4 线（带 1 个活跃预占令牌）
        SubLineRouteResult line4Route = registry.routeAndReserve(1, 0, false, false);
        assertTrue(line4Route.isOk());
        assertEquals(4, line4Route.lineId());

        GlobalConfig global = LegendConfigModule.getGlobal();
        long now = GameClock.nowMillis();
        long farFuture = now + (Math.max(global.subLineProtectSec, global.subLineIdleRecycleSec) + 20L) * 1000L;

        // 预占令牌尚未释放且未过期（测试短时间点）：绝不能回收
        assertEquals(0, registry.collectIdleDynamicLines(now + 5_000L));
        // 释放预占后，仍在保护期内：不回收
        assertTrue(registry.releaseReservation(1, 4, line4Route.reservationToken()));
        assertEquals(0, registry.collectIdleDynamicLines(now + 10_000L));

        // 超过保护期 + 空闲回收期：精准回收第 4 线（基础 1/2/3 线保留）
        assertEquals(1, registry.collectIdleDynamicLines(farFuture));
        assertEquals(List.of(4), shutdownLines);

        // 处于 DESTROYING 且尚未触发 onMapActorClosed 期间，指定进入 4 线必须拒绝，绝不复活销毁中分线
        SubLineRouteResult tryDestroying = registry.routeAndReserve(1, 4, true, false);
        assertEquals(ErrorCode.MapLineNotFound, tryDestroying.code());

        // 自动扩线时应跳过 DESTROYING 的 4 线，分配第 5 线
        SubLineRouteResult autoSkip = registry.routeAndReserve(1, 0, false, false);
        assertTrue(autoSkip.isOk());
        assertEquals(5, autoSkip.lineId());

        // 当 4 线真正关闭完成后，再次自动扩线可安全复用 4 线
        registry.onMapActorClosed(1, 4);
        registry.updateRuntimeState(1, 5, 50, false, false, "", 0L);
        SubLineRouteResult reused4 = registry.routeAndReserve(1, 0, false, false);
        assertTrue(reused4.isOk());
        assertEquals(4, reused4.lineId());
    }
}
