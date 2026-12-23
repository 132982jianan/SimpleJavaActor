package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapInterruptSkillReq;

/*
 功能：客户端主动取消当前引导或前摇施法请求处理器。
 */
public final class MsgMapInterruptSkillHandler extends AbsPlayerRequestHandler<PlayerActor, MapInterruptSkillReq> {
    // 委托 MapService 通知当前场景中断引导/前摇施法
    private MapService mapService;

    @Override
    public void onInit() {
        mapService = MapService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor owner, MapInterruptSkillReq request) {
        mapService.handleMapInterruptSkill(owner, request);
    }
}
