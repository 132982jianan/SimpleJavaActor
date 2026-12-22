package game.common.modules.legend.config;

import game.common.db.DbRole;
import game.common.db.model.EquipSlotsDoc;
import game.common.modules.config.model.IConfigModule;
import game.common.xls.GlobalConfig;
import game.common.xls.HeroConfig;
import game.common.xls.HeroLvConfig;
import game.common.xls.ItemConfig;
import game.common.xls.MapConfig;
import game.common.xls.MapDoorConfig;
import game.common.xls.MapMonsterConfig;
import game.common.xls.MonsterConfig;
import game.common.xls.QuestConfig;
import game.common.xls.ShopConfig;
import game.common.xls.ShopItemConfig;
import game.common.xls.SignInConfig;
import game.common.xls.SkillConfig;
import game.common.xls.Tables;
import game.common.xls.TitleConfig;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/*
 功能：传奇核心玩法 Luban 全量配置索引与战力/属性计算模块（支持全集群热重载与原子替换）。
 */
public final class LegendConfigModule implements IConfigModule {
    public record MonsterDropRule(int probabilityPercent, int itemId, int count) {
    }

    public record ComputedRoleStats(int hpMax, int mpMax, int attack, int armorP, int armorM, int power) {
    }

    private static volatile Map<Integer, HeroConfig> heroId2ConfigMap = Map.of();
    private static volatile Map<Integer, HeroLvConfig> heroLvKey2ConfigMap = Map.of();
    private static volatile Map<Integer, ItemConfig> itemId2ConfigMap = Map.of();
    private static volatile Map<Integer, MapConfig> mapId2ConfigMap = Map.of();
    private static volatile Map<Integer, MapDoorConfig> doorId2ConfigMap = Map.of();
    private static volatile Map<Integer, List<MapDoorConfig>> mapId2DoorListMap = Map.of();
    private static volatile Map<Integer, MonsterConfig> monsterId2ConfigMap = Map.of();
    private static volatile Map<Integer, List<MonsterDropRule>> monsterId2DropRulesMap = Map.of();
    private static volatile Map<Integer, MapMonsterConfig> spawnId2MapMonsterMap = Map.of();
    private static volatile Map<Integer, List<MapMonsterConfig>> mapId2MonsterListMap = Map.of();
    private static volatile Map<Integer, ShopConfig> shopId2ConfigMap = Map.of();
    private static volatile Map<Integer, ShopItemConfig> shopItemId2ConfigMap = Map.of();
    private static volatile Map<Integer, SkillConfig> skillId2ConfigMap = Map.of();
    private static volatile Map<Integer, QuestConfig> questId2ConfigMap = Map.of();
    private static volatile List<QuestConfig> orderedQuests = List.of();
    private static volatile Map<Integer, TitleConfig> titleId2ConfigMap = Map.of();
    private static volatile Map<Integer, SignInConfig> day2SignInConfigMap = Map.of();
    private static volatile GlobalConfig globalSnapshot;

    public static HeroConfig getHero(int heroId) {
        return heroId2ConfigMap.get(heroId);
    }

    public static HeroLvConfig getHeroLv(int heroId, int lv) {
        return heroLvKey2ConfigMap.get(heroId * 100 + lv);
    }

    public static ItemConfig getItem(int itemId) {
        return itemId2ConfigMap.get(itemId);
    }

    public static MapConfig getMap(int mapId) {
        return mapId2ConfigMap.get(mapId);
    }

    public static Map<Integer, MapConfig> getAllMaps() {
        return mapId2ConfigMap;
    }

    public static MapDoorConfig getDoor(int doorId) {
        return doorId2ConfigMap.get(doorId);
    }

    public static List<MapDoorConfig> getDoorsByMap(int mapId) {
        return mapId2DoorListMap.getOrDefault(mapId, List.of());
    }

    public static MonsterConfig getMonster(int monsterId) {
        return monsterId2ConfigMap.get(monsterId);
    }

    public static List<MonsterDropRule> getMonsterDrops(int monsterId) {
        return monsterId2DropRulesMap.getOrDefault(monsterId, List.of());
    }

    public static MapMonsterConfig getMapMonster(int spawnId) {
        return spawnId2MapMonsterMap.get(spawnId);
    }

    public static List<MapMonsterConfig> getMonstersByMap(int mapId) {
        return mapId2MonsterListMap.getOrDefault(mapId, List.of());
    }

    public static ShopConfig getShop(int shopId) {
        return shopId2ConfigMap.get(shopId);
    }

