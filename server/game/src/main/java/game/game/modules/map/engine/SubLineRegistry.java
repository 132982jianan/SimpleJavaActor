package game.game.modules.map.engine;

import game.common.modules.legend.config.LegendConfigModule;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.MapConfig;
import game.proto.ErrorCode;
import game.proto.MapLineInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/*
 功能：静态地图分线统一调度与回收引擎（本服 Game 与跨服 Map 共用；参考 rj_server SubLineManager 并修复其查询副作用、并发预占竞态、复活销毁中场景与回收循环 5 大缺陷）。
 */
public final class SubLineRegistry {
    private static final Logger logger = LoggerFactory.getLogger(SubLineRegistry.class);
    // 分线入图预占令牌的自动过期时长（毫秒）
    private static final long RESERVATION_TTL_MILLIS = 15_000L;

    // 分线 Actor 启动与回收生命周期回调
    private final ISubLineLifecycleCallback lifecycleCallback;
    // 保护全部分线槽位状态与并发预占的互斥锁
    private final ReentrantLock lock = new ReentrantLock();
    // 单调递增的预占令牌发号器
    private final AtomicLong tokenSeq = new AtomicLong(1L);
    // 地图 ID 到分线有序槽位表（按 lineId 升序）的映射
    private final Map<Integer, TreeMap<Integer, SubLineSlot>> mapId2LineSlotsMap = new HashMap<>();

    public SubLineRegistry(ISubLineLifecycleCallback lifecycleCallback) {
        this.lifecycleCallback = lifecycleCallback;
    }

    /*
     功能：启动时按 MapConfig.initLines 预创建并激活基础常驻分线。
     */
    public void initBaseLines(MapConfig mapConfig) {
        if (mapConfig == null || mapConfig.isCopy != 0) {
            return;
        }
        int initLines = MapLineIdCodec.resolveInitLines(mapConfig);
        long nowMillis = GameClock.nowMillis();
        List<SubLineSlot> toStart = new ArrayList<>(initLines);
        lock.lock();
        try {
            TreeMap<Integer, SubLineSlot> lineId2SlotMap = mapId2LineSlotsMap.computeIfAbsent(
                    mapConfig.id, ignored -> new TreeMap<>()
            );
            for (int lineId = MapLineIdCodec.LINE_START; lineId <= initLines; lineId++) {
                long mapIndex = MapLineIdCodec.encodeStaticMapIndex(mapConfig.id, lineId);
                SubLineSlot slot = lineId2SlotMap.computeIfAbsent(
                        lineId, key -> new SubLineSlot(mapConfig.id, key, mapIndex, nowMillis)
                );
                slot.markActivated(nowMillis);
                toStart.add(slot);
            }
        } finally {
            lock.unlock();
        }
        for (SubLineSlot slot : toStart) {
            boolean started = lifecycleCallback.ensureMapActorStarted(slot.getMapId(), slot.getLineId(), slot.getMapIndex());
            if (!started) {
                logger.warn("初始化静态地图基础分线失败: mapId={}, lineId={}, mapIndex={}",
                        slot.getMapId(), slot.getLineId(), slot.getMapIndex());
            }
        }
    }

