package game.common.modules.combat.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import game.common.modules.config.manager.ConfigManager;
import game.common.modules.legend.config.LegendConfigModule;
import game.common.xls.HeroConfig;
import game.common.xls.SkillConfig;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/*
 功能：校验战斗配置表（Effect/Buff/Summon/Skill/Hero）全量编译、交叉引用完整性与热重载失败原子回滚。
 */
class CombatConfigCompileTest {
    @Test
    void compileAllCombatConfigsAndVerifyCrossReferences() {
        ConfigManager configManager = new ConfigManager();
        configManager.load();

        // 1. 校验 6 职业与每职业 6 个技能（共 36 技能 + 2 连招子段 + 1 召唤物技能 = 39 技能）
        assertEquals(39, CombatConfigModule.getAllSkills().size());
        for (int heroId = 1; heroId <= 6; heroId++) {
            HeroConfig hero = LegendConfigModule.getHero(heroId);
            assertNotNull(hero, "缺少职业配置 heroId=" + heroId);
            assertEquals(6, hero.skills.size(), "职业应正好配置 6 个技能 heroId=" + heroId);
            for (int skillId : hero.skills) {
                SkillConfig skill = CombatConfigModule.getSkill(skillId);
                assertNotNull(skill, "缺少职业技能配置 skillId=" + skillId);
                assertEquals(skill, LegendConfigModule.getSkill(skillId));
            }
        }

        // 2. 校验 Effect / Buff / Summon 编译数量与关键编译结果
        assertTrue(CombatConfigModule.getAllEffects().size() >= 60);
        assertTrue(CombatConfigModule.getAllBuffs().size() >= 30);
        assertNotNull(CombatConfigModule.getSummon(1));
        assertNotNull(CombatConfigModule.getEffect(101));
        assertEquals(EffectType.DAMAGE_CALC, CombatConfigModule.getEffect(101).effectType());
        assertNotNull(CombatConfigModule.getBuff(9001));
        assertTrue(CombatConfigModule.getBuff(9001).isSave);
    }

    @Test
    void failedReloadKeepsPreviousValidSnapshot() {
        ConfigManager validManager = new ConfigManager();
        validManager.load();
        int prevEffectCount = CombatConfigModule.getAllEffects().size();
        assertNotNull(CombatConfigModule.getSkill(1001));

        // 构造一个包含非法 effectType 的表加载器，验证热重载抛错且旧快照不被破坏
        ConfigManager brokenManager = new ConfigManager(name -> {
            JsonElement root = readClasspathJson(name);
            if ("tbeffectconfig".equals(name)) {
                JsonArray arr = root.getAsJsonArray();
                JsonObject bad = new JsonObject();
                bad.addProperty("id", 99999);
                bad.addProperty("name", "非法效果");
                bad.addProperty("effectType", "UNKNOWN_EFFECT_TYPE");
                bad.add("params", new JsonArray());
                bad.addProperty("desc", "测试失败回滚");
                arr.add(bad);
            }
            return root;
        });

        assertThrows(IllegalArgumentException.class, brokenManager::load);
        assertEquals(prevEffectCount, CombatConfigModule.getAllEffects().size());
        assertNotNull(CombatConfigModule.getSkill(1001));
    }

    private static JsonElement readClasspathJson(String name) {
        String resource = "config/json/" + name + ".json";
        InputStream stream = CombatConfigCompileTest.class.getClassLoader().getResourceAsStream(resource);
        if (stream == null) {
            throw new IllegalStateException("测试资源缺失: " + resource);
        }
        try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader);
        } catch (Exception ex) {
            throw new IllegalStateException("读取测试 JSON 失败: " + resource, ex);
        }
    }
}
