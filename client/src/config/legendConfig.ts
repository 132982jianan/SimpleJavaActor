import { tables, globalConfig } from './globalConfig'
import type {
  HeroConfig,
  ItemConfig,
  MapConfig,
  MapDoorConfig,
  MonsterConfig,
  QuestConfig,
  ShopConfig,
  ShopItemConfig,
  SignInConfig,
  SkillConfig,
  TitleConfig,
} from './gen/schema'

export { tables, globalConfig }

export function getHeroConfig(heroId: number): HeroConfig | undefined {
  return tables.TbHeroConfig.get(heroId)
}

export function getAllHeroes(): HeroConfig[] {
  return tables.TbHeroConfig.getDataList()
}

export function getItemConfig(itemId: number): ItemConfig | undefined {
  return tables.TbItemConfig.get(itemId)
}

export function getMapConfig(mapId: number): MapConfig | undefined {
  return tables.TbMapConfig.get(mapId)
}

export function getDoorsByMap(mapId: number): MapDoorConfig[] {
  return tables.TbMapDoorConfig.getDataList().filter((d) => d.mapId === mapId)
}

export function getMonsterConfig(monsterId: number): MonsterConfig | undefined {
  return tables.TbMonsterConfig.get(monsterId)
}

export function getShopsByMap(mapId: number): ShopConfig[] {
  return tables.TbShopConfig.getDataList().filter((s) => s.mapId === mapId)
}

export function getShopItemsByShop(shopId: number): ShopItemConfig[] {
  return tables.TbShopItemConfig.getDataList().filter((s) => s.shopId === shopId)
}

export function getSkillConfig(skillId: number): SkillConfig | undefined {
  return tables.TbSkillConfig.get(skillId)
}

export function getQuestConfig(questId: number): QuestConfig | undefined {
  return tables.TbQuestConfig.get(questId)
}

export function getTitleConfig(titleId: number): TitleConfig | undefined {
  return tables.TbTitleConfig.get(titleId)
}

export function getAllTitles(): TitleConfig[] {
  return tables.TbTitleConfig.getDataList()
}

export function getAllSignIns(): SignInConfig[] {
  return tables.TbSignInConfig.getDataList()
}

export function heroPortraitUrl(heroId: number): string {
  if (heroId === 2) return '/assets/legend/hero_mage.jpg'
  if (heroId === 3) return '/assets/legend/hero_taoist.jpg'
  return '/assets/legend/hero_warrior.jpg'
}

export function itemIconUrl(itemId: number): string {
  return `/assets/items/${itemId}.png`
}

export function skillIconUrl(skillId: number): string {
  // 道士技能复用高辨识度法术图标并在 UI 叠加玄门翠金光效
  const mapped = skillId === 1201 ? 1101 : skillId === 1202 ? 1102 : skillId === 1203 ? 1103 : skillId === 1204 ? 1104 : skillId
  return `/assets/skills/${mapped}.png`
}

export function qualityColor(quality: number): string {
  switch (quality) {
    case 5:
      return '#ffb703'
    case 4:
      return '#c77dff'
    case 3:
      return '#4cc9f0'
    case 2:
      return '#70e000'
    default:
      return '#e2e8f0'
  }
}

export function qualityName(quality: number): string {
  switch (quality) {
    case 5:
      return '传世神兵'
    case 4:
      return '史诗极品'
    case 3:
      return '精良珍品'
    case 2:
      return '优秀'
    default:
      return '普通'
  }
}

export function itemTypeLabel(type: number): string {
  switch (type) {
    case 1:
      return '武器'
    case 2:
      return '物抗甲'
    case 3:
      return '魔抗袍'
    case 4:
      return '血饰'
    case 5:
      return '蓝饰'
    case 6:
      return '红药'
    case 7:
      return '蓝药'
    default:
      return '货币'
  }
}
