package game.center.modules.crossmatch;

import game.center.modules.crossmatch.actor.CrossMatchActor;
import game.center.modules.crossmatch.manager.CrossMatchActorManager;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.rpc.proto.CenterCancelCopyMatchAnswer;
import game.rpc.proto.CenterCancelCopyMatchAsk;
import game.rpc.proto.CenterMatchTickAnswer;
import game.rpc.proto.CenterMatchTickAsk;
import game.rpc.proto.CenterQueryCrossLinesAnswer;
import game.rpc.proto.CenterQueryCrossLinesAsk;
import game.rpc.proto.CenterRouteCrossMapAnswer;
import game.rpc.proto.CenterRouteCrossMapAsk;
import game.rpc.proto.CenterStartCopyMatchAnswer;
import game.rpc.proto.CenterStartCopyMatchAsk;

/*
 功能：Center 跨服副本匹配与跨服公共大地图路由领域服务唯一入口。
 */
public final class CrossMatchService implements IService {
    // 托管 CrossMatchActor 跨服副本排队、定时开房与跨服公共地图节点路由
    private CrossMatchActorManager crossMatchActorManager;

    public static CrossMatchService getIns() {
        return SingletonFactory.getInst(CrossMatchService.class);
    }

    @Override
    public void onInit() {
        crossMatchActorManager = SingletonFactory.getInst(CrossMatchActorManager.class);
    }

    /*
     功能：启动跨服匹配每秒巡检定时器。
     */
    public void startMatchTicker() {
        crossMatchActorManager.startMatchTicker();
    }

    /*
     功能：停止跨服匹配定时器。
     */
    public void stopMatchTicker() {
        crossMatchActorManager.stopMatchTicker();
    }

    /*
     功能：同步调用 CrossMatchActor 提交单人或队长带队跨服副本匹配。
     */
    public CenterStartCopyMatchAnswer callCrossMatchActorStartCopyMatch(CenterStartCopyMatchAsk centerStartCopyMatchAsk) {
        return crossMatchActorManager.callCrossMatchActorStartCopyMatch(centerStartCopyMatchAsk);
    }

    /*
     功能：同步调用 CrossMatchActor 取消跨服副本匹配。
     */
    public CenterCancelCopyMatchAnswer callCrossMatchActorCancelCopyMatch(CenterCancelCopyMatchAsk centerCancelCopyMatchAsk) {
        return crossMatchActorManager.callCrossMatchActorCancelCopyMatch(centerCancelCopyMatchAsk);
    }

    /*
     功能：同步调用 CrossGame 路由跨服公共大地图（如 map4 沙巴克跨服秘境）并预占分线。
     */
    public CenterRouteCrossMapAnswer callCrossGameRoutePublicMap(CenterRouteCrossMapAsk centerRouteCrossMapAsk) {
        return crossMatchActorManager.callCrossGameRoutePublicMap(centerRouteCrossMapAsk);
    }

    /*
     功能：同步调用 CrossGame 查询跨服公共大地图全部活跃分线摘要。
     */
    public CenterQueryCrossLinesAnswer callCrossGameQueryMapLines(CenterQueryCrossLinesAsk centerQueryCrossLinesAsk) {
        return crossMatchActorManager.callCrossGameQueryMapLines(centerQueryCrossLinesAsk);
    }

    /*
     功能：CrossMatchActor 邮箱内处理开始匹配。
     */
    public CenterStartCopyMatchAnswer handleStartCopyMatch(
            CrossMatchActor crossMatchActor,
            CenterStartCopyMatchAsk centerStartCopyMatchAsk,
            boolean spawning
    ) {
        return crossMatchActorManager.handleStartCopyMatch(crossMatchActor, centerStartCopyMatchAsk, spawning);
    }

    /*
     功能：CrossMatchActor 邮箱内处理取消匹配。
     */
    public CenterCancelCopyMatchAnswer handleCancelCopyMatch(
            CrossMatchActor crossMatchActor,
            CenterCancelCopyMatchAsk centerCancelCopyMatchAsk,
            boolean spawning
    ) {
        return crossMatchActorManager.handleCancelCopyMatch(crossMatchActor, centerCancelCopyMatchAsk, spawning);
    }

    /*
     功能：CrossMatchActor 邮箱内执行匹配队列巡检。
     */
    public CenterMatchTickAnswer handleMatchTick(
            CrossMatchActor crossMatchActor,
            CenterMatchTickAsk centerMatchTickAsk,
            boolean spawning
    ) {
        return crossMatchActorManager.handleMatchTick(crossMatchActor, centerMatchTickAsk, spawning);
    }
}
