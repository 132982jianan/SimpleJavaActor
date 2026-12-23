<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useMmoStore } from '../stores/mmoStore'
import {
  getAllHeroes,
  getHeroConfig,
  getSkillConfig,
  heroPortraitUrl,
  heroTintFilter,
  skillCategoryLabel,
  skillIconUrl,
} from '../config/legendConfig'

const store = useMmoStore()
const heroes = getAllHeroes()
const selectedHeroId = ref(1)
const nicknameInput = ref('')
const selectedRoleId = ref(
  store.roles.length > 0 ? String(store.lastRoleId !== '0' ? store.lastRoleId : store.roles[0].roleId) : '',
)

watch(
  () => store.randomNameSuggestion,
  (val) => {
    if (val && !nicknameInput.value.trim()) {
      nicknameInput.value = val
    }
  },
)

watch(
  () => store.roles,
  (list) => {
    if (list.length > 0 && !list.some((r) => String(r.roleId) === selectedRoleId.value)) {
      selectedRoleId.value = String(list[0].roleId)
    }
  },
  { deep: true },
)

const activeHero = computed(() => getHeroConfig(selectedHeroId.value) ?? heroes[0])

const activeSkills = computed(() => {
  const h = activeHero.value
  if (!h) return []
  return h.skills.map((sid) => getSkillConfig(sid)).filter(Boolean)
})

function rollName() {
  nicknameInput.value = ''
  store.requestRandomName(selectedHeroId.value)
}

function createRole() {
  const name = nicknameInput.value.trim()
  if (name.length < 2) {
    store.pushToast('角色昵称至少 2 个字符', 'warn')
    return
  }
  store.requestCreateRole(selectedHeroId.value, name)
  nicknameInput.value = ''
}

function enterGame() {
  if (!selectedRoleId.value) {
    store.pushToast('请先创建一个角色或选中已有角色', 'warn')
    return
  }
  store.requestEnterWithRole(selectedRoleId.value)
}
</script>

