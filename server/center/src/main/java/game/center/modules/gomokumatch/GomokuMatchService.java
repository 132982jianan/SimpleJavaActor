package game.center.modules.gomokumatch;

import game.center.modules.gomokumatch.actor.GomokuMatchActor;
import game.center.modules.gomokumatch.manager.GomokuMatchActorManager;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.rpc.proto.CenterCancelGomokuMatchAnswer;
import game.rpc.proto.CenterCancelGomokuMatchAsk;
import game.rpc.proto.CenterJoinGomokuMatchAnswer;
import game.rpc.proto.CenterJoinGomokuMatchAsk;

/*
 功能：Center 五子棋匹配领域服务唯一入口。
 */
public final class GomokuMatchService implements IService {
    // 维护全局五子棋 FIFO 匹配队列、配对建房及 GomokuMatchActor 路由投递
    private GomokuMatchActorManager gomokuMatchActorManager;

    public static GomokuMatchService getIns() {
        return SingletonFactory.getInst(GomokuMatchService.class);
    }

    @Override
    public void onInit() {
        gomokuMatchActorManager = SingletonFactory.getInst(GomokuMatchActorManager.class);
    }

    /*
     功能：在 GomokuMatchActor 邮箱内处理玩家入队匹配。
     */
    public CenterJoinGomokuMatchAnswer handleGomokuMatchJoinQueue(
            GomokuMatchActor actor,
            CenterJoinGomokuMatchAsk request
    ) {
        return gomokuMatchActorManager.handleGomokuMatchJoinQueue(actor, request);
    }

    /*
     功能：在 GomokuMatchActor 邮箱内处理玩家取消匹配。
     */
    public CenterCancelGomokuMatchAnswer handleGomokuMatchCancelQueue(
            GomokuMatchActor actor,
            CenterCancelGomokuMatchAsk request
    ) {
        return gomokuMatchActorManager.handleGomokuMatchCancelQueue(actor, request);
    }

    /*
     功能：投递玩家加入五子棋匹配请求至 GomokuMatchActor。
     */
    public CenterJoinGomokuMatchAnswer callGomokuMatchActorJoinMatch(CenterJoinGomokuMatchAsk request) {
        return gomokuMatchActorManager.callGomokuMatchActorJoinMatch(request);
    }

    /*
     功能：投递玩家取消五子棋匹配请求至 GomokuMatchActor。
     */
    public CenterCancelGomokuMatchAnswer callGomokuMatchActorCancelMatch(CenterCancelGomokuMatchAsk request) {
        return gomokuMatchActorManager.callGomokuMatchActorCancelMatch(request);
    }
}
