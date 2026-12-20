<template>
  <div class="chat-box">
    <div class="chat-head">
      <span>房间聊天</span>
      <button class="btn small" type="button" @click="store.fetchRoomChatHistory()">刷新</button>
    </div>
    <div ref="listRef" class="chat-list">
      <div v-if="store.roomChats.length === 0" class="chat-empty">暂无聊天消息，发一句问候对手吧</div>
      <div
        v-for="msg in store.roomChats"
        :key="msg.msgUid || `${msg.senderId}-${msg.timestamp}`"
        class="chat-item"
        :class="{ mine: msg.senderId === store.myPlayerId }"
      >
        <div class="chat-meta">
          <strong>{{ msg.senderName }}</strong>
          <span>{{ formatTime(msg.timestamp) }}</span>
        </div>
        <div class="chat-content">{{ msg.content }}</div>
      </div>
    </div>
    <form class="chat-input-row" @submit.prevent="onSend">
      <input
        v-model="draft"
        type="text"
        :maxlength="maxLen"
        placeholder="输入房间聊天内容..."
      />
      <button class="btn primary" type="submit" :disabled="!draft.trim()">发送</button>
    </form>
  </div>
</template>

<script setup lang="ts">
import { nextTick, onMounted, ref, watch } from 'vue'
import { globalConfig } from '../config/globalConfig'
import { useGameStore } from '../stores/gameStore'

const store = useGameStore()
const draft = ref('')
const listRef = ref<HTMLElement>()
const maxLen = globalConfig.chatMaxContentLen

onMounted(() => {
  store.clearChatUnread()
  scrollToBottom()
})

watch(
  () => store.roomChats.length,
  () => {
    store.clearChatUnread()
    scrollToBottom()
  },
)

function scrollToBottom() {
  nextTick(() => {
    if (listRef.value) {
      listRef.value.scrollTop = listRef.value.scrollHeight
    }
  })
}

function onSend() {
  if (!draft.value.trim()) {
    return
  }
  store.sendRoomChat(draft.value)
  draft.value = ''
}

function formatTime(v: number | { toNumber(): number } | null | undefined): string {
  const ms = typeof v === 'number' ? v : v ? v.toNumber() : 0
  if (!ms) {
    return ''
  }
  const d = new Date(ms)
  const pad = (n: number) => String(n).padStart(2, '0')
  return `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}
</script>

<style scoped>
.chat-box {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 360px;
  gap: 10px;
}
.chat-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: 600;
  color: #f4d898;
}
.small {
  padding: 4px 10px;
  font-size: 12px;
}
.chat-list {
  flex: 1;
  overflow-y: auto;
  background: #0d1c21;
  border: 1px solid #2b444b;
  border-radius: 10px;
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.chat-empty {
  color: #64748b;
  text-align: center;
  font-size: 13px;
  margin-top: 24px;
}
.chat-item {
  background: #162c33;
  border-radius: 8px;
  padding: 8px 10px;
  font-size: 13px;
}
.chat-item.mine {
  background: #1c3d3f;
  border: 1px solid rgba(110, 231, 183, 0.25);
}
.chat-meta {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: #94a3b8;
  margin-bottom: 4px;
}
.chat-content {
  word-break: break-word;
  color: #f1f5f9;
}
.chat-input-row {
  display: flex;
  gap: 8px;
}
.chat-input-row input {
  flex: 1;
  background: #0d1c21;
  border: 1px solid #355159;
  color: #f8fafc;
  padding: 8px 10px;
  border-radius: 8px;
  font-size: 13px;
}
</style>
