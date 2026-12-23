package game.common.modules.legend.config;

import game.common.db.DbRole;
import game.common.db.bag.EquipSlotsDoc;
import game.common.modules.combat.config.CombatConfigModule;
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

    public static HeroLvConfig getHeroLv(int heroId, int level) {
        return heroLvKey2ConfigMap.get(heroId * 100 + level);
    }

    public static ItemConfig getItem(int itemId) {
        return itemId2ConfigMap.get(itemId);
    }

    public static Map<Integer, ItemConfig> getAllItems() {
        return itemId2ConfigMap;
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
        SkillConfig compiled = CombatConfigModule.getSkill(skillId);
        return compiled != null ? compiled : skillId2ConfigMap.get(skillId);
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
    public static int doorCellCenter(int doorTileCoordinate) {
        return doorTileCoordinate * 64 + 32;
    }

    /*
     功能：校验坐标是否处于比奇主城中心安全区（安全区内禁止玩家间互相攻击）。
     */
    public static boolean isInSafeZone(int mapId, double x, double y) {
        GlobalConfig globalConfig = globalSnapshot;
        if (globalConfig == null || mapId != globalConfig.safeZoneMapId) {
            return false;
        }
        double dx = x - globalConfig.safeZoneCenterX;
        double dy = y - globalConfig.safeZoneCenterY;
        return dx * dx + dy * dy <= (double) globalConfig.safeZoneRadius * globalConfig.safeZoneRadius;
    }

    /*
     功能：保证角色已学会本职业全部 6 个技能并补齐单页 6 槽快捷栏（新角色初始化、老角色登录迁移与 GM 切换职业共用）。
     */
    public static void ensureHeroSkillsInitialized(DbRole dbRole, boolean forceRebuildSlots) {
        HeroConfig heroConfig = getHero(dbRole.getHeroId());
        if (heroConfig == null) {
            return;
        }
        List<Integer> heroSkills = heroConfig.skills;

        // 1. 重建已学技能列表为本职业全部 6 个技能（自动清理旧版废弃或旧职业技能）
        dbRole.getLearnedSkills().clear();
        dbRole.getLearnedSkills().addAll(heroSkills);

        // 2. 清理不属于当前职业的 disabledPassives
        dbRole.getDisabledPassives().removeIf(skillId -> !heroSkills.contains(skillId));

        // 3. 按需重建或幂等补齐单页 6 槽快捷栏（仅装配 category=1/2 的主动技能）
        List<Integer> slots = dbRole.getSkillSlots();
        if (forceRebuildSlots) {
            for (int i = 0; i < 6; i++) {
                slots.set(i, 0);
            }
        } else {
            for (int i = 0; i < 6; i++) {
                int sid = slots.get(i);
                SkillConfig sc = sid > 0 ? getSkill(sid) : null;
                if (sid != 0 && (!heroSkills.contains(sid) || sc == null || sc.category == 3 || sc.category == 4)) {
                    slots.set(i, 0);
                }
            }
        }
        for (int sid : heroSkills) {
            SkillConfig sc = getSkill(sid);
            if (sc == null || (sc.category != 1 && sc.category != 2)) {
                continue;
            }
            if (slots.contains(sid)) {
                continue;
            }
            for (int i = 0; i < 6; i++) {
                if (slots.get(i) == 0) {
                    slots.set(i, sid);
                    break;
                }
            }
        }
    }

    /*
     功能：综合职业等级基础属性、5 槽装备属性与佩戴称号属性，计算实时战斗面板与综合战力（参考 rj_server FightPowerHelper）。
     */
    public static ComputedRoleStats computeRoleStats(DbRole dbRole) {
        HeroLvConfig heroLvConfig = getHeroLv(dbRole.getHeroId(), dbRole.getLevel());
        int hpMax = heroLvConfig != null ? heroLvConfig.hp : 120;
        int mpMax = heroLvConfig != null ? heroLvConfig.mp : 60;
        int attack = heroLvConfig != null ? heroLvConfig.attack : 10;
        int armorP = heroLvConfig != null ? heroLvConfig.armorP : 10;
        int armorM = heroLvConfig != null ? heroLvConfig.armorM : 10;

        EquipSlotsDoc equipSlots = dbRole.getEquip();
        ItemConfig weaponItemConfig = getItem(equipSlots.getWeapon());
        if (weaponItemConfig != null) {
            attack += weaponItemConfig.num;
        }
        ItemConfig physicalArmorItemConfig = getItem(equipSlots.getArmorPhysical());
        if (physicalArmorItemConfig != null) {
            armorP = Math.min(85, armorP + physicalArmorItemConfig.num);
        }
        ItemConfig magicArmorItemConfig = getItem(equipSlots.getArmorMagic());
        if (magicArmorItemConfig != null) {
            armorM = Math.min(85, armorM + magicArmorItemConfig.num);
        }
        ItemConfig hpBonusItemConfig = getItem(equipSlots.getHpAdd());
        if (hpBonusItemConfig != null) {
            hpMax += hpBonusItemConfig.num;
        }
        ItemConfig mpBonusItemConfig = getItem(equipSlots.getMpAdd());
        if (mpBonusItemConfig != null) {
            mpMax += mpBonusItemConfig.num;
        }

        int titlePowerBonus = 0;
        TitleConfig titleConfig = getTitle(dbRole.getEquippedTitleId());
        if (titleConfig != null) {
            attack += titleConfig.bonusAttack;
            hpMax += titleConfig.bonusHp;
            titlePowerBonus = titleConfig.bonusPower;
        }

        int skillBonus = dbRole.getLearnedSkills().size() * 25;
        int power = attack * 12 + hpMax * 2 + mpMax + (armorP + armorM) * 8 + dbRole.getLevel() * 40 + skillBonus + titlePowerBonus;
        return new ComputedRoleStats(hpMax, mpMax, attack, armorP, armorM, power);
    }

    @Override
    public void loadConfig(Tables tables) {
        GlobalConfig loadedGlobalConfig = tables.getTbGlobalConfig().data();
        Map<Integer, HeroConfig> loadedHeroMap = new LinkedHashMap<>(tables.getTbHeroConfig().getDataMap());
        Map<Integer, HeroLvConfig> loadedHeroLvMap = new LinkedHashMap<>(tables.getTbHeroLvConfig().getDataMap());
        Map<Integer, ItemConfig> loadedItemMap = new LinkedHashMap<>(tables.getTbItemConfig().getDataMap());
        Map<Integer, MapConfig> loadedMapConfigMap = new LinkedHashMap<>(tables.getTbMapConfig().getDataMap());
        Map<Integer, MapDoorConfig> loadedDoorMap = new LinkedHashMap<>(tables.getTbMapDoorConfig().getDataMap());
        Map<Integer, MonsterConfig> loadedMonsterMap = new LinkedHashMap<>(tables.getTbMonsterConfig().getDataMap());
        Map<Integer, MapMonsterConfig> loadedMapMonsterMap = new LinkedHashMap<>(tables.getTbMapMonsterConfig().getDataMap());
        Map<Integer, ShopConfig> loadedShopMap = new LinkedHashMap<>(tables.getTbShopConfig().getDataMap());
        Map<Integer, ShopItemConfig> loadedShopItemMap = new LinkedHashMap<>(tables.getTbShopItemConfig().getDataMap());
        Map<Integer, SkillConfig> loadedSkillMap = new LinkedHashMap<>(tables.getTbSkillConfig().getDataMap());
        Map<Integer, QuestConfig> loadedQuestMap = new LinkedHashMap<>(tables.getTbQuestConfig().getDataMap());
        Map<Integer, TitleConfig> loadedTitleMap = new LinkedHashMap<>(tables.getTbTitleConfig().getDataMap());
        Map<Integer, SignInConfig> loadedSignInMap = new LinkedHashMap<>(tables.getTbSignInConfig().getDataMap());

        if (loadedHeroMap.isEmpty() || loadedMapConfigMap.isEmpty() || loadedSkillMap.isEmpty() || loadedItemMap.isEmpty()) {
            throw new IllegalArgumentException("LegendConfigModule 核心传奇配置表不能为空");
        }

        Map<Integer, List<MapDoorConfig>> loadedMapId2DoorListMap = new LinkedHashMap<>();
        for (MapDoorConfig mapDoorConfig : loadedDoorMap.values()) {
            loadedMapId2DoorListMap.computeIfAbsent(mapDoorConfig.mapId, ignored -> new ArrayList<>()).add(mapDoorConfig);
        }

        Map<Integer, List<MapMonsterConfig>> loadedMapId2MonsterListMap = new LinkedHashMap<>();
        for (MapMonsterConfig mapMonsterConfig : loadedMapMonsterMap.values()) {
            loadedMapId2MonsterListMap.computeIfAbsent(mapMonsterConfig.mapId, ignored -> new ArrayList<>()).add(mapMonsterConfig);
        }

        Map<Integer, List<MonsterDropRule>> loadedMonsterId2DropRulesMap = new LinkedHashMap<>();
        for (MonsterConfig monsterConfig : loadedMonsterMap.values()) {
            loadedMonsterId2DropRulesMap.put(monsterConfig.id, parseDrops(monsterConfig.dropSpec));
        }

        globalSnapshot = loadedGlobalConfig;
        heroId2ConfigMap = Collections.unmodifiableMap(loadedHeroMap);
        heroLvKey2ConfigMap = Collections.unmodifiableMap(loadedHeroLvMap);
        itemId2ConfigMap = Collections.unmodifiableMap(loadedItemMap);
        mapId2ConfigMap = Collections.unmodifiableMap(loadedMapConfigMap);
        doorId2ConfigMap = Collections.unmodifiableMap(loadedDoorMap);
        mapId2DoorListMap = Collections.unmodifiableMap(loadedMapId2DoorListMap);
        monsterId2ConfigMap = Collections.unmodifiableMap(loadedMonsterMap);
        monsterId2DropRulesMap = Collections.unmodifiableMap(loadedMonsterId2DropRulesMap);
        spawnId2MapMonsterMap = Collections.unmodifiableMap(loadedMapMonsterMap);
        mapId2MonsterListMap = Collections.unmodifiableMap(loadedMapId2MonsterListMap);
        shopId2ConfigMap = Collections.unmodifiableMap(loadedShopMap);
        shopItemId2ConfigMap = Collections.unmodifiableMap(loadedShopItemMap);
        skillId2ConfigMap = Collections.unmodifiableMap(loadedSkillMap);
        questId2ConfigMap = Collections.unmodifiableMap(loadedQuestMap);
        orderedQuests = List.copyOf(loadedQuestMap.values());
        titleId2ConfigMap = Collections.unmodifiableMap(loadedTitleMap);
        day2SignInConfigMap = Collections.unmodifiableMap(loadedSignInMap);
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
                int probabilityPercent = Integer.parseInt(parts[0].trim());
                int itemId = Integer.parseInt(parts[1].trim());
                int count = Integer.parseInt(parts[2].trim());
                rules.add(new MonsterDropRule(probabilityPercent, itemId, count));
            }
        }
        return List.copyOf(rules);
    }
}
