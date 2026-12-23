package game.game.modules.gm.cmd.xitong;

import game.game.modules.gm.abs.AbsGmCommand;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;
import game.game.modules.player.PlayerService;

/*
 功能：系统 GM 命令——发送一封携带金币与装备附件的系统测试邮件。
 */
public final class GM_SendTestMail extends AbsGmCommand {
    // 委托 PlayerService 投递系统邮件
    private PlayerService playerService;

    @Override
    public void onInit() {
        super.onInit();
        playerService = PlayerService.getIns();
    }

    @Override
    public String gmCmdName() {
        return "发送测试邮件";
    }

    @Override
    public String gmAlias() {
        return "mail";
    }

    @Override
    public String gmHelp() {
        return "功能:发送一封带附件的系统测试邮件 参数:无参数   说明：附件包含 300 金币与 1 件装备，用于验证邮件红点与领取流程";
    }

    @Override
    public GmCommandResult gmExecute(GmCommandContext ctx) {
        playerService.deliverMail(ctx.player(), "GM 传奇补给邮件", "沙巴克城主赐予测试补给包！", 300L, 1105, 1);
        return GmCommandResult.syncPlayerOnly("已发送一封带附件的测试邮件");
    }
}