    public static ShopItemConfig getShopItem(int shopItemId) {
        return shopItemId2ConfigMap.get(shopItemId);
    }

    public static SkillConfig getSkill(int skillId) {
        return skillId2ConfigMap.get(skillId);
    }

    public static QuestConfig getQuest(int questId) {
        return questId2ConfigMap.get(questId);
    }

    public static List<QuestConfig> getOrderedQuests() {
        return orderedQuests;
    }

    public static TitleConfig getTitle(int titleId) {
        return titleId2ConfigMap.get(titleId);
    }

    public static SignInConfig getSignIn(int day) {
        return day2SignInConfigMap.get(day);
    }

    public static GlobalConfig getGlobal() {
        GlobalConfig current = globalSnapshot;
        if (current == null) {
            throw new IllegalStateException("LegendConfigModule 尚未加载");
        }
        return current;
    }

    /*
     功能：将传送门配置中的 64px 格坐标换算为像素中心点坐标（供 Center 与 Game 共同计算出生点）。
     */
    public static int doorCellCenter(int doorTileCoord) {
        return doorTileCoord * 64 + 32;
    }

    /*
     功能：校验坐标是否处于比奇主城中心安全区（安全区内禁止玩家间互相攻击）。
     */
    public static boolean isInSafeZone(int mapId, double x, double y) {
        GlobalConfig global = globalSnapshot;
        if (global == null || mapId != global.safeZoneMapId) {
            return false;
        }
        double dx = x - global.safeZoneCenterX;
        double dy = y - global.safeZoneCenterY;
        return dx * dx + dy * dy <= (double) global.safeZoneRadius * global.safeZoneRadius;
    }

    /*
     功能：综合职业等级基础属性、5 槽装备属性与佩戴称号属性，计算实时战斗面板与综合战力（参考 rj_server FightPowerHelper）。
     */
    public static ComputedRoleStats computeRoleStats(DbRole role) {
        HeroLvConfig lvCfg = getHeroLv(role.getHeroId(), role.getLevel());
        int hpMax = lvCfg != null ? lvCfg.hp : 120;
        int mpMax = lvCfg != null ? lvCfg.mp : 60;
        int attack = lvCfg != null ? lvCfg.attack : 10;
        int armorP = lvCfg != null ? lvCfg.armorP : 10;
        int armorM = lvCfg != null ? lvCfg.armorM : 10;

        EquipSlotsDoc equip = role.getEquip();
        ItemConfig weaponCfg = getItem(equip.getWeapon());
        if (weaponCfg != null) {
            attack += weaponCfg.num;
        }
        ItemConfig armorPCfg = getItem(equip.getArmorPhysical());
        if (armorPCfg != null) {
            armorP = Math.min(85, armorP + armorPCfg.num);
        }
        ItemConfig armorMCfg = getItem(equip.getArmorMagic());
        if (armorMCfg != null) {
            armorM = Math.min(85, armorM + armorMCfg.num);
        }
        ItemConfig hpAddCfg = getItem(equip.getHpAdd());
        if (hpAddCfg != null) {
            hpMax += hpAddCfg.num;
        }
        ItemConfig mpAddCfg = getItem(equip.getMpAdd());
        if (mpAddCfg != null) {
            mpMax += mpAddCfg.num;
        }

        int titlePowerBonus = 0;
        TitleConfig titleCfg = getTitle(role.getEquippedTitleId());
        if (titleCfg != null) {
            attack += titleCfg.bonusAttack;
            hpMax += titleCfg.bonusHp;
            titlePowerBonus = titleCfg.bonusPower;
        }

        int skillBonus = role.getLearnedSkills().size() * 25;
        int power = attack * 12 + hpMax * 2 + mpMax + (armorP + armorM) * 8 + role.getLevel() * 40 + skillBonus + titlePowerBonus;
        return new ComputedRoleStats(hpMax, mpMax, attack, armorP, armorM, power);
    }

