package game.game.modules.map.engine;

import game.game.modules.map.engine.event.CombatEventBus;
import game.game.modules.map.engine.module.AbsMapModule;
import game.game.modules.map.engine.module.MapModAoi;
import game.game.modules.map.engine.module.MapModBuff;
import game.game.modules.map.engine.module.MapModCombat;
import game.game.modules.map.engine.module.MapModCopy;
import game.game.modules.map.engine.module.MapModMonster;
import game.game.modules.map.engine.module.MapModObjs;
import game.game.modules.map.engine.module.MapModTraining;
import game.game.modules.map.engine.scheduler.SceneScheduler;
import game.common.modules.account.config.AccountConfigModule;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.time.GameClock;
import game.common.xls.MapConfig;
import game.proto.ChatMessage;
import game.proto.ErrorCode;
import game.proto.MapEnterResp;
import game.proto.MapEntityChangePush;
import game.proto.MapInspectPlayerResp;
import game.proto.MapMovePush;
import game.proto.MapPoint;
import game.rpc.proto.GameMapCallbackAsk;
import game.rpc.proto.MapActorGmCombatAnswer;
import game.rpc.proto.MapActorGmCombatAsk;
import game.rpc.proto.MapActorMoveAsk;
import game.rpc.proto.MapActorPickItemAnswer;
import game.rpc.proto.MapActorRespawnAnswer;
import game.rpc.proto.MapActorUsePotionAnswer;
import game.rpc.proto.MapActorUseSkillAnswer;
import game.rpc.proto.MapActorUseSkillAsk;
import game.rpc.proto.MapPlayerInit;
import game.rpc.proto.SavedBuffInfo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.Getter;

/*
 功能：传奇单图核心场景引擎（由单个 MapActor 虚拟线程串行独占驱动，采用组件式架构按需装配 MapModObjs/MapModAoi/MapModCombat/MapModMonster/MapModCopy）。
 */
public final class MapWorldEngine {
    // 回调类型：同步玩家最新坐标与实时血蓝回 Game 服
    public static final int CALLBACK_SYNC_STATE = 1;
    // 回调类型：击杀怪物结算经验与任务进度
    public static final int CALLBACK_EXP_AND_KILL = 2;
    // 回调类型：拾取地面掉落物进入背包或邮件补发
    public static final int CALLBACK_PICK_ITEM = 3;
    // 回调类型：玩家阵亡爆装后清空对应装备槽位
    public static final int CALLBACK_CLEAR_EQUIP = 4;
    // 回调类型：场景触发切换目标地图
    public static final int CALLBACK_SWITCH_MAP = 5;
    // 回调类型：世界/跨服 Boss 伤害榜邮件发奖
    public static final int CALLBACK_BOSS_REWARD_MAIL = 6;

    // 地图配置表 ID（如 1=比奇城 2=盟重荒野 3=魔龙巢穴 4=沙巴克跨服秘境）
    @Getter
    private final int mapId;
    // 全局唯一地图实例索引（静态公共分线按编码规则生成，动态副本由发号器分配）
    @Getter
    private final long mapIndex;
    // 静态公共地图分线编号（动态副本固定为 0）
    @Getter
    private final int lineId;
    // 是否为动态副本场景
    @Getter
    private final boolean copyMap;
    // 是否为跨服场景
    @Getter
    private final boolean crossMap;
    // 场景下行消息与结算回调传输通道（本服直投或跨服 gRPC）
    @Getter
    private final IMapTransport transport;

    // 场景内单线程高精度优先队列调度器（50ms 心跳驱动）
    @Getter
    private final SceneScheduler scheduler = new SceneScheduler();
    // 场景内同步战斗事件总线（服务被动与 Buff 触发器）
    @Getter
    private final CombatEventBus eventBus = new CombatEventBus();

    // 已装配的场景组件有序列表（按装配顺序驱动初始化、入离图事件与 50ms Tick）
    private final List<AbsMapModule> modules = new ArrayList<>();
    // 组件类型到组件实例的映射表（用于按需获取可选组件，如 MapModCopy / MapModTraining）
    private final Map<Class<? extends AbsMapModule>, AbsMapModule> moduleClass2ModuleMap = new HashMap<>();