    /*
     功能：原子选线、按需动态扩线并颁发带 TTL 的预占令牌（锁外启动 Actor，杜绝锁内阻塞与 TOCTOU 超载）。
     */
    public SubLineRouteResult routeAndReserve(
            int mapId,
            int preferredLineId,
            boolean requireExactLine,
            boolean ignoreLoad
    ) {
        MapConfig mapConfig = LegendConfigModule.getMap(mapId);
        if (mapConfig == null || mapConfig.isCopy != 0) {
            return SubLineRouteResult.fail(ErrorCode.MapNotFound, mapId);
        }
        if (requireExactLine && preferredLineId <= 0) {
            return SubLineRouteResult.fail(ErrorCode.ErrInvalidParam, mapId);
        }
        if (requireExactLine && !MapLineIdCodec.supportsSubLine(mapConfig)) {
            return SubLineRouteResult.fail(ErrorCode.MapLineNotSupported, mapId);
        }

        int maxLines = MapLineIdCodec.resolveMaxLines(mapConfig);
        int lineMaxPlayers = MapLineIdCodec.resolveLineMaxPlayers(mapConfig);
        boolean autoSubline = mapConfig.autoSubline == 1;
        long nowMillis = GameClock.nowMillis();
        long token = tokenSeq.getAndIncrement();

        SubLineSlot chosenSlot = null;
        boolean needStartActor = false;
        boolean reactivatedOrNew = false;
        ErrorCode failCode = null;

        lock.lock();
        try {
            TreeMap<Integer, SubLineSlot> lineId2SlotMap = mapId2LineSlotsMap.computeIfAbsent(
                    mapId, ignored -> new TreeMap<>()
            );

            // 1. 严格指定分线（手动切线或强制跟队）
            if (requireExactLine) {
                SubLineSlot exact = lineId2SlotMap.get(preferredLineId);
                if (exact == null || exact.getState() != SubLineState.ACTIVE) {
                    failCode = ErrorCode.MapLineNotFound;
                } else if (!ignoreLoad && exact.isFull(lineMaxPlayers, nowMillis)) {
                    failCode = ErrorCode.MapLineFull;
                } else {
                    chosenSlot = exact;
                }
            } else {
                // 2. 优先尝试期望分线（如重登回原线或进入队长所在分线）
                if (preferredLineId > 0) {
                    SubLineSlot preferred = lineId2SlotMap.get(preferredLineId);
                    if (preferred != null && preferred.getState() == SubLineState.ACTIVE) {
                        if (ignoreLoad || !preferred.isFull(lineMaxPlayers, nowMillis)) {
                            chosenSlot = preferred;
                        }
                    }
                }

                // 3. 按线号从小到大选择第一条未满的活跃分线
                if (chosenSlot == null) {
                    for (int lineId = MapLineIdCodec.LINE_START; lineId <= maxLines; lineId++) {
                        SubLineSlot slot = lineId2SlotMap.get(lineId);
                        if (slot != null && slot.getState() == SubLineState.ACTIVE
                                && !slot.isFull(lineMaxPlayers, nowMillis)) {
                            chosenSlot = slot;
                            break;
                        }
                    }
                }

                // 4. 自动扩线：优先复用最小编号 INACTIVE（绝不复用 DESTROYING），其次创建新线
                if (chosenSlot == null && autoSubline) {
                    for (int lineId = MapLineIdCodec.LINE_START; lineId <= maxLines; lineId++) {
                        SubLineSlot slot = lineId2SlotMap.get(lineId);
                        if (slot == null) {
                            long mapIndex = MapLineIdCodec.encodeStaticMapIndex(mapId, lineId);
                            slot = new SubLineSlot(mapId, lineId, mapIndex, nowMillis);
                            lineId2SlotMap.put(lineId, slot);
                            chosenSlot = slot;
                            needStartActor = true;
                            reactivatedOrNew = true;
                            break;
                        }
                        if (slot.getState() == SubLineState.INACTIVE) {
                            slot.markActivated(nowMillis);
                            chosenSlot = slot;
                            needStartActor = true;
                            reactivatedOrNew = true;
                            break;
                        }
                    }
                }

                // 5. 若所有分线已达上限且全满：仅在 ignoreLoad 或至少存在 1 条活跃线时兜底选人数最少的活跃线
                if (chosenSlot == null) {
                    if (ignoreLoad) {
                        chosenSlot = findLeastLoadedActiveSlot(lineId2SlotMap, nowMillis);
                    }
                    if (chosenSlot == null) {
                        // 自动进图时若配置满额则按 rj 思路返回爆满，或非自动分线但 1 线未建则兜底创建 1 线
                        SubLineSlot lineOne = lineId2SlotMap.get(MapLineIdCodec.LINE_START);
                        if (lineOne == null) {
                            long mapIndex = MapLineIdCodec.encodeStaticMapIndex(mapId, MapLineIdCodec.LINE_START);
                            lineOne = new SubLineSlot(mapId, MapLineIdCodec.LINE_START, mapIndex, nowMillis);
                            lineId2SlotMap.put(MapLineIdCodec.LINE_START, lineOne);
                            chosenSlot = lineOne;
                            needStartActor = true;
                            reactivatedOrNew = true;
                        } else if (lineOne.getState() == SubLineState.INACTIVE) {
                            lineOne.markActivated(nowMillis);
                            chosenSlot = lineOne;
                            needStartActor = true;
                            reactivatedOrNew = true;
                        } else {
                            failCode = ErrorCode.MapLineFull;
                        }
                    }
                }
            }

            if (chosenSlot != null) {
                chosenSlot.addReservation(token, nowMillis + RESERVATION_TTL_MILLIS, nowMillis);
                if (!needStartActor) {
                    // 防御性保证目标分线 Actor 就绪（对并发刚激活的动态分线同样幂等）
                    needStartActor = true;
                }
            }
        } finally {
            lock.unlock();
        }

        if (failCode != null || chosenSlot == null) {
            return SubLineRouteResult.fail(failCode != null ? failCode : ErrorCode.MapLineNotFound, mapId);
        }

        if (needStartActor) {
            boolean started = lifecycleCallback.ensureMapActorStarted(
                    chosenSlot.getMapId(),
                    chosenSlot.getLineId(),
                    chosenSlot.getMapIndex()
            );
            if (!started) {
                releaseReservationOnStartFailure(chosenSlot.getMapId(), chosenSlot.getLineId(), token, reactivatedOrNew);
                return SubLineRouteResult.fail(ErrorCode.ErrServerBusy, mapId);
            }
        }

        if (reactivatedOrNew) {
            logger.info("静态地图动态开启分线成功: mapId={}, lineId={}, mapIndex={}",
                    chosenSlot.getMapId(), chosenSlot.getLineId(), chosenSlot.getMapIndex());
        }
        return new SubLineRouteResult(
                ErrorCode.ErrOk,
                chosenSlot.getMapId(),
                chosenSlot.getLineId(),
                chosenSlot.getMapIndex(),
                token
        );
    }

