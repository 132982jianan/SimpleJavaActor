<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useMmoStore } from '../stores/mmoStore'
import {
  getAllSignIns,
  getAllTitles,
  getHeroConfig,
  getItemConfig,
  getMapConfig,
  getShopItemsByShop,
  getShopsByMap,
  getSkillConfig,
  getTitleConfig,
  heroPortraitUrl,
  heroTestTip,
  heroTintFilter,
  itemIconUrl,
  itemTypeLabel,
  qualityColor,
  qualityName,
  skillCategoryLabel,
  skillIconUrl,
  tables,
} from '../config/legendConfig'

const store = useMmoStore()

const player = computed(() => store.player)
const heroCfg = computed(() => getHeroConfig(player.value?.heroId ?? 1))

const selectedBagIndex = ref<number>(-1)
const selectedBagItem = computed(() => {
  const bag = player.value?.bag ?? []
  return bag.find((b) => (b.index ?? -1) === selectedBagIndex.value) ?? null
})

const bagGrid = computed(() => {
  const cap = tables.TbGlobalConfig.bagCapacity || 16
  const map = new Map<number, { index: number; itemId: number; num: number }>()
  for (const item of player.value?.bag ?? []) {
    map.set(item.index ?? 0, {
      index: item.index ?? 0,
      itemId: item.itemId ?? 0,
      num: item.num ?? 0,
    })
  }
  return Array.from({ length: cap }, (_, idx) => map.get(idx) ?? null)
})

const equipSlots = computed(() => {
  const eq = player.value?.equip
  return [
    { label: '武器', type: 1, itemId: eq?.weapon ?? 0 },
    { label: '物抗甲', type: 2, itemId: eq?.armorPhysical ?? 0 },
    { label: '魔抗袍', type: 3, itemId: eq?.armorMagic ?? 0 },
    { label: '血饰', type: 4, itemId: eq?.hpAdd ?? 0 },
    { label: '蓝饰', type: 5, itemId: eq?.mpAdd ?? 0 },
  ]
})

const classSkills = computed(() => {
  const h = heroCfg.value
  if (!h) return []
  const disabledSet = new Set(player.value?.disabledPassives ?? [])
  return h.skills.map((sid) => {
    const skill = getSkillConfig(sid)
    const isPassiveOrAura = Boolean(skill && (skill.category === 3 || skill.category === 4))
    return {
      skill,
      isPassiveOrAura,
      passiveEnabled: !disabledSet.has(sid),
      learned: (player.value?.learnedSkills ?? []).includes(sid),
      equippedSlot: (player.value?.skillSlots ?? []).findIndex((s: number) => s === sid),
    }
  })
})

function castSkillDirectly(skillId: number) {
  const me = store.meEntity
  if (!me) return
  const cfg = getSkillConfig(skillId)
  if (!cfg) return
  const sel = store.selectedTarget
  let targetId = store.meEntityId
  let tx = me.x
  let ty = me.y
  if (cfg.releaseType !== 1) {
    if (sel && sel.entityId !== store.meEntityId && sel.hp > 0) {
      targetId = sel.entityId
      tx = sel.x
      ty = sel.y
    } else {
      tx = me.x + me.facing * 200
      ty = me.y
    }
  }
  store.requestUseSkill(skillId, targetId, tx, ty)
}

const mapShops = computed(() => {
  const list = getShopsByMap(store.mapId)
  return list.length > 0 ? list : tables.TbShopConfig.getDataList()
})

watch(
  mapShops,
  (shops) => {
    if (shops.length > 0 && !shops.some((s) => s.id === store.activeShopId)) {
      store.activeShopId = shops[0].id
    }
  },
  { immediate: true },
)

const activeShopItems = computed(() => getShopItemsByShop(store.activeShopId))

// Team form state
const newTeamName = ref('沙城屠龙小队')
const newTeamGoal = ref(3)
const inviteRoleId = ref('')
const inviteSectorId = ref(1)

// GM command state
const gmInput = ref('')
const gmActiveCategory = ref('战斗')
const gmSelectedCmdName = ref('')
const gmParamInput = ref('')

const gmCategories = computed(() => {
  const set: string[] = []
  for (const c of store.gmCommands) {
    const cat = c.category || '系统'
    if (!set.includes(cat)) set.push(cat)
  }
  return set.length > 0 ? set : ['战斗', '养成', '玩法', '系统']
})

const gmFilteredCommands = computed(() =>
  store.gmCommands.filter((c) => (c.category || '系统') === gmActiveCategory.value),
)

const gmSelectedCmd = computed(
  () => store.gmCommands.find((c) => c.name === gmSelectedCmdName.value) ?? gmFilteredCommands.value[0] ?? null,
)

function selectGmCommand(cmd: { name?: string | null; paramHint?: string | null }) {
  gmSelectedCmdName.value = cmd.name ?? ''
  gmParamInput.value = cmd.paramHint ?? ''
}

function executeSelectedGm() {
  const cmd = gmSelectedCmd.value
  if (!cmd?.name) return
  const p = gmParamInput.value.trim()
  const full = p ? `${cmd.name} ${p}` : cmd.name
  gmInput.value = full
  store.requestGmCommand(full)
}

const titles = computed(() => getAllTitles())
const signIns = computed(() => getAllSignIns())
const rankTabs = computed(() => tables.TbRankConfig.getDataList())
const totalServerCount = computed(() => tables.TbGlobalConfig.serverCount || 5)
const canFollowTeamLeaderLine = computed(() => {
  if (!store.team || store.isTeamLeader || store.lineId <= 0) return false
  const leaderId = idStr(store.team.leaderRoleId)
  const leader = (store.team.members ?? []).find((m) => idStr(m.roleId) === leaderId)
  if (!leader || !leader.online) return false
  if ((leader.mapId ?? 0) !== store.mapId) return false
  if (!store.isCrossMap && (leader.sectorId ?? 0) !== store.currentSectorId) return false
  return (leader.lineId ?? 0) > 0 && leader.lineId !== store.lineId
})

