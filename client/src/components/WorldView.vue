<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { proto } from '../proto/game_proto'
import { useMmoStore } from '../stores/mmoStore'
import {
  getBuffConfig,
  getDoorsByMap,
  getHeroConfig,
  getItemConfig,
  getMapConfig,
  getMonsterConfig,
  getQuestConfig,
  getSkillConfig,
  getTitleConfig,
  itemIconUrl,
  skillIconUrl,
  tables,
} from '../config/legendConfig'
import MapCanvas from './MapCanvas.vue'
import ModalsPanel from './ModalsPanel.vue'

const store = useMmoStore()

const player = computed(() => store.player)
const mapCfg = computed(() => getMapConfig(store.mapId))
const doors = computed(() => getDoorsByMap(store.mapId))
const me = computed(() => store.meEntity)
const target = computed(() => store.selectedTarget)

const chatInput = ref('')
const nowTick = ref(Date.now())
let tickTimer = 0
let autoBattleTimer = 0

const hpPct = computed(() => {
  const max = Math.max(1, player.value?.hpMax ?? 1)
  return Math.max(0, Math.min(100, Math.round(((player.value?.hp ?? 0) / max) * 100)))
})

const mpPct = computed(() => {
  const max = Math.max(1, player.value?.mpMax ?? 1)
  return Math.max(0, Math.min(100, Math.round(((player.value?.mp ?? 0) / max) * 100)))
})

const expPct = computed(() => {
  const lvCfg = tables.TbHeroLvConfig.getDataList().find(
    (c) => c.heroId === (player.value?.heroId ?? 1) && c.lv === (player.value?.level ?? 1),
  )
  if (!lvCfg || lvCfg.exp <= 0) return 100
  return Math.min(100, Math.round(((player.value?.exp ?? 0) / lvCfg.exp) * 100))
})

const equippedSkillSlots = computed(() => {
  const ids = player.value?.skillSlots ?? []
  const nowServer = nowTick.value + store.serverTimeOffset
  return [0, 1, 2, 3, 4, 5].map((slotIdx) => {
    const sid = ids[slotIdx] ?? 0
    const baseCfg = sid > 0 ? getSkillConfig(sid) : undefined
    const combo = sid > 0 ? store.skillCombos[sid] : undefined
    const comboActive = Boolean(combo && combo.expireAtMillis > nowServer)
    const displaySkillId = comboActive && combo ? combo.nextSkillId : sid
    const displayCfg = displaySkillId > 0 ? getSkillConfig(displaySkillId) : baseCfg
    const chargeState = sid > 0 ? store.skillCharges[sid] : undefined
    const chargesLeft =
      baseCfg && baseCfg.maxCharges > 1
        ? computeChargesLeft(baseCfg, chargeState, nowServer)
        : 0
    return {
      slotIdx,
      hotkey: String(slotIdx + 1),
      skillId: sid,
      displaySkillId,
      cfg: displayCfg,
      baseCfg,
      comboActive,
      comboRemainSec:
        comboActive && combo ? Number(((combo.expireAtMillis - nowServer) / 1000).toFixed(1)) : 0,
      hasCharges: Boolean(baseCfg && baseCfg.maxCharges > 1),
      chargesLeft,
      maxCharges: baseCfg?.maxCharges ?? 1,
    }
  })
})

const meVisibleBuffs = computed(() => {
  const ent = me.value
  if (!ent) return []
  const nowServer = nowTick.value + store.serverTimeOffset
  return ent.buffs.map((b) => {
    const cfg = getBuffConfig(b.buffConfigId)
    const remSec =
      b.expireAtMillis > 0 ? Math.max(0, Number(((b.expireAtMillis - nowServer) / 1000).toFixed(1))) : 0
    return { ...b, cfg, remSec }
  })
})

const channelProgressPct = computed(() => {
  const ch = store.channelState
  if (!ch) return 0
  const elapsed = performance.now() - ch.startedAt
  return Math.max(0, Math.min(100, Math.round((elapsed / Math.max(1, ch.durationMs)) * 100)))
})

function computeChargesLeft(
  cfg: { maxCharges: number; chargeRecoverMs: number },
  state: { charges: number; recoverEndMillis: number } | undefined,
  nowServer: number,
): number {
  if (!state) return cfg.maxCharges
  let charges = state.charges
  let nextRec = state.recoverEndMillis
  const interval = Math.max(200, cfg.chargeRecoverMs)
  while (charges < cfg.maxCharges && nextRec > 0 && nowServer >= nextRec) {
    charges++
    nextRec += interval
  }
  return Math.min(cfg.maxCharges, charges)
}

const filteredChats = computed(() => {
  return store.chatMessages.filter((m) => (m.channel ?? proto.ChatChannel.ChatWorld) === store.chatChannel)
})

const activeQuests = computed(() => {
  return (player.value?.quests ?? []).filter((q) => (q.state ?? 0) < 2).slice(0, 4)
})

const bossPct = computed(() => {
  if (!store.bossStatus || !store.bossStatus.hpMax) return 0
  return Math.max(0, Math.min(100, Math.round(((store.bossStatus.hp ?? 0) / store.bossStatus.hpMax) * 100)))
})

const respawnRemainSec = computed(() => {
  if (!store.deadInfo) return 0
  const allowAt = Number(store.deadInfo.respawnReadyAtMillis?.toString() ?? '0')
  const rem = Math.ceil((allowAt - (nowTick.value + store.serverTimeOffset)) / 1000)
  return Math.max(0, rem)
})

const supportsSubLine = computed(() => {
  return Boolean(mapCfg.value && !mapCfg.value.isCopy && mapCfg.value.maxLines > 0 && store.lineId > 0)
})

const switchLineCdRemainSec = computed(() => {
  if (!store.lineSwitchCdEndMillis) return 0
  const rem = Math.ceil((store.lineSwitchCdEndMillis - (nowTick.value + store.serverTimeOffset)) / 1000)
  return Math.max(0, rem)
})

const followableLeader = computed(() => {
  if (!store.team || store.isTeamLeader || !supportsSubLine.value) return null
  const leaderId = idStr(store.team.leaderRoleId)
  const leader = (store.team.members ?? []).find((m) => idStr(m.roleId) === leaderId)
  if (!leader || !leader.online) return null
  if ((leader.mapId ?? 0) !== store.mapId) return null
  if (!store.isCrossMap && (leader.sectorId ?? 0) !== store.currentSectorId) return null
  const leaderLine = leader.lineId ?? 0
  if (leaderLine <= 0 || leaderLine === store.lineId) return null
  return leader
})

