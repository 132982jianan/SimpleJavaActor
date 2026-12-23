package game.game.modules.actorHandler;

import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.game.modules.map.MapService;
import game.game.modules.map.actor.MapActor;
import game.game.modules.map.actor.MapActorId;
import game.game.modules.map.actor.MapActorState;
import game.rpc.proto.MapActorChatAnswer;
import game.rpc.proto.MapActorChatAsk;
import game.rpc.proto.MapActorDropItemAnswer;
import game.rpc.proto.MapActorDropItemAsk;
import game.rpc.proto.MapActorEnterAnswer;
import game.rpc.proto.MapActorEnterAsk;
import game.rpc.proto.MapActorGmCombatAnswer;
import game.rpc.proto.MapActorGmCombatAsk;
import game.rpc.proto.MapActorGmSpawnBossAnswer;
import game.rpc.proto.MapActorGmSpawnBossAsk;
import game.rpc.proto.MapActorInitAnswer;
import game.rpc.proto.MapActorInitAsk;
import game.rpc.proto.MapActorInspectAnswer;
import game.rpc.proto.MapActorInspectAsk;
import game.rpc.proto.MapActorInterruptSkillAnswer;
import game.rpc.proto.MapActorInterruptSkillAsk;
import game.rpc.proto.MapActorLeaveAnswer;
import game.rpc.proto.MapActorLeaveAsk;
import game.rpc.proto.MapActorMoveAnswer;
import game.rpc.proto.MapActorMoveAsk;
import game.rpc.proto.MapActorPickItemAnswer;
import game.rpc.proto.MapActorPickItemAsk;
import game.rpc.proto.MapActorRespawnAnswer;
import game.rpc.proto.MapActorRespawnAsk;
import game.rpc.proto.MapActorShutdownAnswer;
import game.rpc.proto.MapActorShutdownAsk;
import game.rpc.proto.MapActorSyncPlayerAnswer;
import game.rpc.proto.MapActorSyncPlayerAsk;
import game.rpc.proto.MapActorTickAnswer;
import game.rpc.proto.MapActorTickAsk;
import game.rpc.proto.MapActorUsePotionAnswer;
import game.rpc.proto.MapActorUsePotionAsk;
import game.rpc.proto.MapActorUseSkillAnswer;
import game.rpc.proto.MapActorUseSkillAsk;
import game.rpc.proto.MapCheckValidAnswer;
import game.rpc.proto.MapCheckValidAsk;

/*
 功能：统一 MapActor 消息注册处理器（归属 :game 模块，本服 normal 与跨服 cross 共用一套同进程消息注册表）。
 */
public final class MapActorHandler extends AbsActorHandler<MapActorId, MapActorState, MapActor> {
    // 委托 MapService 执行地图场景引擎初始化与实时战斗消息处理
    private MapService mapService;

    @Override
    public void onInit() {
        mapService = MapService.getIns();
    }

    @Override
    protected void configure(ActorRegistryBuilder<MapActorId, MapActorState, MapActor> builder) {
        /*******************非玩家请求*******************/

        //功能：（Game.GameStart / Map.MapStart / SubLineRegistry / Center.CrossMatchActor -> MapActor）幂等初始化公共地图分线或动态副本引擎。
        builder.protoRequestSpawn(MapActorInitAsk.class, MapActorInitAnswer.class,
                (actor, ask, spawning) -> mapService.handleMapInit(actor, ask, spawning));
        //功能：（Game.PlayerActor -> MapActor）校验地图实例与角色准入资格。
        builder.protoRequest(MapCheckValidAsk.class, MapCheckValidAnswer.class,
                (actor, ask) -> mapService.handleMapCheckValid(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）玩家进入地图并拉取首帧 AOI 快照。
        builder.protoRequest(MapActorEnterAsk.class, MapActorEnterAnswer.class,
                (actor, ask) -> mapService.handleMapEnter(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）玩家离开地图。
        builder.protoRequest(MapActorLeaveAsk.class, MapActorLeaveAnswer.class,
                (actor, ask) -> mapService.handleMapLeave(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）玩家在地图内寻路移动。
        builder.protoRequest(MapActorMoveAsk.class, MapActorMoveAnswer.class,
                (actor, ask) -> mapService.handleMapMove(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）玩家在地图内释放职业技能。
        builder.protoRequest(MapActorUseSkillAsk.class, MapActorUseSkillAnswer.class,
                (actor, ask) -> mapService.handleMapUseSkill(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）玩家主动取消引导或前摇施法。
        builder.protoRequest(MapActorInterruptSkillAsk.class, MapActorInterruptSkillAnswer.class,
                (actor, ask) -> mapService.handleMapInterruptSkill(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）战斗 GM 命令在场景内串行执行调试操作。
        builder.protoRequest(MapActorGmCombatAsk.class, MapActorGmCombatAnswer.class,
                (actor, ask) -> mapService.handleMapGmCombat(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）玩家拾取地图地面掉落物。
        builder.protoRequest(MapActorPickItemAsk.class, MapActorPickItemAnswer.class,
                (actor, ask) -> mapService.handleMapPickItem(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）玩家向地图地面丢弃物品。
        builder.protoRequest(MapActorDropItemAsk.class, MapActorDropItemAnswer.class,
                (actor, ask) -> mapService.handleMapDropItem(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）玩家在地图内快捷喝药。
        builder.protoRequest(MapActorUsePotionAsk.class, MapActorUsePotionAnswer.class,
                (actor, ask) -> mapService.handleMapUsePotion(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）同步角色属性/装备/称号/队伍变化到地图实体。
        builder.protoRequest(MapActorSyncPlayerAsk.class, MapActorSyncPlayerAnswer.class,
                (actor, ask) -> mapService.handleMapSyncPlayer(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）查看地图中目标玩家资料。
        builder.protoRequest(MapActorInspectAsk.class, MapActorInspectAnswer.class,
                (actor, ask) -> mapService.handleMapInspect(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）广播当前地图频道聊天。
        builder.protoRequest(MapActorChatAsk.class, MapActorChatAnswer.class,
                (actor, ask) -> mapService.handleMapChat(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）处理地图内玩家复活。
        builder.protoRequest(MapActorRespawnAsk.class, MapActorRespawnAnswer.class,
                (actor, ask) -> mapService.handleMapRespawn(actor, ask));
        //功能：（Game.PlayerActor -> MapActor）GM 立即召唤当前地图世界 Boss。
        builder.protoRequest(MapActorGmSpawnBossAsk.class, MapActorGmSpawnBossAnswer.class,
                (actor, ask) -> mapService.handleMapGmSpawnBoss(actor, ask));
        //功能：（MapActorManager 定时器 -> MapActor）200ms 场景战斗与怪物 AI 心跳。
        builder.protoRequest(MapActorTickAsk.class, MapActorTickAnswer.class,
                (actor, ask) -> mapService.handleMapTick(actor, ask));
        //功能：（Game.GameStart / Map.MapStart / SubLineRegistry / 动态副本超时 -> MapActor）关闭当前地图 Actor。
        builder.protoRequest(MapActorShutdownAsk.class, MapActorShutdownAnswer.class,
                (actor, ask) -> mapService.handleMapShutdown(actor, ask));
    }
}