function idStr(v: number | { toString(): string } | null | undefined): string {
  if (v === null || v === undefined) return '0'
  return typeof v === 'number' ? String(v) : v.toString()
}

function equipSlotForBag(index: number, itemId: number) {
  const cfg = getItemConfig(itemId)
  if (!cfg) return
  store.requestEquipItem(index, cfg.type)
}

function isUnlockedTitle(titleId: number): boolean {
  return (player.value?.unlockedTitles ?? []).includes(titleId)
}

function submitCreateTeam() {
  const name = newTeamName.value.trim() || `${player.value?.nickname ?? '英雄'}的队伍`
  store.requestTeamCreate(name, newTeamGoal.value)
}

function submitInvite() {
  const rid = inviteRoleId.value.trim()
  if (!rid) {
    store.pushToast('请输入要邀请的角色 ID', 'warn')
    return
  }
  store.requestTeamInvite(rid, inviteSectorId.value)
  inviteRoleId.value = ''
}

function runGm(cmd: string) {
  gmInput.value = cmd
  store.requestGmCommand(cmd)
}

function closeModal() {
  store.activeModal = null
}
</script>

<template>
  <div v-if="store.activeModal" class="modal-backdrop" @click.self="closeModal">
    <!-- ==================== 背包与装备 ==================== -->
    <div v-if="store.activeModal === 'bag' && player" class="modal-box modal-wide legend-panel">
      <div class="modal-head">
        <span class="gold-title modal-title">⚔️ 角色装备与行囊</span>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      <div class="bag-layout">
        <div class="equip-col">
          <div class="hero-mini">
            <img :src="heroPortraitUrl(player.heroId ?? 1)" alt="hero" />
            <div>
              <div class="hero-mini-name">{{ player.nickname }}</div>
              <div class="hero-mini-sub">
                {{ store.currentSectorName }} · Lv.{{ player.level }} {{ heroCfg?.name }}
              </div>
              <div class="hero-mini-power">战力 {{ player.power }}</div>
            </div>
          </div>
          <div class="equip-grid">
            <div v-for="slot in equipSlots" :key="slot.type" class="equip-slot">
              <div class="slot-tag">{{ slot.label }}</div>
              <template v-if="slot.itemId > 0 && getItemConfig(slot.itemId)">
                <img :src="itemIconUrl(slot.itemId)" class="slot-icon" alt="item" />
                <div class="slot-name" :style="{ color: qualityColor(getItemConfig(slot.itemId)!.quality) }">
                  {{ getItemConfig(slot.itemId)!.name }}
                </div>
                <div class="slot-val">+{{ getItemConfig(slot.itemId)!.num }}</div>
              </template>
              <div v-else class="slot-empty">未穿戴</div>
            </div>
          </div>
          <div class="stat-grid">
            <div><span>攻击</span><strong>{{ player.attack }}</strong></div>
            <div><span>气血</span><strong>{{ player.hp }}/{{ player.hpMax }}</strong></div>
            <div><span>魔力</span><strong>{{ player.mp }}/{{ player.mpMax }}</strong></div>
            <div><span>物抗</span><strong>{{ player.armorP }}%</strong></div>
            <div><span>魔抗</span><strong>{{ player.armorM }}%</strong></div>
            <div><span>金币</span><strong class="gold-text">{{ player.gold }}</strong></div>
          </div>
        </div>

        <div class="bag-col">
          <div class="section-sub">行囊（点击物品穿戴、丢弃或销毁；红蓝药点击直接设入快捷槽 Q / W）</div>
          <div class="bag-grid">
            <button
              v-for="(slot, idx) in bagGrid"
              :key="idx"
              class="bag-cell"
              :class="{ selected: selectedBagIndex === idx, filled: !!slot }"
              :style="
                slot && getItemConfig(slot.itemId)
                  ? { borderColor: qualityColor(getItemConfig(slot.itemId)!.quality) }
                  : undefined
              "
              @click="selectedBagIndex = slot ? idx : -1"
            >
              <template v-if="slot && getItemConfig(slot.itemId)">
                <img :src="itemIconUrl(slot.itemId)" alt="item" />
                <span v-if="slot.num > 1" class="bag-num">x{{ slot.num }}</span>
              </template>
            </button>
          </div>

          <div v-if="selectedBagItem && getItemConfig(selectedBagItem.itemId ?? 0)" class="bag-detail">
            <div class="detail-top">
              <img :src="itemIconUrl(selectedBagItem.itemId ?? 0)" alt="item" />
              <div>
                <div
                  class="detail-name"
                  :style="{ color: qualityColor(getItemConfig(selectedBagItem.itemId ?? 0)!.quality) }"
                >
                  {{ getItemConfig(selectedBagItem.itemId ?? 0)!.name }}
                  <span class="detail-q">[{{ qualityName(getItemConfig(selectedBagItem.itemId ?? 0)!.quality) }}]</span>
                </div>
                <div class="detail-meta">
                  {{ itemTypeLabel(getItemConfig(selectedBagItem.itemId ?? 0)!.type) }} · 数值 +{{
                    getItemConfig(selectedBagItem.itemId ?? 0)!.num
                  }}
                </div>
                <div class="detail-desc">{{ getItemConfig(selectedBagItem.itemId ?? 0)!.desc }}</div>
              </div>
            </div>
            <div class="detail-actions">
              <button
                class="legend-btn"
                @click="equipSlotForBag(selectedBagItem.index ?? 0, selectedBagItem.itemId ?? 0)"
              >
                {{
                  [6, 7].includes(getItemConfig(selectedBagItem.itemId ?? 0)!.type) ? '设为快捷药水' : '穿戴装备'
                }}
              </button>
              <button
                class="legend-btn legend-btn-ghost"
                @click="store.requestDropItem(selectedBagItem.index ?? 0)"
              >
                丢弃至地面
              </button>
              <button
                class="legend-btn legend-btn-crimson"
                @click="store.requestDeleteItem(selectedBagItem.index ?? 0)"
              >
                销毁
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ==================== 六职业绝学与技能栏 ==================== -->
    <div v-else-if="store.activeModal === 'skill' && player" class="modal-box modal-wide legend-panel">
      <div class="modal-head">
        <span class="gold-title modal-title">🔥 {{ heroCfg?.name ?? '职业' }}绝学与 6 槽快捷栏</span>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      <div v-if="heroTestTip(player.heroId ?? 1)" class="hero-test-tip">
        💡 {{ heroTestTip(player.heroId ?? 1) }}
      </div>
      <div class="skill-list">
        <div v-for="entry in classSkills" :key="entry.skill?.id" class="skill-row">
          <img v-if="entry.skill" :src="skillIconUrl(entry.skill.id)" class="skill-ico" alt="skill" />
          <div class="skill-info" v-if="entry.skill">
            <div class="skill-name">
              {{ entry.skill.name }}
              <span class="skill-tag">{{ skillCategoryLabel(entry.skill.category) }}</span>
              <span v-if="entry.skill.maxCharges > 1" class="skill-tag">
                {{ entry.skill.maxCharges }}层充能({{ (entry.skill.chargeRecoverMs / 1000).toFixed(1) }}s)
              </span>
              <span v-else-if="entry.skill.cdMs > 0" class="skill-tag">
                CD {{ (entry.skill.cdMs / 1000).toFixed(1) }}s
              </span>
              <span v-if="entry.skill.mpCost > 0" class="skill-tag">耗蓝 {{ entry.skill.mpCost }}</span>
              <span v-if="entry.skill.comboNextSkillId > 0" class="skill-tag tag-gold">连招</span>
              <span v-if="entry.skill.channelDurationMs > 0" class="skill-tag tag-gold">可打断引导</span>
            </div>
            <div class="skill-desc">{{ entry.skill.desc }}</div>
          </div>
          <div class="skill-ops" v-if="entry.skill">
            <template v-if="entry.isPassiveOrAura">
              <button
                class="legend-btn btn-sm"
                :class="{ 'legend-btn-ghost': !entry.passiveEnabled }"
                @click="store.requestTogglePassive(entry.skill.id, !entry.passiveEnabled)"
              >
                {{ entry.passiveEnabled ? '✓ 已开启（点此关闭）' : '✕ 已关闭（点此开启）' }}
              </button>
            </template>
            <template v-else>
              <div class="slot-btns">
                <button
                  v-for="slotIdx in [0, 1, 2, 3, 4, 5]"
                  :key="slotIdx"
                  class="slot-mini-btn"
                  :class="{ active: entry.equippedSlot === slotIdx }"
                  @click="store.requestEquipSkill(entry.skill.id, slotIdx)"
                >
                  {{ slotIdx + 1 }}
                </button>
                <button
                  class="legend-btn btn-xs"
                  title="无需换槽直接测试施放"
                  @click="castSkillDirectly(entry.skill.id)"
                >
                  立即施放
                </button>
              </div>
            </template>
          </div>
        </div>
      </div>
    </div>

    <!-- ==================== NPC 商店 ==================== -->
    <div v-else-if="store.activeModal === 'shop' && player" class="modal-box legend-panel">
      <div class="modal-head">
        <span class="gold-title modal-title">🏪 比奇行商与神兵阁</span>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      <div class="tab-bar">
        <button
          v-for="s in mapShops"
          :key="s.id"
          class="tab-btn"
          :class="{ active: store.activeShopId === s.id }"
          @click="store.activeShopId = s.id"
        >
          {{ s.name }}
        </button>
        <div class="tab-spacer" />
        <span class="gold-text">当前金币：{{ player.gold }}</span>
      </div>
      <div class="shop-grid">
        <div v-for="si in activeShopItems" :key="si.id" class="shop-card">
          <img :src="itemIconUrl(si.itemId)" alt="item" />
          <div class="shop-card-info" v-if="getItemConfig(si.itemId)">
            <div class="shop-item-name" :style="{ color: qualityColor(getItemConfig(si.itemId)!.quality) }">
              {{ getItemConfig(si.itemId)!.name }}
            </div>
            <div class="shop-item-desc">{{ getItemConfig(si.itemId)!.desc }}</div>
            <div class="shop-item-foot">
              <span class="gold-text">💰 {{ si.gold }}</span>
              <button
                class="legend-btn btn-sm"
                :disabled="(player.gold ?? 0) < si.gold"
                @click="store.requestShopBuy(si.id, 1)"
              >
                购买
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ==================== 跨服组队与换队长 ==================== -->
    <div v-else-if="store.activeModal === 'team' && player" class="modal-box modal-wide legend-panel">
      <div class="modal-head">
        <span class="gold-title modal-title">🚩 跨服组队大厅（1服 ~ 10服互通）</span>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      <div class="cross-banner-strip">
        <img src="/assets/legend/cross_banner.jpg" alt="cross" />
        <div class="cross-banner-text">
          <strong>沙城跨服远征 · 全服组队协同</strong>
          <span>支持不同区服勇士自由组队、实时换队长、跨服队聊，队长可一键发起【魔龙巢穴】跨服副本匹配！</span>
        </div>
      </div>

      <div v-if="store.team" class="my-team-box">
        <div class="my-team-head">
          <div>
            <strong class="gold-text">{{ store.team.teamName }}</strong>
            <span class="team-goal-pill">
              目标：{{ store.team.goalMapId === 4 ? '沙巴克跨服秘境' : '魔龙巢穴副本' }}
            </span>
            <span class="team-id-pill">队伍ID: {{ idStr(store.team.teamId) }}</span>
          </div>
          <div class="my-team-actions">
            <button
              v-if="canFollowTeamLeaderLine"
              class="legend-btn btn-sm"
              @click="store.requestSwitchLine(0, true)"
            >
              🌐 一键切至队长分线
            </button>
            <button
              v-if="store.isTeamLeader"
              class="legend-btn btn-sm"
              @click="store.requestCopyMatchStart(2)"
            >
              🔥 队长开启跨服副本匹配
            </button>
            <button class="legend-btn legend-btn-crimson btn-sm" @click="store.requestTeamLeave()">
              退出队伍
            </button>
          </div>
        </div>

        <div class="member-list">
          <div v-for="m in store.team.members ?? []" :key="idStr(m.roleId)" class="member-row">
            <div class="member-main">
              <span v-if="idStr(m.roleId) === idStr(store.team.leaderRoleId)" class="crown-badge">👑 队长</span>
              <span class="sector-pill">{{ m.sectorId }}服</span>
              <strong>{{ m.nickname }}</strong>
              <span class="member-meta">
                Lv.{{ m.level }} · 战力 {{ m.power }} · {{ getMapConfig(m.mapId ?? 1)?.name ?? `地图#${m.mapId}`
                }}<template v-if="(m.lineId ?? 0) > 0"> {{ m.lineId }}线</template>
              </span>
              <span class="online-dot" :class="{ on: m.online }">{{ m.online ? '在线' : '离线' }}</span>
            </div>
            <div
              v-if="store.isTeamLeader && idStr(m.roleId) !== idStr(player.roleId)"
              class="member-ops"
            >
              <button
                class="legend-btn btn-xs"
                @click="store.requestTeamTransferLeader(idStr(m.roleId))"
              >
                👑 转让队长
              </button>
              <button
                class="legend-btn legend-btn-crimson btn-xs"
                @click="store.requestTeamKick(idStr(m.roleId))"
              >
                踢出
              </button>
            </div>
          </div>
        </div>

        <div v-if="store.isTeamLeader" class="invite-bar">
          <span>跨服邀请勇士：</span>
          <select v-model.number="inviteSectorId" class="legend-input input-sm">
            <option v-for="s in totalServerCount" :key="s" :value="s">{{ s }}服</option>
          </select>
          <input v-model="inviteRoleId" class="legend-input input-sm" placeholder="输入目标角色ID" />
          <button class="legend-btn btn-sm" @click="submitInvite">发送邀请</button>
        </div>
      </div>

      <div v-else class="create-team-bar">
        <input v-model="newTeamName" class="legend-input" placeholder="输入队伍名称" maxlength="16" />
        <select v-model.number="newTeamGoal" class="legend-input">
          <option :value="3">目标：魔龙巢穴（跨服副本）</option>
          <option :value="4">目标：沙巴克跨服秘境（跨服大世界）</option>
        </select>
        <button class="legend-btn" @click="submitCreateTeam">创建跨服队伍</button>
        <button class="legend-btn legend-btn-ghost" @click="store.requestTeamList(0)">刷新大厅</button>
      </div>

      <div class="team-list-wrap">
        <div class="section-sub">当前全服招募队伍（{{ store.teamList.length }} 支）</div>
        <div v-if="store.teamList.length === 0" class="empty-tip">暂无招募队伍，快来创建第一支沙城远征队吧！</div>
        <div v-for="t in store.teamList" :key="idStr(t.teamId)" class="team-list-row">
          <div>
            <strong>{{ t.teamName }}</strong>
            <span class="team-goal-pill">{{ t.goalMapId === 4 ? '沙巴克秘境' : '魔龙巢穴' }}</span>
            <span class="member-meta">
              成员 {{ (t.members ?? []).length }}/{{ t.maxMembers || 4 }}
            </span>
          </div>
          <button
            v-if="!store.team"
            class="legend-btn btn-sm"
            :disabled="(t.members ?? []).length >= (t.maxMembers || 4)"
            @click="store.requestTeamJoin(idStr(t.teamId))"
          >
            申请入队
          </button>
        </div>
      </div>
    </div>

    <!-- ==================== 邮件箱 ==================== -->
    <div v-else-if="store.activeModal === 'mail'" class="modal-box legend-panel">
      <div class="modal-head">
        <span class="gold-title modal-title">✉️ 玛法传书（世界 Boss 与系统奖励）</span>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      <div class="mail-toolbar">
        <button class="legend-btn btn-sm" @click="store.requestMailClaim('0', true)">一键领取全部附件</button>
        <button class="legend-btn legend-btn-ghost btn-sm" @click="store.requestMailList()">刷新</button>
      </div>
      <div class="mail-list">
        <div v-if="store.mails.length === 0" class="empty-tip">当前暂无邮件</div>
        <div v-for="m in store.mails" :key="idStr(m.mailId)" class="mail-card">
          <div class="mail-card-head">
            <strong>{{ m.title }}</strong>
            <span class="mail-state" :class="{ claimed: m.claimed }">
              {{ m.claimed ? '已领取' : '待领取' }}
            </span>
          </div>
          <div class="mail-content">{{ m.content }}</div>
          <div class="mail-attachments">
            <span v-if="Number(m.gold ?? 0) > 0" class="attach-pill gold-text">💰 金币 +{{ m.gold }}</span>
            <span v-if="(m.itemId ?? 0) > 0" class="attach-pill">
              {{ getItemConfig(m.itemId ?? 0)?.name ?? `道具#${m.itemId}` }} x{{ m.itemNum ?? 1 }}
            </span>
          </div>
          <div class="mail-ops">
            <button
              v-if="!m.claimed"
              class="legend-btn btn-xs"
              @click="store.requestMailClaim(idStr(m.mailId), false)"
            >
              领取附件
            </button>
            <button
              class="legend-btn legend-btn-ghost btn-xs"
              @click="store.requestMailDelete(idStr(m.mailId))"
            >
              删除
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- ==================== 七日签到 ==================== -->
    <div v-else-if="store.activeModal === 'signin' && player" class="modal-box legend-panel">
      <div class="modal-head">
        <span class="gold-title modal-title">📅 玛法七日豪礼签到</span>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      <div class="signin-sub">
        已累计签到 <strong>{{ player.signIn?.totalDays ?? 0 }}</strong> 天 ·
        今日状态：<strong>{{ player.signIn?.signedToday ? '已签到' : '可领取' }}</strong>
      </div>
      <div class="signin-grid">
        <div
          v-for="s in signIns"
          :key="s.day"
          class="signin-card"
          :class="{
            claimed: (player.signIn?.totalDays ?? 0) >= s.day,
            today: !player.signIn?.signedToday && ((player.signIn?.totalDays ?? 0) % 7) + 1 === s.day,
          }"
        >
          <div class="signin-day">第 {{ s.day }} 天</div>
          <div class="signin-name">{{ s.name }}</div>
          <div v-if="s.rewardGold > 0" class="gold-text">💰 {{ s.rewardGold }}</div>
          <div v-if="s.rewardItemId > 0" class="signin-item">
            <img :src="itemIconUrl(s.rewardItemId)" alt="item" />
            <span>{{ getItemConfig(s.rewardItemId)?.name }} x{{ s.rewardItemNum }}</span>
          </div>
          <div v-if="(player.signIn?.totalDays ?? 0) >= s.day" class="claimed-stamp">已领</div>
        </div>
      </div>
      <div class="signin-foot">
        <button
          class="legend-btn"
          :disabled="Boolean(player.signIn?.signedToday)"
          @click="store.requestSignInClaim()"
        >
          {{ player.signIn?.signedToday ? '今日已签到（可使用 Insight 调时间跨天测试）' : '立即领取今日签到奖励' }}
        </button>
      </div>
    </div>

    <!-- ==================== 传世称号 ==================== -->
    <div v-else-if="store.activeModal === 'title' && player" class="modal-box legend-panel">
      <div class="modal-head">
        <span class="gold-title modal-title">👑 玛法传世称号</span>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      <div class="title-list">
        <div v-for="t in titles" :key="t.id" class="title-row">
          <div>
            <div class="title-name" :style="{ color: t.color }">【{{ t.name }}】</div>
            <div class="title-desc">
              {{ t.desc }} · 战力 +{{ t.bonusPower }} / 攻击 +{{ t.bonusAttack }} / 血量 +{{ t.bonusHp }}
            </div>
          </div>
          <div>
            <button
              v-if="player.equippedTitleId === t.id"
              class="legend-btn legend-btn-ghost btn-sm"
              @click="store.requestTitleEquip(0)"
            >
              卸下
            </button>
            <button
              v-else
              class="legend-btn btn-sm"
              :disabled="!isUnlockedTitle(t.id)"
              @click="store.requestTitleEquip(t.id)"
            >
              {{ isUnlockedTitle(t.id) ? '佩戴' : '未解锁' }}
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- ==================== 本服排行榜 ==================== -->
    <div v-else-if="store.activeModal === 'rank'" class="modal-box legend-panel">
      <div class="modal-head">
        <span class="gold-title modal-title">🏆 {{ store.currentSectorName }} 英雄风云榜</span>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      <div class="tab-bar">
        <button
          v-for="rt in rankTabs"
          :key="rt.rankId"
          class="tab-btn"
          :class="{ active: store.rankId === rt.rankId }"
          @click="store.requestRankList(rt.rankId)"
        >
          {{ rt.name }}
        </button>
      </div>
      <div class="rank-list">
        <div v-if="!store.rankData || (store.rankData.entries ?? []).length === 0" class="empty-tip">
          榜单暂无人上榜
        </div>
        <div v-for="entry in store.rankData?.entries ?? []" :key="idStr(entry.roleId)" class="rank-row">
          <span class="rank-pos" :class="'pos-' + entry.rank">#{{ entry.rank }}</span>
          <span class="rank-name">{{ entry.nickname }}</span>
          <span class="rank-meta">Lv.{{ entry.level }}</span>
          <strong class="gold-text">{{ entry.value }}</strong>
        </div>
      </div>
      <div v-if="store.rankData?.myEntry" class="rank-my-foot">
        我的排名：<strong>{{ store.rankData.myEntry.rank ? '#' + store.rankData.myEntry.rank : '未上榜' }}</strong> ·
        当前数值：<strong class="gold-text">{{ store.rankData.myEntry.value }}</strong>
      </div>
    </div>

    <!-- ==================== 查看他服/本服玩家 ==================== -->
    <div v-else-if="store.activeModal === 'inspect' && store.inspectedPlayer" class="modal-box legend-panel">
      <div class="modal-head">
        <span class="gold-title modal-title">🔍 勇士详情</span>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      <div class="inspect-head">
        <img :src="heroPortraitUrl(store.inspectedPlayer.heroId ?? 1)" alt="hero" />
        <div>
          <div class="inspect-name">
            <span class="sector-pill">{{ store.inspectedPlayer.sectorId }}服</span>
            {{ store.inspectedPlayer.nickname }}
          </div>
          <div class="inspect-sub">
            Lv.{{ store.inspectedPlayer.level }} · 战力 {{ store.inspectedPlayer.power }} · 角色ID
            {{ idStr(store.inspectedPlayer.roleId) }}
          </div>
          <div
            v-if="store.inspectedPlayer.equippedTitleId && getTitleConfig(store.inspectedPlayer.equippedTitleId)"
            class="inspect-title"
            :style="{ color: getTitleConfig(store.inspectedPlayer.equippedTitleId)!.color }"
          >
            【{{ getTitleConfig(store.inspectedPlayer.equippedTitleId)!.name }}】
          </div>
        </div>
      </div>
      <div class="inspect-actions">
        <button
          class="legend-btn"
          @click="
            store.requestTeamInvite(
              idStr(store.inspectedPlayer.roleId),
              store.inspectedPlayer.sectorId ?? 1,
            )
          "
        >
          🚩 邀请加入跨服队伍
        </button>
      </div>
    </div>

    <!-- ==================== GM 分类可视化调试台 ==================== -->
    <div v-else-if="store.activeModal === 'gm'" class="modal-box modal-wide legend-panel">
      <div class="modal-head">
        <span class="gold-title modal-title">🛠️ GM 分类测试台（支持中文名 / 英文别名）</span>
        <button class="close-btn" @click="closeModal">✕</button>
      </div>
      <div class="gm-layout">
        <div class="gm-cat-col">
          <button
            v-for="cat in gmCategories"
            :key="cat"
            class="gm-cat-btn"
            :class="{ active: gmActiveCategory === cat }"
            @click="gmActiveCategory = cat"
          >
            {{ cat }}
          </button>
        </div>
        <div class="gm-body-col">
          <div class="gm-btn-grid">
            <button
              v-for="cmd in gmFilteredCommands"
              :key="cmd.name ?? ''"
              class="gm-cmd-btn"
              :class="{ active: gmSelectedCmd?.name === cmd.name }"
              @click="selectGmCommand(cmd)"
            >
              <strong>{{ cmd.name }}</strong>
              <small>{{ cmd.alias }}</small>
            </button>
          </div>
          <div v-if="gmSelectedCmd" class="gm-selected-box">
            <div class="gm-help-txt">{{ gmSelectedCmd.help }}</div>
            <div class="gm-input-row">
              <span class="gm-cmd-prefix">{{ gmSelectedCmd.name }}</span>
              <input
                v-model="gmParamInput"
                class="legend-input"
                :placeholder="gmSelectedCmd.paramHint ? `示例参数：${gmSelectedCmd.paramHint}` : '无需参数，直接点执行'"
                @keyup.enter="executeSelectedGm"
              />
              <button class="legend-btn" @click="executeSelectedGm">执行</button>
            </div>
          </div>
        </div>
      </div>
      <div class="gm-cli-section">
        <div class="section-sub">自由命令行（支持中文名、英文别名或 / 前缀，如：切换职业 4 / addbuff 9001 1 self）</div>
        <div class="gm-input-row">
          <input
            v-model="gmInput"
            class="legend-input"
            placeholder="输入完整 GM 命令..."
            @keyup.enter="store.requestGmCommand(gmInput)"
          />
          <button class="legend-btn legend-btn-ghost" @click="store.requestGmCommand(gmInput)">发送命令</button>
        </div>
      </div>
      <pre v-if="store.gmOutput" class="gm-output">{{ store.gmOutput }}<template v-if="store.gmHelp">{{ '\n' + store.gmHelp }}</template></pre>
    </div>
  </div>
