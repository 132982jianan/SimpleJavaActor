package game.game.modules.gm.cmd.zhandou;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.map.MapService;
import game.rpc.proto.MapActorGmCombatAnswer;
import java.util.List;

/*
 功能：战斗 GM 命令——给自己或当前目标施加任意配置 Buff（支持指定叠层数）。
 */
public final class GM_AddBuff extends AbsGmCommand {
    // 委托 MapService 在场景虚拟线程内施加 Buff
    private MapService mapService;

    @Override
    public void onInit() {
        super.onInit();
        mapService = MapService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "添加Buff";
    }

    @Override
    public String gmAlias() {
        return "addbuff";
    }

    @Override
    public String gmHelp() {
        return "功能:给自己或目标挂任意Buff 参数:buffId [层数=1] [目标=self/target]   说明：常用ID 1001金钟 1005反甲 1006无敌 1007圣盾 2001流血 2003蚀毒 2008炎爆印记 3001眩晕 9001持久化战意药剂";
    }

    @Override
    public String gmParamHint() {
        return "9001 1 self";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        int buffId = ctx.requireInt(0, "buffId");
        int layer = ctx.optionalInt(1, 1, "层数");
        String target = ctx.optionalString(2, "self");
        MapActorGmCombatAnswer ans = mapService.executeGmCombat(
                ctx.playerActor(), "addbuff", List.of(String.valueOf(buffId), String.valueOf(layer), target)
        );
        if (ans == null || !ans.getOk()) {
            throw new IllegalArgumentException(ans != null ? ans.getMessage() : "添加 Buff 失败");
        }
        return GmCommandResult.textOnly(ans.getMessage());
    }
}
