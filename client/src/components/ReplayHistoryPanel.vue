<template>
  <div class="replay-panel">
    <div v-if="replay.error" class="err-banner">{{ replay.error }}</div>

    <!-- 棋谱回放视图 -->
    <div v-if="replay.selectedGame" class="player-view">
      <div class="replay-head">
        <button class="btn" @click="backToList">← 返回 72 小时列表</button>
        <div class="replay-meta">
          棋谱 #{{ replay.selectedGame.replayId }} · 共 {{ totalActions }} 个动作 · 当前第 {{ stepIndex }}/{{ totalActions }} 步
        </div>
      </div>

      <div v-if="replay.loading" class="loading-tip">正在加载完整棋谱动作...</div>
      <div v-else class="replay-body">
        <div class="board-col">
          <GomokuBoard
            :board-size="replay.selectedGame.boardSize || 15"
            :cells="displayCells"
            :last-move="currentLastMove"
            :interactive="false"
          />
        </div>
        <div class="ctrl-col">
          <div class="seats">
            <div v-for="seat in replay.selectedGame.players || []" :key="seat.playerId" class="seat-row">
              <span>{{ seat.color === 1 ? '⚫ 黑方' : '⚪ 白方' }}</span>
              <strong>{{ seat.nickname }}</strong>
            </div>
          </div>
          <div class="action-note">{{ currentActionText }}</div>
          <div class="play-btns">
            <button class="btn" @click="stepIndex = 0" :disabled="stepIndex <= 0">开局</button>
            <button class="btn" @click="stepIndex = Math.max(0, stepIndex - 1)" :disabled="stepIndex <= 0">上一步</button>
            <button class="btn primary" @click="toggleAutoPlay" :disabled="totalActions === 0">
              {{ autoPlaying ? '暂停' : '自动播放' }}
            </button>
            <button class="btn" @click="stepIndex = Math.min(totalActions, stepIndex + 1)" :disabled="stepIndex >= totalActions">下一步</button>
            <button class="btn" @click="stepIndex = totalActions" :disabled="stepIndex >= totalActions">终局</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 72 小时历史列表 -->
    <div v-else class="list-view">
      <div class="list-bar">
        <span>仅保留最近 72 逻辑小时内的本人对局棋谱</span>
        <button class="btn" @click="replay.list()" :disabled="replay.loading">刷新</button>
      </div>
      <div v-if="replay.loading" class="loading-tip">正在拉取棋谱列表...</div>
      <div v-else-if="replay.games.length === 0" class="empty-tip">暂无 72 小时内的五子棋历史棋谱</div>
      <div v-else class="game-list">
        <div v-for="g in replay.games" :key="g.replayId" class="game-row">
          <div>
            <div class="row-title">
              <strong>棋谱 #{{ g.replayId }}</strong>
              <span>· {{ g.moveCount }} 手 · {{ resultText(g.winner ?? 0, g.reason ?? 0) }}</span>
            </div>
            <div class="row-sub">
              {{ (g.players || []).map((p) => `${p.color === 1 ? '黑' : '白'}:${p.nickname}`).join(' vs ') }}
              · 结束于 {{ formatTime(g.endedAt) }}
            </div>
          </div>
          <button class="btn primary" @click="openReplay(g)">查看回放</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { proto } from '../proto/game_proto'
import type { ProtoView } from '../net/protoView'
import { useGameStore } from '../stores/gameStore'
import GomokuBoard from './gomoku/GomokuBoard.vue'

const store = useGameStore()
const replay = store.replay

const stepIndex = ref(0)
const autoPlaying = ref(false)
let playTimer: number | null = null

const actions = computed(() => replay.playResponse?.actions ?? [])
const totalActions = computed(() => actions.value.length)

const displayCells = computed(() => {
  const size = replay.selectedGame?.boardSize || 15
  const grid = new Array<number>(size * size).fill(0)
  const list = actions.value
  const limit = Math.min(stepIndex.value, list.length)
  for (let i = 0; i < limit; i++) {
    const act = list[i]
    if (act.kind === proto.GomokuReplayActionKind.GomokuReplayMove) {
      grid[(act.y ?? 0) * size + (act.x ?? 0)] = act.color ?? 0
    }
  }
  return grid
})

const currentLastMove = computed(() => {
  const list = actions.value
  const limit = Math.min(stepIndex.value, list.length)
  for (let i = limit - 1; i >= 0; i--) {
    const act = list[i]
    if (act.kind === proto.GomokuReplayActionKind.GomokuReplayMove) {
      return { x: act.x, y: act.y }
    }
  }
  return null
})

