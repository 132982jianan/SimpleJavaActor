import { tables, globalConfig } from './globalConfig'
import type {
  BuffConfig,
  EffectConfig,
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
  SummonConfig,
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

export function getBuffConfig(buffId: number): BuffConfig | undefined {
  return tables.TbBuffConfig.get(buffId)
}

export function getEffectConfig(effectId: number): EffectConfig | undefined {
  return tables.TbEffectConfig.get(effectId)
}

export function getSummonConfig(summonId: number): SummonConfig | undefined {
  return tables.TbSummonConfig.get(summonId)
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
  if (heroId === 2 || heroId === 6) return '/assets/legend/hero_mage.jpg'
  if (heroId === 3 || heroId === 5) return '/assets/legend/hero_taoist.jpg'
  return '/assets/legend/hero_warrior.jpg'
}

export function heroTintFilter(heroId: number): string {
  switch (heroId) {
    case 3:
      return 'hue-rotate(135deg) saturate(1.45) brightness(1.08)'
    case 4:
      return 'hue-rotate(255deg) saturate(1.55) brightness(0.95)' // 刺客：暗紫影刃
    case 5:
      return 'hue-rotate(95deg) saturate(1.5) brightness(1.08)' // 游侠：翠绿苍穹
    case 6:
      return 'sepia(0.35) saturate(1.4) brightness(1.22)' // 神官：金白圣光
    default:
      return 'none'
  }
}

export function heroTestTip(heroId: number): string {
  switch (heroId) {
    case 1:
      return '测试建议：对木桩用金钟/荆棘后执行 GM「查看战斗属性」核对五层数值；双人互开荆棘互砍验证反伤防死循环；残血受致命伤触发「不屈意志」。'
    case 2:
      return '测试建议：连续 3 发烈焰火球观察前摇+弹道+灼烧叠层跳伤；走入震荡星环内圈验证安全区；给目标贴炎爆印记对比自然到期爆炸与驱散免爆。'
    case 3:
      return '测试建议：对木桩叠满 5 层破防蚀毒后释放引爆剧毒观察层数消耗与金字真伤；召唤烈焰神兽后远离 900px 观察跟随与瞬移协战；开关道法自然对比属性。'
    case 4:
      return '测试建议：连按 1 体验三绝斩 3 段连招与破甲必暴；暗影闪现验证 2 层充能与恢复；半月弯刀叠满 5 层流血触发大出血；断头斩残血击杀立即刷 CD。'
    case 5:
      return '测试建议：靠墙怪物用震退射击验证撞墙眩晕；群攻木桩放穿云箭/弹射箭/冰霜爆裂陷阱观察直线穿透、折线衰减与预热引爆；开关鹰眼光环验证团队增益。'
    case 6:
      return '测试建议：引导圣光洪流时移动或按 Esc 观察打断；审判之环对木桩群聚怪沉默；开圣盾术让怪打穿触发圣光爆发；被眩晕/沉默时放神圣净化验证被控解控。'
    default:
      return ''
  }
}

export function skillCategoryLabel(category: number): string {
  switch (category) {
    case 1:
      return '普攻'
    case 2:
      return '主动'
    case 3:
      return '被动'
    case 4:
      return '光环'
    case 5:
      return '连招'
    default:
      return '技能'
  }
}

export function itemIconUrl(itemId: number): string {
  return `/assets/items/${itemId}.png`
}

export function skillIconUrl(skillId: number): string {
  const pool = [1001, 1002, 1003, 1004, 1101, 1102, 1103, 1104]
  if (pool.includes(skillId)) {
    return `/assets/skills/${skillId}.png`
  }
  const idx = Math.abs(skillId) % pool.length
  return `/assets/skills/${pool[idx]}.png`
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
