package game.common.mapengine;

import com.google.protobuf.Message;
import game.common.modules.account.config.AccountConfigModule;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.ItemConfig;
import game.common.xls.MapConfig;
import game.common.xls.MapMonsterConfig;
import game.common.xls.MonsterConfig;
import game.common.xls.SkillConfig;
import game.proto.BossDamageEntry;
import game.proto.ChatMessage;
import game.proto.ChatMessagePush;
import game.proto.ErrorCode;
import game.proto.MapBossStatusPush;
import game.proto.MapBuffChangePush;
import game.proto.MapEnterResp;
import game.proto.MapEntity;
import game.proto.MapEntityChangePush;
import game.proto.MapEntityStatPush;
import game.proto.MapEntityType;
import game.proto.MapInspectPlayerResp;
import game.proto.MapMovePush;
import game.proto.MapPlayerDeadPush;
import game.proto.MapPoint;
import game.proto.MapSkillCastPush;
import game.proto.MapSkillOverPush;
import game.proto.MapSkillTickPush;
import game.proto.SkillHitEffect;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.MapActorMoveAsk;
import game.rpc.proto.MapActorRespawnAnswer;
import game.rpc.proto.MapActorUsePotionAnswer;
import game.rpc.proto.MapActorUseSkillAsk;
import game.rpc.proto.MapActorUseSkillAnswer;
import game.rpc.proto.MapPlayerInit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/*
 功能：传奇单图核心战斗与场景仿真引擎（由单个 MapActor 虚拟线程串行独占驱动，同时服务本服 map1/map2 与跨服 map3/map4）。
 */
public final class MapWorldEngine {
    public static final int CALLBACK_SYNC_STATE = 1;
    public static final int CALLBACK_EXP_AND_KILL = 2;
    public static final int CALLBACK_PICK_ITEM = 3;
    public static final int CALLBACK_CLEAR_EQUIP = 4;
    public static final int CALLBACK_SWITCH_MAP = 5;
    public static final int CALLBACK_BOSS_REWARD_MAIL = 6;

    private static final long DROP_LIFETIME_MILLIS = 30_000L;
    private static final long STUN_DURATION_MILLIS = 3_000L;
    private static final long DOT_TICK_INTERVAL_MILLIS = 500L;
    private static final int DOT_TOTAL_TICKS = 6;
    private static final long COPY_IDLE_EXPIRE_MILLIS = 60_000L;

    private final int mapId;
    private final long mapIndex;
    private final int lineId;
    private final boolean copyMap;
    private final boolean crossMap;
    private final Set<Long> allowedCopyRoleIdSet;
    private final MapGrid grid;
    private final TowerAOI towerAOI;
    private final IMapTransport transport;

    private int nextEntityId = 1;
    private final Map<Integer, MapEntityBase> entityId2EntityMap = new HashMap<>();
    private final Map<Long, MapPlayerEntity> roleId2PlayerMap = new HashMap<>();
    private final List<MapMonsterEntity> monsters = new ArrayList<>();
    private final List<MapDropItemEntity> dropItems = new ArrayList<>();
    private final List<ActiveDotZone> activeDotZones = new ArrayList<>();
    private final Set<Integer> stunnedEntityIdSet = new HashSet<>();

    private MapMonsterEntity worldBoss;
    private long lastBossBroadcastMillis;
    private long copyEmptySinceMillis;
    private boolean hadPlayerEntered;

    public MapWorldEngine(
            int mapId,
            long mapIndex,
            boolean copyMap,
            boolean crossMap,
            List<Long> allowedRoleIds,
            IMapTransport transport
    ) {
        this(
                mapId,
                mapIndex,
                copyMap ? 0 : Math.max(0, MapLineIdCodec.extractLineId(mapIndex)),
                copyMap,
                crossMap,
                allowedRoleIds,
                transport
        );
    }

    public MapWorldEngine(
            int mapId,
            long mapIndex,
            int lineId,
            boolean copyMap,
            boolean crossMap,
            List<Long> allowedRoleIds,
            IMapTransport transport
    ) {
        MapConfig mapCfg = LegendConfigModule.getMap(mapId);
        if (mapCfg == null) {
            throw new IllegalArgumentException("未知地图配置: mapId=" + mapId);
        }
        this.mapId = mapId;
        this.mapIndex = mapIndex;
        this.lineId = copyMap ? 0 : lineId;
        this.copyMap = copyMap;
        this.crossMap = crossMap;
        this.allowedCopyRoleIdSet = (allowedRoleIds != null && !allowedRoleIds.isEmpty())
                ? new HashSet<>(allowedRoleIds)
                : Set.of();
        this.grid = MapGrid.load(mapCfg.gridFile);
        this.towerAOI = new TowerAOI(grid.getWidth(), grid.getHeight(), 320, 160, 2);
        this.transport = transport;
        long nowMillis = GameClock.nowMillis();
        this.copyEmptySinceMillis = nowMillis;
        spawnConfiguredMonsters(nowMillis);
        reportLineRuntimeState();
    }

    public int getMapId() {
        return mapId;
    }

    public long getMapIndex() {
        return mapIndex;
    }

    public int getLineId() {
        return lineId;
    }

    public boolean isCopyMap() {
        return copyMap;
    }

    public boolean isCrossMap() {
        return crossMap;
    }

    public boolean isPlayerAllowed(long roleId) {
        if (!copyMap) {
            return true;
        }
        return allowedCopyRoleIdSet.isEmpty() || allowedCopyRoleIdSet.contains(roleId);
    }

    public int getOnlinePlayerCount() {
        return roleId2PlayerMap.size();
    }

    private void spawnConfiguredMonsters(long nowMillis) {
        List<MapMonsterConfig> spawns = LegendConfigModule.getMonstersByMap(mapId);
        for (MapMonsterConfig spawnCfg : spawns) {
            MonsterConfig monsterCfg = LegendConfigModule.getMonster(spawnCfg.monsterId);
            if (monsterCfg == null) {
                continue;
            }
            MapMonsterEntity monster = new MapMonsterEntity(nextEntityId++, spawnCfg, monsterCfg, nowMillis);
            entityId2EntityMap.put(monster.getEntityId(), monster);
            monsters.add(monster);
            towerAOI.addObject(monster);
            if (monster.isWorldBoss()) {
                this.worldBoss = monster;
            }
        }
    }

