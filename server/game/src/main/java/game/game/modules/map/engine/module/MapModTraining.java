package game.game.modules.map.engine.module;

import game.common.time.GameClock;
import game.game.modules.map.engine.MapDummyEntity;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.proto.ChatChannel;
import game.proto.ChatMessage;
import game.proto.ChatMessagePush;
import game.proto.MapEntityChangePush;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import lombok.Getter;

/*
 功能：战斗测试木桩与 DPS 统计组件（比奇城安全区东侧常驻 1 单体 + 3 群攻木桩，全图支持 GM 临时召唤木桩与脱战 5 秒回满结算 DPS）。
 */
public final class MapModTraining extends AbsMapModule {
    private static final long OUT_OF_COMBAT_RESET_MS = 5_000L;
    private static final long TEMP_DUMMY_DURATION_MS = 5 * 60_000L;

    @Getter
    public static final class DpsSession {
        private final long roleId;
        private final int sectorId;
        private long firstHitMillis;
        private long lastHitMillis;
        private long totalDamage;
        private int hitCount;

        public DpsSession(long roleId, int sectorId, long nowMillis) {
            this.roleId = roleId;
            this.sectorId = sectorId;
            this.firstHitMillis = nowMillis;
            this.lastHitMillis = nowMillis;
        }

        public void record(int damage, long nowMillis) {
            this.totalDamage += damage;
            this.hitCount++;
            this.lastHitMillis = nowMillis;
        }

        public double computeDps() {
            long spanMs = Math.max(1000L, lastHitMillis - firstHitMillis);
            return totalDamage / (spanMs / 1000.0);
        }

        public long getDurationMillis() {
            return Math.max(1000L, lastHitMillis - firstHitMillis);
        }
    }

    @Getter
    private final List<MapDummyEntity> dummies = new ArrayList<>();
    private final Map<Long, DpsSession> roleId2DpsMap = new HashMap<>();

    public MapModTraining(MapWorldEngine scene) {
        super(scene);
    }

    @Override
    public void onInit(long nowMillis) {
        // 比奇主城（mapId=1 非跨服）安全区东侧外常驻刷出 1 个单体测试木桩 + 3 个群攻木桩群
        if (scene.getMapId() == 1 && !scene.isCrossMap()) {
            spawnDummyInternal("单体测试木桩", 1800, 1856, false, 0L, nowMillis);
            spawnDummyInternal("群攻木桩·甲", 1980, 1766, false, 0L, nowMillis);
            spawnDummyInternal("群攻木桩·乙", 1980, 1946, false, 0L, nowMillis);
            spawnDummyInternal("群攻木桩·丙", 2120, 1856, false, 0L, nowMillis);
        }
    }

    @Override
    public void onPlayerLeave(MapPlayerEntity player, long nowMillis) {
        roleId2DpsMap.remove(player.getRoleId());
    }

    @Override
    public void onTick(long nowMillis, int deltaMillis) {
        // 1. 脱战 5 秒自动回满木桩血量并清理过期临时 GM 木桩
        if (!dummies.isEmpty()) {
            Iterator<MapDummyEntity> it = dummies.iterator();
            while (it.hasNext()) {
                MapDummyEntity dummy = it.next();
                if (dummy.isTemporary() && dummy.getExpireAtMillis() > 0L && nowMillis >= dummy.getExpireAtMillis()) {
                    it.remove();
                    removeDummyFromScene(dummy);
                    continue;
                }
                if (dummy.getLastDamagedAtMillis() > 0L
                        && nowMillis - dummy.getLastDamagedAtMillis() >= OUT_OF_COMBAT_RESET_MS) {
                    dummy.resetFull();
                    dummy.getBuffs().clearAllCombatBuffs(scene, nowMillis);
                    scene.getModAoi().broadcastEntityStat(dummy);
                }
            }
        }

        // 2. 玩家脱战 5 秒自动在系统聊天框输出本次打桩 DPS 总结并重置统计
        if (!roleId2DpsMap.isEmpty()) {
            Iterator<Map.Entry<Long, DpsSession>> dpsIt = roleId2DpsMap.entrySet().iterator();
            while (dpsIt.hasNext()) {
                DpsSession session = dpsIt.next().getValue();
                if (nowMillis - session.getLastHitMillis() >= OUT_OF_COMBAT_RESET_MS) {
                    dpsIt.remove();
                    String summary = String.format(
                            "【木桩战报】脱战结算：总伤害 %d（%d 跳），持续 %.1f 秒，平均 DPS：%.1f",
                            session.getTotalDamage(),
                            session.getHitCount(),
                            session.getDurationMillis() / 1000.0,
                            session.computeDps()
                    );
                    pushSystemTip(session.roleId, session.sectorId, summary, nowMillis);
                }
            }
        }
    }