<template>
  <div class="role-root">
    <div class="role-bg"></div>
    <div class="role-overlay"></div>

    <div class="role-container">
      <!-- 顶部栏 -->
      <header class="role-header">
        <div>
          <span class="sector-badge">{{ store.currentSectorName }}</span>
          <span class="gold-title header-title">玛法英灵殿 · 选择角色</span>
        </div>
        <div class="header-actions">
          <span class="acc-text">通行证：{{ store.loginName }}</span>
          <button class="legend-btn legend-btn-ghost" @click="store.logoutToLogin()">切换区服</button>
        </div>
      </header>

      <div class="role-grid">
        <!-- 左侧：本服已有角色（最多 3 个） -->
        <aside class="legend-panel role-list-panel">
          <h2 class="panel-heading">本服角色槽位（{{ store.roles.length }} / 3）</h2>
          <div v-if="store.roles.length === 0" class="empty-roles">
            您在【{{ store.currentSectorName }}】尚未创建角色，请在右侧选择六大职业创建新英雄（出生即全学本职业 6 技能）！
          </div>
          <div class="role-slots">
            <div
              v-for="r in store.roles"
              :key="String(r.roleId)"
              class="role-card"
              :class="{ active: selectedRoleId === String(r.roleId) }"
              @click="selectedRoleId = String(r.roleId)"
            >
              <img
                :src="heroPortraitUrl(r.heroId ?? 1)"
                :style="{ filter: heroTintFilter(r.heroId ?? 1) }"
                class="role-thumb"
                alt="avatar"
              />
              <div class="role-meta">
                <div class="role-nick">{{ r.nickname }}</div>
                <div class="role-sub">
                  {{ getHeroConfig(r.heroId ?? 1)?.name ?? '勇士' }} · Lv.{{ r.level }} · 战力 {{ r.power }}
                </div>
              </div>
              <button
                class="del-btn"
                title="删除角色"
                @click.stop="store.requestDeleteRole(String(r.roleId))"
              >
                ✕
              </button>
            </div>
          </div>

          <button
            class="legend-btn enter-world-btn"
            :disabled="!selectedRoleId"
            @click="enterGame"
          >
            ⚔️ 进入玛法大陆
          </button>
        </aside>

        <!-- 右侧：战法道三职业展示与创角台 -->
        <main class="legend-panel create-panel">
          <div class="class-tabs">
            <button
              v-for="h in heroes"
              :key="h.id"
              class="class-tab"
              :class="{ active: selectedHeroId === h.id }"
              @click="selectedHeroId = h.id"
            >
              <span class="tab-name">{{ h.name }}</span>
              <span class="tab-title">{{ h.title }}</span>
            </button>
          </div>

          <div v-if="activeHero" class="hero-showcase">
            <div class="portrait-frame">
              <img
                :src="heroPortraitUrl(activeHero.id)"
                :style="{ filter: heroTintFilter(activeHero.id) }"
                :alt="activeHero.name"
                class="portrait-img"
              />
              <div class="portrait-caption">
                <div class="gold-title cap-name">{{ activeHero.name }} · {{ activeHero.title }}</div>
              </div>
            </div>

            <div class="hero-details">
              <p class="hero-desc">{{ activeHero.des }}</p>
              <div class="skill-preview-title">职业六大绝学（出生即全学，自动装入 6 槽快捷栏）</div>
              <div class="skill-preview-list">
                <div v-for="sk in activeSkills" :key="sk!.id" class="skill-chip">
                  <img :src="skillIconUrl(sk!.id)" class="sk-icon" alt="skill" />
                  <div>
                    <div class="sk-name">
                      {{ sk!.name }}
                      <span class="sk-cat">[{{ skillCategoryLabel(sk!.category) }}]</span>
                    </div>
                    <div class="sk-desc">{{ sk!.desc }}</div>
                  </div>
                </div>
              </div>

              <div class="create-bar">
                <input
                  v-model="nicknameInput"
                  class="legend-input nick-input"
                  placeholder="输入 2~12 字传奇昵称"
                  maxlength="12"
                />
                <button class="legend-btn legend-btn-ghost" type="button" @click="rollName">
                  🎲 随机昵称
                </button>
                <button
                  class="legend-btn"
                  type="button"
                  :disabled="store.roles.length >= 3"
                  @click="createRole"
                >
                  创建{{ activeHero.name }}
                </button>
              </div>
            </div>
          </div>
        </main>
      </div>
    </div>
  </div>
</template>

<style scoped>
.role-root {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: auto;
  padding: 20px;
}

.role-bg {
  position: fixed;
  inset: 0;
  background: url('/assets/legend/login_bg.jpg') center center / cover no-repeat;
  filter: brightness(0.45) blur(2px);
}

.role-overlay {
  position: fixed;
  inset: 0;
  background: radial-gradient(circle at center, rgba(16, 12, 20, 0.55) 0%, rgba(7, 5, 10, 0.94) 85%);
}

.role-container {
  position: relative;
  z-index: 2;
  max-width: 1120px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.role-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
}

