<template>
  <div>
    <div v-if="store.toastMessage" class="global-toast" :class="{ error: store.toastIsError }">
      {{ store.toastMessage }}
    </div>
    <LoginView v-if="store.scene === 'login'" />
    <LobbyView v-else-if="store.scene === 'lobby'" />
    <GomokuRoomView v-else />
  </div>
</template>

<script setup lang="ts">
import { useGameStore } from './stores/gameStore'
import LoginView from './components/LoginView.vue'
import LobbyView from './components/LobbyView.vue'
import GomokuRoomView from './components/gomoku/GomokuRoomView.vue'

const store = useGameStore()
</script>

<style scoped>
.global-toast {
  position: fixed;
  top: 16px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 100;
  background: #135e4f;
  color: #f8fafc;
  padding: 9px 18px;
  border-radius: 999px;
  font-size: 13px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.45);
}
.global-toast.error {
  background: #991b1b;
}
</style>