    public void recordDummyDamage(MapPlayerEntity attacker, MapDummyEntity dummy, int damage, long nowMillis) {
        if (attacker == null || damage <= 0) {
            return;
        }
        DpsSession session = roleId2DpsMap.computeIfAbsent(
                attacker.getRoleId(),
                ignored -> new DpsSession(attacker.getRoleId(), attacker.getSectorId(), nowMillis)
        );
        session.record(damage, nowMillis);
    }

    /*
     功能：GM 命令在玩家脚下周围召唤指定数量临时测试木桩（5 分钟后自动消失）。
     */
    public String spawnTempDummies(MapPlayerEntity player, int count, long nowMillis) {
        int actualCount = Math.max(1, Math.min(5, count));
        for (int i = 0; i < actualCount; i++) {
            double angle = (2.0 * Math.PI * i) / actualCount;
            double offsetDist = actualCount == 1 ? 110.0 : 140.0;
            double x = player.getX() + Math.cos(angle) * offsetDist;
            double y = player.getY() + Math.sin(angle) * offsetDist;
            spawnDummyInternal("临时木桩#" + (i + 1), x, y, true, nowMillis + TEMP_DUMMY_DURATION_MS, nowMillis);
        }
        return "已在附近召唤 " + actualCount + " 个测试木桩（HP=100000，5 分钟后消失）";
    }

    /*
     功能：GM 命令查看或重置当前玩家的木桩累计伤害与 DPS 统计。
     */
    public String queryOrResetDps(MapPlayerEntity player, boolean reset) {
        if (reset) {
            roleId2DpsMap.remove(player.getRoleId());
            return "已重置你的木桩 DPS 伤害统计";
        }
        DpsSession session = roleId2DpsMap.get(player.getRoleId());
        if (session == null) {
            return "当前无活跃木桩伤害记录（攻击比奇城东侧或 GM 召唤的木桩即可开始统计）";
        }
        return String.format(
                "当前木桩统计：总伤害 %d（%d 跳），持续 %.1f 秒，平均 DPS：%.1f",
                session.getTotalDamage(),
                session.getHitCount(),
                session.getDurationMillis() / 1000.0,
                session.computeDps()
        );
    }

    private void spawnDummyInternal(String name, double rawX, double rawY, boolean temporary, long expireAt, long nowMillis) {
        double[] pos = scene.getModAoi().getGrid().findNearestWalkable(rawX, rawY);
        MapDummyEntity dummy = new MapDummyEntity(
                scene.getModObjs().allocateEntityId(), name, pos[0], pos[1], temporary, expireAt
        );
        dummies.add(dummy);
        scene.getModObjs().addDummy(dummy);
        List<MapPlayerEntity> watchers = scene.getModAoi().addObject(dummy);
        if (!watchers.isEmpty()) {
            scene.getModAoi().sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addAddEntities(dummy.toProto(nowMillis))
                    .build(), 0L);
        }
    }

    private void removeDummyFromScene(MapDummyEntity dummy) {
        dummy.getBuffs().clearAllOnLeave(scene);
        scene.getEventBus().clearEntity(dummy.getEntityId());
        scene.getModObjs().removeDummy(dummy);
        List<MapPlayerEntity> watchers = scene.getModAoi().removeObject(dummy);
        if (!watchers.isEmpty()) {
            scene.getModAoi().sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addDelEntityIds(dummy.getEntityId())
                    .build(), 0L);
        }
    }

    private void pushSystemTip(long roleId, int sectorId, String content, long nowMillis) {
        ChatMessage msg = ChatMessage.newBuilder()
                .setMessageId(GameClock.nowMillis())
                .setChannel(ChatChannel.ChatSystem)
                .setSenderId(0L)
                .setSenderName("战斗统计")
                .setContent(content)
                .setSentAtMillis(nowMillis)
                .build();
        scene.getTransport().sendToPlayer(roleId, sectorId, ChatMessagePush.newBuilder().setMessage(msg).build());
    }
}