function lineLoadLabel(load: number | null | undefined): string {
  if (load === proto.MapLineLoad.LineLoadFull) return '爆满'
  if (load === proto.MapLineLoad.LineLoadHeavy) return '繁忙'
  return '流畅'
}

function lineLoadClass(load: number | null | undefined): string {
  if (load === proto.MapLineLoad.LineLoadFull) return 'full'
  if (load === proto.MapLineLoad.LineLoadHeavy) return 'heavy'
  return 'light'
}

function onSelectLine(targetLineId: number) {
  if (targetLineId === store.lineId) return
  store.requestSwitchLine(targetLineId, false)
}

function idStr(v: number | { toString(): string } | null | undefined): string {
  if (v === null || v === undefined) return '0'
  return typeof v === 'number' ? String(v) : v.toString()
}

function skillCooldownRemain(skillId: number): number {
  const end = store.skillCdEnds[skillId] ?? 0
  const rem = (end - (nowTick.value + store.serverTimeOffset)) / 1000
  return rem > 0 ? Number(rem.toFixed(1)) : 0
}

function castSkill(skillId: number) {
  if (!skillId || !me.value) return
  const cfg = getSkillConfig(skillId)
  if (!cfg) return
  if (cfg.maxCharges <= 1 && skillCooldownRemain(skillId) > 0 && !store.skillCombos[skillId]) return

  let targetEntityId = store.selectedTargetId
  let tx = me.value.x
  let ty = me.value.y

  if (cfg.releaseType === 1) {
    targetEntityId = store.meEntityId
  } else if (cfg.releaseType === 2 && (cfg.targetFaction === 2 || cfg.targetFaction === 3)) {
    const sel = target.value
    if (sel && sel.type === proto.MapEntityType.EntityPlayer) {
      targetEntityId = sel.entityId
      tx = sel.x
      ty = sel.y
    } else {
      targetEntityId = store.meEntityId
    }
  } else {
    const sel = target.value
    if (
      sel &&
      sel.entityId !== store.meEntityId &&
      sel.type !== proto.MapEntityType.EntityDropItem &&
      sel.hp > 0
    ) {
      targetEntityId = sel.entityId
      tx = sel.x
      ty = sel.y
    } else {
      const nearest = findNearestHostile()
      if (nearest) {
        store.selectedTargetId = nearest.entityId
        targetEntityId = nearest.entityId
        tx = nearest.x
        ty = nearest.y
      } else {
        // 无目标时沿朝向方向释放方向/地面技能
        tx = me.value.x + me.value.facing * 200
        ty = me.value.y
      }
    }
  }
  store.requestUseSkill(skillId, targetEntityId, tx, ty)
}

function findNearestHostile() {
  if (!me.value) return null
  let best = null as (typeof store.entities)[number] | null
  let bestDist = Infinity
  for (const e of Object.values(store.entities)) {
    const isHostileNpc = e.type === proto.MapEntityType.EntityMonster || e.type === proto.MapEntityType.EntityDummy
    if (!isHostileNpc || e.hp <= 0) continue
    const d = Math.hypot(e.x - me.value.x, e.y - me.value.y)
    if (d < bestDist) {
      bestDist = d
      best = e
    }
  }
  return best
}

function runAutoBattleStep() {
  if (!store.autoBattle || !me.value || store.deadInfo) return

  if (hpPct.value < 55 && (player.value?.hpSlot?.itemId ?? 0) > 0) {
    store.requestUsePotion(true)
  }
  if (mpPct.value < 30 && (player.value?.mpSlot?.itemId ?? 0) > 0) {
    store.requestUsePotion(false)
  }

  for (const e of Object.values(store.entities)) {
    if (e.type === proto.MapEntityType.EntityDropItem && Math.hypot(e.x - me.value.x, e.y - me.value.y) <= 95) {
      store.requestPickItem(e.entityId)
      return
    }
  }

  const mob = findNearestHostile()
  if (!mob) return
  store.selectedTargetId = mob.entityId

  const equipped = [...(player.value?.skillSlots ?? [])].reverse().filter((id) => id > 0)
  for (const sid of equipped) {
    const cfg = getSkillConfig(sid)
    if (!cfg || (cfg.category !== 1 && cfg.category !== 2)) continue
    if (cfg.maxCharges <= 1 && skillCooldownRemain(sid) > 0 && !store.skillCombos[sid]) continue
    if ((player.value?.mp ?? 0) < cfg.mpCost) continue
    const dist = Math.hypot(mob.x - me.value.x, mob.y - me.value.y)
    const reach = cfg.castRange > 0 ? cfg.castRange : 220
    if (cfg.releaseType === 1 || dist <= Math.max(80, reach)) {
      store.requestUseSkill(sid, mob.entityId, mob.x, mob.y)
      return
    }
    store.requestMove(me.value.x, me.value.y, [{ x: Math.round(mob.x), y: Math.round(mob.y) }])
    return
  }
}

function sendChat() {
  const txt = chatInput.value.trim()
  if (!txt) return
  store.requestChatSend(store.chatChannel, txt)
  chatInput.value = ''
}

function onDoorClick(doorId: number, targetMapId: number) {
  const targetMap = getMapConfig(targetMapId)
  if (targetMap?.isCopy) {
    store.requestCopyMatchStart(doorId)
  } else {
    store.requestChangeMap(doorId)
  }
}

function onKeyDown(ev: KeyboardEvent) {
  if (ev.target instanceof HTMLInputElement || ev.target instanceof HTMLTextAreaElement) return
  if (['1', '2', '3', '4', '5', '6'].includes(ev.key)) {
    const slot = equippedSkillSlots.value[Number(ev.key) - 1]
    if (slot && slot.skillId > 0) castSkill(slot.skillId)
  } else if (ev.key.toLowerCase() === 'q') {
    store.requestUsePotion(true)
  } else if (ev.key.toLowerCase() === 'w') {
    store.requestUsePotion(false)
  } else if (ev.key.toLowerCase() === 'b') {
    store.openModal(store.activeModal === 'bag' ? null : 'bag')
  } else if (ev.key.toLowerCase() === 't') {
    store.openModal(store.activeModal === 'team' ? null : 'team')
  } else if (ev.key === 'Escape') {
    if (store.channelState) {
      store.requestInterruptSkill()
    } else {
      store.activeModal = null
      store.linePanelOpen = false
    }
  }
}

onMounted(() => {
  window.addEventListener('keydown', onKeyDown)
  tickTimer = window.setInterval(() => {
    nowTick.value = Date.now()
  }, 250)
  autoBattleTimer = window.setInterval(runAutoBattleStep, 900)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKeyDown)
  window.clearInterval(tickTimer)
  window.clearInterval(autoBattleTimer)
})
</script>

