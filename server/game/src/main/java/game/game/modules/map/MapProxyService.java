package game.game.modules.map;

import game.common.service.IService;
import game.common.service.SingletonFactory;
import game.game.modules.map.manager.MapProxyManager;
import game.game.modules.player.actor.PlayerActor;
import game.proto.MapChangeMapReq;
import game.proto.MapCopyMatchCancelReq;
import game.proto.MapCopyMatchStartReq;
import game.proto.MapEnterReq;
import game.proto.MapInspectPlayerReq;
import game.proto.MapLineListReq;
import game.proto.MapMoveReq;
import game.proto.MapPickItemReq;
import game.proto.MapRespawnReq;
import game.proto.MapSwitchLineReq;
import game.proto.MapUseSkillReq;

/*
 功能：地图交互代理领域服务唯一入口（统一路由至本服 MapActor 或跨服 Map 节点）。
 */
public final class MapProxyService implements IService {
    // 执行本服与跨服地图进出、寻路、战斗技能、传送阵切换、副本匹配与复活路由
    private MapProxyManager mapProxyManager;

    public static MapProxyService getIns() {
        return SingletonFactory.getInst(MapProxyService.class);
    }

    @Override
    public void onInit() {
        mapProxyManager = SingletonFactory.getInst(MapProxyManager.class);
    }

    /*
     功能：启动本服常驻公共大地图基础分线与 200ms 场景心跳（向统一 MapService 注入本服直投传输通道）。
     */
    public void startLocalMapsAndTicker() {
        mapProxyManager.startLocalMapsAndTicker();
    }

    /*
     功能：处理玩家进入当前绑定地图。
     */
    public void handleMapEnter(PlayerActor actor, MapEnterReq req) {
        mapProxyManager.handleMapEnter(actor, req);
    }

    /*
     功能：处理玩家寻路移动。
     */
    public void handleMapMove(PlayerActor actor, MapMoveReq req) {
        mapProxyManager.handleMapMove(actor, req);
    }

    /*
     功能：处理玩家释放技能。
     */
    public void handleMapUseSkill(PlayerActor actor, MapUseSkillReq req) {
        mapProxyManager.handleMapUseSkill(actor, req);
    }

    /*
     功能：处理玩家通过传送阵切换本服或跨服公共地图。
     */
    public void handleMapChangeMap(PlayerActor actor, MapChangeMapReq req) {
        mapProxyManager.handleMapChangeMap(actor, req);
    }

    /*
     功能：处理玩家拾取地面掉落物品。
     */
    public void handleMapPickItem(PlayerActor actor, MapPickItemReq req) {
        mapProxyManager.handleMapPickItem(actor, req);
    }

    /*
     功能：处理查看场景内目标玩家详情。
     */
    public void handleMapInspectPlayer(PlayerActor actor, MapInspectPlayerReq req) {
        mapProxyManager.handleMapInspectPlayer(actor, req);
    }

    /*
     功能：处理提交跨服副本（魔龙巢穴）匹配。
     */
    public void handleCopyMatchStart(PlayerActor actor, MapCopyMatchStartReq req) {
        mapProxyManager.handleCopyMatchStart(actor, req);
    }

    /*
     功能：处理取消跨服副本匹配。
     */
    public void handleCopyMatchCancel(PlayerActor actor, MapCopyMatchCancelReq req) {
        mapProxyManager.handleCopyMatchCancel(actor, req);
    }

    /*
     功能：处理角色死亡后免费回城或消耗金币原地复活。
     */
    public void handleMapRespawn(PlayerActor actor, MapRespawnReq req) {
        mapProxyManager.handleMapRespawn(actor, req);
    }

    /*
     功能：查询指定或当前静态地图的所有活跃分线摘要。
     */
    public void handleMapLineList(PlayerActor actor, MapLineListReq req) {
        mapProxyManager.handleMapLineList(actor, req);
    }

    /*
     功能：切换当前地图分线（支持指定分线号或一键跟随队长分线）。
     */
    public void handleMapSwitchLine(PlayerActor actor, MapSwitchLineReq req) {
        mapProxyManager.handleMapSwitchLine(actor, req);
    }

    /*
     功能：供 GM 指令调用的切线与分线列表文本摘要。
     */
    public String executeGmSwitchLine(PlayerActor actor, int targetLineId) {
        return mapProxyManager.executeGmSwitchLine(actor, targetLineId);
    }

    /*
     功能：供 GM 指令调用的当前地图分线总览文本。
     */
    public String formatGmSubLineSummary(PlayerActor actor) {
        return mapProxyManager.formatGmSubLineSummary(actor);
    }
}