    /*
     功能：纯只读查询指定地图所有活跃分线摘要（修复 rj_server 查询时误关闭无人分线的副作用 Bug）。
     */
    public List<MapLineInfo> queryActiveLines(int mapId) {
        MapConfig mapConfig = LegendConfigModule.getMap(mapId);
        if (mapConfig == null || mapConfig.isCopy != 0) {
            return List.of();
        }
        int lineMaxPlayers = MapLineIdCodec.resolveLineMaxPlayers(mapConfig);
        GlobalConfig globalConfig = LegendConfigModule.getGlobal();
        int heavyRatio = globalConfig != null && globalConfig.subLineHeavyRatio > 0
                ? globalConfig.subLineHeavyRatio
                : 60;
        long nowMillis = GameClock.nowMillis();

        lock.lock();
        try {
            TreeMap<Integer, SubLineSlot> lineId2SlotMap = mapId2LineSlotsMap.get(mapId);
            if (lineId2SlotMap == null || lineId2SlotMap.isEmpty()) {
                return List.of();
            }
            List<MapLineInfo> result = new ArrayList<>(lineId2SlotMap.size());
            for (SubLineSlot slot : lineId2SlotMap.values()) {
                if (slot.getState() != SubLineState.ACTIVE) {
                    continue;
                }
                result.add(slot.toProto(lineMaxPlayers, heavyRatio, nowMillis));
            }
            return result;
        } finally {
            lock.unlock();
        }
    }

    /*
     功能：核销或释放分线预占令牌（玩家进图成功或进图失败回滚时调用）。
     */
    public boolean releaseReservation(int mapId, int lineId, long token) {
        if (token <= 0L) {
            return false;
        }
        long nowMillis = GameClock.nowMillis();
        lock.lock();
        try {
            TreeMap<Integer, SubLineSlot> lineId2SlotMap = mapId2LineSlotsMap.get(mapId);
            if (lineId2SlotMap == null) {
                return false;
            }
            SubLineSlot slot = lineId2SlotMap.get(lineId);
            if (slot == null) {
                return false;
            }
            return slot.removeReservation(token, nowMillis);
        } finally {
            lock.unlock();
        }
    }

    /*
     功能：由 MapWorldEngine 回调同步单条分线的实时在线人数与 Boss 存活状态。
     */
    public void updateRuntimeState(
            int mapId,
            int lineId,
            int onlineCount,
            boolean hasBoss,
            boolean bossAlive,
            String bossName,
            long bossRespawnAtMillis
    ) {
        if (lineId <= 0) {
            return;
        }
        long nowMillis = GameClock.nowMillis();
        lock.lock();
        try {
            TreeMap<Integer, SubLineSlot> lineId2SlotMap = mapId2LineSlotsMap.get(mapId);
            if (lineId2SlotMap == null) {
                return;
            }
            SubLineSlot slot = lineId2SlotMap.get(lineId);
            if (slot == null) {
                return;
            }
            slot.updateRuntimeState(onlineCount, hasBoss, bossAlive, bossName, bossRespawnAtMillis, nowMillis);
        } finally {
            lock.unlock();
        }
    }