<template>
  <div class="world-shell">
    <!-- 底层 2D 传奇实时战斗场景 -->
    <MapCanvas />

    <!-- 跨服直连传送过渡提示 -->
    <div v-if="store.transferring" class="transfer-overlay">
      <div class="transfer-card legend-panel">
        <div class="transfer-title">⚡ {{ store.transferHint || '正在跨服传送中...' }}</div>
        <div class="transfer-sub">正在建立目标服加密直连并同步角色数据，请稍候</div>
      </div>
    </div>

    <!-- ==================== 顶部 HUD 栏 ==================== -->
    <header class="top-hud">
      <div class="top-left legend-panel">
        <span v-if="store.isCrossServer" class="cross-chip">
          跨服{{ store.connectedNodeId > 100 ? store.connectedNodeId - 100 : store.connectedNodeId }}
        </span>
        <span class="sector-chip">
          {{ store.isCrossServer ? `归属:${store.currentSectorName}` : store.currentSectorName }}
        </span>
        <strong class="map-title">{{ mapCfg?.name ?? `地图#${store.mapId}` }}</strong>
        <button
          v-if="supportsSubLine"
          type="button"
          class="line-chip-btn"
          :class="{ active: store.linePanelOpen }"
          title="点击查看与切换地图分线"
          @click="store.toggleLinePanel()"
        >
          <span class="line-dot" />
          {{ store.lineId }}线 ▾
        </button>
        <span v-if="store.isCrossMap" class="cross-chip">跨服互通</span>
        <span v-else-if="store.mapId === 1" class="safe-chip">安全区</span>
        <span v-if="me" class="coord-chip">({{ Math.round(me.x) }}, {{ Math.round(me.y) }})</span>
      </div>

      <!-- 分线切换浮层面板 -->
      <div v-if="store.linePanelOpen && supportsSubLine" class="line-popover legend-panel">
        <div class="line-pop-head">
          <div>
            <strong class="gold-title">🌐 {{ mapCfg?.name }} · 地图分线</strong>
            <div class="line-pop-sub">
              当前 {{ store.lineId }}线 · 最多自动扩展至 {{ store.mapLineMax || mapCfg?.maxLines }} 线
            </div>
          </div>
          <div class="line-pop-tools">
            <button
              type="button"
              class="mini-op-btn"
              :disabled="store.lineListLoading"
              @click="store.requestMapLineList(0)"
            >
              {{ store.lineListLoading ? '刷新中' : '刷新' }}
            </button>
            <button type="button" class="mini-leave-btn" @click="store.linePanelOpen = false">✕</button>
          </div>
        </div>

        <button
          v-if="followableLeader"
          type="button"
          class="legend-btn btn-claim line-follow-btn"
          :disabled="switchLineCdRemainSec > 0"
          @click="store.requestSwitchLine(0, true)"
        >
          🚩 一键跟随队长【{{ followableLeader.nickname }}】前往 {{ followableLeader.lineId }}线
        </button>

        <div v-if="store.lineListLoading && store.mapLines.length === 0" class="dock-empty">
          正在查询活跃分线...
        </div>
        <div v-else class="line-grid">
          <button
            v-for="item in store.mapLines"
            :key="item.lineId ?? 0"
            type="button"
            class="line-card"
            :class="{
              current: item.lineId === store.lineId,
              disabled: item.lineId === store.lineId || switchLineCdRemainSec > 0,
            }"
            @click="onSelectLine(item.lineId ?? 1)"
          >
            <div class="line-card-top">
              <strong>{{ item.lineId }}线</strong>
              <span v-if="item.lineId === store.lineId" class="line-current-tag">当前</span>
              <span v-else class="line-load-pill" :class="lineLoadClass(item.load)">
                {{ lineLoadLabel(item.load) }}
              </span>
            </div>
            <div class="line-card-meta">
              <span>在线 {{ item.playerCount ?? 0 }}/{{ item.maxPlayers ?? 50 }}</span>
              <span
                v-if="item.hasBoss"
                class="line-boss-tag"
                :class="item.bossAlive ? 'alive' : 'dead'"
              >
                {{ item.bossAlive ? '👹 Boss存活' : '⏳ Boss冷却' }}
              </span>
            </div>
          </button>
        </div>

        <div class="line-pop-foot">
          <span v-if="switchLineCdRemainSec > 0" class="line-cd-tip">
            切线冷却中：{{ switchLineCdRemainSec }}s
          </span>
          <span v-else>点击任意分线原地保留坐标切换 · 满载自动开新线</span>
        </div>
      </div>

      <!-- 跑马灯公告 -->
      <div v-if="store.marquees.length > 0" class="marquee-bar legend-panel">
        📢 {{ store.marquees[store.marquees.length - 1].text }}
      </div>

      <div class="top-right">
        <button class="menu-btn" @click="store.openModal('bag')">🎒 背包</button>
        <button class="menu-btn" @click="store.openModal('skill')">🔥 技能</button>
        <button class="menu-btn" @click="store.openModal('shop')">🏪 商店</button>
        <button class="menu-btn menu-btn-gold" @click="store.openModal('team')">
          🚩 跨服组队
        </button>
        <button class="menu-btn" @click="store.openModal('mail')">
          ✉️ 邮件
          <span v-if="store.mails.some((m) => !m.claimed)" class="badge-red-dot">!</span>
        </button>
        <button class="menu-btn" @click="store.openModal('signin')">
          📅 签到
          <span v-if="store.canSignInToday" class="badge-red-dot">1</span>
        </button>
        <button class="menu-btn" @click="store.openModal('title')">👑 称号</button>
        <button class="menu-btn" @click="store.openModal('rank')">🏆 排行</button>
        <button class="menu-btn" @click="store.openModal('gm')">🛠️ GM</button>
        <button class="menu-btn menu-btn-exit" @click="store.logoutToLogin()">切服</button>
      </div>
    </header>

    <!-- ==================== 世界 Boss 状态条 ==================== -->
    <div v-if="store.bossStatus && store.bossStatus.monsterId" class="boss-hud legend-panel">
      <img src="/assets/legend/boss_demon.jpg" class="boss-avatar" alt="boss" />
      <div class="boss-body">
        <div class="boss-head">
          <strong>👹 {{ getMonsterConfig(store.bossStatus.monsterId)?.name ?? '世界Boss' }}</strong>
          <span v-if="store.bossStatus.alive" class="boss-hp-txt">
            {{ store.bossStatus.hp }} / {{ store.bossStatus.hpMax }} ({{ bossPct }}%)
          </span>
          <span v-else class="boss-dead-txt">已陨落 · 等待重生</span>
        </div>
        <div class="boss-bar-track">
          <div class="boss-bar-fill" :style="{ width: bossPct + '%' }" />
        </div>
        <div v-if="(store.bossStatus.damageTop ?? []).length > 0" class="boss-rank-strip">
          <span v-for="(d, idx) in (store.bossStatus.damageTop ?? []).slice(0, 3)" :key="idx">
            #{{ idx + 1 }} [{{ d.sectorId }}服]{{ d.nickname }}({{ d.damage }})
          </span>
        </div>
      </div>
    </div>

    <!-- ==================== 左侧任务 + 跨服队伍栏 ==================== -->
    <aside class="left-dock">
      <!-- 任务追踪 -->
      <div class="dock-card legend-panel">
        <div class="dock-title">📜 玛法主线</div>
        <div v-if="activeQuests.length === 0" class="dock-empty">主线任务已全部达成！</div>
        <div v-for="q in activeQuests" :key="q.questId ?? 0" class="quest-item">
          <div class="quest-head">
            <span>{{ getQuestConfig(q.questId ?? 0)?.name ?? `任务#${q.questId}` }}</span>
            <span class="quest-prog">
              {{ q.progress }}/{{ getQuestConfig(q.questId ?? 0)?.targetCount ?? 1 }}
            </span>
          </div>
          <div class="quest-desc">{{ getQuestConfig(q.questId ?? 0)?.desc }}</div>
          <button
            v-if="q.state === 1"
            class="legend-btn btn-claim"
            @click="store.requestQuestClaim(q.questId ?? 0)"
          >
            🎁 领取奖励
          </button>
        </div>
      </div>

      <!-- 跨服队伍快捷面板 -->
      <div class="dock-card legend-panel">
        <div class="dock-title">
          <span>🚩 跨服小队</span>
          <button class="dock-link" @click="store.openModal('team')">大厅</button>
        </div>
        <template v-if="store.team">
          <div class="team-mini-name">{{ store.team.teamName }}</div>
          <div v-for="m in store.team.members ?? []" :key="idStr(m.roleId)" class="team-mini-row">
            <span class="team-mini-member">
              <em v-if="idStr(m.roleId) === idStr(store.team.leaderRoleId)">👑</em>
              [{{ m.sectorId }}服] {{ m.nickname }}
              <small v-if="(m.lineId ?? 0) > 0" class="team-line-tag">{{ m.lineId }}线</small>
            </span>
            <button
              v-if="store.isTeamLeader && idStr(m.roleId) !== idStr(player?.roleId)"
              class="mini-op-btn"
              title="转让队长"
              @click="store.requestTeamTransferLeader(idStr(m.roleId))"
            >
              换队长
            </button>
          </div>
          <div class="team-mini-ops">
            <button
              v-if="followableLeader"
              class="legend-btn btn-claim"
              @click="store.requestSwitchLine(0, true)"
            >
              🌐 跟队长去{{ followableLeader.lineId }}线
            </button>
            <button
              v-if="store.isTeamLeader"
              class="legend-btn btn-claim"
              @click="store.requestCopyMatchStart(2)"
            >
              ⚔️ 队匹魔龙副本
            </button>
            <button class="mini-leave-btn" @click="store.requestTeamLeave()">离队</button>
          </div>
        </template>
        <div v-else class="dock-empty">
          尚未入队，<a class="dock-link" @click="store.openModal('team')">点击建队/跨服入队</a>
        </div>
      </div>

      <!-- 跨服组队邀请弹窗卡片 -->
      <div v-if="store.pendingInvite" class="dock-card invite-card legend-panel">
        <div class="dock-title">📩 收到跨服组队邀请</div>
        <div class="invite-desc">
          <strong>[{{ store.pendingInvite.inviterSectorId }}服] {{ store.pendingInvite.inviterName }}</strong>
          邀请你加入【{{ store.pendingInvite.teamName }}】
        </div>
        <div class="invite-ops">
          <button
            class="legend-btn btn-claim"
            @click="store.requestRespondInvite(idStr(store.pendingInvite.teamId), true)"
          >
            同意入队
          </button>
          <button
            class="mini-leave-btn"
            @click="store.requestRespondInvite(idStr(store.pendingInvite.teamId), false)"
          >
            婉拒
          </button>
        </div>
      </div>
    </aside>

    <!-- ==================== 右上角传送捷径 & 选中目标 ==================== -->
    <aside class="right-dock">
      <div class="dock-card legend-panel">
        <div class="dock-title">🌀 玛法传送门</div>
        <div class="portal-list">
          <button
            v-for="d in doors"
            :key="d.id"
            class="portal-btn"
            @click="onDoorClick(d.id, d.mapId2)"
          >
            <span>{{ d.name }}</span>
            <small>→ {{ getMapConfig(d.mapId2)?.name }}</small>
          </button>
        </div>
      </div>

      <div v-if="target" class="dock-card legend-panel">
        <div class="dock-title">🎯 锁定目标</div>
        <div class="target-name">
          <span v-if="target.type === 1" class="sector-mini">[{{ target.sectorId }}服]</span>
          {{ target.name }} <small>Lv.{{ target.level }}</small>
        </div>
        <div class="target-hp-bar">
          <div
            class="target-hp-fill"
            :style="{ width: Math.round((target.hp / Math.max(1, target.hpMax)) * 100) + '%' }"
          />
        </div>
        <div class="target-hp-txt">HP {{ target.hp }} / {{ target.hpMax }}</div>
        <button
          v-if="target.type === 1 && target.entityId !== store.meEntityId"
          class="legend-btn btn-claim"
          style="margin-top: 6px; width: 100%"
          @click="store.requestInspectPlayer(target.entityId)"
        >
          查看 / 邀请组队
        </button>
      </div>

      <!-- 跨服匹配中浮条 -->
      <div v-if="store.copyMatchingDoorId > 0" class="dock-card match-card legend-panel">
        <div class="dock-title">⏳ 跨服魔龙巢穴匹配中...</div>
        <div class="quest-desc">满 2 人即刻开启，超时 6 秒自动发车</div>
        <button class="mini-leave-btn" style="margin-top: 6px; width: 100%" @click="store.requestCopyMatchCancel()">
          取消匹配
        </button>
      </div>
    </aside>

    <!-- ==================== 左下角多频道聊天 ==================== -->
    <section class="chat-dock legend-panel">
      <div class="chat-tabs">
        <button
          :class="{ active: store.chatChannel === proto.ChatChannel.ChatWorld }"
          @click="store.chatChannel = proto.ChatChannel.ChatWorld"
        >
          世界
        </button>
        <button
          :class="{ active: store.chatChannel === proto.ChatChannel.ChatMap }"
          @click="store.chatChannel = proto.ChatChannel.ChatMap"
        >
          当前地图
        </button>
        <button
          :class="{ active: store.chatChannel === proto.ChatChannel.ChatTeam }"
          @click="store.chatChannel = proto.ChatChannel.ChatTeam"
        >
          跨服队伍
        </button>
      </div>
      <div class="chat-body">
        <div v-for="(msg, idx) in filteredChats.slice(-24)" :key="idx" class="chat-line">
          <span class="chat-ch" :class="'ch-' + msg.channel">
            {{
              msg.channel === proto.ChatChannel.ChatTeam
                ? '[队]'
                : msg.channel === proto.ChatChannel.ChatMap
                  ? '[图]'
                  : '[世]'
            }}
          </span>
          <span class="chat-sender">[{{ msg.senderSectorId }}服]{{ msg.senderName }}:</span>
          <span class="chat-txt">{{ msg.content }}</span>
        </div>
      </div>
      <div class="chat-input-row">
        <input
          v-model="chatInput"
          class="legend-input chat-input"
          placeholder="回车发送聊天（支持跨服队聊）..."
          maxlength="80"
          @keyup.enter="sendChat"
        />
        <button class="legend-btn btn-send" @click="sendChat">发送</button>
      </div>
    </section>

    <!-- ==================== 底部中央经典传奇双球 + 技能栏 ==================== -->
    <footer v-if="player" class="bottom-hud">
      <!-- 红血球 -->
      <div class="orb hp-orb" title="生命值">
        <div class="orb-liquid hp-liquid" :style="{ height: hpPct + '%' }" />
        <div class="orb-label">
          <strong>{{ player.hp }}</strong>
          <span>/{{ player.hpMax }}</span>
        </div>
      </div>

      <!-- 中央技能与药水控制盘 -->
      <div class="center-console legend-panel">
        <div class="console-meta">
          <span>
            <strong>{{ player.nickname }}</strong>
            <em
              v-if="player.equippedTitleId && getTitleConfig(player.equippedTitleId)"
              :style="{ color: getTitleConfig(player.equippedTitleId)!.color }"
            >
              【{{ getTitleConfig(player.equippedTitleId)!.name }}】
            </em>
          </span>
          <span>Lv.{{ player.level }} {{ getHeroConfig(player.heroId ?? 1)?.name }}</span>
          <span class="gold-text">⚔️ 战力 {{ player.power }}</span>
          <span class="gold-text">💰 {{ player.gold }}</span>
        </div>

        <!-- 自身引导进度条 -->
        <div v-if="store.channelState" class="channel-bar-wrap">
          <div class="channel-bar-fill" :style="{ width: channelProgressPct + '%' }" />
          <span class="channel-bar-txt">
            ✨ 引导中：{{ getSkillConfig(store.channelState.skillId)?.name ?? '引导技能' }}
          </span>
          <button type="button" class="channel-cancel-btn" @click="store.requestInterruptSkill()">取消(Esc)</button>
        </div>

        <!-- 自身实时 Buff 栏 -->
        <div v-if="meVisibleBuffs.length > 0" class="self-buff-strip">
          <div
            v-for="b in meVisibleBuffs"
            :key="b.buffInstanceId"
            class="self-buff-pill"
            :style="{ borderColor: b.cfg?.icon || '#f5c451' }"
            :title="`${b.cfg?.name ?? 'Buff#' + b.buffConfigId}：${b.cfg?.desc ?? ''}`"
          >
            <span class="buff-dot" :style="{ background: b.cfg?.icon || '#f5c451' }" />
            <span>{{ b.cfg?.name ?? `#${b.buffConfigId}` }}</span>
            <strong v-if="b.layer > 1">x{{ b.layer }}</strong>
            <small v-if="b.remSec > 0">{{ b.remSec }}s</small>
          </div>
        </div>

        <div class="skill-bar">
          <!-- 单页 6 槽快捷技能栏（快捷键 1~6） -->
          <button
            v-for="slot in equippedSkillSlots"
            :key="slot.slotIdx"
            class="skill-btn"
            :class="{ 'combo-active': slot.comboActive }"
            :disabled="!slot.cfg"
            :title="slot.cfg ? `${slot.cfg.name}：${slot.cfg.desc}` : '空技能槽'"
            @click="castSkill(slot.skillId)"
          >
            <img v-if="slot.cfg" :src="skillIconUrl(slot.displaySkillId)" alt="skill" />
            <span class="hotkey">{{ slot.hotkey }}</span>
            <span v-if="slot.hasCharges" class="charge-badge">{{ slot.chargesLeft }}</span>
            <span v-if="slot.comboActive" class="combo-badge">{{ slot.comboRemainSec }}s</span>
            <span
              v-else-if="slot.cfg && !slot.hasCharges && skillCooldownRemain(slot.skillId) > 0"
              class="cd-mask"
            >
              {{ skillCooldownRemain(slot.skillId) }}s
            </span>
          </button>

          <div class="divider-v" />

          <!-- Q 红药 / W 蓝药 -->
          <button class="skill-btn potion-btn" title="快捷红药 (Q)" @click="store.requestUsePotion(true)">
            <img
              v-if="(player.hpSlot?.itemId ?? 0) > 0"
              :src="itemIconUrl(player.hpSlot!.itemId!)"
              alt="hp"
            />
            <span v-else class="empty-pot">红</span>
            <span class="hotkey">Q</span>
            <span v-if="(player.hpSlot?.num ?? 0) > 0" class="pot-num">{{ player.hpSlot!.num }}</span>
          </button>
          <button class="skill-btn potion-btn" title="快捷蓝药 (W)" @click="store.requestUsePotion(false)">
            <img
              v-if="(player.mpSlot?.itemId ?? 0) > 0"
              :src="itemIconUrl(player.mpSlot!.itemId!)"
              alt="mp"
            />
            <span v-else class="empty-pot">蓝</span>
            <span class="hotkey">W</span>
            <span v-if="(player.mpSlot?.num ?? 0) > 0" class="pot-num">{{ player.mpSlot!.num }}</span>
          </button>

          <!-- 自动挂机按钮 -->
          <button
            class="auto-btn"
            :class="{ active: store.autoBattle }"
            @click="store.autoBattle = !store.autoBattle"
          >
            {{ store.autoBattle ? '⏹ 停止挂机' : '⚔️ 自动挂机' }}
          </button>
        </div>

        <!-- 经验条 -->
        <div class="exp-bar-track">
          <div class="exp-bar-fill" :style="{ width: expPct + '%' }" />
          <span class="exp-bar-txt">EXP {{ expPct }}%</span>
        </div>
      </div>

      <!-- 蓝魔球 -->
      <div class="orb mp-orb" title="魔法值">
        <div class="orb-liquid mp-liquid" :style="{ height: mpPct + '%' }" />
        <div class="orb-label">
          <strong>{{ player.mp }}</strong>
          <span>/{{ player.mpMax }}</span>
        </div>
      </div>
    </footer>

    <!-- ==================== 战败复活弹窗 ==================== -->
    <div v-if="store.deadInfo" class="dead-overlay">
      <div class="dead-card legend-panel">
        <h2 class="gold-title">💀 英雄力竭倒下</h2>
        <p class="dead-killer">
          你被 <strong>{{ store.deadInfo.killerName || '强敌' }}</strong> 击败！
        </p>
        <p v-if="(store.deadInfo.droppedItemId ?? 0) > 0" class="dead-drop-warn">
          ⚠️ 你的传世神兵【{{ getItemConfig(store.deadInfo.droppedItemId!)?.name }}】已爆落于地面！
        </p>
        <div class="dead-actions">
          <button
            class="legend-btn"
            :disabled="respawnRemainSec > 0"
            @click="store.requestRespawn(false)"
          >
            {{ respawnRemainSec > 0 ? `比奇安全区免费复活 (${respawnRemainSec}s)` : '比奇安全区免费复活' }}
          </button>
          <button
            class="legend-btn legend-btn-crimson"
            @click="store.requestRespawn(true)"
          >
            💰 {{ store.deadInfo.inPlaceGold || 50 }} 金币原地满血复活
          </button>
        </div>
      </div>
    </div>

    <!-- ==================== 所有业务弹窗 ==================== -->
    <ModalsPanel />
  </div>
