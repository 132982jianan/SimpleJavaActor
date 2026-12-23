package game.game.modules.map.engine.module;

import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapMonsterEntity;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.common.modules.account.config.AccountConfigModule;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.time.GameClock;
import game.common.xls.GlobalConfig;
import game.common.xls.MapConfig;
import game.common.xls.MapMonsterConfig;
import game.common.xls.MonsterConfig;
import game.common.xls.SkillConfig;
import game.proto.BossDamageEntry;
import game.proto.MapBossStatusPush;
import game.proto.MapEntityChangePush;
import game.proto.MapMovePush;
import game.proto.MapPoint;
import game.rpc.proto.GameMapCallbackAsk;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/*
 功能：场景怪物刷怪、AI 状态机与世界 Boss 讨伐结算组件。
 */
public final class MapModMonster extends AbsMapModule {
    // 当前场景配置的世界/跨服 Boss 实体引用（无 Boss 地图为 null）
    private MapMonsterEntity worldBoss;
    // 上一次全图广播世界 Boss 伤害榜与血量状态的时间戳（毫秒）
    private long lastBossBroadcastMillis;
    // 怪物 AI 状态机决策节流累加器（每 200ms 决策一次，移动插值每 50ms 推进）
    private int aiTickAccumMillis;

    public MapModMonster(MapWorldEngine scene) {
        super(scene);
    }

    /*
     功能：获取当前场景的世界 Boss 实体（若无则返回 null）。
     */
    public MapMonsterEntity getWorldBoss() {
        return worldBoss;
    }

    /*
     功能：初始化刷出当前地图配置的全部常驻怪物与世界 Boss。
     */
    @Override
    public void onInit(long nowMillis) {
        // 1. 读取当前地图配置的刷怪点列表并逐个解析怪物模板
        List<MapMonsterConfig> spawns = LegendConfigModule.getMonstersByMap(scene.getMapId());
        for (MapMonsterConfig mapMonsterConfig : spawns) {
            MonsterConfig monsterConfig = LegendConfigModule.getMonster(mapMonsterConfig.monsterId);
            if (monsterConfig == null) {
                continue;
            }

            // 2. 实例化怪物实体、登记索引与灯塔 AOI，并记录世界 Boss 引用
            MapMonsterEntity monster = new MapMonsterEntity(
                    scene.getModObjs().allocateEntityId(),
                    mapMonsterConfig,
                    monsterConfig,
                    nowMillis
            );
            scene.getModObjs().addMonster(monster);
            scene.getModAoi().addObject(monster);
            if (monster.isWorldBoss()) {
                this.worldBoss = monster;
            }
        }
    }

    /*
     功能：50ms 场景心跳——每帧平滑推进怪物移动插值，每 200ms 节流执行怪物 AI 状态机决策并每 2 秒推送世界 Boss 状态。
     */
    @Override
    public void onTick(long nowMillis, int deltaMillis) {
        // 1. 每 50ms 推进移动插值，每 200ms 驱动一次怪物 AI 状态机
        double deltaSeconds = Math.max(0.01, deltaMillis / 1000.0);
        aiTickAccumMillis += deltaMillis;
        boolean runAiDecision = aiTickAccumMillis >= 200;
        if (runAiDecision) {
            aiTickAccumMillis = 0;
        }
        for (MapMonsterEntity monster : scene.getModObjs().getMonsters()) {
            tickMonster(monster, deltaSeconds, nowMillis, runAiDecision);
        }

        // 2. 若场景存在世界 Boss 且有在线玩家，每 2 秒定期推送最新 Boss 血量与伤害榜
        if (worldBoss != null && !scene.getModObjs().isPlayersEmpty() && nowMillis - lastBossBroadcastMillis >= 2_000L) {
            lastBossBroadcastMillis = nowMillis;
            broadcastBossStatus();
        }
    }

    /*
     功能：GM 指令立即复活/召唤当前地图世界 Boss 并返回结果提示。
     */
    public String gmSpawnBoss() {
        // 1. 校验当前地图是否配置了世界 Boss 且处于死亡待刷新状态
        if (worldBoss == null) {
            return "当前地图没有配置世界 Boss（请前往盟重荒野或沙巴克跨服秘境）";
        }
        long nowMillis = GameClock.nowMillis();
        if (!worldBoss.isDead()) {
            return worldBoss.getName() + " 已在场景中存活（HP=" + worldBoss.getHp() + "/" + worldBoss.getHpMax() + "）";
        }

        // 2. 立即复活世界 Boss 并返回提示文案
        reviveMonster(worldBoss, nowMillis);
        return "已立即召唤世界 Boss：" + worldBoss.getName();
    }

