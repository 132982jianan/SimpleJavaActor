<template>
  <main class="game-scene lobby-scene">
    <div class="lobby-page">
      <header class="lobby-header">
        <div class="player-summary">
          <div class="avatar">{{ initials }}</div>
          <div>
            <h2>{{ store.myPlayer?.nickname || store.loginName }}</h2>
            <div class="meta">
              ID: {{ store.myPlayerId }} · {{ globalConfig.defaultSectorName }} · 逻辑时间 {{ logicalTimeText }}
            </div>
          </div>
        </div>
        <div class="asset-pills">
          <span class="pill">积分 <strong>{{ store.myPlayer?.score ?? 0 }}</strong></span>
          <span class="pill">豆子 <strong>{{ beansCount }}</strong></span>
          <span class="pill">
            战绩
            <strong>
              {{ store.myPlayer?.gomokuStats?.wins ?? 0 }}胜 /
              {{ store.myPlayer?.gomokuStats?.losses ?? 0 }}负 /
              {{ store.myPlayer?.gomokuStats?.draws ?? 0 }}和
            </strong>
          </span>
          <button class="btn danger" @click="store.logout()">退出</button>
        </div>
      </header>

      <section class="hero-card">
        <div>
          <h3>经典五子棋 1v1 匹配对弈</h3>
          <p>
            15×15 无禁手棋盘 · 入场费 {{ globalConfig.matchEntryFee }} 豆 · 胜 {{ formatSigned(globalConfig.scoreWinDelta) }} 积分 · 负 {{ formatSigned(globalConfig.scoreLoseDelta) }} 积分
          </p>
        </div>
        <div class="hero-actions">
          <button v-if="!store.isMatching" class="btn primary big-btn" @click="store.startMatch()">
            开始快速匹配（-{{ globalConfig.matchEntryFee }} 豆）
          </button>
          <div v-else class="matching-box">
            <span>正在匹配对手（排队 {{ store.matchQueueSize }} 人）...</span>
            <button class="btn warn" @click="store.cancelMatch()">取消匹配并退豆</button>
          </div>
        </div>
      </section>

      <div class="lobby-grid">
        <section class="panel-card">
          <div class="panel-head">
            <h3>全服排行榜</h3>
          </div>
          <RankPanel />
        </section>

        <section class="panel-card side-card">
          <div class="panel-head">
            <h3>72 小时棋谱回放</h3>
          </div>
          <p class="side-desc">
            每局终局自动归档至 MongoDB，支持 72 逻辑小时内随时回看每一步落子、求和与认输记录。
          </p>
          <button class="btn primary" @click="showReplay = true">打开我的历史棋谱</button>
        </section>
      </div>

      <GameDialog v-if="showReplay" title="72 小时五子棋棋谱回放" @close="showReplay = false">
        <ReplayHistoryPanel />
      </GameDialog>
    </div>
  </main>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { globalConfig } from '../config/globalConfig'
import { useGameStore } from '../stores/gameStore'
import GameDialog from './GameDialog.vue'
import RankPanel from './RankPanel.vue'
import ReplayHistoryPanel from './ReplayHistoryPanel.vue'

const store = useGameStore()
const showReplay = ref(false)
const clockTick = ref(Date.now())
let timer: number | undefined

const initials = computed(() => (store.myPlayer?.nickname || store.loginName || 'P').slice(0, 1).toUpperCase())
const beansCount = computed(() => {
  const v = store.myPlayer?.beans
  if (v === null || v === undefined) return 0
  return typeof v === 'number' ? v : v.toNumber()
})
const logicalTimeText = computed(() => {
  void clockTick.value
  const d = new Date(store.currentLogicalTime())
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
})

function formatSigned(v: number): string {
  return v >= 0 ? `+${v}` : `${v}`
}

onMounted(() => {
  timer = window.setInterval(() => {
    clockTick.value = Date.now()
  }, 1000)
})

onUnmounted(() => {
  if (timer !== undefined) {
    clearInterval(timer)
  }
})
</script>

<style scoped>
.lobby-page {
  max-width: 1140px;
  margin: 0 auto;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 18px;
}
.lobby-header {
  background: rgba(20, 40, 44, 0.92);
  border: 1px solid rgba(182, 155, 101, 0.5);
  border-radius: 14px;
  padding: 16px 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 14px;
}
.player-summary {
  display: flex;
  align-items: center;
  gap: 12px;
}
.avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: linear-gradient(135deg, #d7ae64, #8c6326);
  color: #111;
  font-weight: 800;
  font-size: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.player-summary h2 {
  margin: 0;
  font-size: 18px;
  color: #f4d898;
}
.meta {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 3px;
}
.asset-pills {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}
.pill {
  background: #0e2025;
  border: 1px solid #355159;
  padding: 6px 12px;
  border-radius: 999px;
  font-size: 13px;
}
.pill strong {
  color: #f4d898;
  margin-left: 4px;
}
.hero-card {
  background: linear-gradient(125deg, rgba(28, 56, 61, 0.95), rgba(16, 33, 38, 0.95));
  border: 1px solid rgba(202, 170, 108, 0.65);
  border-radius: 16px;
  padding: 24px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}
.hero-card h3 {
  margin: 0 0 8px;
  font-size: 22px;
  font-family: var(--display);
  color: #f6e0aa;
}
.hero-card p {
  margin: 0;
  font-size: 13px;
  color: #b7cdd0;
}
.big-btn {
  padding: 12px 24px;
  font-size: 15px;
}
.matching-box {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 14px;
  color: #f4d898;
}
.lobby-grid {
  display: grid;
  grid-template-columns: 1.5fr 1fr;
  gap: 18px;
}
@media (max-width: 860px) {
  .lobby-grid {
    grid-template-columns: 1fr;
  }
}
.panel-card {
  background: rgba(20, 40, 44, 0.9);
  border: 1px solid #2e4951;
  border-radius: 14px;
  padding: 18px;
}
.panel-head h3 {
  margin: 0 0 14px;
  font-size: 17px;
  color: #f4d898;
  font-family: var(--display);
}
.side-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 12px;
}
.side-desc {
  margin: 0;
  font-size: 13px;
  color: #9bb4b8;
  line-height: 1.6;
}
</style>
