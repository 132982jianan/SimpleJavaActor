<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useMmoStore } from '../stores/mmoStore'

const store = useMmoStore()
const accountInput = ref(store.loginName || 'shacheng1')
const refreshing = ref(false)

const onlineCount = computed(() => store.servers.filter((s) => s.online).length)

async function refreshList() {
  refreshing.value = true
  await store.loadServers()
  refreshing.value = false
}

function submitLogin() {
  store.connectAndLogin(accountInput.value, store.selectedSectorId)
}

onMounted(() => {
  if (store.servers.length === 0) {
    refreshList()
  }
})
</script>

<template>
  <div class="login-root">
    <div class="login-bg"></div>
    <div class="login-vignette"></div>

    <div class="login-shell">
      <!-- 顶部传奇龙纹徽章与大标题 -->
      <header class="login-hero">
        <div class="emblem-ring">
          <img src="/assets/legend/emblem.jpg" alt="沙城龙纹" class="emblem-img" />
        </div>
        <div class="hero-copy">
          <h1 class="gold-title main-title">沙城霸业 · 传奇 Actor</h1>
          <p class="sub-title">
            Java 25 虚拟线程 Actor · 5服一服一进程 · 地图分线 · 跨服组队与沙巴克秘境
          </p>
        </div>
      </header>

      <!-- 核心暗金选服登录面板 -->
      <section class="legend-panel login-card">
        <div class="card-header">
          <div class="header-left">
            <span class="section-label">选择玛法区服（1服 ~ 5服）</span>
            <span class="cluster-pill" :class="{ ok: store.crossReady }">
              {{ store.crossReady ? '跨服中心与秘境：已就绪' : '跨服中心：待启动' }}
            </span>
            <span class="cluster-pill">在线区服：{{ onlineCount }} / {{ store.servers.length || 5 }}</span>
          </div>
          <button class="legend-btn legend-btn-ghost refresh-btn" :disabled="refreshing" @click="refreshList">
            {{ refreshing ? '刷新中...' : '刷新区服' }}
          </button>
        </div>

        <!-- 5服 1x5 经典传奇区服列表 -->
        <div class="server-grid">
          <button
            v-for="srv in store.servers"
            :key="srv.sectorId"
            type="button"
            class="server-tile"
            :class="{
              selected: store.selectedSectorId === srv.sectorId,
              offline: !srv.online,
            }"
            @click="store.selectedSectorId = srv.sectorId"
          >
            <span class="status-dot" :class="srv.online ? 'green' : 'gray'"></span>
            <div class="srv-info">
              <div class="srv-name">{{ srv.sectorName }}</div>
              <div class="srv-meta">
                {{ srv.online ? `流畅 · :${srv.port}` : '维护中' }}
              </div>
            </div>
            <span v-if="store.selectedSectorId === srv.sectorId" class="selected-tag">已选</span>
          </button>
        </div>

        <div v-if="store.servers.length === 0" class="empty-hint">
          未检测到 Portal 区服列表，请确认 Portal 与 Game1~Game5 容器已启动后点击「刷新区服」。
        </div>

        <!-- 账号输入与进入游戏 -->
        <form class="login-form" @submit.prevent="submitLogin">
          <div class="input-group">
            <label for="acc-input">通行证账号</label>
            <input
              id="acc-input"
              v-model="accountInput"
              class="legend-input"
              placeholder="输入任意账号名（如 shacheng1）"
              maxlength="24"
              autocomplete="username"
            />
          </div>
          <button type="submit" class="legend-btn enter-btn" :disabled="store.connecting">
            {{ store.connecting ? '正在加密握手...' : `踏入 ${store.selectedSectorId}服` }}
          </button>
        </form>

        <div v-if="store.errorBanner" class="error-box">
          {{ store.errorBanner }}
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.login-root {
  position: relative;
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: auto;
  padding: 20px;
}

.login-bg {
  position: fixed;
  inset: 0;
  background: url('/assets/legend/login_bg.jpg') center center / cover no-repeat;
  filter: brightness(0.76) contrast(1.08);
  transform: scale(1.02);
}