</template>

<style scoped>
.modal-backdrop {
  position: fixed;
  inset: 0;
  z-index: 500;
  background: rgba(5, 3, 8, 0.72);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.modal-box {
  width: 660px;
  max-width: 96vw;
  max-height: 88vh;
  overflow-y: auto;
  padding: 18px 20px;
}

.modal-wide {
  width: 860px;
}

.modal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  margin-bottom: 14px;
  border-bottom: 1px solid rgba(200, 150, 62, 0.35);
}

.modal-title {
  font-size: 20px;
  font-weight: 800;
}

.close-btn {
  width: 30px;
  height: 30px;
  border-radius: 6px;
  border: 1px solid rgba(200, 150, 62, 0.5);
  background: rgba(25, 18, 28, 0.9);
  color: #f5c451;
  cursor: pointer;
}

.gold-text {
  color: #f5c451;
}

.section-sub {
  font-size: 12px;
  color: var(--text-sub);
  margin-bottom: 10px;
}

.empty-tip {
  padding: 28px;
  text-align: center;
  color: var(--text-sub);
  font-size: 13px;
}

.btn-sm {
  padding: 6px 12px;
  font-size: 12px;
}

.btn-xs {
  padding: 4px 9px;
  font-size: 11px;
}

/* Bag */
.bag-layout {
  display: grid;
  grid-template-columns: 310px 1fr;
  gap: 18px;
}