    /*
     功能：周期回收超出基础线且无人、无预占、过保护期且空闲超时的动态分线（修复 rj_server 提前 break/return 与漏检 preEnterCounter 的缺陷）。
     */
    public int collectIdleDynamicLines(long nowMillis) {
        GlobalConfig globalConfig = LegendConfigModule.getGlobal();
        long protectMillis = Math.max(1, globalConfig.subLineProtectSec) * 1000L;
        long idleRecycleMillis = Math.max(1, globalConfig.subLineIdleRecycleSec) * 1000L;

        List<SubLineSlot> toRecycle = new ArrayList<>();
        lock.lock();
        try {
            for (Map.Entry<Integer, TreeMap<Integer, SubLineSlot>> entry : mapId2LineSlotsMap.entrySet()) {
                int mapId = entry.getKey();
                MapConfig mapConfig = LegendConfigModule.getMap(mapId);
                if (mapConfig == null || mapConfig.isCopy != 0 || mapConfig.autoSubline != 1) {
                    continue;
                }
                int initLines = MapLineIdCodec.resolveInitLines(mapConfig);
                TreeMap<Integer, SubLineSlot> lineId2SlotMap = entry.getValue();
                for (SubLineSlot slot : lineId2SlotMap.values()) {
                    if (slot.getLineId() <= initLines) {
                        continue;
                    }
                    if (slot.getState() != SubLineState.ACTIVE) {
                        continue;
                    }
                    slot.purgeExpiredReservations(nowMillis);
                    if (slot.getOnlineCount() > 0 || slot.getActiveReservationCount(nowMillis) > 0) {
                        continue;
                    }
                    if (nowMillis - slot.getCreatedAtMillis() < protectMillis) {
                        continue;
                    }
                    long emptySince = slot.getEmptySinceMillis();
                    if (emptySince <= 0L || nowMillis - emptySince < idleRecycleMillis) {
                        continue;
                    }
                    slot.setState(SubLineState.DESTROYING);
                    toRecycle.add(slot);
                }
            }
        } finally {
            lock.unlock();
        }

        for (SubLineSlot slot : toRecycle) {
            logger.info("回收空闲动态分线: mapId={}, lineId={}, mapIndex={}",
                    slot.getMapId(), slot.getLineId(), slot.getMapIndex());
            lifecycleCallback.shutdownMapActor(
                    slot.getMapId(),
                    slot.getLineId(),
                    slot.getMapIndex(),
                    "动态分线空闲超时自动回收"
            );
        }
        return toRecycle.size();
    }

    /*
     功能：当分线 Actor 完成关闭后由关闭钩子回调，将 DESTROYING 槽位安全复位为 INACTIVE。
     */
    public void onMapActorClosed(int mapId, int lineId) {
        if (lineId <= 0) {
            return;
        }
        lock.lock();
        try {
            TreeMap<Integer, SubLineSlot> lineId2SlotMap = mapId2LineSlotsMap.get(mapId);
            if (lineId2SlotMap == null) {
                return;
            }
            SubLineSlot slot = lineId2SlotMap.get(lineId);
            if (slot != null) {
                slot.clearOnClosed();
            }
        } finally {
            lock.unlock();
        }
    }

    private void releaseReservationOnStartFailure(int mapId, int lineId, long token, boolean reactivatedOrNew) {
        long nowMillis = GameClock.nowMillis();
        lock.lock();
        try {
            TreeMap<Integer, SubLineSlot> lineId2SlotMap = mapId2LineSlotsMap.get(mapId);
            if (lineId2SlotMap == null) {
                return;
            }
            SubLineSlot slot = lineId2SlotMap.get(lineId);
            if (slot == null) {
                return;
            }
            slot.removeReservation(token, nowMillis);
            if (reactivatedOrNew && slot.getOnlineCount() <= 0 && slot.getActiveReservationCount(nowMillis) == 0) {
                slot.setState(SubLineState.INACTIVE);
            }
        } finally {
            lock.unlock();
        }
    }

    private SubLineSlot findLeastLoadedActiveSlot(TreeMap<Integer, SubLineSlot> lineId2SlotMap, long nowMillis) {
        return lineId2SlotMap.values().stream()
                .filter(slot -> slot.getState() == SubLineState.ACTIVE)
                .min(Comparator.comparingInt((SubLineSlot slot) -> slot.getEffectivePlayerCount(nowMillis))
                        .thenComparingInt(SubLineSlot::getLineId))
                .orElse(null);
    }
}