.login-vignette {
  position: fixed;
  inset: 0;
  background: radial-gradient(circle at center, rgba(12, 8, 12, 0.32) 0%, rgba(6, 4, 8, 0.88) 82%);
}

.login-shell {
  position: relative;
  z-index: 2;
  width: 100%;
  max-width: 880px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.login-hero {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 18px;
}

.emblem-ring {
  width: 82px;
  height: 82px;
  border-radius: 50%;
  padding: 3px;
  background: linear-gradient(135deg, #ffe28a, #9a651a, #f5c451);
  box-shadow: 0 0 28px rgba(245, 196, 81, 0.45);
  flex-shrink: 0;
}

.emblem-img {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  object-fit: cover;
}

.main-title {
  font-size: 38px;
  font-weight: 900;
  letter-spacing: 3px;
}

.sub-title {
  color: #dec9a4;
  font-size: 13px;
  margin-top: 4px;
  text-shadow: 0 2px 8px #000;
}

.login-card {
  padding: 24px 26px;
  backdrop-filter: blur(8px);
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.header-left {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.section-label {
  font-size: 16px;
  font-weight: 700;
  color: var(--gold-bright);
}

.cluster-pill {
  font-size: 12px;
  padding: 3px 10px;
  border-radius: 999px;
  background: rgba(30, 24, 34, 0.9);
  border: 1px solid rgba(200, 150, 62, 0.35);
  color: var(--text-sub);
}

.cluster-pill.ok {
  border-color: rgba(16, 185, 129, 0.6);
  color: #6ee7b7;
}

.refresh-btn {
  padding: 6px 12px;
  font-size: 12px;
}

.server-grid {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 10px;
  margin-bottom: 20px;
}

@media (max-width: 720px) {
  .server-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

.server-tile {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 12px;
  border-radius: 8px;
  background: rgba(24, 18, 28, 0.9);
  border: 1px solid rgba(180, 134, 58, 0.32);
  color: var(--text-main);
  cursor: pointer;
  text-align: left;
  transition: all 0.14s ease;
}

.server-tile:hover {
  border-color: rgba(245, 196, 81, 0.72);
  background: rgba(42, 31, 44, 0.92);
}

.server-tile.selected {
  border-color: var(--gold-bright);
  background: linear-gradient(180deg, rgba(94, 62, 18, 0.55) 0%, rgba(36, 23, 12, 0.92) 100%);
  box-shadow: 0 0 16px rgba(245, 196, 81, 0.32);
}

.server-tile.offline {
  opacity: 0.55;
}

.status-dot {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  flex-shrink: 0;
}

.status-dot.green {
  background: #22c55e;
  box-shadow: 0 0 8px #22c55e;
}

.status-dot.gray {
  background: #64748b;
}

.srv-name {
  font-size: 15px;
  font-weight: 700;
  color: #fff3d2;
}

.srv-meta {
  font-size: 11px;
  color: var(--text-sub);
  margin-top: 2px;
}

.selected-tag {
  position: absolute;
  top: 5px;
  right: 6px;
  font-size: 10px;
  padding: 1px 6px;
  border-radius: 4px;
  background: var(--gold-bright);
  color: #1c1205;
  font-weight: 800;
}

.empty-hint {
  text-align: center;
  color: #fca5a5;
  font-size: 13px;
  margin-bottom: 16px;
}

.login-form {
  display: flex;
  align-items: flex-end;
  gap: 14px;
  border-top: 1px solid rgba(200, 150, 62, 0.25);
  padding-top: 18px;
}

.input-group {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.input-group label {
  font-size: 12px;
  color: var(--gold-bright);
  font-weight: 600;
}

.enter-btn {
  min-width: 190px;
  height: 41px;
  font-size: 15px;
}

.error-box {
  margin-top: 14px;
  padding: 10px 14px;
  border-radius: 6px;
  background: rgba(127, 29, 29, 0.45);
  border: 1px solid rgba(248, 113, 113, 0.55);
  color: #fecaca;
  font-size: 13px;
}
</style>