</template>

<style scoped>
.world-shell {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
}

/* Top HUD */
.top-hud {
  position: fixed;
  top: 10px;
  left: 12px;
  right: 12px;
  z-index: 120;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  pointer-events: none;
}

.top-left,
.top-right,
.marquee-bar {
  pointer-events: auto;
}

.top-left {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px 12px;
  font-size: 13px;
}

.sector-chip {
  padding: 2px 8px;
  border-radius: 4px;
  background: linear-gradient(180deg, #9a6d22, #63400f);
  color: #fff6dc;
  font-weight: 700;
  font-size: 12px;
}

.map-title {
  color: #ffe5a3;
}

.line-chip-btn {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 2px 9px;
  border-radius: 4px;
  border: 1px solid rgba(245, 196, 81, 0.72);
  background: linear-gradient(180deg, rgba(124, 79, 19, 0.85), rgba(62, 38, 9, 0.92));
  color: #ffe9ad;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
  transition: all 0.14s ease;
}

.line-chip-btn:hover,
.line-chip-btn.active {
  border-color: #fde68a;
  box-shadow: 0 0 10px rgba(245, 196, 81, 0.45);
  color: #fff;
}

.line-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 6px #22c55e;
}

.line-popover {
  position: fixed;
  top: 52px;
  left: 12px;
  width: 380px;
  max-width: calc(100vw - 24px);
  padding: 12px 14px;
  z-index: 260;
  pointer-events: auto;
  box-shadow: 0 14px 36px rgba(0, 0, 0, 0.72);
}