const currentActionText = computed(() => {
  if (stepIndex.value <= 0 || actions.value.length === 0) {
    return '开局空棋盘'
  }
  const act = actions.value[Math.min(stepIndex.value, actions.value.length) - 1]
  const side = act.color === 1 ? '黑方' : '白方'
  switch (act.kind) {
    case proto.GomokuReplayActionKind.GomokuReplayMove:
      return `${side} 落子 (${act.x}, ${act.y})`
    case proto.GomokuReplayActionKind.GomokuReplayResign:
      return `${side} 主动认输`
    case proto.GomokuReplayActionKind.GomokuReplayOfferDraw:
      return `${side} 发起求和`
    case proto.GomokuReplayActionKind.GomokuReplayRejectDraw:
      return `${side} 拒绝求和`
    case proto.GomokuReplayActionKind.GomokuReplayAcceptDraw:
      return `${side} 同意和棋`
    default:
      return '对局动作'
  }
})

watch(
  () => replay.playResponse,
  () => {
    stopAutoPlay()
    stepIndex.value = actions.value.length
  },
)

onMounted(() => {
  replay.list()
})

onUnmounted(() => {
  stopAutoPlay()
  replay.close()
})

function openReplay(game: ProtoView<proto.IGomokuReplaySummary>) {
  stopAutoPlay()
  stepIndex.value = 0
  replay.openGame(game)
}

function backToList() {
  stopAutoPlay()
  replay.list()
}

function toggleAutoPlay() {
  if (autoPlaying.value) {
    stopAutoPlay()
    return
  }
  if (stepIndex.value >= totalActions.value) {
    stepIndex.value = 0
  }
  autoPlaying.value = true
  playTimer = window.setInterval(() => {
    if (stepIndex.value < totalActions.value) {
      stepIndex.value += 1
    } else {
      stopAutoPlay()
    }
  }, 600)
}

function stopAutoPlay() {
  autoPlaying.value = false
  if (playTimer !== null) {
    clearInterval(playTimer)
    playTimer = null
  }
}

function resultText(winner: number, reason: number): string {
  const side = winner === 1 ? '黑胜' : winner === 2 ? '白胜' : '和棋'
  if (reason === proto.GomokuGameOverReason.GomokuGameOverFiveInRow) return `${side}（五子连珠）`
  if (reason === proto.GomokuGameOverReason.GomokuGameOverResign) return `${side}（认输）`
  if (reason === proto.GomokuGameOverReason.GomokuGameOverDrawAgree) return '协议和棋'
  if (reason === proto.GomokuGameOverReason.GomokuGameOverBoardFull) return '满子和棋'
  return side
}

function formatTime(v: number | { toNumber(): number } | null | undefined): string {
  const ms = typeof v === 'number' ? v : v ? v.toNumber() : 0
  if (!ms) return '-'
  const d = new Date(ms)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}
</script>

<style scoped>
.replay-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.err-banner {
  background: #7f1d1d;
  color: #fee2e2;
  padding: 8px 12px;
  border-radius: 8px;
  font-size: 13px;
}
.list-bar,
.replay-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  font-size: 13px;
  color: #94a3b8;
}
.loading-tip,
.empty-tip {
  text-align: center;
  color: #94a3b8;
  padding: 28px 0;
  font-size: 14px;
}
.game-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.game-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  background: #0e2025;
  border: 1px solid #2c464e;
  border-radius: 10px;
  padding: 12px 14px;
}
.row-title {
  font-size: 14px;
  margin-bottom: 4px;
}
.row-sub {
  font-size: 12px;
  color: #94a3b8;
}
.replay-body {
  display: grid;
  grid-template-columns: minmax(280px, 440px) 1fr;
  gap: 16px;
  align-items: start;
}
@media (max-width: 760px) {
  .replay-body {
    grid-template-columns: 1fr;
  }
}
.ctrl-col {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.seats {
  background: #0e2025;
  border: 1px solid #2c464e;
  border-radius: 10px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  font-size: 13px;
}
.seat-row {
  display: flex;
  justify-content: space-between;
}
.action-note {
  background: #142c33;
  border-radius: 8px;
  padding: 10px 12px;
  font-size: 13px;
  color: #f4d898;
}
.play-btns {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}
</style>
