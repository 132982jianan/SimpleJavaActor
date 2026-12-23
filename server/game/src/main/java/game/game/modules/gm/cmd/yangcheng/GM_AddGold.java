package game.game.modules.gm.cmd.yangcheng;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;

/*
 功能：养成 GM 命令——增减角色金币余额（负数表示扣除，最低归零）。
 */
public final class GM_AddGold extends AbsGmCommand {
    @Override
    public String gmCmdName() {
        return "添加金币";
    }

    @Override
    public String gmAlias() {
        return "addgold";
    }

    @Override
    public String gmHelp() {
        return "功能:增减当前角色金币 参数:数量   说明：正数增加、负数扣除，例如：添加金币 1000";
    }

    @Override
    public String gmParamHint() {
        return "1000";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        long amount = ctx.requireLong(0, "数量");
        long next = Math.max(0L, ctx.player().getDbRole().getGold() + amount);
        ctx.player().getDbRole().setGold(next);
        return GmCommandResult.syncPlayerOnly(
                "金币已调整: " + (amount >= 0 ? "+" : "") + amount + "，当前金币=" + next
        );
    }
}
