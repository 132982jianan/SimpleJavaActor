package game.game.modules.rank.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.actor.PlayerActor;
import game.game.modules.rank.RankService;
import game.proto.RankListReq;

/*
 功能：本服排行榜查询请求处理器（Owner=PlayerActor）。
 */
public final class MsgRankListHandler extends AbsPlayerRequestHandler<PlayerActor, RankListReq> {
    // 查询本服战力榜/等级榜/财富榜前 N 名及自身名次
    private RankService rankService;

    @Override
    public void onInit() {
        rankService = RankService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, RankListReq rankListReq) {
        rankService.handleRankList(playerActor, rankListReq);
    }
}
