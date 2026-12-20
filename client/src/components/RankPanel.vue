<template>
  <div class="rank-panel">
    <div class="rank-tabs">
      <button
        class="btn"
        :class="{ primary: store.rankType === proto.RankType.RankScore }"
        @click="store.fetchRankList(proto.RankType.RankScore)"
      >
        积分排行榜
      </button>
      <button
        class="btn"
        :class="{ primary: store.rankType === proto.RankType.RankBeans }"
        @click="store.fetchRankList(proto.RankType.RankBeans)"
      >
        豆子排行榜
      </button>
    </div>

    <div class="my-standing">
      我的当前排名：
      <strong>{{ store.myRank > 0 ? `第 ${store.myRank} 名` : '暂未上榜' }}</strong>
      · {{ store.rankType === proto.RankType.RankBeans ? '豆子' : '积分' }}：
      <strong>{{ store.myRankScore }}</strong>
    </div>

    <table>
      <thead>
        <tr>
          <th>名次</th>
          <th>玩家昵称</th>
          <th>玩家 ID</th>
          <th>{{ store.rankType === proto.RankType.RankBeans ? '豆子' : '积分' }}</th>
        </tr>
      </thead>
      <tbody>
        <tr
          v-for="entry in store.rankEntries"
          :key="entry.playerId"
          :class="{ mine: entry.playerId === store.myPlayerId }"
        >
          <td>#{{ entry.rank }}</td>
          <td>{{ entry.nickname }}</td>
          <td>{{ entry.playerId }}</td>
          <td><strong>{{ toNum(entry.score) }}</strong></td>
        </tr>
        <tr v-if="store.rankEntries.length === 0">
          <td colspan="4" class="empty">暂无排行数据</td>
        </tr>
      </tbody>
    </table>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { proto } from '../proto/game_proto'
import { useGameStore } from '../stores/gameStore'

const store = useGameStore()

onMounted(() => {
  store.fetchRankList(store.rankType)
})

function toNum(v: number | { toNumber(): number } | null | undefined): number {
  if (v === null || v === undefined) {
    return 0
  }
  return typeof v === 'number' ? v : v.toNumber()
}
</script>

<style scoped>
.rank-panel {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.rank-tabs {
  display: flex;
  gap: 10px;
}
.my-standing {
  background: #0e2025;
  border: 1px solid #355159;
  border-radius: 8px;
  padding: 10px 14px;
  font-size: 13px;
  color: #cbd5e1;
}
.my-standing strong {
  color: #f4d898;
}
table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}
th,
td {
  text-align: left;
  padding: 10px 8px;
  border-bottom: 1px solid #284249;
}
th {
  color: #94a3b8;
}
tr.mine {
  background: rgba(202, 170, 108, 0.14);
}
.empty {
  text-align: center;
  color: #64748b;
  padding: 20px;
}
</style>
