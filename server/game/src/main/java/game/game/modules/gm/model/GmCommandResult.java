package game.game.modules.gm.model;

/*
 功能：GM 命令执行结果（反馈文本及是否需要同步角色档案/地图战斗实体）。
 */
public record GmCommandResult(String output, boolean syncPlayer, boolean syncMap) {
    public static GmCommandResult textOnly(String output) {
        return new GmCommandResult(output, false, false);
    }

    public static GmCommandResult syncPlayerOnly(String output) {
        return new GmCommandResult(output, true, false);
    }

    public static GmCommandResult syncAll(String output) {
        return new GmCommandResult(output, true, true);
    }
}
