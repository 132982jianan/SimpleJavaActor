package game.game.modules.gm.abs;

import game.common.service.IService;
import game.game.modules.gm.GmService;
import game.game.modules.gm.model.GmCommandContext;
import game.game.modules.gm.model.GmCommandResult;

/*
 功能：插件式 GM 命令抽象基类（实现 IService，启动期 onAfterInit 自动注册到 GmService，分类由子包路径自动推导）。
 */
public abstract class AbsGmCommand implements IService {
    // 委托 GmService 在 onAfterInit 阶段自动登记当前 GM 命令
    private GmService gmService;

    @Override
    public void onInit() {
        gmService = GmService.getIns();
    }

    @Override
    public final void onAfterInit() {
        gmService.registerCommand(this);
    }

    /*
     功能：中文命令名（全服唯一，如：添加Buff）。
     */
    public abstract String gmCmdName();

    /*
     功能：英文别名（全服唯一不区分大小写，如：addbuff）。
     */
    public abstract String gmAlias();

    /*
     功能：三段式帮助说明（格式：功能:... 参数:...   说明：...）。
     */
    public abstract String gmHelp();

    /*
     功能：前端面板预填参数示例（无参数返回空字符串）。
     */
    public String gmParamHint() {
        return "";
    }

    /*
     功能：执行当前 GM 命令（参数非法时抛出 IllegalArgumentException，框架自动回传 gmHelp）。
     */
    public abstract GmCommandResult gmExecute(GmCommandContext ctx);
}
