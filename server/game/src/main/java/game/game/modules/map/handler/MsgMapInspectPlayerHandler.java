package game.game.modules.map.handler;

import game.game.clientMessage.handler.AbsPlayerRequestHandler;
import game.game.modules.map.MapService;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapInspectPlayerReq;

/*
 功能：客户端查看场景目标玩家信息请求处理器（Owner=PlayerActor）。
 */
public final class MsgMapInspectPlayerHandler extends AbsPlayerRequestHandler<PlayerActor, MapInspectPlayerReq> {
    // 查询场景中指定玩家的战力、称号与装备详情
    private MapService mapService;

    @Override
    public void onInit() {
        mapService = MapService.getIns();
    }

    @Override
    public void handlePlayerRequest(PlayerActor playerActor, MapInspectPlayerReq mapInspectPlayerReq) {
        mapService.handleMapInspectPlayer(playerActor, mapInspectPlayerReq);
    }
}
