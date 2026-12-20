package game.game.modules.rank.handler;

import game.common.service.SingletonFactory;
import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.model.Player;
import game.game.modules.rank.RankService;
import game.proto.RankListReq;

/*
 功能：处理客户端排行榜列表查询请求（MsgRankListReq）。
 */
public final class MsgRankListHandler extends AbsPlayerRequestHandler<Player, RankListReq> {
    private RankService rankService() {
        return SingletonFactory.getInst(RankService.class);
    }

    @Override
    public void handlePlayerRequest(Player player, RankListReq request) {
        rankService().handleRankList(player, request);
    }
}
