package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapSwitchLineReq;

/*
 功能：客户端手动切换当前地图分线或一键跟随队长分线请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapSwitchLineHandler extends AbsPlayerRequestHandler<PlayerActor, MapSwitchLineReq> {
    // 校验切线冷却、死亡限制与负载并执行原地切线
    private MapService mapService;

    @Override
    public void onInit() {
        mapService = MapService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, MapSwitchLineReq mapSwitchLineReq) {
        mapService.handleMapSwitchLine(playerActor, mapSwitchLineReq);
    }
}
