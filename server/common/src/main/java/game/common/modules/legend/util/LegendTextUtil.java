package game.common.modules.legend.util;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/*
 功能：传奇随机昵称生成器与敏感词过滤工具（参考 rj_server NameManager + shield.txt）。
 */
public final class LegendTextUtil {
    private static final List<String> NAME_PREFIXES = List.of(
            "沙城", "屠龙", "烈火", "赤月", "魔龙", "裁决", "苍月", "比奇", "盟重", "龙纹",
            "战神", "法神", "天尊", "嗜魂", "雷霆", "霸世", "傲剑", "破军", "无双", "狂刀"
    );
    private static final List<String> NAME_SUFFIXES = List.of(
            "霸主", "刀客", "剑圣", "魔导", "天师", "战魂", "领主", "侠影", "狂徒", "行者",
            "枭雄", "孤狼", "帝尊", "宗师", "神使", "先锋", "刺客", "道尊", "将军", "统领"
    );
    private static final List<String> SENSITIVE_WORDS = List.of(
            "外挂", "私服", "代充", "刷元宝", "gm管理", "官方客服", "操你", "傻逼", "法轮", "赌博"
    );

    private LegendTextUtil() {
    }

    public static String randomNickname(int heroId) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        String prefix = NAME_PREFIXES.get(random.nextInt(NAME_PREFIXES.size()));
        String suffix = NAME_SUFFIXES.get(random.nextInt(NAME_SUFFIXES.size()));
        int tag = random.nextInt(10, 99);
        return prefix + suffix + tag;
    }

    public static boolean containsSensitiveWord(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String word : SENSITIVE_WORDS) {
            if (lower.contains(word)) {
                return true;
            }
        }
        return false;
    }

    public static String filterSensitiveWords(String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }
        String result = text;
        for (String word : SENSITIVE_WORDS) {
            if (result.toLowerCase(Locale.ROOT).contains(word)) {
                result = result.replaceAll("(?i)" + java.util.regex.Pattern.quote(word), "***");
            }
        }
        return result;
    }
}
