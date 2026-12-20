<template>
  <main class="game-scene login-scene">
    <div class="login-card">
      <div class="brand-badge">Java 21 虚拟线程 Actor 分布式游戏服</div>
      <h1>SimpleJavaActor 五子棋</h1>
      <p class="subtitle">15×15 经典无禁手对弈 · 加密 WebSocket · 跨服自动重连 · 72 小时棋谱回放</p>

      <form class="login-form" @submit.prevent="onSubmit">
        <label class="field">
          <span>玩家账号 / 昵称</span>
          <input
            v-model="loginName"
            type="text"
            maxlength="32"
            placeholder="请输入任意调试账号名，如 alice"
            :disabled="store.connecting"
            autofocus
          />
        </label>

        <label class="field">
          <span>Portal 入口地址（留空默认走 Vite 代理 /game）</span>
          <input
            v-model="portalUrl"
            type="text"
            placeholder="http://127.0.0.1:20000"
            :disabled="store.connecting"
          />
        </label>

        <button class="btn primary submit-btn" type="submit" :disabled="store.connecting || !loginName.trim()">
          {{ store.connecting ? '正在握手并登录...' : '进入 1 服大厅' }}
        </button>
      </form>
    </div>
  </main>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { useGameStore } from '../stores/gameStore'

const store = useGameStore()
const loginName = ref(store.loginName || 'alice')
const portalUrl = ref(store.portalUrl || '')

function onSubmit() {
  store.login(loginName.value, portalUrl.value)
}
</script>

<style scoped>
.login-scene {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
}
.login-card {
  width: min(460px, 94vw);
  background: linear-gradient(145deg, rgba(25, 48, 54, 0.94), rgba(14, 29, 34, 0.96));
  border: 1px solid rgba(202, 170, 108, 0.65);
  border-radius: 16px;
  padding: 30px 28px;
  box-shadow: 0 28px 80px rgba(0, 0, 0, 0.55);
}
.brand-badge {
  display: inline-block;
  font-size: 12px;
  color: #f4d898;
  background: rgba(202, 170, 108, 0.14);
  border: 1px solid rgba(202, 170, 108, 0.35);
  border-radius: 999px;
  padding: 4px 12px;
  margin-bottom: 12px;
}
h1 {
  margin: 0 0 8px;
  font-size: 28px;
  font-family: var(--display);
  color: #f6e0aa;
}
.subtitle {
  margin: 0 0 24px;
  font-size: 13px;
  color: #9bb4b8;
  line-height: 1.5;
}
.login-form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-size: 13px;
  color: #cbd5e1;
}
.field input {
  background: #0d1d22;
  border: 1px solid #355159;
  color: #f8fafc;
  padding: 10px 12px;
  border-radius: 8px;
  font-size: 14px;
}
.field input:focus {
  outline: none;
  border-color: #d9b672;
}
.submit-btn {
  padding: 12px;
  font-size: 15px;
  margin-top: 4px;
}
</style>
