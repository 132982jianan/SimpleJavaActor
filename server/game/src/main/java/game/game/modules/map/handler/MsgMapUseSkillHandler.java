package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapProxyService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapUseSkillReq;

/*
 功能：客户端释放战法道技能请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapUseSkillHandler extends AbsPlayerRequestHandler<PlayerActor, MapUseSkillReq> {
    // 路由施法请求至本服或跨服地图 Actor 执行战斗结算
    private MapProxyService mapProxyService;

    @Override
    public void onInit() {
        mapProxyService = MapProxyService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor actor, MapUseSkillReq request) {
        mapProxyService.handleMapUseSkill(actor, request);
    }
}