.line-pop-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
  padding-bottom: 10px;
  margin-bottom: 10px;
  border-bottom: 1px solid rgba(200, 150, 62, 0.3);
}

.line-pop-sub {
  font-size: 11px;
  color: var(--text-sub);
  margin-top: 2px;
}

.line-pop-tools {
  display: flex;
  align-items: center;
  gap: 6px;
}

.line-follow-btn {
  width: 100%;
  margin-bottom: 10px;
  font-size: 12px;
}

.line-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  max-height: 280px;
  overflow-y: auto;
}

.line-card {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 9px 10px;
  border-radius: 6px;
  border: 1px solid rgba(180, 134, 58, 0.38);
  background: rgba(24, 18, 28, 0.92);
  color: #f3e6cc;
  text-align: left;
  cursor: pointer;
  transition: all 0.14s ease;
}

.line-card:hover:not(.disabled) {
  border-color: #f5c451;
  background: rgba(58, 40, 18, 0.82);
}

.line-card.current {
  border-color: #f5c451;
  background: linear-gradient(180deg, rgba(102, 68, 18, 0.55), rgba(36, 24, 12, 0.95));
  cursor: default;
}

.line-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
}

.line-current-tag {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 4px;
  background: #f5c451;
  color: #1f1404;
  font-weight: 800;
}