    public MapEnterResp enterPlayer(MapPlayerInit init) {
        long nowMillis = GameClock.nowMillis();
        if (!isPlayerAllowed(init.getRoleId())) {
            return MapEnterResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        MapPlayerEntity existing = roleId2PlayerMap.get(init.getRoleId());
        if (existing != null) {
            leavePlayer(init.getRoleId());
        }

        double spawnX = grid.clampX(init.getX());
        double spawnY = grid.clampY(init.getY());
        MapPlayerInit clamped = init.toBuilder()
                .setX((int) Math.round(spawnX))
                .setY((int) Math.round(spawnY))
                .build();
        MapPlayerEntity player = new MapPlayerEntity(nextEntityId++, clamped);
        player.markSynced(nowMillis);

        entityId2EntityMap.put(player.getEntityId(), player);
        roleId2PlayerMap.put(player.getRoleId(), player);
        hadPlayerEntered = true;
        copyEmptySinceMillis = 0L;

        List<MapPlayerEntity> existingWatchers = towerAOI.addObject(player);
        List<MapEntityBase> visibleEntities = towerAOI.addWatcher(player);

        if (!existingWatchers.isEmpty()) {
            MapEntityChangePush addPush = MapEntityChangePush.newBuilder()
                    .addAddEntities(player.toProto(nowMillis))
                    .build();
            sendToWatchers(existingWatchers, addPush, player.getRoleId());
        }

        MapEnterResp.Builder respBuilder = MapEnterResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setMapId(mapId)
                .setMapIndex(mapIndex)
                .setIsCross(crossMap)
                .setLineId(lineId)
                .setMeEntityId(player.getEntityId())
                .setHp(player.getHp())
                .setHpMax(player.getHpMax())
                .setMp(player.getMp())
                .setMpMax(player.getMpMax());
        for (MapEntityBase entity : visibleEntities) {
            respBuilder.addEntities(entity.toProto(nowMillis));
        }
        if (worldBoss != null) {
            respBuilder.setBossStatus(buildBossStatusPush());
        }
        reportLineRuntimeState();
        return respBuilder.build();
    }

    public boolean leavePlayer(long roleId) {
        MapPlayerEntity player = roleId2PlayerMap.remove(roleId);
        if (player == null) {
            return false;
        }
        long nowMillis = GameClock.nowMillis();
        syncPlayerStateToGame(player, nowMillis, true);

        removeDotZonesOfCaster(player.getEntityId());
        stunnedEntityIdSet.remove(player.getEntityId());
        entityId2EntityMap.remove(player.getEntityId());
        towerAOI.removeWatcher(player);
        List<MapPlayerEntity> watchers = towerAOI.removeObject(player);
        if (!watchers.isEmpty()) {
            MapEntityChangePush delPush = MapEntityChangePush.newBuilder()
                    .addDelEntityIds(player.getEntityId())
                    .build();
            sendToWatchers(watchers, delPush, roleId);
        }
        if (copyMap && roleId2PlayerMap.isEmpty()) {
            copyEmptySinceMillis = nowMillis;
            transport.onCopyMapExpiredOrEmpty(mapIndex);
        }
        reportLineRuntimeState();
        return true;
    }

    public ErrorCode movePlayer(MapActorMoveAsk ask) {
        MapPlayerEntity player = roleId2PlayerMap.get(ask.getRoleId());
        if (player == null) {
            return ErrorCode.MapNotFound;
        }
        if (player.isDead()) {
            return ErrorCode.MapRoleDead;
        }
        long nowMillis = GameClock.nowMillis();
        if (player.isStunned(nowMillis)) {
            return ErrorCode.MapRoleStunned;
        }
        int clampedX = grid.clampX(ask.getX());
        int clampedY = grid.clampY(ask.getY());
        List<MapPoint> validPath = new ArrayList<>();
        for (MapPoint pt : ask.getPathList()) {
            validPath.add(MapPoint.newBuilder()
                    .setX(grid.clampX(pt.getX()))
                    .setY(grid.clampY(pt.getY()))
                    .build());
        }
        player.setPosition(clampedX, clampedY);
        player.getPath().clear();
        player.getPath().addAll(validPath);
        updateEntityAoi(player, nowMillis);

        MapMovePush movePush = MapMovePush.newBuilder()
                .setEntityId(player.getEntityId())
                .setX(clampedX)
                .setY(clampedY)
                .addAllPath(validPath)
                .build();
        sendToAoi(player, movePush);
        return ErrorCode.ErrOk;
    }

    public MapActorUseSkillAnswer useSkill(MapActorUseSkillAsk ask) {
        MapPlayerEntity caster = roleId2PlayerMap.get(ask.getRoleId());
        if (caster == null) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        if (caster.isDead()) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapRoleDead).build();
        }
        long nowMillis = GameClock.nowMillis();
        if (caster.isStunned(nowMillis)) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapRoleStunned).build();
        }
        SkillConfig skillCfg = LegendConfigModule.getSkill(ask.getSkillId());
        if (skillCfg == null) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
        }
        if (!caster.hasEquippedSkill(skillCfg.id)) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.SkillNotUnlocked).build();
        }
        long cdEnd = caster.getSkillCdEnd(skillCfg.id);
        if (cdEnd > nowMillis) {
            return MapActorUseSkillAnswer.newBuilder()
                    .setCode(ErrorCode.MapSkillOnCooldown)
                    .setCdEndMillis(cdEnd)
                    .build();
        }
        if (caster.getMp() < skillCfg.mpCost) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapMpNotEnough).build();
        }

        // 校验施法距离与比奇安全区 PK 保护
        MapEntityBase target = ask.getTargetEntityId() > 0 ? entityId2EntityMap.get(ask.getTargetEntityId()) : null;
        if (skillCfg.targetType == 4) {
            if (target == null || target.isDead() || target.getType() == MapEntityType.EntityDropItem) {
                return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
            }
            if (!isHostile(caster, target)) {
                return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
            }
            if (target.getType() == MapEntityType.EntityPlayer && isPkBlockedBySafeZone(caster, target)) {
                return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapSafeZoneNoPk).build();
            }
            if (dist(caster.getX(), caster.getY(), target.getX(), target.getY()) > skillCfg.targetDistance + 80) {
                return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapSkillOutOfRange).build();
            }
        } else if (skillCfg.targetType == 2) {
            double gx = grid.clampX(ask.getX());
            double gy = grid.clampY(ask.getY());
            if (dist(caster.getX(), caster.getY(), gx, gy) > skillCfg.targetDistance + 100) {
                return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.MapSkillOutOfRange).build();
            }
        }

        long newCdEnd = nowMillis + skillCfg.cd * 1000L;
        caster.setSkillCdEnd(skillCfg.id, newCdEnd);
        caster.mp = Math.max(0, caster.mp - skillCfg.mpCost);
        broadcastEntityStat(caster);

        executeSkillEffect(caster, skillCfg, target, grid.clampX(ask.getX()), grid.clampY(ask.getY()), nowMillis);
        return MapActorUseSkillAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setCdEndMillis(newCdEnd)
                .build();
    }

    private void executeSkillEffect(
            MapEntityBase caster,
            SkillConfig skillCfg,
            MapEntityBase target,
            int targetX,
            int targetY,
            long nowMillis
    ) {
        List<SkillHitEffect> hits = new ArrayList<>();
        int castX = targetX;
        int castY = targetY;

        switch (skillCfg.id) {
            case 1001, 1101, 1201 -> {
                // 战士基本剑术(带10%吸血) / 法师雷电术 / 道士灵魂火符：单体高伤
                if (target != null && !target.isDead()) {
                    boolean magic = skillCfg.id != 1001;
                    double lifestealRatio = skillCfg.id == 1001 ? 0.10 : 0.0;
                    hits.add(resolveAndApplyDamage(caster, target, caster.getAttack() + skillCfg.damage, magic, lifestealRatio, nowMillis));
                    castX = (int) Math.round(target.getX());
                    castY = (int) Math.round(target.getY());
                }
            }
            case 1002 -> {
                // 战士野蛮冲撞：瞬移至目标点 + 范围法伤 + 眩晕 3 秒
                caster.getPath().clear();
                caster.setPosition(castX, castY);
                updateEntityAoi(caster, nowMillis);
                for (MapEntityBase enemy : findEnemiesInRadius(caster, castX, castY, skillCfg.range)) {
                    applyStun(enemy, nowMillis);
                    hits.add(resolveAndApplyDamage(caster, enemy, caster.getAttack() + skillCfg.damage, true, 0.0, nowMillis));
                }
            }
            case 1003 -> {
                // 战士金钟回血：单体治疗 + 5 秒金钟护盾 Buff(减伤30%)
                MapEntityBase healTarget = (target != null && !target.isDead() && !isHostile(caster, target)) ? target : caster;
                int healed = applyHeal(healTarget, skillCfg.damage);
                healTarget.setShieldUntilMillis(nowMillis + 5_000L);
                sendToAoi(healTarget, MapBuffChangePush.newBuilder()
                        .setEntityId(healTarget.getEntityId())
                        .setBuffId(2)
                        .setAdded(true)
                        .build());
                hits.add(SkillHitEffect.newBuilder()
                        .setTargetEntityId(healTarget.getEntityId())
                        .setValue(healed)
                        .setIsHeal(true)
                        .setHpAfter(healTarget.getHp())
                        .build());
                castX = (int) Math.round(healTarget.getX());
                castY = (int) Math.round(healTarget.getY());
            }
            case 1102, 1202 -> {
                // 法师生命魔链 / 道士群体治愈术：范围群体治疗
                MapEntityBase center = (target != null && !target.isDead() && !isHostile(caster, target)) ? target : caster;
                castX = (int) Math.round(center.getX());
                castY = (int) Math.round(center.getY());
                for (MapEntityBase ally : findAlliesInRadius(caster, castX, castY, Math.max(120, skillCfg.range))) {
                    int healed = applyHeal(ally, skillCfg.damage);
                    hits.add(SkillHitEffect.newBuilder()
                            .setTargetEntityId(ally.getEntityId())
                            .setValue(healed)
                            .setIsHeal(true)
                            .setHpAfter(ally.getHp())
                            .build());
                }
            }
            case 1103 -> {
                // 法师冰咆哮：目标点范围法伤 + 冰冻眩晕 3 秒
                if (target != null && !target.isDead()) {
                    castX = (int) Math.round(target.getX());
                    castY = (int) Math.round(target.getY());
                    for (MapEntityBase enemy : findEnemiesInRadius(caster, castX, castY, Math.max(100, skillCfg.range))) {
                        applyStun(enemy, nowMillis);
                        hits.add(resolveAndApplyDamage(caster, enemy, caster.getAttack() + skillCfg.damage, true, 0.0, nowMillis));
                    }
                }
            }
            case 1203 -> {
                // 道士困魔咒：远程单体法伤 + 定身眩晕 3 秒
                if (target != null && !target.isDead()) {
                    castX = (int) Math.round(target.getX());
                    castY = (int) Math.round(target.getY());
                    applyStun(target, nowMillis);
                    hits.add(resolveAndApplyDamage(caster, target, caster.getAttack() + skillCfg.damage, true, 0.0, nowMillis));
                }
            }
            case 1004, 1104, 1204 -> {
                // 战士烈火旋风(跟随自身) / 法师火墙术(定点火海) / 道士群体施毒术(定点毒雾+破防蚀毒)：持续 3 秒共 6 跳 AOE
                boolean followCaster = (skillCfg.id == 1004);
                if (followCaster) {
                    castX = (int) Math.round(caster.getX());
                    castY = (int) Math.round(caster.getY());
                }
                int zoneRadius = Math.max(150, skillCfg.range);
                int perTickPower = Math.max(6, (caster.getAttack() / 2) + skillCfg.damage);
                activeDotZones.add(new ActiveDotZone(
                        caster.getEntityId(),
                        skillCfg.id,
                        followCaster,
                        castX,
                        castY,
                        zoneRadius,
                        perTickPower,
                        DOT_TOTAL_TICKS,
                        nowMillis
                ));
            }
            default -> {
                if (target != null && !target.isDead()) {
                    hits.add(resolveAndApplyDamage(caster, target, caster.getAttack() + skillCfg.damage, false, 0.0, nowMillis));
                }
            }
        }

        MapSkillCastPush castPush = MapSkillCastPush.newBuilder()
                .setCasterId(caster.getEntityId())
                .setSkillId(skillCfg.id)
                .setTargetEntityId(target != null ? target.getEntityId() : 0)
                .setX(castX)
                .setY(castY)
                .addAllHits(hits)
                .build();
        sendToAoi(caster, castPush);
    }

    public game.rpc.proto.MapActorPickItemAnswer pickItem(long roleId, int dropEntityId) {
        MapPlayerEntity player = roleId2PlayerMap.get(roleId);
        if (player == null) {
            return game.rpc.proto.MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        if (player.isDead()) {
            return game.rpc.proto.MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.MapRoleDead).build();
        }
        MapEntityBase entity = entityId2EntityMap.get(dropEntityId);
        if (!(entity instanceof MapDropItemEntity drop)) {
            return game.rpc.proto.MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.ItemNotFound).build();
        }
        if (dist(player.getX(), player.getY(), drop.getX(), drop.getY()) > 220) {
            return game.rpc.proto.MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.MapDoorTooFar).build();
        }
        removeDropItem(drop);
        transport.sendCallback(player.getSectorId(), GameMapCallbackAsk.newBuilder()
                .setRoleId(roleId)
                .setCallbackType(CALLBACK_PICK_ITEM)
                .setItemId(drop.getItemId())
                .setItemNum(drop.getNum())
                .build());
        return game.rpc.proto.MapActorPickItemAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setItemId(drop.getItemId())
                .setNum(drop.getNum())
                .build();
    }

    public boolean dropItemFromPlayer(long roleId, int itemId, int num) {
        MapPlayerEntity player = roleId2PlayerMap.get(roleId);
        if (player == null || num <= 0) {
            return false;
        }
        spawnDropItem(itemId, num, player.getX(), player.getY(), GameClock.nowMillis());
        return true;
    }

    public MapActorUsePotionAnswer usePotion(long roleId, int itemId) {
        MapPlayerEntity player = roleId2PlayerMap.get(roleId);
        if (player == null) {
            return MapActorUsePotionAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        if (player.isDead()) {
            return MapActorUsePotionAnswer.newBuilder().setCode(ErrorCode.MapRoleDead).build();
        }
        ItemConfig cfg = LegendConfigModule.getItem(itemId);
        if (cfg == null) {
            return MapActorUsePotionAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
        }
        int recover = 0;
        if (cfg.type == 6) {
            recover = applyHeal(player, cfg.num);
        } else if (cfg.type == 7) {
            int before = player.mp;
            player.mp = Math.min(player.mpMax, player.mp + cfg.num);
            recover = player.mp - before;
            broadcastEntityStat(player);
        }
        return MapActorUsePotionAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRecover(recover)
                .build();
    }

    public boolean syncPlayerSnapshot(MapPlayerInit init) {
        MapPlayerEntity player = roleId2PlayerMap.get(init.getRoleId());
        if (player == null) {
            return false;
        }
        player.applyInit(init, false);
        broadcastEntityStat(player);
        return true;
    }

    public MapInspectPlayerResp inspectPlayer(int entityId) {
        MapEntityBase entity = entityId2EntityMap.get(entityId);
        if (!(entity instanceof MapPlayerEntity player)) {
            return MapInspectPlayerResp.newBuilder().setCode(ErrorCode.RoleNotFound).build();
        }
        return MapInspectPlayerResp.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setRoleId(player.getRoleId())
                .setSectorId(player.getSectorId())
                .setSectorName(AccountConfigModule.formatSectorName(player.getSectorId()))
                .setNickname(player.getNickname())
                .setHeroId(player.getHeroId())
                .setLevel(player.getLevel())
                .setPower(player.getPower())
                .setEquippedTitleId(player.getEquippedTitleId())
                .setEquip(player.getEquip())
                .build();
    }

    public ErrorCode broadcastMapChat(ChatMessage message) {
        ChatMessagePush push = ChatMessagePush.newBuilder().setMessage(message).build();
        for (MapPlayerEntity player : roleId2PlayerMap.values()) {
            transport.sendToPlayer(player.getRoleId(), player.getSectorId(), push);
        }
        return ErrorCode.ErrOk;
    }

    public MapActorRespawnAnswer respawnPlayer(long roleId, boolean inPlace) {
        MapPlayerEntity player = roleId2PlayerMap.get(roleId);
        if (player == null) {
            return MapActorRespawnAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        if (!player.isDead()) {
            return MapActorRespawnAnswer.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setX((int) Math.round(player.getX()))
                    .setY((int) Math.round(player.getY()))
                    .setHp(player.getHp())
                    .setMp(player.getMp())
                    .build();
        }
        long nowMillis = GameClock.nowMillis();
        if (!inPlace && player.getRespawnReadyAtMillis() > nowMillis) {
            return MapActorRespawnAnswer.newBuilder().setCode(ErrorCode.MapRespawnCooldown).build();
        }
        if (inPlace) {
            player.reviveFull(player.getX(), player.getY());
            broadcastEntityStat(player);
            syncPlayerStateToGame(player, nowMillis, true);
            return MapActorRespawnAnswer.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setX((int) Math.round(player.getX()))
                    .setY((int) Math.round(player.getY()))
                    .setHp(player.getHp())
                    .setMp(player.getMp())
                    .build();
        }
        // 安全区回城复活：若当前已在比奇城则直接瞬移回安全区，否则先离图由 Game 切回比奇城
        GlobalConfig global = LegendConfigModule.getGlobal();
        if (mapId == global.safeZoneMapId && !crossMap) {
            player.reviveFull(global.safeZoneCenterX, global.safeZoneCenterY);
            updateEntityAoi(player, nowMillis);
            broadcastEntityStat(player);
            MapMovePush movePush = MapMovePush.newBuilder()
                    .setEntityId(player.getEntityId())
                    .setX((int) Math.round(player.getX()))
                    .setY((int) Math.round(player.getY()))
                    .build();
            sendToAoi(player, movePush);
            syncPlayerStateToGame(player, nowMillis, true);
            return MapActorRespawnAnswer.newBuilder()
                    .setCode(ErrorCode.ErrOk)
                    .setX(global.safeZoneCenterX)
                    .setY(global.safeZoneCenterY)
                    .setHp(player.getHp())
                    .setMp(player.getMp())
                    .build();
        }
        leavePlayer(roleId);
        return MapActorRespawnAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setX(global.safeZoneCenterX)
                .setY(global.safeZoneCenterY)
                .setHp(player.getHpMax())
                .setMp(player.getMpMax())
                .build();
    }

    public String gmSpawnBoss() {
        if (worldBoss == null) {
            return "当前地图没有配置世界 Boss（请前往盟重荒野或沙巴克跨服秘境）";
        }
        long nowMillis = GameClock.nowMillis();
        if (!worldBoss.isDead()) {
            return worldBoss.getName() + " 已在场景中存活（HP=" + worldBoss.getHp() + "/" + worldBoss.getHpMax() + "）";
        }
        reviveMonster(worldBoss, nowMillis);
        return "已立即召唤世界 Boss：" + worldBoss.getName();
    }

    /*
     功能：单图 200ms 心跳驱动（移动插值、AOI 刷新、持续技能跳伤、眩晕解除、怪物与世界 Boss AI、掉落过期、副本超时清理）。
     */
    public void tick(long nowMillis, int dtMillis) {
        double dtSec = Math.max(0.05, dtMillis / 1000.0);

        // 1. 解除到期眩晕 Buff
        if (!stunnedEntityIdSet.isEmpty()) {
            Iterator<Integer> stunIt = stunnedEntityIdSet.iterator();
            while (stunIt.hasNext()) {
                int entityId = stunIt.next();
                MapEntityBase entity = entityId2EntityMap.get(entityId);
                if (entity == null || !entity.isStunned(nowMillis)) {
                    stunIt.remove();
                    if (entity != null) {
                        sendToAoi(entity, MapBuffChangePush.newBuilder()
                                .setEntityId(entityId)
                                .setBuffId(1)
                                .setAdded(false)
                                .build());
                    }
                }
            }
        }

        // 2. 玩家移动与每 10 秒定期回传坐标血蓝
        for (MapPlayerEntity player : roleId2PlayerMap.values()) {
            if (!player.isDead() && !player.isStunned(nowMillis)) {
                if (player.advanceMovement(dtSec)) {
                    updateEntityAoi(player, nowMillis);
                }
            }
            if (nowMillis - player.getLastSyncMillis() >= 10_000L && player.isDirtyForSync()) {
                syncPlayerStateToGame(player, nowMillis, false);
            }
        }

        // 3. 持续 AOE 技能跳伤（烈火旋风 / 火墙术 / 群体施毒术）
        tickDotZones(nowMillis);

        // 4. 怪物与世界 Boss 移动及状态机 AI
        for (MapMonsterEntity monster : monsters) {
            tickMonster(monster, dtSec, nowMillis);
        }

        // 5. 地面掉落物超时销毁
        if (!dropItems.isEmpty()) {
            List<MapDropItemEntity> expired = new ArrayList<>();
            for (MapDropItemEntity drop : dropItems) {
                if (nowMillis >= drop.getExpireAtMillis()) {
                    expired.add(drop);
                }
            }
            for (MapDropItemEntity drop : expired) {
                removeDropItem(drop);
            }
        }

        // 6. 世界 Boss 状态定期推送（每 2 秒）
        if (worldBoss != null && !roleId2PlayerMap.isEmpty() && nowMillis - lastBossBroadcastMillis >= 2_000L) {
            lastBossBroadcastMillis = nowMillis;
            broadcastBossStatus();
        }

        // 7. 副本无人超 60 秒自动销毁
        if (copyMap && !hadPlayerEntered && roleId2PlayerMap.isEmpty()
                && nowMillis - copyEmptySinceMillis >= COPY_IDLE_EXPIRE_MILLIS) {
            transport.onCopyMapExpiredOrEmpty(mapIndex);
        }
    }

    private void tickDotZones(long nowMillis) {
        if (activeDotZones.isEmpty()) {
            return;
        }
        Iterator<ActiveDotZone> it = activeDotZones.iterator();
        while (it.hasNext()) {
            ActiveDotZone zone = it.next();
            MapEntityBase caster = entityId2EntityMap.get(zone.getCasterEntityId());
            if (caster == null || caster.isDead()) {
                it.remove();
                if (caster != null) {
                    sendToAoi(caster, MapSkillOverPush.newBuilder()
                            .setCasterId(zone.getCasterEntityId())
                            .setSkillId(zone.getSkillId())
                            .build());
                }
                continue;
            }
            if (nowMillis < zone.getNextTickMillis()) {
                continue;
            }
            double cx = zone.isFollowCaster() ? caster.getX() : zone.getFixedX();
            double cy = zone.isFollowCaster() ? caster.getY() : zone.getFixedY();
            List<SkillHitEffect> hits = new ArrayList<>();
            for (MapEntityBase enemy : findEnemiesInRadius(caster, cx, cy, zone.getRadius())) {
                if (zone.getSkillId() == 1204) {
                    // 道士群体施毒术附加 4 秒破防蚀毒 Buff（受伤害加深 20%）
                    enemy.setPoisonUntilMillis(nowMillis + 4_000L);
                }
                double lifestealRatio = zone.getSkillId() == 1004 ? 0.10 : 0.0;
                hits.add(resolveAndApplyDamage(caster, enemy, zone.getBaseDamage(), true, lifestealRatio, nowMillis));
            }
            if (!hits.isEmpty()) {
                sendToAoi(caster, MapSkillTickPush.newBuilder()
                        .setCasterId(caster.getEntityId())
                        .setSkillId(zone.getSkillId())
                        .setX((int) Math.round(cx))
                        .setY((int) Math.round(cy))
                        .addAllHits(hits)
                        .build());
            }
            zone.consumeTick(DOT_TICK_INTERVAL_MILLIS);
            if (zone.getRemainingTicks() <= 0) {
                it.remove();
                sendToAoi(caster, MapSkillOverPush.newBuilder()
                        .setCasterId(caster.getEntityId())
                        .setSkillId(zone.getSkillId())
                        .build());
            }
        }
    }

    private void tickMonster(MapMonsterEntity monster, double dtSec, long nowMillis) {
        if (monster.getAiState() == MapMonsterEntity.AiState.DEAD) {
            if (nowMillis >= monster.getReviveAtMillis()) {
                reviveMonster(monster, nowMillis);
            }
            return;
        }
        if (!monster.isStunned(nowMillis) && monster.advanceMovement(dtSec)) {
            updateEntityAoi(monster, nowMillis);
        }
        switch (monster.getAiState()) {
            case IDLE -> {
                if (nowMillis >= monster.getNextActionMillis() && !monster.isStunned(nowMillis)) {
                    double targetX = dist(monster.getX(), monster.getY(), monster.getHomeX(), monster.getHomeY())
                            > dist(monster.getX(), monster.getY(), monster.getPatrolX(), monster.getPatrolY())
                            ? monster.getHomeX()
                            : monster.getPatrolX();
                    double targetY = (targetX == monster.getHomeX()) ? monster.getHomeY() : monster.getPatrolY();
                    List<MapPoint> route = grid.findPath(monster.getX(), monster.getY(), targetX, targetY);
                    if (!route.isEmpty()) {
                        monster.getPath().clear();
                        monster.getPath().addAll(route);
                        monster.setAiState(MapMonsterEntity.AiState.PATROL);
                        sendToAoi(monster, MapMovePush.newBuilder()
                                .setEntityId(monster.getEntityId())
                                .setX((int) Math.round(monster.getX()))
                                .setY((int) Math.round(monster.getY()))
                                .addAllPath(route)
                                .build());
                    } else {
                        monster.setNextActionMillis(nowMillis + ThreadLocalRandom.current().nextLong(8_000L, 15_000L));
                    }
                }
            }
            case PATROL -> {
                if (monster.getPath().isEmpty()) {
                    monster.setAiState(MapMonsterEntity.AiState.IDLE);
                    monster.setNextActionMillis(nowMillis + ThreadLocalRandom.current().nextLong(6_000L, 12_000L));
                }
            }
            case RETURN_HOME -> {
                if (monster.getPath().isEmpty()) {
                    monster.setAiState(MapMonsterEntity.AiState.IDLE);
                    monster.setNextActionMillis(nowMillis + 4_000L);
                }
            }
            case FOLLOW -> {
                if (monster.getPath().isEmpty()) {
                    monster.setAiState(MapMonsterEntity.AiState.ATTACK);
                    monster.setNextActionMillis(nowMillis);
                }
            }
            case ATTACK -> {
                if (nowMillis < monster.getNextActionMillis() || monster.isStunned(nowMillis)) {
                    return;
                }
                MapEntityBase target = entityId2EntityMap.get(monster.getTargetEntityId());
                if (!(target instanceof MapPlayerEntity targetPlayer) || targetPlayer.isDead()) {
                    monster.setTargetEntityId(0);
                    monster.setAiState(MapMonsterEntity.AiState.RETURN_HOME);
                    moveMonsterHome(monster);
                    return;
                }
                if (dist(monster.getHomeX(), monster.getHomeY(), monster.getX(), monster.getY()) > monster.getChaseRange()) {
                    monster.setTargetEntityId(0);
                    monster.setAiState(MapMonsterEntity.AiState.RETURN_HOME);
                    moveMonsterHome(monster);
                    return;
                }
                List<Integer> skills = monster.getSkillIds();
                int chosenSkillId = skills.isEmpty() ? 1001 : skills.get(ThreadLocalRandom.current().nextInt(skills.size()));
                SkillConfig skillCfg = LegendConfigModule.getSkill(chosenSkillId);
                if (skillCfg == null) {
                    monster.setNextActionMillis(nowMillis + 2_000L);
                    return;
                }
                int castRange = skillCfg.targetDistance > 0 ? skillCfg.targetDistance : Math.max(150, skillCfg.range);
                if (skillCfg.targetType == 3) {
                    executeSkillEffect(monster, skillCfg, monster, (int) monster.getX(), (int) monster.getY(), nowMillis);
                    monster.setNextActionMillis(nowMillis + ThreadLocalRandom.current().nextLong(2_500L, 5_000L));
                } else if (dist(monster.getX(), monster.getY(), targetPlayer.getX(), targetPlayer.getY()) <= castRange) {
                    executeSkillEffect(monster, skillCfg, targetPlayer, (int) targetPlayer.getX(), (int) targetPlayer.getY(), nowMillis);
                    monster.setNextActionMillis(nowMillis + ThreadLocalRandom.current().nextLong(2_200L, 4_500L));
                } else {
                    List<MapPoint> chasePath = grid.findPath(monster.getX(), monster.getY(), targetPlayer.getX(), targetPlayer.getY());
                    if (!chasePath.isEmpty()) {
                        monster.getPath().clear();
                        monster.getPath().addAll(chasePath);
                        monster.setAiState(MapMonsterEntity.AiState.FOLLOW);
                        sendToAoi(monster, MapMovePush.newBuilder()
                                .setEntityId(monster.getEntityId())
                                .setX((int) Math.round(monster.getX()))
                                .setY((int) Math.round(monster.getY()))
                                .addAllPath(chasePath)
                                .build());
                    } else {
                        monster.setNextActionMillis(nowMillis + 2_000L);
                    }
                }
            }
            case DEAD -> {
                // 已在顶部处理
            }
        }
    }

    private void moveMonsterHome(MapMonsterEntity monster) {
        List<MapPoint> homePath = grid.findPath(monster.getX(), monster.getY(), monster.getHomeX(), monster.getHomeY());
        if (!homePath.isEmpty()) {
            monster.getPath().clear();
            monster.getPath().addAll(homePath);
            sendToAoi(monster, MapMovePush.newBuilder()
                    .setEntityId(monster.getEntityId())
                    .setX((int) Math.round(monster.getX()))
                    .setY((int) Math.round(monster.getY()))
                    .addAllPath(homePath)
                    .build());
        } else {
            monster.setAiState(MapMonsterEntity.AiState.IDLE);
        }
    }

    /*
     功能：综合伤害公式（借鉴 rj_server DamageCalcContext：闪避判定、暴击倍率、护盾减伤、蚀毒增伤、浮动区间与吸血）。
     */
    private SkillHitEffect resolveAndApplyDamage(
            MapEntityBase attacker,
            MapEntityBase defender,
            int rawPower,
            boolean magic,
            double lifestealRatio,
            long nowMillis
    ) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        // 非眩晕状态下具备 8% 闪避几率
        if (!defender.isStunned(nowMillis) && random.nextInt(100) < 8) {
            return SkillHitEffect.newBuilder()
                    .setTargetEntityId(defender.getEntityId())
                    .setValue(0)
                    .setIsHeal(false)
                    .setHpAfter(defender.getHp())
                    .setKilled(false)
                    .setIsDodge(true)
                    .build();
        }

        double armorFactor = magic ? defender.getMagicDamageFactor() : defender.getPhysDamageFactor();
        double shieldFactor = defender.hasShield(nowMillis) ? 0.70 : 1.0;
        double poisonDeepen = defender.isPoisoned(nowMillis) ? 1.20 : 1.0;
        double variance = 0.90 + random.nextDouble() * 0.20;

        int critChance = 18;
        if (attacker instanceof MapPlayerEntity p && p.getEquip() != null && p.getEquip().getWeapon() == 1107) {
            critChance += 18;
        }
        boolean isCrit = random.nextInt(100) < critChance;
        double critMultiplier = isCrit ? 1.75 : 1.0;

        int finalDamage = Math.max(1, (int) Math.round(
                rawPower * armorFactor * shieldFactor * poisonDeepen * variance * critMultiplier
        ));

        int lifesteal = 0;
        if (lifestealRatio > 0.0 && !attacker.isDead()) {
            int steal = Math.max(1, (int) Math.round(finalDamage * lifestealRatio));
            int before = attacker.hp;
            attacker.hp = Math.min(attacker.hpMax, attacker.hp + steal);
            lifesteal = attacker.hp - before;
            if (lifesteal > 0) {
                broadcastEntityStat(attacker);
            }
        }
        return applyDamage(attacker, defender, finalDamage, isCrit, lifesteal, nowMillis);
    }

    private SkillHitEffect applyDamage(
            MapEntityBase attacker,
            MapEntityBase defender,
            int damage,
            boolean isCrit,
            int lifesteal,
            long nowMillis
    ) {
        int actual = Math.max(1, damage);
        defender.hp = Math.max(0, defender.hp - actual);
        boolean killed = defender.hp == 0;

        if (defender instanceof MapMonsterEntity monster) {
            if (attacker instanceof MapPlayerEntity attackerPlayer) {
                monster.recordBossDamage(attackerPlayer, actual);
                if (!killed && monster.getTargetEntityId() == 0) {
                    monster.setTargetEntityId(attacker.getEntityId());
                    monster.setAiState(MapMonsterEntity.AiState.ATTACK);
                    monster.setNextActionMillis(nowMillis + 600L);
                }
            }
            if (killed) {
                handleMonsterDeath(monster, attacker, nowMillis);
            }
        } else if (defender instanceof MapPlayerEntity victim) {
            broadcastEntityStat(victim);
            if (killed) {
                handlePlayerDeath(victim, attacker, nowMillis);
            }
        }
        return SkillHitEffect.newBuilder()
                .setTargetEntityId(defender.getEntityId())
                .setValue(actual)
                .setIsHeal(false)
                .setHpAfter(defender.getHp())
                .setKilled(killed)
                .setIsCrit(isCrit)
                .setLifesteal(lifesteal)
                .build();
    }

    private void handleMonsterDeath(MapMonsterEntity monster, MapEntityBase killer, long nowMillis) {
        removeDotZonesOfCaster(monster.getEntityId());
        stunnedEntityIdSet.remove(monster.getEntityId());
        monster.getPath().clear();
        monster.setAiState(MapMonsterEntity.AiState.DEAD);
        GlobalConfig global = LegendConfigModule.getGlobal();
        long reviveDelayMillis = monster.isWorldBoss()
                ? Math.max(30L, global.worldBossRespawnSec) * 1000L
                : ThreadLocalRandom.current().nextLong(10_000L, 18_000L);
        monster.setReviveAtMillis(nowMillis + reviveDelayMillis);

        List<MapPlayerEntity> watchers = towerAOI.removeObject(monster);
        if (!watchers.isEmpty()) {
            sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addDelEntityIds(monster.getEntityId())
                    .build(), 0L);
        }

        // 怪物掉落地面物品
        List<LegendConfigModule.MonsterDropRule> drops = LegendConfigModule.getMonsterDrops(monster.getMonsterId());
        for (LegendConfigModule.MonsterDropRule rule : drops) {
            if (ThreadLocalRandom.current().nextInt(100) < rule.probabilityPercent()) {
                double dx = grid.clampX(monster.getX() + ThreadLocalRandom.current().nextInt(-70, 71));
                double dy = grid.clampY(monster.getY() + ThreadLocalRandom.current().nextInt(-70, 71));
                spawnDropItem(rule.itemId(), rule.count(), dx, dy, nowMillis);
                if (rule.itemId() == global.dropWeaponOnDeathItemId) {
                    transport.broadcastMarquee(
                            "天降神光！" + formatLineTag() + "【" + monster.getName() + "】爆出了传世神兵【屠龙宝刀】！",
                            "drop",
                            crossMap
                    );
                }
            }
        }

        // 发放经验与任务进度（若击杀者在队伍中，同图队友共享经验！）
        if (killer instanceof MapPlayerEntity killerPlayer) {
            List<MapPlayerEntity> beneficiaries = new ArrayList<>();
            beneficiaries.add(killerPlayer);
            if (killerPlayer.getTeamId() > 0) {
                for (MapPlayerEntity candidate : roleId2PlayerMap.values()) {
                    if (candidate.getRoleId() != killerPlayer.getRoleId()
                            && candidate.getTeamId() == killerPlayer.getTeamId()) {
                        beneficiaries.add(candidate);
                    }
                }
            }
            for (MapPlayerEntity member : beneficiaries) {
                transport.sendCallback(member.getSectorId(), GameMapCallbackAsk.newBuilder()
                        .setRoleId(member.getRoleId())
                        .setCallbackType(CALLBACK_EXP_AND_KILL)
                        .setExpDelta(monster.getExpReward())
                        .setMonsterId(monster.getMonsterId())
                        .setIsBossKill(monster.isWorldBoss())
                        .build());
            }
        }

        // 世界 Boss / 跨服 Boss 伤害排行结算发邮件 + 全服跑马灯
        if (monster.isWorldBoss()) {
            settleWorldBossRewards(monster, killer);
            broadcastBossStatus();
            reportLineRuntimeState();
        }
    }

    private void settleWorldBossRewards(MapMonsterEntity boss, MapEntityBase killer) {
        String killerName = killer instanceof MapPlayerEntity p
                ? ("[" + AccountConfigModule.formatSectorName(p.getSectorId()) + "]" + p.getNickname())
                : "玛法勇士";
        transport.broadcastMarquee(
                "捷报！" + killerName + " 带领众英雄成功讨伐" + formatLineTag() + "【" + boss.getName() + "】，伤害榜奖励已通过邮件发放！",
                "boss",
                crossMap
        );
        List<MapMonsterEntity.BossDamageRecord> sorted = new ArrayList<>(boss.getRoleId2BossDamageMap().values());
        sorted.sort(Comparator.comparingLong(MapMonsterEntity.BossDamageRecord::damage).reversed());
        int rank = 1;
        for (MapMonsterEntity.BossDamageRecord record : sorted) {
            long goldReward = rank == 1 ? 500L : (rank == 2 ? 300L : (rank == 3 ? 200L : 100L));
            int itemId = rank == 1 ? 1106 : (rank <= 3 ? 1602 : 1601);
            int itemNum = rank == 1 ? 1 : 3;
            transport.sendCallback(record.sectorId(), GameMapCallbackAsk.newBuilder()
                    .setRoleId(record.roleId())
                    .setCallbackType(CALLBACK_BOSS_REWARD_MAIL)
                    .setMonsterId(boss.getMonsterId())
                    .setIsBossKill(true)
                    .setMailTitle("【" + boss.getName() + "】讨伐第 " + rank + " 名奖励")
                    .setMailContent("恭喜您在讨伐【" + boss.getName() + "】中累计造成 " + record.damage()
                            + " 点伤害，位列第 " + rank + " 名！请查收附件奖励。")
                    .setMailGold(goldReward)
                    .setItemId(itemId)
                    .setItemNum(itemNum)
                    .build());
            rank++;
            if (rank > 10) {
                break;
            }
        }
    }

    private void reviveMonster(MapMonsterEntity monster, long nowMillis) {
        monster.resetForRevive(nowMillis);
        List<MapPlayerEntity> watchers = towerAOI.addObject(monster);
        if (!watchers.isEmpty()) {
            sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addAddEntities(monster.toProto(nowMillis))
                    .build(), 0L);
        }
        if (monster.isWorldBoss()) {
            MapConfig mapCfg = LegendConfigModule.getMap(mapId);
            String mapName = mapCfg != null ? mapCfg.name : ("地图" + mapId);
            transport.broadcastMarquee(
                    "警告！世界 Boss【" + monster.getName() + "】已降临【" + mapName + "】" + formatLineTag() + "，请玛法勇士速往讨伐！",
                    "boss",
                    crossMap
            );
            broadcastBossStatus();
            reportLineRuntimeState();
        }
    }

    private void handlePlayerDeath(MapPlayerEntity victim, MapEntityBase killer, long nowMillis) {
        removeDotZonesOfCaster(victim.getEntityId());
        stunnedEntityIdSet.remove(victim.getEntityId());
        victim.getPath().clear();

        GlobalConfig global = LegendConfigModule.getGlobal();
        int droppedItemId = 0;
        if (victim.getEquip() != null && victim.getEquip().getWeapon() == global.dropWeaponOnDeathItemId) {
            droppedItemId = global.dropWeaponOnDeathItemId;
            victim.clearWeaponEquip();
            double dx = grid.clampX(victim.getX() + ThreadLocalRandom.current().nextInt(-48, 49));
            double dy = grid.clampY(victim.getY() + ThreadLocalRandom.current().nextInt(-48, 49));
            spawnDropItem(droppedItemId, 1, dx, dy, nowMillis);
            transport.sendCallback(victim.getSectorId(), GameMapCallbackAsk.newBuilder()
                    .setRoleId(victim.getRoleId())
                    .setCallbackType(CALLBACK_CLEAR_EQUIP)
                    .setEquipTypeToClear(1)
                    .build());
            broadcastEntityStat(victim);
            transport.broadcastMarquee(
                    "风云突变！" + formatLineTag() + "【" + victim.getNickname() + "】阵亡时爆出了传世神兵【屠龙宝刀】！",
                    "drop",
                    crossMap
            );
        }

        long readyAt = nowMillis + Math.max(1, global.respawnCooldownSec) * 1000L;
        victim.setRespawnReadyAtMillis(readyAt);
        String killerName = switch (killer) {
            case MapPlayerEntity p -> p.getNickname();
            case MapMonsterEntity m -> m.getName();
            default -> "未知强敌";
        };
        transport.sendToPlayer(victim.getRoleId(), victim.getSectorId(), MapPlayerDeadPush.newBuilder()
                .setKillerName(killerName)
                .setDroppedItemId(droppedItemId)
                .setRespawnReadyAtMillis(readyAt)
                .setInPlaceGold(global.respawnInPlaceGold)
                .build());
        syncPlayerStateToGame(victim, nowMillis, true);
    }

    private void spawnDropItem(int itemId, int num, double x, double y, long nowMillis) {
        ItemConfig cfg = LegendConfigModule.getItem(itemId);
        String name = cfg != null ? cfg.name : ("道具" + itemId);
        MapDropItemEntity drop = new MapDropItemEntity(
                nextEntityId++, itemId, num, name, grid.clampX(x), grid.clampY(y), nowMillis + DROP_LIFETIME_MILLIS);
        entityId2EntityMap.put(drop.getEntityId(), drop);
        dropItems.add(drop);
        List<MapPlayerEntity> watchers = towerAOI.addObject(drop);
        if (!watchers.isEmpty()) {
            sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addAddEntities(drop.toProto(nowMillis))
                    .build(), 0L);
        }
    }

    private void removeDropItem(MapDropItemEntity drop) {
        dropItems.remove(drop);
        entityId2EntityMap.remove(drop.getEntityId());
        List<MapPlayerEntity> watchers = towerAOI.removeObject(drop);
        if (!watchers.isEmpty()) {
            sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addDelEntityIds(drop.getEntityId())
                    .build(), 0L);
        }
    }

    private int applyHeal(MapEntityBase target, int amount) {
        int before = target.hp;
        target.hp = Math.min(target.hpMax, target.hp + Math.max(1, amount));
        broadcastEntityStat(target);
        return target.hp - before;
    }

    private void applyStun(MapEntityBase target, long nowMillis) {
        target.setStunUntilMillis(nowMillis + STUN_DURATION_MILLIS);
        target.getPath().clear();
        if (stunnedEntityIdSet.add(target.getEntityId())) {
            sendToAoi(target, MapBuffChangePush.newBuilder()
                    .setEntityId(target.getEntityId())
                    .setBuffId(1)
                    .setAdded(true)
                    .build());
        }
    }

    private int calcDamage(int rawDamage, boolean magic, MapEntityBase defender) {
        double factor = magic ? defender.getMagicDamageFactor() : defender.getPhysDamageFactor();
        return Math.max(1, (int) Math.round(rawDamage * factor));
    }

    private boolean isHostile(MapEntityBase a, MapEntityBase b) {
        if (a.getEntityId() == b.getEntityId()) {
            return false;
        }
        if (a.getType() == MapEntityType.EntityMonster && b.getType() == MapEntityType.EntityMonster) {
            return false;
        }
        if (a instanceof MapPlayerEntity pa && b instanceof MapPlayerEntity pb) {
            if (pa.getTeamId() > 0 && pa.getTeamId() == pb.getTeamId()) {
                return false;
            }
        }
        return true;
    }

    private boolean isPkBlockedBySafeZone(MapEntityBase a, MapEntityBase b) {
        return LegendConfigModule.isInSafeZone(mapId, a.getX(), a.getY())
                || LegendConfigModule.isInSafeZone(mapId, b.getX(), b.getY());
    }

    private List<MapEntityBase> findEnemiesInRadius(MapEntityBase caster, double cx, double cy, int radius) {
        List<MapEntityBase> result = new ArrayList<>();
        double limit = radius + 48.0;
        for (MapEntityBase candidate : towerAOI.getObjectsAround(cx, cy, radius + 64)) {
            if (candidate.getType() == MapEntityType.EntityDropItem || candidate.isDead()) {
                continue;
            }
            if (!isHostile(caster, candidate)) {
                continue;
            }
            if (caster.getType() == MapEntityType.EntityPlayer
                    && candidate.getType() == MapEntityType.EntityPlayer
                    && isPkBlockedBySafeZone(caster, candidate)) {
                continue;
            }
            if (dist(cx, cy, candidate.getX(), candidate.getY()) <= limit) {
                result.add(candidate);
            }
        }
        return result;
    }

    private List<MapEntityBase> findAlliesInRadius(MapEntityBase caster, double cx, double cy, int radius) {
        List<MapEntityBase> result = new ArrayList<>();
        double limit = radius + 48.0;
        for (MapEntityBase candidate : towerAOI.getObjectsAround(cx, cy, radius + 64)) {
            if (candidate.getType() == MapEntityType.EntityDropItem || candidate.isDead()) {
                continue;
            }
            if (isHostile(caster, candidate)) {
                continue;
            }
            if (dist(cx, cy, candidate.getX(), candidate.getY()) <= limit) {
                result.add(candidate);
            }
        }
        return result;
    }

    private void updateEntityAoi(MapEntityBase entity, long nowMillis) {
        if (entity instanceof MapPlayerEntity player) {
            TowerAOI.EntityDiff watcherDiff = towerAOI.updateWatcher(player);
            if (!watcherDiff.added().isEmpty() || !watcherDiff.removed().isEmpty()) {
                MapEntityChangePush.Builder diffBuilder = MapEntityChangePush.newBuilder();
                for (MapEntityBase added : watcherDiff.added()) {
                    diffBuilder.addAddEntities(added.toProto(nowMillis));
                }
                diffBuilder.addAllDelEntityIds(watcherDiff.removed());
                transport.sendToPlayer(player.getRoleId(), player.getSectorId(), diffBuilder.build());
            }
        }
        TowerAOI.WatcherDiff objDiff = towerAOI.updateObject(entity);
        long excludeRoleId = (entity instanceof MapPlayerEntity p) ? p.getRoleId() : 0L;
        if (!objDiff.addedWatchers().isEmpty()) {
            sendToWatchers(objDiff.addedWatchers(), MapEntityChangePush.newBuilder()
                    .addAddEntities(entity.toProto(nowMillis))
                    .build(), excludeRoleId);
        }
        if (!objDiff.removedWatchers().isEmpty()) {
            sendToWatchers(objDiff.removedWatchers(), MapEntityChangePush.newBuilder()
                    .addDelEntityIds(entity.getEntityId())
                    .build(), excludeRoleId);
        }
    }

    private void broadcastEntityStat(MapEntityBase entity) {
        MapEntityStatPush.Builder builder = MapEntityStatPush.newBuilder()
                .setEntityId(entity.getEntityId())
                .setHp(entity.getHp())
                .setHpMax(entity.getHpMax())
                .setMp(entity.getMp())
                .setMpMax(entity.getMpMax());
        if (entity instanceof MapPlayerEntity player) {
            builder.setLevel(player.getLevel())
                    .setTitleId(player.getEquippedTitleId())
                    .setWeaponId(player.getEquip() != null ? player.getEquip().getWeapon() : 0);
        }
        sendToAoi(entity, builder.build());
    }

    private void broadcastBossStatus() {
        if (worldBoss == null) {
            return;
        }
        MapBossStatusPush push = buildBossStatusPush();
        for (MapPlayerEntity player : roleId2PlayerMap.values()) {
            transport.sendToPlayer(player.getRoleId(), player.getSectorId(), push);
        }
    }

    private MapBossStatusPush buildBossStatusPush() {
        MapBossStatusPush.Builder builder = MapBossStatusPush.newBuilder()
                .setMonsterId(worldBoss.getMonsterId())
                .setName(worldBoss.getName())
                .setAlive(!worldBoss.isDead())
                .setHp(worldBoss.getHp())
                .setHpMax(worldBoss.getHpMax())
                .setRespawnAtMillis(worldBoss.isDead() ? worldBoss.getReviveAtMillis() : 0L);
        List<MapMonsterEntity.BossDamageRecord> sorted = new ArrayList<>(worldBoss.getRoleId2BossDamageMap().values());
        sorted.sort(Comparator.comparingLong(MapMonsterEntity.BossDamageRecord::damage).reversed());
        int count = 0;
        for (MapMonsterEntity.BossDamageRecord rec : sorted) {
            builder.addDamageTop(BossDamageEntry.newBuilder()
                    .setRoleId(rec.roleId())
                    .setSectorId(rec.sectorId())
                    .setNickname(rec.nickname())
                    .setDamage(rec.damage())
                    .build());
            count++;
            if (count >= 5) {
                break;
            }
        }
        return builder.build();
    }

    private void syncPlayerStateToGame(MapPlayerEntity player, long nowMillis, boolean force) {
        if (!force && !player.isDirtyForSync()) {
            return;
        }
        player.markSynced(nowMillis);
        transport.sendCallback(player.getSectorId(), GameMapCallbackAsk.newBuilder()
                .setRoleId(player.getRoleId())
                .setCallbackType(CALLBACK_SYNC_STATE)
                .setMapId(mapId)
                .setMapIndex(mapIndex)
                .setIsCrossMap(crossMap)
                .setX((int) Math.round(player.getX()))
                .setY((int) Math.round(player.getY()))
                .setHp(player.getHp())
                .setMp(player.getMp())
                .build());
    }

    private void removeDotZonesOfCaster(int casterEntityId) {
        activeDotZones.removeIf(zone -> zone.getCasterEntityId() == casterEntityId);
    }

    private void sendToAoi(MapEntityBase entity, Message push) {
        List<MapPlayerEntity> watchers = towerAOI.getWatchersForEntity(entity);
        for (MapPlayerEntity watcher : watchers) {
            transport.sendToPlayer(watcher.getRoleId(), watcher.getSectorId(), push);
        }
    }

    private void sendToWatchers(List<MapPlayerEntity> watchers, Message push, long excludeRoleId) {
        for (MapPlayerEntity watcher : watchers) {
            if (watcher.getRoleId() != excludeRoleId) {
                transport.sendToPlayer(watcher.getRoleId(), watcher.getSectorId(), push);
            }
        }
    }

    private String formatLineTag() {
        return lineId > 0 ? "【" + lineId + "线】" : "";
    }

    private void reportLineRuntimeState() {
        if (copyMap || lineId <= 0) {
            return;
        }
        boolean hasBoss = worldBoss != null;
        boolean bossAlive = hasBoss && !worldBoss.isDead();
        String bossName = hasBoss ? worldBoss.getName() : "";
        long bossRespawnAt = (hasBoss && worldBoss.isDead()) ? worldBoss.getReviveAtMillis() : 0L;
        transport.onLineRuntimeStateChanged(
                mapId,
                lineId,
                roleId2PlayerMap.size(),
                hasBoss,
                bossAlive,
                bossName,
                bossRespawnAt
        );
    }

    private static double dist(double x1, double y1, double x2, double y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }
}