.hero-mini {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 10px;
  border-radius: 8px;
  background: rgba(10, 8, 12, 0.72);
  border: 1px solid rgba(200, 150, 62, 0.32);
  margin-bottom: 12px;
}

.hero-mini img {
  width: 58px;
  height: 58px;
  border-radius: 8px;
  object-fit: cover;
  border: 1px solid #d4a64e;
}

.hero-mini-name {
  font-size: 15px;
  font-weight: 700;
}

.hero-mini-sub {
  font-size: 12px;
  color: var(--text-sub);
}

.hero-mini-power {
  font-size: 13px;
  font-weight: 700;
  color: #f5c451;
  margin-top: 2px;
}

.equip-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  margin-bottom: 12px;
}

.equip-slot {
  background: rgba(10, 8, 13, 0.8);
  border: 1px solid rgba(200, 150, 62, 0.35);
  border-radius: 7px;
  padding: 8px 6px;
  text-align: center;
  min-height: 92px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 3px;
}

.slot-tag {
  font-size: 10px;
  color: var(--text-sub);
}

.slot-icon {
  width: 34px;
  height: 34px;
  object-fit: contain;
}

.slot-name {
  font-size: 11px;
  font-weight: 700;
}

.slot-val {
  font-size: 11px;
  color: #86efac;
}