    @Override
    public void loadConfig(Tables tables) {
        GlobalConfig globalTmp = tables.getTbGlobalConfig().data();
        Map<Integer, HeroConfig> heroTmp = new LinkedHashMap<>(tables.getTbHeroConfig().getDataMap());
        Map<Integer, HeroLvConfig> heroLvTmp = new LinkedHashMap<>(tables.getTbHeroLvConfig().getDataMap());
        Map<Integer, ItemConfig> itemTmp = new LinkedHashMap<>(tables.getTbItemConfig().getDataMap());
        Map<Integer, MapConfig> mapTmp = new LinkedHashMap<>(tables.getTbMapConfig().getDataMap());
        Map<Integer, MapDoorConfig> doorTmp = new LinkedHashMap<>(tables.getTbMapDoorConfig().getDataMap());
        Map<Integer, MonsterConfig> monsterTmp = new LinkedHashMap<>(tables.getTbMonsterConfig().getDataMap());
        Map<Integer, MapMonsterConfig> mapMonsterTmp = new LinkedHashMap<>(tables.getTbMapMonsterConfig().getDataMap());
        Map<Integer, ShopConfig> shopTmp = new LinkedHashMap<>(tables.getTbShopConfig().getDataMap());
        Map<Integer, ShopItemConfig> shopItemTmp = new LinkedHashMap<>(tables.getTbShopItemConfig().getDataMap());
        Map<Integer, SkillConfig> skillTmp = new LinkedHashMap<>(tables.getTbSkillConfig().getDataMap());
        Map<Integer, QuestConfig> questTmp = new LinkedHashMap<>(tables.getTbQuestConfig().getDataMap());
        Map<Integer, TitleConfig> titleTmp = new LinkedHashMap<>(tables.getTbTitleConfig().getDataMap());
        Map<Integer, SignInConfig> signInTmp = new LinkedHashMap<>(tables.getTbSignInConfig().getDataMap());

        if (heroTmp.isEmpty() || mapTmp.isEmpty() || skillTmp.isEmpty() || itemTmp.isEmpty()) {
            throw new IllegalArgumentException("LegendConfigModule 核心传奇配置表不能为空");
        }

        Map<Integer, List<MapDoorConfig>> map2DoorsTmp = new LinkedHashMap<>();
        for (MapDoorConfig door : doorTmp.values()) {
            map2DoorsTmp.computeIfAbsent(door.mapId, ignored -> new ArrayList<>()).add(door);
        }

        Map<Integer, List<MapMonsterConfig>> map2MonstersTmp = new LinkedHashMap<>();
        for (MapMonsterConfig spawn : mapMonsterTmp.values()) {
            map2MonstersTmp.computeIfAbsent(spawn.mapId, ignored -> new ArrayList<>()).add(spawn);
        }

        Map<Integer, List<MonsterDropRule>> monster2DropsTmp = new LinkedHashMap<>();
        for (MonsterConfig monster : monsterTmp.values()) {
            monster2DropsTmp.put(monster.id, parseDrops(monster.dropSpec));
        }

        globalSnapshot = globalTmp;
        heroId2ConfigMap = Collections.unmodifiableMap(heroTmp);
        heroLvKey2ConfigMap = Collections.unmodifiableMap(heroLvTmp);
        itemId2ConfigMap = Collections.unmodifiableMap(itemTmp);
        mapId2ConfigMap = Collections.unmodifiableMap(mapTmp);
        doorId2ConfigMap = Collections.unmodifiableMap(doorTmp);
        mapId2DoorListMap = Collections.unmodifiableMap(map2DoorsTmp);
        monsterId2ConfigMap = Collections.unmodifiableMap(monsterTmp);
        monsterId2DropRulesMap = Collections.unmodifiableMap(monster2DropsTmp);
        spawnId2MapMonsterMap = Collections.unmodifiableMap(mapMonsterTmp);
        mapId2MonsterListMap = Collections.unmodifiableMap(map2MonstersTmp);
        shopId2ConfigMap = Collections.unmodifiableMap(shopTmp);
        shopItemId2ConfigMap = Collections.unmodifiableMap(shopItemTmp);
        skillId2ConfigMap = Collections.unmodifiableMap(skillTmp);
        questId2ConfigMap = Collections.unmodifiableMap(questTmp);
        orderedQuests = List.copyOf(questTmp.values());
        titleId2ConfigMap = Collections.unmodifiableMap(titleTmp);
        day2SignInConfigMap = Collections.unmodifiableMap(signInTmp);
    }

    private static List<MonsterDropRule> parseDrops(String rawSpec) {
        if (rawSpec == null || rawSpec.isBlank()) {
            return List.of();
        }
        List<MonsterDropRule> rules = new ArrayList<>();
        String[] entries = rawSpec.split(";");
        for (String entry : entries) {
            String trimmed = entry.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] parts = trimmed.split(":");
            if (parts.length == 3) {
                int prob = Integer.parseInt(parts[0].trim());
                int itemId = Integer.parseInt(parts[1].trim());
                int count = Integer.parseInt(parts[2].trim());
                rules.add(new MonsterDropRule(prob, itemId, count));
            }
        }
        return List.copyOf(rules);
    }
}