    // 实体与对象索引管理组件（实体 ID 分配、玩家/怪物/召唤物/木桩/掉落物生命周期）
    @Getter
    private final MapModObjs modObjs;
    // 视野 AOI 与行走网格寻路组件
    @Getter
    private final MapModAoi modAoi;
    // 战斗技能、效果引擎、持续区域、陷阱与召唤物协调组件
    @Getter
    private final MapModCombat modCombat;
    // 怪物刷新、AI 状态机与世界 Boss 组件
    @Getter
    private final MapModMonster modMonster;
    // 场景级 Buff 与属性增量批量同步组件（放于末尾确保每帧 Tick 统一刷新脏同步）
    @Getter
    private final MapModBuff modBuff;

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
        // 1. 校验地图配置并初始化场景基础元信息与传输通道
        MapConfig mapConfig = LegendConfigModule.getMap(mapId);
        if (mapConfig == null) {
            throw new IllegalArgumentException("未知地图配置: mapId=" + mapId);
        }
        this.mapId = mapId;
        this.mapIndex = mapIndex;
        this.lineId = copyMap ? 0 : lineId;
        this.copyMap = copyMap;
        this.crossMap = crossMap;
        this.transport = transport;

        // 2. 按依赖顺序装配核心场景组件，副本场景额外按需挂载 MapModCopy，MapModBuff 放末尾统一刷新脏同步
        this.modObjs = registerModule(new MapModObjs(this));
        this.modAoi = registerModule(new MapModAoi(this, mapConfig.gridFile));
        this.modCombat = registerModule(new MapModCombat(this));
        this.modMonster = registerModule(new MapModMonster(this));
        registerModule(new MapModTraining(this));
        if (copyMap) {
            registerModule(new MapModCopy(this, allowedRoleIds));
        }
        this.modBuff = registerModule(new MapModBuff(this));

