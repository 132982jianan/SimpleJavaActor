<template>
  <dialog ref="dialog" class="game-dialog" :class="{ compact }" :aria-label="title" @cancel.prevent="emit('close')" @click="backdrop">
    <div class="dialog-shell">
      <header>
        <h2>{{ title }}</h2>
        <button class="cross" type="button" aria-label="关闭" @click="emit('close')">×</button>
      </header>
      <div class="dialog-content"><slot /></div>
      <div v-if="store.toastMessage" role="status" class="dialog-notice" :class="{ error: store.toastIsError }">
        {{ store.toastMessage }}
      </div>
    </div>
  </dialog>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import { useGameStore } from '../stores/gameStore'

defineProps<{ title: string; compact?: boolean }>()
const emit = defineEmits<{ close: [] }>()
const store = useGameStore()
const dialog = ref<HTMLDialogElement>()

onMounted(() => dialog.value?.showModal())
onUnmounted(() => {
  if (dialog.value?.open) {
    dialog.value.close()
  }
})

function backdrop(event: MouseEvent) {
  if (event.target === dialog.value) {
    emit('close')
  }
}
</script>

<style scoped>
.game-dialog {
  padding: 0;
  background: transparent;
  border: 0;
  color: #f6f0e3;
  width: min(860px, 94vw);
  max-width: 96vw;
  max-height: 90dvh;
  overflow: auto;
  box-shadow: 0 24px 100px rgba(1, 11, 16, 0.72);
}
.game-dialog.compact {
  width: min(440px, 94vw);
}
.game-dialog::backdrop {
  background: rgba(5, 18, 24, 0.65);
  backdrop-filter: blur(4px);
}
.dialog-shell {
  background: linear-gradient(125deg, #1d3238, #14252d 55%, #162b32);
  border: 1px solid #988258;
  border-radius: 12px;
  padding: 6px;
}
header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 16px;
  border-bottom: 1px solid rgba(182, 155, 101, 0.35);
}
h2 {
  font: 600 20px/1.2 var(--display);
  color: #f4d99e;
  margin: 0;
  letter-spacing: 0.08em;
}
.cross {
  border: 1px solid rgba(168, 142, 89, 0.45);
  border-radius: 6px;
  background: #0e2228;
  color: #e9d4aa;
  width: 34px;
  height: 34px;
  font-size: 22px;
  cursor: pointer;
}
.dialog-content {
  padding: clamp(12px, 2.2vw, 22px);
}
.dialog-notice {
  position: sticky;
  bottom: 6px;
  margin: 0 auto 6px;
  width: fit-content;
  background: #19544a;
  padding: 6px 14px;
  border-radius: 20px;
  font-size: 13px;
}
.error {
  background: #79382f;
}
</style>
