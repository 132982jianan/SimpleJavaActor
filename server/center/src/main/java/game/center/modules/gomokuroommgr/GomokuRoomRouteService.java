package game.center.modules.gomokuroommgr;

import game.center.modules.gomokuroommgr.actor.GomokuRoomMgrActor;
import game.center.modules.gomokuroommgr.manager.GomokuRoomMgrActorManager;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.rpc.proto.CenterGomokuRoomFinishedAnswer;
import game.rpc.proto.CenterGomokuRoomFinishedAsk;
import game.rpc.proto.GomokuRoomMgrQueryPlayerAnswer;
import game.rpc.proto.GomokuRoomMgrQueryPlayerAsk;
import game.rpc.proto.GomokuRoomMgrRegisterAnswer;
import game.rpc.proto.GomokuRoomMgrRegisterAsk;

/*
 功能：Center 五子棋房间路由管理领域服务唯一入口。
 */
public final class GomokuRoomRouteService implements IService {
    // 维护纯内存五子棋房间与玩家归属索引并负责 GomokuRoomMgrActor 路由投递
    private GomokuRoomMgrActorManager gomokuRoomMgrActorManager;

    public static GomokuRoomRouteService getIns() {
        return SingletonFactory.getInst(GomokuRoomRouteService.class);
    }

    @Override
    public void onInit() {
        gomokuRoomMgrActorManager = SingletonFactory.getInst(GomokuRoomMgrActorManager.class);
    }

    /*
     功能：在 GomokuRoomMgrActor 邮箱内登记新建五子棋房间路由。
     */
    public GomokuRoomMgrRegisterAnswer handleGomokuRoomRouteRegister(
            GomokuRoomMgrActor actor,
            GomokuRoomMgrRegisterAsk request
    ) {
        return gomokuRoomMgrActorManager.handleGomokuRoomRouteRegister(actor, request);
    }

    /*
     功能：在 GomokuRoomMgrActor 邮箱内移除已终局五子棋房间路由。
     */
    public CenterGomokuRoomFinishedAnswer handleGomokuRoomRouteRemove(
            GomokuRoomMgrActor actor,
            CenterGomokuRoomFinishedAsk request
    ) {
        return gomokuRoomMgrActorManager.handleGomokuRoomRouteRemove(actor, request);
    }

    /*
     功能：在 GomokuRoomMgrActor 邮箱内查询指定玩家活跃五子棋房间路由。
     */
    public GomokuRoomMgrQueryPlayerAnswer handleGomokuRoomRouteQueryPlayer(
            GomokuRoomMgrActor actor,
            GomokuRoomMgrQueryPlayerAsk request
    ) {
        return gomokuRoomMgrActorManager.handleGomokuRoomRouteQueryPlayer(actor, request);
    }

    /*
     功能：投递登记新建五子棋房间路由请求至 GomokuRoomMgrActor。
     */
    public GomokuRoomMgrRegisterAnswer callGomokuRoomMgrActorRegisterRoom(GomokuRoomMgrRegisterAsk request) {
        return gomokuRoomMgrActorManager.callGomokuRoomMgrActorRegisterRoom(request);
    }

    /*
     功能：投递终局清理请求至 GomokuRoomMgrActor。
     */
    public CenterGomokuRoomFinishedAnswer callGomokuRoomMgrActorFinishRoom(CenterGomokuRoomFinishedAsk request) {
        return gomokuRoomMgrActorManager.callGomokuRoomMgrActorFinishRoom(request);
    }

    /*
     功能：查询指定玩家是否存在未结束的五子棋房间。
     */
    public GomokuRoomMgrQueryPlayerAnswer callGomokuRoomMgrActorQueryPlayerRoom(GomokuRoomMgrQueryPlayerAsk request) {
        return gomokuRoomMgrActorManager.callGomokuRoomMgrActorQueryPlayerRoom(request);
    }
}
