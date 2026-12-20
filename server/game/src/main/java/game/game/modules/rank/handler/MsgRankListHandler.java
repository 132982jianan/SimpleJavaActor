package game.game.modules.rank.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.player.model.Player;
import game.game.modules.rank.RankService;
import game.proto.RankListReq;

/*
 功能：处理客户端排行榜列表查询请求（MsgRankListReq）。
 */
public final class MsgRankListHandler extends AbsPlayerRequestHandler<Player, RankListReq> {
    // 查询积分榜或豆子榜 TopN 及当前玩家排名并回包
    private RankService rankService;

    @Override
    public void onInit() {
        rankService = RankService.getIns();
    }

    @Override
    public void handlePlayerRequest(Player player, RankListReq request) {
        rankService.handleRankList(player, request);
    }
}
