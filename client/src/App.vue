<script setup lang="ts">
import { onMounted } from 'vue'
import { useMmoStore } from './stores/mmoStore'
import LoginView from './components/LoginView.vue'
import RoleSelectView from './components/RoleSelectView.vue'
import WorldView from './components/WorldView.vue'

const store = useMmoStore()

onMounted(() => {
  store.loadServers()
})
</script>

<template>
  <LoginView v-if="store.stage === 'login'" />
  <RoleSelectView v-else-if="store.stage === 'roleSelect'" />
  <WorldView v-else />

  <div class="toast-stack">
    <div v-for="t in store.toasts" :key="t.id" class="toast-pill" :class="t.kind">
      {{ t.text }}
    </div>
  </div>
</template>
