package game.map.modules.actorHandler;

import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.map.modules.crossmap.CrossMapService;
import game.map.modules.crossmap.actor.CrossMapActor;
import game.map.modules.crossmap.actor.CrossMapActorId;
import game.map.modules.crossmap.actor.CrossMapActorState;
import game.rpc.proto.MapActorChatAnswer;
import game.rpc.proto.MapActorChatAsk;
import game.rpc.proto.MapActorDropItemAnswer;
import game.rpc.proto.MapActorDropItemAsk;
import game.rpc.proto.MapActorEnterAnswer;
import game.rpc.proto.MapActorEnterAsk;
import game.rpc.proto.MapActorGmSpawnBossAnswer;
import game.rpc.proto.MapActorGmSpawnBossAsk;
import game.rpc.proto.MapActorInitAnswer;
import game.rpc.proto.MapActorInitAsk;
import game.rpc.proto.MapActorInspectAnswer;
import game.rpc.proto.MapActorInspectAsk;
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
 功能：跨服 Map 节点 CrossMapActor 消息注册处理器。
 */
public final class CrossMapActorHandler extends AbsActorHandler<CrossMapActorId, CrossMapActorState, CrossMapActor> {
    // 委托 CrossMapService 执行跨服地图引擎初始化与战斗消息处理
    private CrossMapService crossMapService;

    @Override
    public void onInit() {
        crossMapService = CrossMapService.getIns();
    }

    @Override
    protected void configure(ActorRegistryBuilder<CrossMapActorId, CrossMapActorState, CrossMapActor> builder) {
        /*******************非玩家请求*******************/

        //功能：（MapStart/Center/SubLineRegistry）幂等初始化跨服公共地图分线或动态副本引擎
        builder.protoRequestSpawn(MapActorInitAsk.class, MapActorInitAnswer.class,
                (actor, ask, spawning) -> crossMapService.handleMapInit(actor, ask, spawning));
        //功能：（Game）校验跨服地图实例与角色准入资格
        builder.protoRequest(MapCheckValidAsk.class, MapCheckValidAnswer.class,
                (actor, ask) -> crossMapService.handleMapCheckValid(actor, ask));
        //功能：（Game）玩家进入跨服地图并拉取首帧 AOI 快照
        builder.protoRequest(MapActorEnterAsk.class, MapActorEnterAnswer.class,
                (actor, ask) -> crossMapService.handleMapEnter(actor, ask));
        //功能：（Game）玩家离开跨服地图
        builder.protoRequest(MapActorLeaveAsk.class, MapActorLeaveAnswer.class,
                (actor, ask) -> crossMapService.handleMapLeave(actor, ask));
        //功能：（Game）玩家在跨服地图寻路移动
        builder.protoRequest(MapActorMoveAsk.class, MapActorMoveAnswer.class,
                (actor, ask) -> crossMapService.handleMapMove(actor, ask));
        //功能：（Game）玩家在跨服地图释放战法道技能
        builder.protoRequest(MapActorUseSkillAsk.class, MapActorUseSkillAnswer.class,
                (actor, ask) -> crossMapService.handleMapUseSkill(actor, ask));
        //功能：（Game）玩家拾取跨服地图地面掉落物
        builder.protoRequest(MapActorPickItemAsk.class, MapActorPickItemAnswer.class,
                (actor, ask) -> crossMapService.handleMapPickItem(actor, ask));
        //功能：（Game）玩家向跨服地图丢弃物品
        builder.protoRequest(MapActorDropItemAsk.class, MapActorDropItemAnswer.class,
                (actor, ask) -> crossMapService.handleMapDropItem(actor, ask));
        //功能：（Game）玩家在跨服地图快捷喝药
        builder.protoRequest(MapActorUsePotionAsk.class, MapActorUsePotionAnswer.class,
                (actor, ask) -> crossMapService.handleMapUsePotion(actor, ask));
        //功能：（Game）同步角色属性/装备/称号/队伍变化到跨服地图实体
        builder.protoRequest(MapActorSyncPlayerAsk.class, MapActorSyncPlayerAnswer.class,
                (actor, ask) -> crossMapService.handleMapSyncPlayer(actor, ask));
        //功能：（Game）查看跨服地图中目标玩家资料
        builder.protoRequest(MapActorInspectAsk.class, MapActorInspectAnswer.class,
                (actor, ask) -> crossMapService.handleMapInspect(actor, ask));
        //功能：（Game）广播跨服地图频道聊天
        builder.protoRequest(MapActorChatAsk.class, MapActorChatAnswer.class,
                (actor, ask) -> crossMapService.handleMapChat(actor, ask));
        //功能：（Game）处理跨服地图内玩家复活
        builder.protoRequest(MapActorRespawnAsk.class, MapActorRespawnAnswer.class,
                (actor, ask) -> crossMapService.handleMapRespawn(actor, ask));
        //功能：（Game GM）立即召唤本跨服地图世界 Boss
        builder.protoRequest(MapActorGmSpawnBossAsk.class, MapActorGmSpawnBossAnswer.class,
                (actor, ask) -> crossMapService.handleMapGmSpawnBoss(actor, ask));
        //功能：（Map 定时器）200ms 场景战斗与怪物 AI 心跳
        builder.protoRequest(MapActorTickAsk.class, MapActorTickAnswer.class,
                (actor, ask) -> crossMapService.handleMapTick(actor, ask));
        //功能：（MapStart/副本超时）关闭当前跨服地图 Actor
        builder.protoRequest(MapActorShutdownAsk.class, MapActorShutdownAnswer.class,
                (actor, ask) -> crossMapService.handleMapShutdown(actor, ask));
    }
}
