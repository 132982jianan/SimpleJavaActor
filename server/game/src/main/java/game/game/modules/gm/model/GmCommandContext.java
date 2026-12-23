package game.game.modules.gm.model;

import game.game.modules.player.actor.PlayerActor;
import game.game.modules.player.model.Player;
import java.util.List;

/*
 功能：GM 命令执行上下文（携带执行角色 Actor 与强类型参数读取方法，非法参数统一抛 IllegalArgumentException）。
 */
public record GmCommandContext(PlayerActor playerActor, Player player, List<String> args) {
    public String requireString(int index, String name) {
        if (index >= args.size() || args.get(index).isBlank()) {
            throw new IllegalArgumentException("缺少必填参数[" + name + "]");
        }
        return args.get(index).trim();
    }

    public String optionalString(int index, String defaultValue) {
        if (index >= args.size() || args.get(index).isBlank()) {
            return defaultValue;
        }
        return args.get(index).trim();
    }

    public int requireInt(int index, String name) {
        String raw = requireString(index, name);
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("参数[" + name + "]必须为整数，实际: " + raw);
        }
    }

    public int optionalInt(int index, int defaultValue, String name) {
        if (index >= args.size() || args.get(index).isBlank()) {
            return defaultValue;
        }
        String raw = args.get(index).trim();
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("参数[" + name + "]必须为整数，实际: " + raw);
        }
    }

    public long requireLong(int index, String name) {
        String raw = requireString(index, name);
        try {
            return Long.parseLong(raw);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("参数[" + name + "]必须为整数，实际: " + raw);
        }
    }
}