.line-load-pill {
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 4px;
  font-weight: 700;
}

.line-load-pill.light {
  background: rgba(34, 197, 94, 0.22);
  border: 1px solid rgba(34, 197, 94, 0.65);
  color: #86efac;
}

.line-load-pill.heavy {
  background: rgba(245, 158, 11, 0.24);
  border: 1px solid rgba(245, 158, 11, 0.72);
  color: #fcd34d;
}

.line-load-pill.full {
  background: rgba(239, 68, 68, 0.25);
  border: 1px solid rgba(239, 68, 68, 0.75);
  color: #fca5a5;
}

.line-card-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 11px;
  color: var(--text-sub);
}

.line-boss-tag {
  font-size: 10px;
  font-weight: 700;
}

.line-boss-tag.alive {
  color: #fbbf24;
}

.line-boss-tag.dead {
  color: #94a3b8;
}

.line-pop-foot {
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px solid rgba(200, 150, 62, 0.24);
  font-size: 11px;
  color: var(--text-sub);
}

.line-cd-tip {
  color: #fca5a5;
  font-weight: 600;
}

.team-mini-member {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
}

.team-line-tag {
  font-size: 10px;
  padding: 0 5px;
  border-radius: 3px;
  background: rgba(245, 196, 81, 0.18);
  border: 1px solid rgba(245, 196, 81, 0.45);
  color: #fde68a;
}

.cross-chip {
  font-size: 11px;
  padding: 2px 6px;
  border-radius: 4px;
  background: rgba(168, 85, 247, 0.28);
  border: 1px solid #c084fc;
  color: #e9d5ff;
}

.safe-chip {
  font-size: 11px;
  padding: 2px 6px;
  border-radius: 4px;
  background: rgba(16, 185, 129, 0.24);
  border: 1px solid #34d399;
  color: #a7f3d0;
}

.coord-chip {
  font-size: 11px;
  color: var(--text-sub);
}

.marquee-bar {
  flex: 1;
  max-width: 420px;
  padding: 6px 12px;
  font-size: 12px;
  color: #fde68a;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.top-right {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  justify-content: flex-end;
}