.slot-empty {
  font-size: 11px;
  color: #6b6058;
}

.stat-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
  background: rgba(10, 8, 13, 0.72);
  border: 1px solid rgba(200, 150, 62, 0.25);
  border-radius: 7px;
  padding: 10px;
  font-size: 12px;
}

.stat-grid div {
  display: flex;
  justify-content: space-between;
}

.stat-grid span {
  color: var(--text-sub);
}

.bag-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 8px;
}

.bag-cell {
  position: relative;
  height: 68px;
  border-radius: 8px;
  background: rgba(11, 9, 14, 0.85);
  border: 1px solid rgba(200, 150, 62, 0.28);
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
}

.bag-cell.selected {
  box-shadow: 0 0 14px rgba(245, 196, 81, 0.65);
  background: rgba(65, 42, 12, 0.45);
}

.bag-cell img {
  width: 44px;
  height: 44px;
  object-fit: contain;
}

.bag-num {
  position: absolute;
  right: 5px;
  bottom: 3px;
  font-size: 11px;
  font-weight: 700;
  color: #fff;
  text-shadow: 0 1px 3px #000;
}

.bag-detail {
  margin-top: 12px;
  padding: 12px;
  border-radius: 8px;
  background: rgba(11, 9, 14, 0.88);
  border: 1px solid rgba(200, 150, 62, 0.4);
}