        // 3. 依次执行全部已装配组件的初始化钩子并上报初始分线状态
        long nowMillis = GameClock.nowMillis();
        for (AbsMapModule module : modules) {
            module.onInit(nowMillis);
        }
        reportLineRuntimeState();
    }

    /*
     功能：向当前场景注册并装配一个场景组件。
     */
    public <T extends AbsMapModule> T registerModule(T module) {
        modules.add(module);
        moduleClass2ModuleMap.put(module.getClass(), module);
        return module;
    }

    /*
     功能：按组件类型查找已装配的可选场景组件（未装配时返回 null）。
     */
    @SuppressWarnings("unchecked")
    public <T extends AbsMapModule> T getModule(Class<T> moduleClass) {
        return (T) moduleClass2ModuleMap.get(moduleClass);
    }

    /*
     功能：校验目标角色是否允许进入本场景（副本由 MapModCopy 校验白名单，大世界直接放行）。
     */
    public boolean isPlayerAllowed(long roleId) {
        MapModCopy copyModule = getModule(MapModCopy.class);
        return copyModule == null || copyModule.isPlayerAllowed(roleId);
    }

    /*
     功能：获取当前场景在线玩家人数。
     */
    public int getOnlinePlayerCount() {
        return modObjs.getOnlinePlayerCount();
    }

    /*
     功能：处理玩家进入场景，完成实体登记、灯塔 AOI 首帧快照与组件入图通知。
     */
    public MapEnterResp enterPlayer(MapPlayerInit mapPlayerInit) {
        // 1. 校验副本准入权限，若角色已在图内则先清理旧实体防止重复占位
        long nowMillis = GameClock.nowMillis();
        if (!isPlayerAllowed(mapPlayerInit.getRoleId())) {
            return MapEnterResp.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        if (modObjs.getPlayer(mapPlayerInit.getRoleId()) != null) {
            leavePlayer(mapPlayerInit.getRoleId());
        }

        // 2. 钳制出生坐标至地图边界，创建玩家实体并登记场景索引
        double spawnX = modAoi.clampX(mapPlayerInit.getX());
        double spawnY = modAoi.clampY(mapPlayerInit.getY());
        MapPlayerInit clampedInit = mapPlayerInit.toBuilder()
                .setX((int) Math.round(spawnX))
                .setY((int) Math.round(spawnY))
                .build();
        MapPlayerEntity player = new MapPlayerEntity(modObjs.allocateEntityId(), clampedInit);
        player.markSynced(nowMillis);
        modObjs.addPlayer(player);

        // 3. 加入灯塔 AOI 视野，向周边观察者广播自身进入并拉取当前可见实体列表
        List<MapPlayerEntity> existingWatchers = modAoi.addObject(player);
        List<MapEntityBase> visibleEntities = modAoi.addWatcher(player);
        if (!existingWatchers.isEmpty()) {
            MapEntityChangePush addPush = MapEntityChangePush.newBuilder()
                    .addAddEntities(player.toProto(nowMillis))
                    .build();
            modAoi.sendToWatchers(existingWatchers, addPush, player.getRoleId());
        }

        // 4. 通知所有已装配组件玩家入场并组装入图首帧响应
        for (AbsMapModule module : modules) {
            module.onPlayerEnter(player, nowMillis);
        }
        MapEnterResp.Builder mapEnterRespBuilder = MapEnterResp.newBuilder()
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
            mapEnterRespBuilder.addEntities(entity.toProto(nowMillis));
        }
        if (modMonster.getWorldBoss() != null) {
            mapEnterRespBuilder.setBossStatus(modMonster.buildBossStatusPush());
        }
        reportLineRuntimeState();
        return mapEnterRespBuilder.build();
    }

    /*
     功能：处理玩家离开场景，强制同步血蓝坐标、移出 AOI 并通知全部组件执行离图清理。
     */
    public boolean leavePlayer(long roleId) {
        // 1. 移除角色索引并在离图前向 Game 服强制回传最新坐标与血蓝
        MapPlayerEntity player = modObjs.removePlayer(roleId);
        if (player == null) {
            return false;
        }
        long nowMillis = GameClock.nowMillis();
        syncPlayerStateToGame(player, nowMillis, true);

        // 2. 从灯塔 AOI 移除观察者与被观察对象，并向周边玩家广播离场
        modAoi.removeWatcher(player);
        List<MapPlayerEntity> watchers = modAoi.removeObject(player);
        if (!watchers.isEmpty()) {
            MapEntityChangePush removePush = MapEntityChangePush.newBuilder()
                    .addDelEntityIds(player.getEntityId())
                    .build();
            modAoi.sendToWatchers(watchers, removePush, roleId);
        }

        // 3. 通知各场景组件执行离图清理（如战斗 DOT/眩晕、副本空房销毁）并上报分线人数
        for (AbsMapModule module : modules) {
            module.onPlayerLeave(player, nowMillis);
        }
        reportLineRuntimeState();
        return true;
    }

    /*
     功能：处理玩家在场景内寻路移动并向 AOI 广播最新路径。
     */
    public ErrorCode movePlayer(MapActorMoveAsk mapActorMoveAsk) {
        // 1. 校验玩家在图内、存活且未处于眩晕或定身控制状态
        MapPlayerEntity player = modObjs.getPlayer(mapActorMoveAsk.getRoleId());
        if (player == null) {
            return ErrorCode.MapNotFound;
        }
        if (player.isDead()) {
            return ErrorCode.MapRoleDead;
        }
        if (player.isStunned()) {
            return ErrorCode.MapRoleStunned;
        }
        if (player.isRooted()) {
            return ErrorCode.MapRoleRooted;
        }
        long nowMillis = GameClock.nowMillis();
        modCombat.interruptCastOnMove(player);

        // 2. 钳制当前坐标与路径拐点，更新玩家位置、路径队列与灯塔 AOI
        int clampedX = modAoi.clampX(mapActorMoveAsk.getX());
        int clampedY = modAoi.clampY(mapActorMoveAsk.getY());
        List<MapPoint> validPath = new ArrayList<>();
        for (MapPoint mapPoint : mapActorMoveAsk.getPathList()) {
            validPath.add(MapPoint.newBuilder()
                    .setX(modAoi.clampX(mapPoint.getX()))
                    .setY(modAoi.clampY(mapPoint.getY()))
                    .build());
        }
        player.setPosition(clampedX, clampedY);
        player.getPath().clear();
        player.getPath().addAll(validPath);
        modAoi.updateEntityAoi(player, nowMillis);

        // 3. 向 AOI 视野内周边玩家广播最新移动路径
        MapMovePush movePush = MapMovePush.newBuilder()
                .setEntityId(player.getEntityId())
                .setX(clampedX)
                .setY(clampedY)
                .addAllPath(validPath)
                .build();
        modAoi.sendToAoi(player, movePush);
        return ErrorCode.ErrOk;
    }

    /*
     功能：委托战斗组件处理玩家技能释放。
     */
    public MapActorUseSkillAnswer useSkill(MapActorUseSkillAsk mapActorUseSkillAsk) {
        return modCombat.useSkill(mapActorUseSkillAsk);
    }

    /*
     功能：委托战斗组件主动取消当前引导或前摇施法。
     */
    public ErrorCode interruptSkill(long roleId) {
        return modCombat.interruptPlayerSkill(roleId);
    }

    /*
     功能：委托战斗组件在地图虚拟线程内串行执行战斗类 GM 操作。
     */
    public MapActorGmCombatAnswer executeGmCombat(MapActorGmCombatAsk ask) {
        return modCombat.executeGmCombat(ask);
    }

    /*
     功能：处理玩家拾取地面掉落物并回调 Game 服发放道具。
     */
    public MapActorPickItemAnswer pickItem(long roleId, int dropEntityId) {
        // 1. 校验玩家存活、目标掉落物存在且处于可拾取距离内
        MapPlayerEntity player = modObjs.getPlayer(roleId);
        if (player == null) {
            return MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.MapNotFound).build();
        }
        if (player.isDead()) {
            return MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.MapRoleDead).build();
        }
        MapEntityBase entity = modObjs.getEntity(dropEntityId);
        if (!(entity instanceof MapDropItemEntity drop)) {
            return MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.ItemNotFound).build();
        }
        if (dist(player.getX(), player.getY(), drop.getX(), drop.getY()) > 220) {
            return MapActorPickItemAnswer.newBuilder().setCode(ErrorCode.MapDoorTooFar).build();
        }

        // 2. 从场景移除掉落物并异步回调 Game 服将道具发放到玩家背包或邮件
        modObjs.removeDropItem(drop);
        transport.sendCallback(player.getSectorId(), GameMapCallbackAsk.newBuilder()
                .setRoleId(roleId)
                .setCallbackType(CALLBACK_PICK_ITEM)
                .setItemId(drop.getItemId())
                .setItemNum(drop.getNum())
                .build());
        return MapActorPickItemAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setItemId(drop.getItemId())
                .setNum(drop.getNum())
                .build();
    }

    /*
     功能：玩家在当前脚下位置丢弃物品生成地面掉落物。
     */
    public boolean dropItemFromPlayer(long roleId, int itemId, int num) {
        // 1. 校验玩家在图且丢弃数量合法
        MapPlayerEntity player = modObjs.getPlayer(roleId);
        if (player == null || num <= 0) {
            return false;
        }

        // 2. 在玩家脚下坐标生成地面掉落物并广播 AOI
        modObjs.spawnDropItem(itemId, num, player.getX(), player.getY(), GameClock.nowMillis());
        return true;
    }

    /*
     功能：委托战斗组件处理玩家快捷喝药。
     */
    public MapActorUsePotionAnswer usePotion(long roleId, int itemId) {
        return modCombat.usePotion(roleId, itemId);
    }

    /*
     功能：同步角色最新属性、装备、称号与队伍快照到场景玩家实体。
     */
    public boolean syncPlayerSnapshot(MapPlayerInit mapPlayerInit) {
        // 1. 查找目标在线玩家实体
        MapPlayerEntity player = modObjs.getPlayer(mapPlayerInit.getRoleId());
        if (player == null) {
            return false;
        }

        // 2. 应用最新属性外观快照、重算被动/光环挂载并向 AOI 广播状态更新
        player.applyInit(mapPlayerInit, false);
        modBuff.syncPlayerPassiveBuffs(player, GameClock.nowMillis());
        modBuff.flushDirtySyncs();
        modAoi.broadcastEntityStat(player);
        return true;
    }

    /*
     功能：查看场景内指定实体 ID 对应玩家的跨服资料与装备详情。
     */
    public MapInspectPlayerResp inspectPlayer(int entityId) {
        // 1. 按场景实体 ID 查找到目标玩家实体，不存在则返回未找到
        MapEntityBase entity = modObjs.getEntity(entityId);
        if (!(entity instanceof MapPlayerEntity player)) {
            return MapInspectPlayerResp.newBuilder().setCode(ErrorCode.RoleNotFound).build();
        }

        // 2. 组装角色跨服区服名、战力、称号与穿戴装备详情响应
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

    /*
     功能：向同图全部在线玩家广播地图频道聊天消息。
     */
    public ErrorCode broadcastMapChat(ChatMessage message) {
        return modAoi.broadcastMapChat(message, modObjs.getAllPlayers());
    }

    /*
     功能：委托战斗组件处理玩家死亡复活。
     */
    public MapActorRespawnAnswer respawnPlayer(long roleId, boolean inPlace) {
        return modCombat.respawnPlayer(roleId, inPlace);
    }

    /*
     功能：委托怪物组件响应 GM 立即召唤世界 Boss。
     */
    public String gmSpawnBoss() {
        return modMonster.gmSpawnBoss();
    }

    /*
     功能：单图 50ms 心跳驱动，先推进高精度战斗调度器，再依次触发全部已装配场景组件的 onTick 逻辑。
     */
    public void tick(long nowMillis, int deltaMillis) {
        scheduler.tick(nowMillis);
        for (AbsMapModule module : modules) {
            module.onTick(nowMillis, deltaMillis);
        }
    }

    /*
     功能：将玩家最新坐标、血蓝状态及离图长效持久化 Buff 回传至所属 Game 服。
     */
    public void syncPlayerStateToGame(MapPlayerEntity player, long nowMillis, boolean force) {
        // 1. 非强制同步且无脏变更时跳过，否则刷新同步时间戳
        if (!force && !player.isDirtyForSync()) {
            return;
        }
        player.markSynced(nowMillis);

        // 2. 通过传输层回调将坐标、实时血蓝（强制同步时附带长效持久化 Buff）回传至玩家所属 Game 服
        GameMapCallbackAsk.Builder builder = GameMapCallbackAsk.newBuilder()
                .setRoleId(player.getRoleId())
                .setCallbackType(CALLBACK_SYNC_STATE)
                .setMapId(mapId)
                .setMapIndex(mapIndex)
                .setIsCrossMap(crossMap)
                .setX((int) Math.round(player.getX()))
                .setY((int) Math.round(player.getY()))
                .setHp(player.getHp())
                .setMp(player.getMp());
        if (force) {
            List<SavedBuffInfo> savedBuffs = player.getBuffs().exportPersistentBuffs(nowMillis);
            builder.setSavedBuffsValid(true).addAllSavedBuffs(savedBuffs);
        }
        transport.sendCallback(player.getSectorId(), builder.build());
    }

    /*
     功能：格式化跑马灯公告中的分线标识文案。
     */
    public String formatLineTag() {
        return lineId > 0 ? "【" + lineId + "线】" : "";
    }

    /*
     功能：向分线注册表上报当前公共大地图分线的在线人数与世界 Boss 存活状态。
     */
    public void reportLineRuntimeState() {
        // 1. 仅对带分线编号的非副本公共地图上报运行时负载
        if (copyMap || lineId <= 0) {
            return;
        }

        // 2. 采集当前分线人数与世界 Boss 存活/复活状态并回调分线注册表
        MapMonsterEntity worldBoss = modMonster.getWorldBoss();
        boolean hasBoss = worldBoss != null;
        boolean bossAlive = hasBoss && !worldBoss.isDead();
        String bossName = hasBoss ? worldBoss.getName() : "";
        long bossRespawnAt = (hasBoss && worldBoss.isDead()) ? worldBoss.getReviveAtMillis() : 0L;
        transport.onLineRuntimeStateChanged(
                mapId,
                lineId,
                modObjs.getOnlinePlayerCount(),
                hasBoss,
                bossAlive,
                bossName,
                bossRespawnAt
        );
    }

    /*
     功能：计算二维平面两点之间的欧氏距离。
     */
    public static double dist(double x1, double y1, double x2, double y2) {
        return Math.hypot(x1 - x2, y1 - y2);
    }
}