.menu-btn {
  position: relative;
  padding: 6px 10px;
  border-radius: 6px;
  border: 1px solid rgba(200, 150, 62, 0.48);
  background: rgba(17, 13, 21, 0.9);
  color: #efe2c6;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.menu-btn:hover {
  border-color: #f5c451;
  color: #fff;
}

.menu-btn-gold {
  background: linear-gradient(180deg, #7c4f13, #4a2d08);
  border-color: #f5c451;
  color: #ffe7a3;
}

.menu-btn-exit {
  border-color: rgba(248, 113, 113, 0.5);
  color: #fecaca;
}

/* Boss HUD */
.boss-hud {
  position: fixed;
  top: 58px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 115;
  width: 440px;
  max-width: 90vw;
  display: flex;
  gap: 10px;
  padding: 8px 12px;
  align-items: center;
}

.boss-avatar {
  width: 48px;
  height: 48px;
  border-radius: 8px;
  border: 1px solid #ef4444;
  object-fit: cover;
}

.boss-body {
  flex: 1;
}

.boss-head {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  margin-bottom: 4px;
}

.boss-hp-txt {
  color: #fca5a5;
}

.boss-dead-txt {
  color: #9ca3af;
}

.boss-bar-track {
  height: 9px;
  border-radius: 5px;
  background: rgba(0, 0, 0, 0.7);
  overflow: hidden;
  border: 1px solid rgba(248, 113, 113, 0.5);
}

.boss-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #dc2626, #f97316);
  transition: width 0.2s;
}

.boss-rank-strip {
  margin-top: 4px;
  display: flex;
  gap: 8px;
  font-size: 11px;
  color: #fde68a;
  overflow: hidden;
}