.detail-top {
  display: flex;
  gap: 12px;
  align-items: center;
  margin-bottom: 10px;
}

.detail-top img {
  width: 48px;
  height: 48px;
  object-fit: contain;
}

.detail-name {
  font-size: 15px;
  font-weight: 700;
}

.detail-q {
  font-size: 11px;
  margin-left: 6px;
}

.detail-meta {
  font-size: 12px;
  color: #86efac;
  margin: 2px 0;
}

.detail-desc {
  font-size: 12px;
  color: var(--text-sub);
}

.detail-actions {
  display: flex;
  gap: 8px;
}

/* Skills */
.skill-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.skill-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 8px;
  background: rgba(11, 9, 14, 0.82);
  border: 1px solid rgba(200, 150, 62, 0.3);
}

.skill-ico {
  width: 48px;
  height: 48px;
  border-radius: 8px;
  border: 1px solid #d4a64e;
}

.skill-info {
  flex: 1;
}

.skill-name {
  font-size: 15px;
  font-weight: 700;
  display: flex;
  align-items: center;
  gap: 6px;
}

.skill-tag {
  font-size: 11px;
  font-weight: 500;
  padding: 1px 6px;
  border-radius: 4px;
  background: rgba(200, 150, 62, 0.16);
  color: #f5c451;
}