    /*
     功能：处理怪物死亡后的复活倒计时、掉落爆装、组队共享经验以及世界 Boss 伤害榜邮件结算。
     */
    public void handleMonsterDeath(MapMonsterEntity monster, MapEntityBase killer, long nowMillis) {
        // 1. 清理怪物持续技能与移动路径，标记死亡复活倒计时并从 AOI 移除
        scene.getModCombat().removeDotZonesOfCaster(monster.getEntityId());
        scene.getModCombat().interruptCastOnControl(monster);
        monster.getPath().clear();
        monster.setAiState(MapMonsterEntity.AiState.DEAD);
        GlobalConfig globalConfig = LegendConfigModule.getGlobal();
        long reviveDelayMillis = monster.isWorldBoss()
                ? Math.max(30L, globalConfig.worldBossRespawnSec) * 1000L
                : ThreadLocalRandom.current().nextLong(10_000L, 18_000L);
        monster.setReviveAtMillis(nowMillis + reviveDelayMillis);

        List<MapPlayerEntity> watchers = scene.getModAoi().removeObject(monster);
        if (!watchers.isEmpty()) {
            scene.getModAoi().sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addDelEntityIds(monster.getEntityId())
                    .build(), 0L);
        }

        // 2. 按怪物掉落表随机爆出地面物品，爆出屠龙宝刀时广播跑马灯
        List<LegendConfigModule.MonsterDropRule> drops = LegendConfigModule.getMonsterDrops(monster.getMonsterId());
        for (LegendConfigModule.MonsterDropRule rule : drops) {
            if (ThreadLocalRandom.current().nextInt(100) < rule.probabilityPercent()) {
                double dropX = scene.getModAoi().clampX(monster.getX() + ThreadLocalRandom.current().nextInt(-70, 71));
                double dropY = scene.getModAoi().clampY(monster.getY() + ThreadLocalRandom.current().nextInt(-70, 71));
                scene.getModObjs().spawnDropItem(rule.itemId(), rule.count(), dropX, dropY, nowMillis);
                if (rule.itemId() == globalConfig.dropWeaponOnDeathItemId) {
                    scene.getTransport().broadcastMarquee(
                            "天降神光！" + scene.formatLineTag() + "【" + monster.getName() + "】爆出了传世神兵【屠龙宝刀】！",
                            "drop",
                            scene.isCrossMap()
                    );
                }
            }
        }

        // 3. 发放击杀经验与任务进度（同图同队成员共享经验）
        if (killer instanceof MapPlayerEntity killerPlayer) {
            List<MapPlayerEntity> beneficiaries = new ArrayList<>();
            beneficiaries.add(killerPlayer);
            if (killerPlayer.getTeamId() > 0) {
                for (MapPlayerEntity candidate : scene.getModObjs().getAllPlayers()) {
                    if (candidate.getRoleId() != killerPlayer.getRoleId()
                            && candidate.getTeamId() == killerPlayer.getTeamId()) {
                        beneficiaries.add(candidate);
                    }
                }
            }
            for (MapPlayerEntity member : beneficiaries) {
                scene.getTransport().sendCallback(member.getSectorId(), GameMapCallbackAsk.newBuilder()
                        .setRoleId(member.getRoleId())
                        .setCallbackType(MapWorldEngine.CALLBACK_EXP_AND_KILL)
                        .setExpDelta(monster.getExpReward())
                        .setMonsterId(monster.getMonsterId())
                        .setIsBossKill(monster.isWorldBoss())
                        .build());
            }
        }