/* Side Docks */
.left-dock {
  position: fixed;
  top: 64px;
  left: 12px;
  z-index: 110;
  width: 248px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.right-dock {
  position: fixed;
  top: 64px;
  right: 12px;
  z-index: 110;
  width: 224px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.dock-card {
  padding: 10px 12px;
}

.dock-title {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  font-weight: 800;
  color: #f5c451;
  margin-bottom: 8px;
  padding-bottom: 5px;
  border-bottom: 1px solid rgba(200, 150, 62, 0.28);
}

.dock-link {
  background: none;
  border: none;
  color: #60a5fa;
  font-size: 11px;
  cursor: pointer;
  text-decoration: underline;
}

.dock-empty {
  font-size: 12px;
  color: var(--text-sub);
}

.quest-item {
  padding: 6px 0;
  border-bottom: 1px dashed rgba(200, 150, 62, 0.18);
}

.quest-item:last-child {
  border-bottom: none;
}

.quest-head {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  font-weight: 700;
}

.quest-prog {
  color: #86efac;
}

.quest-desc {
  font-size: 11px;
  color: var(--text-sub);
  margin-top: 2px;
}

.btn-claim {
  margin-top: 5px;
  padding: 4px 10px;
  font-size: 11px;
}

.team-mini-name {
  font-size: 12px;
  font-weight: 700;
  color: #ffe39b;
  margin-bottom: 5px;
}

.team-mini-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  padding: 3px 0;
}

.mini-op-btn {
  padding: 2px 6px;
  font-size: 10px;
  border-radius: 4px;
  border: 1px solid #f5c451;
  background: rgba(120, 74, 14, 0.7);
  color: #fff6dc;
  cursor: pointer;
}

.team-mini-ops,
.invite-ops {
  display: flex;
  gap: 6px;
  margin-top: 6px;
}

.mini-leave-btn {
  padding: 4px 10px;
  font-size: 11px;
  border-radius: 5px;
  border: 1px solid rgba(248, 113, 113, 0.5);
  background: rgba(88, 16, 16, 0.75);
  color: #fecaca;
  cursor: pointer;
}

.invite-card {
  border-color: #f5c451;
}

.invite-desc {
  font-size: 12px;
  line-height: 1.5;
}

.portal-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.portal-btn {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 6px 9px;
  border-radius: 6px;
  border: 1px solid rgba(200, 150, 62, 0.35);
  background: rgba(15, 11, 19, 0.86);
  color: #f3e4c7;
  font-size: 12px;
  cursor: pointer;
}

.portal-btn:hover {
  border-color: #f5c451;
  background: rgba(65, 42, 12, 0.45);
}

.portal-btn small {
  color: #93c5fd;
  font-size: 11px;
}

.target-name {
  font-size: 13px;
  font-weight: 700;
  margin-bottom: 5px;
}

.sector-mini {
  color: #93c5fd;
  margin-right: 4px;
}

.target-hp-bar {
  height: 8px;
  border-radius: 4px;
  background: rgba(0, 0, 0, 0.75);
  overflow: hidden;
  border: 1px solid rgba(248, 113, 113, 0.5);
}

.target-hp-fill {
  height: 100%;
  background: linear-gradient(90deg, #dc2626, #ef4444);
}

.target-hp-txt {
  font-size: 11px;
  color: var(--text-sub);
  margin-top: 3px;
}

/* Chat */
.chat-dock {
  position: fixed;
  left: 12px;
  bottom: 12px;
  z-index: 115;
  width: 330px;
  padding: 8px;
}

.chat-tabs {
  display: flex;
  gap: 4px;
  margin-bottom: 6px;
}

.chat-tabs button {
  padding: 3px 10px;
  border-radius: 4px;
  border: 1px solid rgba(200, 150, 62, 0.35);
  background: rgba(14, 10, 17, 0.85);
  color: var(--text-sub);
  font-size: 11px;
  cursor: pointer;
}

.chat-tabs button.active {
  background: #7c4f13;
  border-color: #f5c451;
  color: #fff;
  font-weight: 700;
}

.chat-body {
  height: 118px;
  overflow-y: auto;
  font-size: 12px;
  line-height: 1.45;
  padding: 4px;
  background: rgba(8, 6, 10, 0.72);
  border-radius: 6px;
  margin-bottom: 6px;
}

.chat-line {
  word-break: break-all;
}

.chat-ch {
  font-weight: 700;
  margin-right: 3px;
}
.chat-ch.ch-1 {
  color: #fbbf24;
}
.chat-ch.ch-2 {
  color: #60a5fa;
}
.chat-ch.ch-3 {
  color: #4ade80;
}

.chat-sender {
  color: #f5d08a;
  margin-right: 4px;
}

.chat-input-row {
  display: flex;
  gap: 6px;
}

.chat-input {
  flex: 1;
  padding: 5px 8px;
  font-size: 12px;
}

.btn-send {
  padding: 5px 12px;
  font-size: 12px;
}

/* Bottom Classic Mir HUD */
.bottom-hud {
  position: fixed;
  left: 50%;
  bottom: 10px;
  transform: translateX(-50%);
  z-index: 120;
  display: flex;
  align-items: flex-end;
  gap: 10px;
}

.orb {
  position: relative;
  width: 78px;
  height: 78px;
  border-radius: 50%;
  border: 2px solid #d4a64e;
  background: radial-gradient(circle at 30% 30%, #2b1e28, #09060a);
  overflow: hidden;
  box-shadow: 0 0 18px rgba(0, 0, 0, 0.85), inset 0 0 14px rgba(0, 0, 0, 0.85);
}

.orb-liquid {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  transition: height 0.25s ease;
}

.hp-liquid {
  background: linear-gradient(180deg, #f87171 0%, #b91c1c 55%, #7f1d1d 100%);
  box-shadow: 0 0 14px rgba(239, 68, 68, 0.7);
}

.mp-liquid {
  background: linear-gradient(180deg, #60a5fa 0%, #1d4ed8 55%, #1e3a8a 100%);
  box-shadow: 0 0 14px rgba(59, 130, 246, 0.7);
}

.orb-label {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  text-shadow: 0 1px 4px #000;
}

.orb-label strong {
  font-size: 14px;
}

.center-console {
  padding: 8px 12px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.console-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  font-size: 12px;
}

.gold-text {
  color: #f5c451;
}

.skill-bar {
  display: flex;
  align-items: center;
  gap: 7px;
}

.skill-btn {
  position: relative;
  width: 48px;
  height: 48px;
  border-radius: 7px;
  border: 1px solid #d4a64e;
  background: rgba(12, 9, 15, 0.92);
  cursor: pointer;
  overflow: hidden;
  padding: 0;
}

.skill-btn:hover:not(:disabled) {
  box-shadow: 0 0 12px rgba(245, 196, 81, 0.6);
}

.skill-btn img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.hotkey {
  position: absolute;
  top: 2px;
  left: 4px;
  font-size: 10px;
  font-weight: 800;
  color: #ffe69b;
  text-shadow: 0 1px 3px #000;
}

.cd-mask {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.72);
  color: #fff;
  font-size: 12px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.divider-v {
  width: 1px;
  height: 36px;
  background: rgba(200, 150, 62, 0.35);
}

.empty-pot {
  font-size: 12px;
  color: var(--text-sub);
}

.pot-num {
  position: absolute;
  right: 3px;
  bottom: 1px;
  font-size: 10px;
  font-weight: 700;
  color: #fff;
  text-shadow: 0 1px 2px #000;
}

.auto-btn {
  height: 48px;
  padding: 0 12px;
  border-radius: 7px;
  border: 1px solid rgba(200, 150, 62, 0.55);
  background: rgba(25, 19, 28, 0.92);
  color: #f3e4c7;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}

.auto-btn.active {
  background: linear-gradient(180deg, #b91c1c, #7f1d1d);
  border-color: #fca5a5;
  color: #fff;
  box-shadow: 0 0 12px rgba(239, 68, 68, 0.55);
}

.exp-bar-track {
  position: relative;
  height: 12px;
  border-radius: 6px;
  background: rgba(9, 7, 11, 0.9);
  border: 1px solid rgba(200, 150, 62, 0.4);
  overflow: hidden;
}

.exp-bar-fill {
  height: 100%;
  background: linear-gradient(90deg, #9333ea, #f59e0b);
}

.exp-bar-txt {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: 700;
  text-shadow: 0 1px 2px #000;
}

/* Death overlay */
.dead-overlay {
  position: fixed;
  inset: 0;
  z-index: 600;
  background: rgba(25, 4, 4, 0.72);
  display: flex;
  align-items: center;
  justify-content: center;
}

.dead-card {
  width: 440px;
  padding: 24px;
  text-align: center;
}

.dead-killer {
  margin: 12px 0;
  font-size: 14px;
}

.dead-drop-warn {
  margin-bottom: 14px;
  padding: 8px;
  border-radius: 6px;
  background: rgba(153, 27, 27, 0.45);
  border: 1px solid #f87171;
  color: #fecaca;
  font-size: 13px;
  font-weight: 700;
}

.dead-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.transfer-overlay {
  position: fixed;
  inset: 0;
  z-index: 90;
  background: rgba(8, 10, 18, 0.72);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
}

.transfer-card {
  padding: 24px 36px;
  text-align: center;
  border: 1px solid rgba(251, 191, 36, 0.65);
}

.transfer-title {
  font-size: 18px;
  font-weight: 700;
  color: #fde68a;
  margin-bottom: 8px;
}

.transfer-sub {
  font-size: 13px;
  color: #cbd5e1;
}

.channel-bar-wrap {
  position: relative;
  height: 22px;
  margin-bottom: 6px;
  border-radius: 5px;
  overflow: hidden;
  background: rgba(15, 23, 42, 0.85);
  border: 1px solid rgba(250, 204, 21, 0.65);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 8px;
}

.channel-bar-fill {
  position: absolute;
  inset: 0 auto 0 0;
  background: linear-gradient(90deg, rgba(250, 204, 21, 0.45), rgba(56, 189, 248, 0.65));
  transition: width 0.1s linear;
}

.channel-bar-txt {
  position: relative;
  z-index: 1;
  font-size: 11px;
  font-weight: 700;
  color: #fef08a;
}

.channel-cancel-btn {
  position: relative;
  z-index: 1;
  border: none;
  border-radius: 3px;
  background: rgba(220, 38, 38, 0.78);
  color: #fff;
  font-size: 10px;
  padding: 1px 6px;
  cursor: pointer;
}

.self-buff-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-bottom: 6px;
}

.self-buff-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 6px;
  border-radius: 10px;
  background: rgba(15, 12, 22, 0.88);
  border: 1px solid rgba(245, 196, 81, 0.5);
  font-size: 11px;
  color: #f8fafc;
}

.buff-dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

.skill-btn.combo-active {
  border-color: #facc15 !important;
  box-shadow: 0 0 12px rgba(250, 204, 21, 0.85);
}

.charge-badge {
  position: absolute;
  right: 2px;
  bottom: 2px;
  min-width: 15px;
  height: 15px;
  padding: 0 3px;
  border-radius: 4px;
  background: rgba(14, 165, 233, 0.92);
  color: #fff;
  font-size: 10px;
  font-weight: 800;
  line-height: 15px;
  text-align: center;
}

.combo-badge {
  position: absolute;
  left: 2px;
  right: 2px;
  bottom: 2px;
  border-radius: 3px;
  background: rgba(234, 179, 8, 0.9);
  color: #111827;
  font-size: 10px;
  font-weight: 800;
  text-align: center;
}
</style>