.skill-desc {
  font-size: 12px;
  color: var(--text-sub);
  margin-top: 3px;
}

.slot-btns {
  display: flex;
  gap: 5px;
}

.slot-mini-btn {
  padding: 5px 8px;
  border-radius: 5px;
  border: 1px solid rgba(200, 150, 62, 0.4);
  background: rgba(25, 19, 28, 0.9);
  color: #d7cab8;
  font-size: 11px;
  cursor: pointer;
}

.slot-mini-btn.active {
  background: #8f5f16;
  border-color: #f5c451;
  color: #fff;
  font-weight: 700;
}

/* Tabs & Shop */
.tab-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}

.tab-btn {
  padding: 6px 14px;
  border-radius: 6px;
  border: 1px solid rgba(200, 150, 62, 0.4);
  background: rgba(18, 14, 21, 0.88);
  color: var(--text-sub);
  cursor: pointer;
  font-size: 13px;
}

.tab-btn.active {
  background: linear-gradient(180deg, #8b5e18, #5b3a0c);
  border-color: #f5c451;
  color: #fff6dc;
  font-weight: 700;
}

.tab-spacer {
  flex: 1;
}

.shop-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.shop-card {
  display: flex;
  gap: 10px;
  padding: 10px;
  border-radius: 8px;
  background: rgba(11, 9, 14, 0.82);
  border: 1px solid rgba(200, 150, 62, 0.3);
}

.shop-card img {
  width: 44px;
  height: 44px;
  object-fit: contain;
}

.shop-card-info {
  flex: 1;
}

.shop-item-name {
  font-size: 14px;
  font-weight: 700;
}

.shop-item-desc {
  font-size: 11px;
  color: var(--text-sub);
  margin: 2px 0 6px;
}

.shop-item-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

/* Cross Team */
.cross-banner-strip {
  position: relative;
  height: 92px;
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid rgba(245, 196, 81, 0.5);
  margin-bottom: 14px;
}

.cross-banner-strip img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: brightness(0.45);
}

.cross-banner-text {
  position: absolute;
  inset: 0;
  padding: 14px 18px;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 4px;
}

.cross-banner-text strong {
  font-size: 16px;
  color: #ffe39b;
}

.cross-banner-text span {
  font-size: 12px;
  color: #dfd3c3;
}

.my-team-box {
  background: rgba(12, 9, 15, 0.85);
  border: 1px solid rgba(245, 196, 81, 0.45);
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 14px;
}

.my-team-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.my-team-actions {
  display: flex;
  gap: 8px;
}

.team-goal-pill,
.team-id-pill,
.sector-pill {
  font-size: 11px;
  padding: 2px 7px;
  border-radius: 4px;
  margin-left: 6px;
  background: rgba(200, 150, 62, 0.22);
  color: #f5c451;
}

.sector-pill {
  margin-left: 0;
  margin-right: 6px;
  background: rgba(59, 130, 246, 0.25);
  color: #93c5fd;
  border: 1px solid rgba(96, 165, 250, 0.4);
}

.crown-badge {
  font-size: 11px;
  color: #fbbf24;
  font-weight: 700;
  margin-right: 6px;
}

.member-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.member-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 10px;
  border-radius: 6px;
  background: rgba(24, 18, 28, 0.88);
  border: 1px solid rgba(200, 150, 62, 0.22);
}

.member-main {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
}

.member-meta {
  font-size: 12px;
  color: var(--text-sub);
}

.online-dot {
  font-size: 11px;
  color: #9ca3af;
}

.online-dot.on {
  color: #4ade80;
}

.member-ops {
  display: flex;
  gap: 6px;
}

.invite-bar {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed rgba(200, 150, 62, 0.3);
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 12px;
}

.input-sm {
  padding: 5px 8px;
  font-size: 12px;
}

.create-team-bar {
  display: flex;
  gap: 8px;
  margin-bottom: 14px;
}

.create-team-bar input {
  flex: 1;
}

.team-list-wrap {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.team-list-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 12px;
  border-radius: 7px;
  background: rgba(14, 11, 18, 0.82);
  border: 1px solid rgba(200, 150, 62, 0.25);
}

/* Mail */
.mail-toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 10px;
}

.mail-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.mail-card {
  padding: 10px 12px;
  border-radius: 8px;
  background: rgba(12, 9, 15, 0.85);
  border: 1px solid rgba(200, 150, 62, 0.3);
}

.mail-card-head {
  display: flex;
  justify-content: space-between;
  margin-bottom: 4px;
}

.mail-state {
  font-size: 11px;
  color: #fbbf24;
}

.mail-state.claimed {
  color: #6b7280;
}

.mail-content {
  font-size: 12px;
  color: var(--text-sub);
  margin-bottom: 6px;
}