        // 4. 世界/跨服 Boss 额外结算伤害榜邮件奖励并刷新 Boss 状态与分线元数据
        if (monster.isWorldBoss()) {
            settleWorldBossRewards(monster, killer);
            broadcastBossStatus();
            scene.reportLineRuntimeState();
        }
    }

    /*
     功能：构造世界 Boss 当前存活、血量、复活倒计时与前 5 名伤害贡献榜推送。
     */
    public MapBossStatusPush buildBossStatusPush() {
        // 1. 填充世界 Boss 存活状态、当前血量与复活倒计时基础字段
        MapBossStatusPush.Builder bossStatusPushBuilder = MapBossStatusPush.newBuilder()
                .setMonsterId(worldBoss.getMonsterId())
                .setName(worldBoss.getName())
                .setAlive(!worldBoss.isDead())
                .setHp(worldBoss.getHp())
                .setHpMax(worldBoss.getHpMax())
                .setRespawnAtMillis(worldBoss.isDead() ? worldBoss.getReviveAtMillis() : 0L);

        // 2. 按实时伤害降序截取前 5 名伤害贡献榜附加到推送消息
        List<MapMonsterEntity.BossDamageRecord> sorted = new ArrayList<>(worldBoss.getRoleId2BossDamageMap().values());
        sorted.sort(Comparator.comparingLong(MapMonsterEntity.BossDamageRecord::damage).reversed());
        int count = 0;
        for (MapMonsterEntity.BossDamageRecord record : sorted) {
            bossStatusPushBuilder.addDamageTop(BossDamageEntry.newBuilder()
                    .setRoleId(record.roleId())
                    .setSectorId(record.sectorId())
                    .setNickname(record.nickname())
                    .setDamage(record.damage())
                    .build());
            count++;
            if (count >= 5) {
                break;
            }
        }
        return bossStatusPushBuilder.build();
    }

    /*
     功能：向同图全部在线玩家推送世界 Boss 状态更新。
     */
    public void broadcastBossStatus() {
        // 1. 无世界 Boss 配置直接跳过，否则组装最新 Boss 状态推送
        if (worldBoss == null) {
            return;
        }
        MapBossStatusPush push = buildBossStatusPush();

        // 2. 逐一推送给同图全部在线玩家
        for (MapPlayerEntity player : scene.getModObjs().getAllPlayers()) {
            scene.getTransport().sendToPlayer(player.getRoleId(), player.getSectorId(), push);
        }
    }

    private void tickMonster(MapMonsterEntity monster, double deltaSeconds, long nowMillis, boolean runAiDecision) {
        // 1. 死亡状态优先检查刷新复活计时，存活时每 50ms 推进移动插值并刷新灯塔 AOI
        if (monster.getAiState() == MapMonsterEntity.AiState.DEAD) {
            if (nowMillis >= monster.getReviveAtMillis()) {
                reviveMonster(monster, nowMillis);
            }
            return;
        }
        if (monster.canMove() && monster.advanceMovement(deltaSeconds)) {
            scene.getModAoi().updateEntityAoi(monster, nowMillis);
        }
        if (!runAiDecision) {
            return;
        }

        // 2. 按怪物 AI 状态机分发巡逻、回巢、追击与选技能攻击逻辑
        switch (monster.getAiState()) {
            case IDLE -> {
                if (nowMillis >= monster.getNextActionMillis() && monster.canMove()) {
                    double targetX = MapWorldEngine.dist(monster.getX(), monster.getY(), monster.getHomeX(), monster.getHomeY())
                            > MapWorldEngine.dist(monster.getX(), monster.getY(), monster.getPatrolX(), monster.getPatrolY())
                            ? monster.getHomeX()
                            : monster.getPatrolX();
                    double targetY = (targetX == monster.getHomeX()) ? monster.getHomeY() : monster.getPatrolY();
                    List<MapPoint> route = scene.getModAoi().findPath(monster.getX(), monster.getY(), targetX, targetY);
                    if (!route.isEmpty()) {
                        monster.getPath().clear();
                        monster.getPath().addAll(route);
                        monster.setAiState(MapMonsterEntity.AiState.PATROL);
                        scene.getModAoi().sendToAoi(monster, MapMovePush.newBuilder()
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
                if (nowMillis < monster.getNextActionMillis() || monster.isStunned()) {
                    return;
                }
                int effectiveTargetId = monster.resolveEffectiveTarget(nowMillis);
                MapEntityBase target = scene.getModObjs().getEntity(effectiveTargetId);
                if (target == null || target.isDead() || !scene.getModCombat().isHostile(monster, target)) {
                    monster.setTargetEntityId(0);
                    monster.setAiState(MapMonsterEntity.AiState.RETURN_HOME);
                    moveMonsterHome(monster);
                    return;
                }
                if (MapWorldEngine.dist(monster.getHomeX(), monster.getHomeY(), monster.getX(), monster.getY()) > monster.getChaseRange()) {
                    monster.setTargetEntityId(0);
                    monster.setAiState(MapMonsterEntity.AiState.RETURN_HOME);
                    moveMonsterHome(monster);
                    return;
                }
                List<Integer> skills = monster.getSkillIds();
                int chosenSkillId = skills.isEmpty() ? 1001 : skills.get(ThreadLocalRandom.current().nextInt(skills.size()));
                SkillConfig skillConfig = LegendConfigModule.getSkill(chosenSkillId);
                if (skillConfig == null) {
                    monster.setNextActionMillis(nowMillis + 2_000L);
                    return;
                }
                if (monster.isSilenced() && skillConfig.category != 1 && !skillConfig.allowInSilence) {
                    monster.setNextActionMillis(nowMillis + 600L);
                    return;
                }
                int castRange = skillConfig.castRange > 0 ? skillConfig.castRange : 200;
                if (skillConfig.releaseType == 1) {
                    scene.getModCombat().castNpcSkill(monster, skillConfig, monster, monster.getX(), monster.getY(), nowMillis);
                    monster.setNextActionMillis(nowMillis + ThreadLocalRandom.current().nextLong(2_500L, 5_000L));
                } else if (MapWorldEngine.dist(monster.getX(), monster.getY(), target.getX(), target.getY()) <= castRange) {
                    scene.getModCombat().castNpcSkill(monster, skillConfig, target, target.getX(), target.getY(), nowMillis);
                    monster.setNextActionMillis(nowMillis + ThreadLocalRandom.current().nextLong(2_200L, 4_500L));
                } else if (monster.canMove()) {
                    List<MapPoint> chasePath = scene.getModAoi().findPath(monster.getX(), monster.getY(), target.getX(), target.getY());
                    if (!chasePath.isEmpty()) {
                        monster.getPath().clear();
                        monster.getPath().addAll(chasePath);
                        monster.setAiState(MapMonsterEntity.AiState.FOLLOW);
                        scene.getModAoi().sendToAoi(monster, MapMovePush.newBuilder()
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
        // 1. 使用 A* 寻路规划怪物返回出生点的回巢路径
        List<MapPoint> homePath = scene.getModAoi().findPath(monster.getX(), monster.getY(), monster.getHomeX(), monster.getHomeY());

        // 2. 有有效路径时写入移动队列并广播 AOI，否则切回待机状态
        if (!homePath.isEmpty()) {
            monster.getPath().clear();
            monster.getPath().addAll(homePath);
            scene.getModAoi().sendToAoi(monster, MapMovePush.newBuilder()
                    .setEntityId(monster.getEntityId())
                    .setX((int) Math.round(monster.getX()))
                    .setY((int) Math.round(monster.getY()))
                    .addAllPath(homePath)
                    .build());
        } else {
            monster.setAiState(MapMonsterEntity.AiState.IDLE);
        }
    }

    private void settleWorldBossRewards(MapMonsterEntity boss, MapEntityBase killer) {
        // 1. 组装击杀者区服名号并广播世界/跨服 Boss 讨伐捷报跑马灯
        String killerName = killer instanceof MapPlayerEntity killerPlayer
                ? ("[" + AccountConfigModule.formatSectorName(killerPlayer.getSectorId()) + "]" + killerPlayer.getNickname())
                : "玛法勇士";
        scene.getTransport().broadcastMarquee(
                "捷报！" + killerName + " 带领众英雄成功讨伐" + scene.formatLineTag() + "【" + boss.getName() + "】，伤害榜奖励已通过邮件发放！",
                "boss",
                scene.isCrossMap()
        );

        // 2. 按累计伤害降序排列并向前 10 名参与者所属 Game 服发送阶梯邮件奖励回调
        List<MapMonsterEntity.BossDamageRecord> sorted = new ArrayList<>(boss.getRoleId2BossDamageMap().values());
        sorted.sort(Comparator.comparingLong(MapMonsterEntity.BossDamageRecord::damage).reversed());
        int rank = 1;
        for (MapMonsterEntity.BossDamageRecord record : sorted) {
            long goldReward = rank == 1 ? 500L : (rank == 2 ? 300L : (rank == 3 ? 200L : 100L));
            int itemId = rank == 1 ? 1106 : (rank <= 3 ? 1602 : 1601);
            int itemNum = rank == 1 ? 1 : 3;
            scene.getTransport().sendCallback(record.sectorId(), GameMapCallbackAsk.newBuilder()
                    .setRoleId(record.roleId())
                    .setCallbackType(MapWorldEngine.CALLBACK_BOSS_REWARD_MAIL)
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
        // 1. 重置怪物满血状态与坐标，重新加入灯塔 AOI 并广播现身
        monster.resetForRevive(nowMillis);
        List<MapPlayerEntity> watchers = scene.getModAoi().addObject(monster);
        if (!watchers.isEmpty()) {
            scene.getModAoi().sendToWatchers(watchers, MapEntityChangePush.newBuilder()
                    .addAddEntities(monster.toProto(nowMillis))
                    .build(), 0L);
        }

        // 2. 若为世界/跨服 Boss，额外播报降临跑马灯并刷新 Boss 状态与分线元数据
        if (monster.isWorldBoss()) {
            MapConfig mapConfig = LegendConfigModule.getMap(scene.getMapId());
            String mapName = mapConfig != null ? mapConfig.name : ("地图" + scene.getMapId());
            scene.getTransport().broadcastMarquee(
                    "警告！世界 Boss【" + monster.getName() + "】已降临【" + mapName + "】" + scene.formatLineTag() + "，请玛法勇士速往讨伐！",
                    "boss",
                    scene.isCrossMap()
            );
            broadcastBossStatus();
            scene.reportLineRuntimeState();
        }
    }
}