.sector-badge {
  display: inline-block;
  padding: 4px 12px;
  margin-right: 12px;
  border-radius: 6px;
  background: linear-gradient(180deg, #b45309, #78350f);
  border: 1px solid var(--gold-bright);
  font-weight: 800;
  font-size: 14px;
  color: #fff6dc;
}

.header-title {
  font-size: 26px;
  font-weight: 900;
  letter-spacing: 2px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.acc-text {
  color: var(--text-sub);
  font-size: 13px;
}

.role-grid {
  display: grid;
  grid-template-columns: 330px 1fr;
  gap: 18px;
}

@media (max-width: 900px) {
  .role-grid {
    grid-template-columns: 1fr;
  }
}

.role-list-panel,
.create-panel {
  padding: 20px;
}

.panel-heading {
  font-size: 15px;
  color: var(--gold-bright);
  margin-bottom: 14px;
}

.empty-roles {
  padding: 22px 14px;
  border-radius: 8px;
  background: rgba(10, 8, 12, 0.6);
  border: 1px dashed rgba(200, 150, 62, 0.35);
  color: var(--text-sub);
  font-size: 13px;
  line-height: 1.6;
  margin-bottom: 16px;
}

.role-slots {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-bottom: 18px;
}

.role-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px;
  border-radius: 8px;
  background: rgba(24, 18, 28, 0.88);
  border: 1px solid rgba(200, 150, 62, 0.3);
  cursor: pointer;
  transition: all 0.14s ease;
}

.role-card.active {
  border-color: var(--gold-bright);
  background: linear-gradient(90deg, rgba(102, 66, 17, 0.48), rgba(24, 17, 26, 0.92));
  box-shadow: 0 0 16px rgba(245, 196, 81, 0.28);
}

.role-thumb {
  width: 52px;
  height: 52px;
  border-radius: 8px;
  object-fit: cover;
  border: 1px solid rgba(245, 196, 81, 0.55);
}

.role-meta {
  flex: 1;
}

.role-nick {
  font-size: 15px;
  font-weight: 700;
  color: #fff4d8;
}

.role-sub {
  font-size: 12px;
  color: var(--text-sub);
  margin-top: 3px;
}

.del-btn {
  background: transparent;
  border: 1px solid rgba(248, 113, 113, 0.35);
  color: #fca5a5;
  width: 26px;
  height: 26px;
  border-radius: 6px;
  cursor: pointer;
}

.del-btn:hover {
  background: rgba(185, 28, 28, 0.45);
}

.enter-world-btn {
  width: 100%;
  height: 46px;
  font-size: 16px;
}

.class-tabs {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-bottom: 18px;
}

.class-tab {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 10px;
  border-radius: 8px;
  background: rgba(18, 14, 22, 0.85);
  border: 1px solid rgba(200, 150, 62, 0.3);
  color: var(--text-main);
  cursor: pointer;
}

.class-tab.active {
  border-color: var(--gold-bright);
  background: linear-gradient(180deg, rgba(114, 73, 18, 0.6), rgba(34, 20, 9, 0.92));
}

.tab-name {
  font-size: 17px;
  font-weight: 800;
  color: #ffe399;
}

.tab-title {
  font-size: 11px;
  color: var(--text-sub);
  margin-top: 2px;
}

.hero-showcase {
  display: grid;
  grid-template-columns: 260px 1fr;
  gap: 20px;
}

@media (max-width: 720px) {
  .hero-showcase {
    grid-template-columns: 1fr;
  }
}

.portrait-frame {
  position: relative;
  border-radius: 10px;
  overflow: hidden;
  border: 2px solid rgba(245, 196, 81, 0.65);
  box-shadow: 0 0 28px rgba(245, 196, 81, 0.25);
  aspect-ratio: 1 / 1;
}

.portrait-img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.portrait-caption {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 10px 12px;
  background: linear-gradient(180deg, transparent, rgba(8, 6, 10, 0.92));
}

.cap-name {
  font-size: 16px;
  font-weight: 800;
}

.hero-details {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.hero-desc {
  color: #e6d8be;
  font-size: 13px;
  line-height: 1.65;
}

.skill-preview-title {
  font-size: 13px;
  font-weight: 700;
  color: var(--gold-bright);
}

.skill-preview-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;
}

.skill-chip {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px;
  border-radius: 6px;
  background: rgba(14, 11, 18, 0.82);
  border: 1px solid rgba(200, 150, 62, 0.25);
}

.sk-icon {
  width: 34px;
  height: 34px;
  border-radius: 6px;
  border: 1px solid rgba(245, 196, 81, 0.5);
}

.sk-name {
  font-size: 13px;
  font-weight: 700;
  color: #ffe8a3;
}

.sk-desc {
  font-size: 11px;
  color: var(--text-sub);
  margin-top: 2px;
}

.create-bar {
  margin-top: auto;
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.nick-input {
  flex: 1;
  min-width: 160px;
}
</style>
