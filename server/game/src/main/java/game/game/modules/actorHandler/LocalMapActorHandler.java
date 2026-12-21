package game.game.modules.actorHandler;

import game.common.actor.AbsActorHandler;
import game.common.actor.ActorRegistryBuilder;
import game.game.modules.localmap.LocalMapService;
import game.game.modules.localmap.actor.LocalMapActor;
import game.game.modules.localmap.actor.LocalMapActorId;
import game.game.modules.localmap.actor.LocalMapActorState;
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

/*
 功能：Game 节点本服常驻大世界地图 LocalMapActor 消息注册处理器。
 */
public final class LocalMapActorHandler extends AbsActorHandler<LocalMapActorId, LocalMapActorState, LocalMapActor> {
    // 委托 LocalMapService 执行比奇主城与盟重荒野的地图战斗引擎处理
    private LocalMapService localMapService;

    @Override
    public void onInit() {
        localMapService = LocalMapService.getIns();
    }

    @Override
    protected void configure(ActorRegistryBuilder<LocalMapActorId, LocalMapActorState, LocalMapActor> builder) {
        /*******************非玩家请求*******************/

        //功能：（GameStart/SubLineRegistry）幂等初始化本服常驻大世界地图分线引擎
        builder.protoRequestSpawn(MapActorInitAsk.class, MapActorInitAnswer.class,
                (actor, ask, spawning) -> localMapService.handleMapInit(actor, ask, spawning));
        //功能：（PlayerActor）玩家进入本服大世界地图
        builder.protoRequest(MapActorEnterAsk.class, MapActorEnterAnswer.class,
                (actor, ask) -> localMapService.handleMapEnter(actor, ask));
        //功能：（PlayerActor）玩家离开本服大世界地图
        builder.protoRequest(MapActorLeaveAsk.class, MapActorLeaveAnswer.class,
                (actor, ask) -> localMapService.handleMapLeave(actor, ask));
        //功能：（PlayerActor）玩家在本服地图寻路移动
        builder.protoRequest(MapActorMoveAsk.class, MapActorMoveAnswer.class,
                (actor, ask) -> localMapService.handleMapMove(actor, ask));
        //功能：（PlayerActor）玩家在本服地图释放技能
        builder.protoRequest(MapActorUseSkillAsk.class, MapActorUseSkillAnswer.class,
                (actor, ask) -> localMapService.handleMapUseSkill(actor, ask));
        //功能：（PlayerActor）玩家拾取本服地图地面掉落
        builder.protoRequest(MapActorPickItemAsk.class, MapActorPickItemAnswer.class,
                (actor, ask) -> localMapService.handleMapPickItem(actor, ask));
        //功能：（PlayerActor）玩家向本服地图丢弃道具
        builder.protoRequest(MapActorDropItemAsk.class, MapActorDropItemAnswer.class,
                (actor, ask) -> localMapService.handleMapDropItem(actor, ask));
        //功能：（PlayerActor）玩家在本服地图快捷喝药
        builder.protoRequest(MapActorUsePotionAsk.class, MapActorUsePotionAnswer.class,
                (actor, ask) -> localMapService.handleMapUsePotion(actor, ask));
        //功能：（PlayerActor）同步玩家最新属性/装备/称号/队伍到场景实体
        builder.protoRequest(MapActorSyncPlayerAsk.class, MapActorSyncPlayerAnswer.class,
                (actor, ask) -> localMapService.handleMapSyncPlayer(actor, ask));
        //功能：（PlayerActor）查看场景目标玩家信息
        builder.protoRequest(MapActorInspectAsk.class, MapActorInspectAnswer.class,
                (actor, ask) -> localMapService.handleMapInspect(actor, ask));
        //功能：（PlayerActor）广播本服当前地图频道聊天
        builder.protoRequest(MapActorChatAsk.class, MapActorChatAnswer.class,
                (actor, ask) -> localMapService.handleMapChat(actor, ask));
        //功能：（PlayerActor）本服地图内玩家复活
        builder.protoRequest(MapActorRespawnAsk.class, MapActorRespawnAnswer.class,
                (actor, ask) -> localMapService.handleMapRespawn(actor, ask));
        //功能：（PlayerActor GM）立即召唤本服地图世界 Boss
        builder.protoRequest(MapActorGmSpawnBossAsk.class, MapActorGmSpawnBossAnswer.class,
                (actor, ask) -> localMapService.handleMapGmSpawnBoss(actor, ask));
        //功能：（LocalMap 定时器）200ms 场景战斗与怪物 AI 心跳
        builder.protoRequest(MapActorTickAsk.class, MapActorTickAnswer.class,
                (actor, ask) -> localMapService.handleMapTick(actor, ask));
        //功能：（GameStart）停服关闭本服地图 Actor
        builder.protoRequest(MapActorShutdownAsk.class, MapActorShutdownAnswer.class,
                (actor, ask) -> localMapService.handleMapShutdown(actor, ask));
    }
}