.mail-attachments {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 8px;
}

.attach-pill {
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  background: rgba(200, 150, 62, 0.16);
  border: 1px solid rgba(200, 150, 62, 0.32);
}

.mail-ops {
  display: flex;
  gap: 8px;
}

/* SignIn */
.signin-sub {
  font-size: 13px;
  color: var(--text-sub);
  margin-bottom: 12px;
}

.signin-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 10px;
  margin-bottom: 16px;
}

.signin-card {
  position: relative;
  padding: 10px;
  border-radius: 8px;
  background: rgba(12, 9, 15, 0.86);
  border: 1px solid rgba(200, 150, 62, 0.32);
  text-align: center;
  display: flex;
  flex-direction: column;
  gap: 4px;
  font-size: 12px;
}

.signin-card.today {
  border-color: #f5c451;
  box-shadow: 0 0 14px rgba(245, 196, 81, 0.35);
}

.signin-card.claimed {
  opacity: 0.65;
}

.signin-day {
  font-size: 11px;
  color: var(--text-sub);
}

.signin-name {
  font-weight: 700;
}

.signin-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
}

.signin-item img {
  width: 32px;
  height: 32px;
  object-fit: contain;
}

.claimed-stamp {
  position: absolute;
  top: 6px;
  right: 6px;
  font-size: 10px;
  padding: 1px 5px;
  border-radius: 4px;
  background: #14532d;
  color: #86efac;
}

.signin-foot {
  text-align: center;
}

/* Title & Rank */
.title-list,
.rank-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.title-row,
.rank-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  border-radius: 7px;
  background: rgba(12, 9, 15, 0.84);
  border: 1px solid rgba(200, 150, 62, 0.28);
}

.title-name {
  font-size: 15px;
  font-weight: 800;
}

.title-desc {
  font-size: 12px;
  color: var(--text-sub);
  margin-top: 2px;
}

.rank-pos {
  width: 44px;
  font-weight: 800;
  color: var(--text-sub);
}

.rank-pos.pos-1 {
  color: #fbbf24;
}
.rank-pos.pos-2 {
  color: #e2e8f0;
}
.rank-pos.pos-3 {
  color: #fb923c;
}

.rank-name {
  flex: 1;
  font-weight: 700;
}

.rank-meta {
  margin-right: 16px;
  font-size: 12px;
  color: var(--text-sub);
}

.rank-my-foot {
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px solid rgba(200, 150, 62, 0.3);
  font-size: 13px;
  text-align: right;
}

/* Inspect */
.inspect-head {
  display: flex;
  gap: 14px;
  align-items: center;
  margin-bottom: 16px;
}

.inspect-head img {
  width: 72px;
  height: 72px;
  border-radius: 10px;
  border: 1px solid #f5c451;
  object-fit: cover;
}

.inspect-name {
  font-size: 18px;
  font-weight: 800;
}

.inspect-sub {
  font-size: 12px;
  color: var(--text-sub);
  margin-top: 4px;
}

.inspect-title {
  font-size: 13px;
  font-weight: 700;
  margin-top: 4px;
}

.inspect-actions {
  display: flex;
  justify-content: flex-end;
}

/* GM */
.gm-quick {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.gm-input-row {
  display: flex;
  gap: 8px;
}

.gm-input-row input {
  flex: 1;
}

.gm-output {
  margin-top: 12px;
  padding: 10px;
  border-radius: 6px;
  background: rgba(10, 8, 12, 0.9);
  border: 1px solid rgba(245, 196, 81, 0.35);
  font-size: 12px;
  line-height: 1.55;
  color: #fde68a;
  white-space: pre-wrap;
  max-height: 210px;
  overflow-y: auto;
}

.hero-test-tip {
  margin-bottom: 12px;
  padding: 8px 12px;
  border-radius: 6px;
  background: rgba(245, 196, 81, 0.12);
  border: 1px solid rgba(245, 196, 81, 0.4);
  font-size: 12px;
  color: #fde68a;
  line-height: 1.5;
}

.tag-gold {
  border-color: rgba(250, 204, 21, 0.7) !important;
  color: #fde047 !important;
}

.gm-layout {
  display: grid;
  grid-template-columns: 96px 1fr;
  gap: 12px;
  margin-bottom: 14px;
}

.gm-cat-col {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.gm-cat-btn {
  padding: 9px 10px;
  border-radius: 6px;
  border: 1px solid rgba(200, 150, 62, 0.35);
  background: rgba(24, 18, 28, 0.85);
  color: #cbd5e1;
  font-weight: 700;
  cursor: pointer;
}

.gm-cat-btn.active {
  border-color: #f5c451;
  background: rgba(146, 94, 22, 0.45);
  color: #fde68a;
}

.gm-btn-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(126px, 1fr));
  gap: 8px;
  margin-bottom: 10px;
}

.gm-cmd-btn {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  padding: 7px 10px;
  border-radius: 6px;
  border: 1px solid rgba(200, 150, 62, 0.32);
  background: rgba(20, 16, 26, 0.9);
  color: #f8fafc;
  cursor: pointer;
}

.gm-cmd-btn small {
  color: #94a3b8;
  font-size: 11px;
}

.gm-cmd-btn.active {
  border-color: #f5c451;
  background: rgba(120, 74, 18, 0.5);
}

.gm-selected-box {
  padding: 10px;
  border-radius: 6px;
  background: rgba(12, 10, 18, 0.85);
  border: 1px solid rgba(200, 150, 62, 0.35);
}

.gm-help-txt {
  font-size: 12px;
  color: #e2e8f0;
  margin-bottom: 8px;
  line-height: 1.5;
}

.gm-cmd-prefix {
  display: inline-flex;
  align-items: center;
  padding: 0 10px;
  border-radius: 6px;
  background: rgba(245, 196, 81, 0.2);
  color: #fde68a;
  font-size: 13px;
  font-weight: 700;
  white-space: nowrap;
}

.gm-cli-section {
  padding-top: 10px;
  border-top: 1px dashed rgba(200, 150, 62, 0.3);
}
</style>
