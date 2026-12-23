<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useMmoStore, type LiveEntity, type SpellVfx } from '../stores/mmoStore'
import {
  getBuffConfig,
  getDoorsByMap,
  getItemConfig,
  getMapConfig,
  getShopsByMap,
  getSkillConfig,
  getTitleConfig,
  globalConfig,
  heroTintFilter,
  qualityColor,
} from '../config/legendConfig'
import { proto } from '../proto/game_proto'

const store = useMmoStore()
const canvasRef = ref<HTMLCanvasElement | null>(null)

const TILE_SIZE = 32
const DOOR_CELL = 64

let grid: number[][] = []
let mapWidth = 1536
let mapHeight = 1536
let camX = 0
let camY = 0
let rafId = 0
let lastFrameTime = performance.now()
let autoBattleTimer = 0

// Sprite cache
const imageCache: Record<string, HTMLImageElement> = {}
function loadImage(src: string): HTMLImageElement {
  let img = imageCache[src]
  if (!img) {
    img = new Image()
    img.src = src
    imageCache[src] = img
  }
  return img
}

async function loadMapGrid(mapId: number) {
  const cfg = getMapConfig(mapId)
  const file = cfg?.gridFile || `map${mapId}.json`
  try {
    const resp = await fetch(`/assets/map/${file}`)
    const data = (await resp.json()) as number[][]
    grid = data
    mapHeight = data.length * TILE_SIZE
    mapWidth = (data[0]?.length ?? 48) * TILE_SIZE
  } catch {
    grid = []
    mapWidth = 1536
    mapHeight = 1536
  }
}

watch(
  () => store.mapId,
  (id) => {
    loadMapGrid(id)
  },
  { immediate: true },
)

// Client-side lightweight A* for instant click-to-move
function findClientPath(sx: number, sy: number, gx: number, gy: number): Array<{ x: number; y: number }> {
  if (!grid.length) {
    return [{ x: Math.round(gx), y: Math.round(gy) }]
  }
  const rows = grid.length
  const cols = grid[0].length
  const stx = Math.max(0, Math.min(cols - 1, Math.floor(sx / TILE_SIZE)))
  const sty = Math.max(0, Math.min(rows - 1, Math.floor(sy / TILE_SIZE)))
  const gtx = Math.max(0, Math.min(cols - 1, Math.floor(gx / TILE_SIZE)))
  const gty = Math.max(0, Math.min(rows - 1, Math.floor(gy / TILE_SIZE)))
  if (stx === gtx && sty === gty) return []
  if (grid[gty][gtx] !== 0) {
    return [{ x: Math.round(gx), y: Math.round(gy) }]
  }

  interface Node {
    x: number
    y: number
    g: number
    f: number
    p: Node | null
  }
  const open: Node[] = [{ x: stx, y: sty, g: 0, f: Math.abs(stx - gtx) + Math.abs(sty - gty), p: null }]
  const closed = new Set<number>()
  const dirs = [
    [1, 0],
    [-1, 0],
    [0, 1],
    [0, -1],
    [1, 1],
    [1, -1],
    [-1, 1],
    [-1, -1],
  ]
  let found: Node | null = null
  let steps = 0
  while (open.length && steps < 900) {
    open.sort((a, b) => a.f - b.f)
    const cur = open.shift()!
    const key = cur.y * cols + cur.x
    if (closed.has(key)) continue
    closed.add(key)
    steps++
    if (cur.x === gtx && cur.y === gty) {
      found = cur
      break
    }
    for (const [dx, dy] of dirs) {
      const nx = cur.x + dx
      const ny = cur.y + dy
      if (nx < 0 || ny < 0 || nx >= cols || ny >= rows || grid[ny][nx] !== 0) continue
      const nkey = ny * cols + nx
      if (closed.has(nkey)) continue
      const g = cur.g + (dx && dy ? 14 : 10)
      const h = (Math.abs(nx - gtx) + Math.abs(ny - gty)) * 10
      open.push({ x: nx, y: ny, g, f: g + h, p: cur })
    }
  }
  if (!found) {
    return [{ x: Math.round(gx), y: Math.round(gy) }]
  }
  const raw: Array<{ x: number; y: number }> = []
  let c: Node | null = found
  while (c && !(c.x === stx && c.y === sty)) {
    raw.push({ x: c.x * TILE_SIZE + 16, y: c.y * TILE_SIZE + 16 })
    c = c.p
  }
  raw.reverse()
  return raw
}

function handleCanvasClick(ev: MouseEvent) {
  const canvas = canvasRef.value
  const me = store.meEntity
  if (!canvas || !me || store.deadInfo) return

  const rect = canvas.getBoundingClientRect()
  const worldX = ev.clientX - rect.left + camX
  const worldY = ev.clientY - rect.top + camY

  // 1. 检查是否点击了地面掉落物
  for (const ent of Object.values(store.entities)) {
    if (ent.type === proto.MapEntityType.EntityDropItem) {
      if (Math.hypot(ent.x - worldX, ent.y - worldY) <= 34) {
        if (Math.hypot(ent.x - me.x, ent.y - me.y) <= 180) {
          store.requestPickItem(ent.entityId)
        } else {
          const path = findClientPath(me.x, me.y, ent.x, ent.y)
          store.requestMove(me.x, me.y, path)
        }
        return
      }
    }
  }

  // 2. 检查是否点击了怪物、测试木桩、召唤物或其他玩家
  for (const ent of Object.values(store.entities)) {
    if (ent.entityId === me.entityId) continue
    if (
      ent.type === proto.MapEntityType.EntityMonster ||
      ent.type === proto.MapEntityType.EntityDummy ||
      ent.type === proto.MapEntityType.EntitySummon ||
      ent.type === proto.MapEntityType.EntityPlayer
    ) {
      if (Math.hypot(ent.x - worldX, ent.y - worldY) <= 38) {
        store.selectedTargetId = ent.entityId
        if (
          ent.type === proto.MapEntityType.EntityMonster ||
          ent.type === proto.MapEntityType.EntityDummy
        ) {
          const baseSkill = store.player?.skillSlots?.[0] ?? 0
          if (baseSkill > 0) {
            store.requestUseSkill(baseSkill, ent.entityId, ent.x, ent.y)
          }
        }
        return
      }
    }
  }

  // 3. 检查是否点击了 NPC 商店
  for (const shop of getShopsByMap(store.mapId)) {
    const sx = shop.x * DOOR_CELL + 32
    const sy = shop.y * DOOR_CELL + 32
    if (Math.hypot(sx - worldX, sy - worldY) <= 46) {
      store.activeShopId = shop.id
      store.openModal('shop')
      return
    }
  }

  // 4. 检查是否点击了传送阵
  for (const door of getDoorsByMap(store.mapId)) {
    const dx = door.x * DOOR_CELL + 32
    const dy = door.y * DOOR_CELL + 32
    if (Math.hypot(dx - worldX, dy - worldY) <= 48) {
      const targetMap = getMapConfig(door.mapId2)
      if (targetMap?.isCopy === 1) {
        store.requestCopyMatchStart(door.id)
      } else {
        store.requestChangeMap(door.id)
      }
      return
    }
  }

  // 5. 普通地面寻路移动
  const path = findClientPath(me.x, me.y, worldX, worldY)
  if (path.length > 0) {
    const dx = path[0].x - me.x
    if (Math.abs(dx) > 0.5) {
      me.facing = dx < 0 ? -1 : 1
    }
    me.path = [...path]
    store.requestMove(me.x, me.y, path)
  }
}

function handleContextMenu(ev: MouseEvent) {
  ev.preventDefault()
  const canvas = canvasRef.value
  const me = store.meEntity
  if (!canvas || !me) return
  const rect = canvas.getBoundingClientRect()
  const worldX = ev.clientX - rect.left + camX
  const worldY = ev.clientY - rect.top + camY

  for (const ent of Object.values(store.entities)) {
    if (ent.entityId !== me.entityId && ent.type === proto.MapEntityType.EntityPlayer) {
      if (Math.hypot(ent.x - worldX, ent.y - worldY) <= 42) {
        store.requestInspectPlayer(ent.entityId)
        return
      }
    }
  }
}

function advanceClientEntities(dtSec: number) {
  for (const ent of Object.values(store.entities)) {
    if (!ent.path.length || ent.stunned || (ent.stateFlags & 4) !== 0 || ent.hp <= 0) continue
    const spd = ent.moveSpeed > 0 ? ent.moveSpeed : ent.type === proto.MapEntityType.EntityPlayer ? 285 : 230
    let distLeft = spd * dtSec
    while (ent.path.length && distLeft > 0) {
      const next = ent.path[0]
      const dx = next.x - ent.x
      const dy = next.y - ent.y
      if (Math.abs(dx) > 0.5) {
        ent.facing = dx < 0 ? -1 : 1
      }
      const seg = Math.hypot(dx, dy)
      if (seg <= 1 || distLeft >= seg) {
        ent.x = next.x
        ent.y = next.y
        ent.path.shift()
        distLeft -= seg
      } else {
        ent.x += (dx / seg) * distLeft
        ent.y += (dy / seg) * distLeft
        distLeft = 0
      }
    }
  }
}

function tickAutoBattle(nowMs: number) {
  if (!store.autoBattle || store.deadInfo) return
  const me = store.meEntity
  const p = store.player
  if (!me || !p || me.hp <= 0 || me.stunned) return

  // 低血自动喝红药、低蓝自动喝蓝药
  if (me.hp < me.hpMax * 0.55 && (p.hpSlot?.num ?? 0) > 0) {
    store.requestUsePotion(true)
  }
  if ((p.mp ?? 0) < (p.mpMax ?? 100) * 0.25 && (p.mpSlot?.num ?? 0) > 0) {
    store.requestUsePotion(false)
  }

  // 自动拾取附近掉落物
  for (const ent of Object.values(store.entities)) {
    if (ent.type === proto.MapEntityType.EntityDropItem) {
      if (Math.hypot(ent.x - me.x, ent.y - me.y) <= 170) {
        store.requestPickItem(ent.entityId)
        return
      }
    }
  }

  // 寻找最近存活怪物
  let nearest: LiveEntity | null = null
  let bestDist = Infinity
  for (const ent of Object.values(store.entities)) {
    if (ent.type === proto.MapEntityType.EntityMonster && ent.hp > 0) {
      const d = Math.hypot(ent.x - me.x, ent.y - me.y)
      if (d < bestDist) {
        bestDist = d
        nearest = ent
      }
    }
  }
  if (!nearest) return
  store.selectedTargetId = nearest.entityId

  // 寻找首个冷却就绪的主动技能
  const slots = (p.skillSlots ?? []).filter((s) => s > 0)
  for (const sid of slots) {
    const sk = getSkillConfig(sid)
    if (!sk || (sk.category !== 1 && sk.category !== 2)) continue
    if (sk.maxCharges <= 1 && (store.skillCdEnds[sid] ?? 0) > store.serverNowMillis) continue
    if (sk.targetFaction === 2 && me.hp > me.hpMax * 0.65) continue
    const reach = sk.castRange > 0 ? sk.castRange : 220
    if (sk.releaseType === 1 || bestDist <= Math.max(80, reach - 20)) {
      store.requestUseSkill(sid, sk.releaseType === 1 ? me.entityId : nearest.entityId, nearest.x, nearest.y)
      return
    }
  }

  if (bestDist > 160 && me.path.length === 0) {
    const path = findClientPath(me.x, me.y, nearest.x, nearest.y)
    if (path.length > 0) {
      me.path = [...path]
      store.requestMove(me.x, me.y, path)
    }
  }
}

function getThemePalette(mapId: number) {
  if (mapId === 2) {
    return { groundA: '#241b14', groundB: '#2a2018', wallTop: '#4a3726', wallEdge: '#1a120c', accent: '#d97706' }
  }
  if (mapId === 3) {
    return { groundA: '#191119', groundB: '#211621', wallTop: '#3e2236', wallEdge: '#10080f', accent: '#e11d48' }
  }
  if (mapId === 4) {
    return { groundA: '#1d1314', groundB: '#27191a', wallTop: '#52291f', wallEdge: '#120808', accent: '#f59e0b' }
  }
  return { groundA: '#181c20', groundB: '#1e242a', wallTop: '#3a342e', wallEdge: '#111013', accent: '#f5c451' }
}

function renderFrame(now: number) {
  const dtSec = Math.min(0.1, (now - lastFrameTime) / 1000)
  lastFrameTime = now

  advanceClientEntities(dtSec)
  autoBattleTimer += dtSec
  if (autoBattleTimer >= 0.75) {
    autoBattleTimer = 0
    tickAutoBattle(now)
  }

  const canvas = canvasRef.value
  if (!canvas) {
    rafId = requestAnimationFrame(renderFrame)
    return
  }
  if (canvas.width !== window.innerWidth || canvas.height !== window.innerHeight) {
    canvas.width = window.innerWidth
    canvas.height = window.innerHeight
  }
  const ctx = canvas.getContext('2d')!
  const w = canvas.width
  const h = canvas.height

  const me = store.meEntity
  if (me) {
    const targetCamX = Math.max(0, Math.min(Math.max(0, mapWidth - w), me.x - w / 2))
    const targetCamY = Math.max(0, Math.min(Math.max(0, mapHeight - h), me.y - h / 2))
    camX += (targetCamX - camX) * Math.min(1, dtSec * 10)
    camY += (targetCamY - camY) * Math.min(1, dtSec * 10)
  }

  const palette = getThemePalette(store.mapId)
  ctx.fillStyle = '#09080b'
  ctx.fillRect(0, 0, w, h)

  ctx.save()
  ctx.translate(-Math.round(camX), -Math.round(camY))

  // 1. 绘制暗黑传奇地砖与立体障碍墙
  if (grid.length > 0) {
    const startCol = Math.max(0, Math.floor(camX / TILE_SIZE))
    const endCol = Math.min(grid[0].length - 1, Math.ceil((camX + w) / TILE_SIZE))
    const startRow = Math.max(0, Math.floor(camY / TILE_SIZE))
    const endRow = Math.min(grid.length - 1, Math.ceil((camY + h) / TILE_SIZE))

    for (let r = startRow; r <= endRow; r++) {
      const row = grid[r]
      for (let c = startCol; c <= endCol; c++) {
        const px = c * TILE_SIZE
        const py = r * TILE_SIZE
        if (row[c] === 0) {
          ctx.fillStyle = (r + c) % 2 === 0 ? palette.groundA : palette.groundB
          ctx.fillRect(px, py, TILE_SIZE, TILE_SIZE)
          ctx.strokeStyle = 'rgba(255,220,150,0.035)'
          ctx.strokeRect(px, py, TILE_SIZE, TILE_SIZE)
        } else {
          ctx.fillStyle = palette.wallEdge
          ctx.fillRect(px, py, TILE_SIZE, TILE_SIZE)
          ctx.fillStyle = palette.wallTop
          ctx.fillRect(px + 1, py + 1, TILE_SIZE - 2, TILE_SIZE - 6)
          ctx.strokeStyle = 'rgba(245,196,81,0.14)'
          ctx.strokeRect(px + 1, py + 1, TILE_SIZE - 2, TILE_SIZE - 6)
        }
      }
    }
  }

  // 2. 比奇主城安全区金色结界光环
  if (store.mapId === globalConfig.safeZoneMapId) {
    const pulse = 0.78 + 0.22 * Math.sin(now / 600)
    ctx.save()
    ctx.beginPath()
    ctx.arc(globalConfig.safeZoneCenterX, globalConfig.safeZoneCenterY, globalConfig.safeZoneRadius, 0, Math.PI * 2)
    ctx.fillStyle = `rgba(245, 196, 81, ${0.055 * pulse})`
    ctx.fill()
    ctx.lineWidth = 2.5
    ctx.setLineDash([12, 8])
    ctx.strokeStyle = `rgba(245, 196, 81, ${0.58 * pulse})`
    ctx.stroke()
    ctx.setLineDash([])
    ctx.font = 'bold 14px Microsoft YaHei'
    ctx.fillStyle = 'rgba(255, 226, 138, 0.82)'
    ctx.textAlign = 'center'
    ctx.fillText('✦ 比奇安全区 · 禁止 PK ✦', globalConfig.safeZoneCenterX, globalConfig.safeZoneCenterY - globalConfig.safeZoneRadius + 24)
    ctx.restore()
  }

  // 3. 传送阵绘制
  const doorImg = loadImage('/assets/map/door.png')
  for (const door of getDoorsByMap(store.mapId)) {
    const dx = door.x * DOOR_CELL + 32
    const dy = door.y * DOOR_CELL + 32
    const spin = now / 900
    ctx.save()
    ctx.translate(dx, dy)
    const grad = ctx.createRadialGradient(0, 0, 6, 0, 0, 42)
    grad.addColorStop(0, 'rgba(245, 196, 81, 0.75)')
    grad.addColorStop(0.6, 'rgba(139, 92, 246, 0.35)')
    grad.addColorStop(1, 'rgba(139, 92, 246, 0)')
    ctx.fillStyle = grad
    ctx.beginPath()
    ctx.arc(0, 0, 42, 0, Math.PI * 2)
    ctx.fill()
    ctx.rotate(spin)
    if (doorImg.complete && doorImg.naturalWidth > 0) {
      ctx.drawImage(doorImg, -26, -26, 52, 52)
    }
    ctx.restore()

    ctx.font = 'bold 12px Microsoft YaHei'
    ctx.textAlign = 'center'
    ctx.fillStyle = '#fde68a'
    ctx.fillText(`⛩ ${door.name}`, dx, dy - 34)
  }

  // 4. NPC 商店绘制
  const shopFrame = Math.floor(now / 260) % 3
  const shopImg = loadImage(`/assets/shop/shop${shopFrame}.png`)
  for (const shop of getShopsByMap(store.mapId)) {
    const sx = shop.x * DOOR_CELL + 32
    const sy = shop.y * DOOR_CELL + 32
    if (shopImg.complete && shopImg.naturalWidth > 0) {
      ctx.drawImage(shopImg, sx - 28, sy - 34, 56, 56)
    } else {
      ctx.fillStyle = '#b45309'
      ctx.fillRect(sx - 20, sy - 20, 40, 40)
    }
    ctx.font = 'bold 12px Microsoft YaHei'
    ctx.textAlign = 'center'
    ctx.fillStyle = '#93c5fd'
    ctx.fillText(`🏪 ${shop.name}`, sx, sy - 38)
  }

  // 5. 实体绘制（按 Y 排序实现 2.5D 遮挡，含召唤物与测试木桩）
  const sorted = Object.values(store.entities).sort((a, b) => a.y - b.y)
  for (const ent of sorted) {
    if (ent.type === proto.MapEntityType.EntityDropItem) {
      drawDropItem(ctx, ent, now)
    } else if (ent.type === proto.MapEntityType.EntityMonster) {
      drawMonster(ctx, ent, now)
    } else if (ent.type === proto.MapEntityType.EntitySummon) {
      drawSummon(ctx, ent, now)
    } else if (ent.type === proto.MapEntityType.EntityDummy) {
      drawDummy(ctx, ent, now)
    } else if (ent.type === proto.MapEntityType.EntityPlayer) {
      drawPlayer(ctx, ent, now)
    }
  }

  // 6. 技能光效绘制
  store.spellVfxList = store.spellVfxList.filter((vfx) => now - vfx.createdAt < vfx.duration)
  for (const vfx of store.spellVfxList) {
    drawSpellVfx(ctx, vfx, now)
  }

  // 7. 暴击/伤害/闪避/吸血飘字
  store.floatingTexts = store.floatingTexts.filter((ft) => now - ft.createdAt < 1100)
  for (const ft of store.floatingTexts) {
    const progress = (now - ft.createdAt) / 1100
    const alpha = 1 - progress * progress
    const rise = progress * 44
    ctx.save()
    ctx.globalAlpha = Math.max(0, alpha)
    ctx.font = ft.big ? '900 20px Microsoft YaHei' : 'bold 14px Microsoft YaHei'
    ctx.textAlign = 'center'
    ctx.lineWidth = 3
    ctx.strokeStyle = 'rgba(0,0,0,0.88)'
    ctx.strokeText(ft.text, ft.x, ft.y - rise)
    ctx.fillStyle = ft.color
    ctx.fillText(ft.text, ft.x, ft.y - rise)
    ctx.restore()
  }

  ctx.restore()
  rafId = requestAnimationFrame(renderFrame)
}

function drawDropItem(ctx: CanvasRenderingContext2D, ent: LiveEntity, now: number) {
  const cfg = getItemConfig(ent.itemId)
  const q = cfg?.quality ?? 1
  const qCol = qualityColor(q)

  // 传奇灵魂：史诗/传世极品装备冲天光柱！
  if (q >= 3) {
    const beamH = q === 5 ? 145 : q === 4 ? 105 : 72
    const beamGrad = ctx.createLinearGradient(ent.x, ent.y, ent.x, ent.y - beamH)
    beamGrad.addColorStop(0, q === 5 ? 'rgba(255, 183, 3, 0.82)' : q === 4 ? 'rgba(199, 125, 255, 0.65)' : 'rgba(76, 201, 240, 0.5)')
    beamGrad.addColorStop(1, 'rgba(0,0,0,0)')
    ctx.fillStyle = beamGrad
    ctx.fillRect(ent.x - (q === 5 ? 12 : 8), ent.y - beamH, q === 5 ? 24 : 16, beamH)
  }

  const icon = loadImage(`/assets/items/${ent.itemId}.png`)
  const bob = Math.sin(now / 280 + ent.entityId) * 3
  if (icon.complete && icon.naturalWidth > 0) {
    ctx.drawImage(icon, ent.x - 14, ent.y - 14 + bob, 28, 28)
  } else {
    ctx.fillStyle = qCol
    ctx.beginPath()
    ctx.arc(ent.x, ent.y + bob, 10, 0, Math.PI * 2)
    ctx.fill()
  }

  ctx.font = q >= 5 ? 'bold 13px Microsoft YaHei' : '11px Microsoft YaHei'
  ctx.textAlign = 'center'
  ctx.fillStyle = qCol
  ctx.fillText(`${ent.name}${ent.itemNum > 1 ? ' x' + ent.itemNum : ''}`, ent.x, ent.y + 24)
}

function drawMonster(ctx: CanvasRenderingContext2D, ent: LiveEntity, now: number) {
  const isBoss = ent.monsterId >= 4
  const isSelected = store.selectedTargetId === ent.entityId
  const scale = isBoss ? 1.55 : 1.0

  if (isSelected) {
    ctx.strokeStyle = '#ef4444'
    ctx.lineWidth = 2.2
    ctx.beginPath()
    ctx.ellipse(ent.x, ent.y + 16, 26 * scale, 12 * scale, 0, 0, Math.PI * 2)
    ctx.stroke()
  }

  if (isBoss) {
    const aura = ctx.createRadialGradient(ent.x, ent.y, 10, ent.x, ent.y, 58)
    aura.addColorStop(0, 'rgba(220, 38, 38, 0.55)')
    aura.addColorStop(1, 'rgba(220, 38, 38, 0)')
    ctx.fillStyle = aura
    ctx.beginPath()
    ctx.arc(ent.x, ent.y, 58, 0, Math.PI * 2)
    ctx.fill()
  }

  const spriteGroup = ent.monsterId === 1 ? 1 : ent.monsterId === 2 ? 2 : 3
  const maxFrames = spriteGroup === 1 ? 3 : 6
  const frameIdx = (Math.floor(now / 180) % maxFrames) + 1
  const img = loadImage(`/assets/monsters/monster${spriteGroup}/monster${spriteGroup}_${frameIdx}.png`)
  const size = 56 * scale
  if (img.complete && img.naturalWidth > 0) {
    ctx.save()
    if (now < ent.hurtFlashUntil) {
      ctx.filter = 'brightness(2.2) saturate(2)'
    }
    ctx.translate(ent.x, ent.y)
    if (ent.facing === -1) {
      ctx.scale(-1, 1)
    }
    ctx.drawImage(img, -size / 2, -size / 2 - 6, size, size)
    ctx.restore()
  }

  drawHealthAndName(ctx, ent, isBoss ? '#ff4d6d' : '#fca5a5', isBoss ? `☠ [BOSS] ${ent.name}` : ent.name, size / 2 + 12)
}

function drawSummon(ctx: CanvasRenderingContext2D, ent: LiveEntity, now: number) {
  const isSelected = store.selectedTargetId === ent.entityId
  const pulse = 0.8 + 0.2 * Math.sin(now / 180)
  ctx.save()
  const aura = ctx.createRadialGradient(ent.x, ent.y, 6, ent.x, ent.y, 34)
  aura.addColorStop(0, `rgba(249, 115, 22, ${0.55 * pulse})`)
  aura.addColorStop(1, 'rgba(249, 115, 22, 0)')
  ctx.fillStyle = aura
  ctx.beginPath()
  ctx.arc(ent.x, ent.y, 34, 0, Math.PI * 2)
  ctx.fill()
  if (isSelected) {
    ctx.strokeStyle = '#fb923c'
    ctx.lineWidth = 2
    ctx.beginPath()
    ctx.ellipse(ent.x, ent.y + 14, 24, 10, 0, 0, Math.PI * 2)
    ctx.stroke()
  }
  const frameIdx = (Math.floor(now / 180) % 6) + 1
  const img = loadImage(`/assets/monsters/monster2/monster2_${frameIdx}.png`)
  if (img.complete && img.naturalWidth > 0) {
    ctx.filter = 'hue-rotate(-25deg) saturate(1.7) brightness(1.15)'
    ctx.translate(ent.x, ent.y)
    if (ent.facing === -1) ctx.scale(-1, 1)
    ctx.drawImage(img, -26, -32, 52, 52)
  }
  ctx.restore()
  drawHealthAndName(ctx, ent, '#fdba74', `🔥 ${ent.name}`, 40)
}

function drawDummy(ctx: CanvasRenderingContext2D, ent: LiveEntity, now: number) {
  const isSelected = store.selectedTargetId === ent.entityId
  ctx.save()
  if (isSelected) {
    ctx.strokeStyle = '#facc15'
    ctx.lineWidth = 2.4
    ctx.beginPath()
    ctx.ellipse(ent.x, ent.y + 16, 26, 11, 0, 0, Math.PI * 2)
    ctx.stroke()
  }
  const flash = now < ent.hurtFlashUntil
  ctx.fillStyle = flash ? '#fef08a' : '#92400e'
  ctx.strokeStyle = '#fbbf24'
  ctx.lineWidth = 2
  // 木桩支架与靶身
  ctx.fillRect(ent.x - 5, ent.y - 24, 10, 40)
  ctx.fillRect(ent.x - 22, ent.y - 12, 44, 9)
  ctx.beginPath()
  ctx.arc(ent.x, ent.y - 22, 13, 0, Math.PI * 2)
  ctx.fill()
  ctx.stroke()
  // 靶心红圈
  ctx.strokeStyle = '#ef4444'
  ctx.lineWidth = 2
  ctx.beginPath()
  ctx.arc(ent.x, ent.y - 22, 6, 0, Math.PI * 2)
  ctx.stroke()
  ctx.restore()
  drawHealthAndName(ctx, ent, '#fde047', `🎯 ${ent.name}`, 44)
}

function drawPlayer(ctx: CanvasRenderingContext2D, ent: LiveEntity, now: number) {
  const isMe = ent.entityId === store.meEntityId
  const isSelected = store.selectedTargetId === ent.entityId

  // 脚底光环
  ctx.beginPath()
  ctx.ellipse(ent.x, ent.y + 18, 22, 10, 0, 0, Math.PI * 2)
  ctx.strokeStyle = isMe ? '#f5c451' : isSelected ? '#ef4444' : 'rgba(148,163,184,0.45)'
  ctx.lineWidth = isMe || isSelected ? 2.4 : 1.2
  ctx.stroke()

  // 无敌金光 / 霸体红边 / 护盾蓝环
  if ((ent.stateFlags & 32) !== 0) {
    ctx.strokeStyle = '#fde047'
    ctx.lineWidth = 3.5
    ctx.beginPath()
    ctx.arc(ent.x, ent.y - 4, 34, 0, Math.PI * 2)
    ctx.stroke()
  } else if ((ent.stateFlags & 16) !== 0) {
    ctx.strokeStyle = '#ef4444'
    ctx.lineWidth = 3
    ctx.beginPath()
    ctx.arc(ent.x, ent.y - 4, 32, 0, Math.PI * 2)
    ctx.stroke()
  }
  if (ent.shield > 0) {
    ctx.strokeStyle = 'rgba(56, 189, 248, 0.85)'
    ctx.lineWidth = 2.5
    ctx.beginPath()
    ctx.arc(ent.x, ent.y - 4, 29, 0, Math.PI * 2)
    ctx.stroke()
  }

  // 屠龙宝刀金焰光环
  if (ent.weaponId === 1107) {
    const glow = ctx.createRadialGradient(ent.x, ent.y, 4, ent.x, ent.y, 38)
    glow.addColorStop(0, 'rgba(255, 183, 3, 0.45)')
    glow.addColorStop(1, 'rgba(255, 183, 3, 0)')
    ctx.fillStyle = glow
    ctx.beginPath()
    ctx.arc(ent.x, ent.y, 38, 0, Math.PI * 2)
    ctx.fill()
  }

  // 精灵动画（六职业按职业染色区分）
  const spriteType = ent.heroId === 2 || ent.heroId === 6 ? 2 : 1
  const maxFrames = spriteType === 1 ? 6 : 8
  const frameIdx = (Math.floor(now / 150) % maxFrames) + 1
  const img = loadImage(`/assets/heros/hero${spriteType}/hero${spriteType}_${frameIdx}.png`)
  if (img.complete && img.naturalWidth > 0) {
    ctx.save()
    const baseFilter = heroTintFilter(ent.heroId)
    if (now < ent.hurtFlashUntil) {
      ctx.filter = baseFilter !== 'none' ? `${baseFilter} brightness(2.0)` : 'brightness(2.0)'
    } else if (baseFilter !== 'none') {
      ctx.filter = baseFilter
    }
    ctx.translate(ent.x, ent.y)
    if (ent.facing === -1) {
      ctx.scale(-1, 1)
    }
    ctx.drawImage(img, -28, -34, 56, 56)
    ctx.restore()
  }

  const sectorTag = store.isCrossMap ? `[${ent.sectorId}服]` : ''
  const label = `${sectorTag}${ent.name} Lv.${ent.level}`
  drawHealthAndName(ctx, ent, isMe ? '#ffe28a' : '#e2e8f0', label, 44)

  // 头顶称号
  if (ent.titleId > 0) {
    const titleCfg = getTitleConfig(ent.titleId)
    if (titleCfg) {
      ctx.font = 'bold 11px Microsoft YaHei'
      ctx.textAlign = 'center'
      ctx.fillStyle = titleCfg.color || '#ffb703'
      ctx.fillText(`【${titleCfg.name}】`, ent.x, ent.y - 66)
    }
  }
}

function drawHealthAndName(ctx: CanvasRenderingContext2D, ent: LiveEntity, nameColor: string, label: string, offsetY: number) {
  const barW = 58
  const barH = 6
  const bx = ent.x - barW / 2
  const by = ent.y - offsetY
  const ratio = Math.max(0, Math.min(1, ent.hpMax > 0 ? ent.hp / ent.hpMax : 0))

  ctx.fillStyle = 'rgba(0,0,0,0.75)'
  ctx.fillRect(bx - 1, by - 1, barW + 2, barH + 2)
  ctx.fillStyle =
    ent.type === proto.MapEntityType.EntityMonster
      ? '#dc2626'
      : ent.type === proto.MapEntityType.EntityDummy
        ? '#eab308'
        : ent.type === proto.MapEntityType.EntitySummon
          ? '#f97316'
          : '#22c55e'
  ctx.fillRect(bx, by, barW * ratio, barH)

  // 护盾吸收条（青白色叠加在血条上方）
  if (ent.shield > 0) {
    const sRatio = Math.max(0.08, Math.min(1, ent.shield / Math.max(1, ent.shieldMax || ent.hpMax)))
    ctx.fillStyle = 'rgba(0,0,0,0.7)'
    ctx.fillRect(bx - 1, by - 6, barW + 2, 4)
    ctx.fillStyle = '#38bdf8'
    ctx.fillRect(bx, by - 5, barW * sRatio, 3)
  }

  ctx.font = 'bold 12px Microsoft YaHei'
  ctx.textAlign = 'center'
  ctx.lineWidth = 2.5
  ctx.strokeStyle = 'rgba(0,0,0,0.9)'
  ctx.strokeText(label, ent.x, by - (ent.shield > 0 ? 10 : 5))
  ctx.fillStyle = nameColor
  ctx.fillText(label, ent.x, by - (ent.shield > 0 ? 10 : 5))

  // 状态控制提示标签
  const statusTags: string[] = []
  if ((ent.stateFlags & 32) !== 0) statusTags.push('✨无敌')
  if ((ent.stateFlags & 16) !== 0) statusTags.push('🛡霸体')
  if ((ent.stateFlags & 1) !== 0 || ent.stunned) statusTags.push('⚡眩晕')
  if ((ent.stateFlags & 2) !== 0) statusTags.push('🔇沉默')
  if ((ent.stateFlags & 4) !== 0) statusTags.push('⛓定身')
  if ((ent.stateFlags & 64) !== 0) statusTags.push('💢嘲讽')
  if (statusTags.length > 0) {
    ctx.fillStyle = '#fbbf24'
    ctx.font = 'bold 10px Microsoft YaHei'
    ctx.fillText(statusTags.join(' '), ent.x, by + 16)
  }

  // 实体脚下实时 Buff 图标 + 层数 + 剩余秒数
  if (ent.buffs.length > 0) {
    const visible = ent.buffs.slice(0, 6)
    const iconSize = 15
    const gap = 3
    const totalW = visible.length * (iconSize + gap) - gap
    const startX = ent.x - totalW / 2
    const buffY = ent.y + 24
    const nowServer = store.serverNowMillis
    for (let i = 0; i < visible.length; i++) {
      const b = visible[i]
      const cfg = getBuffConfig(b.buffConfigId)
      const ix = startX + i * (iconSize + gap)
      ctx.fillStyle = 'rgba(10, 10, 16, 0.88)'
      ctx.fillRect(ix, buffY, iconSize, iconSize)
      ctx.strokeStyle = cfg?.icon || '#f5c451'
      ctx.lineWidth = 1.5
      ctx.strokeRect(ix, buffY, iconSize, iconSize)
      ctx.fillStyle = cfg?.icon || '#f5c451'
      ctx.font = 'bold 9px Microsoft YaHei'
      ctx.textAlign = 'center'
      ctx.fillText((cfg?.name ?? 'B').slice(0, 1), ix + iconSize / 2, buffY + 11)
      if (b.layer > 1) {
        ctx.fillStyle = '#ffffff'
        ctx.font = 'bold 9px Microsoft YaHei'
        ctx.fillText(String(b.layer), ix + iconSize - 2, buffY + iconSize - 1)
      }
      if (b.expireAtMillis > 0) {
        const rem = Math.max(0, Math.ceil((b.expireAtMillis - nowServer) / 1000))
        if (rem > 0 && rem <= 99) {
          ctx.fillStyle = '#e2e8f0'
          ctx.font = '9px Microsoft YaHei'
          ctx.fillText(`${rem}s`, ix + iconSize / 2, buffY + iconSize + 9)
        }
      }
    }
  }
}

function drawSpellVfx(ctx: CanvasRenderingContext2D, vfx: SpellVfx, now: number) {
  const progress = Math.min(1, (now - vfx.createdAt) / Math.max(1, vfx.duration))
  const alpha = 1 - progress * 0.72
  const caster = store.entities[vfx.casterId]
  const cx = vfx.skillId === 1004 && caster ? caster.x : vfx.toX
  const cy = vfx.skillId === 1004 && caster ? caster.y : vfx.toY

  ctx.save()
  ctx.globalAlpha = Math.max(0.2, alpha)

  if (vfx.kind === 'projectile') {
    const px = vfx.fromX + (vfx.toX - vfx.fromX) * progress
    const py = vfx.fromY + (vfx.toY - vfx.fromY) * progress
    const col = vfx.skillId === 1102 ? '#f97316' : vfx.skillId === 1201 ? '#34d399' : '#60a5fa'
    ctx.fillStyle = col
    ctx.beginPath()
    ctx.arc(px, py - 12, 9, 0, Math.PI * 2)
    ctx.fill()
    ctx.strokeStyle = '#fef08a'
    ctx.lineWidth = 2.5
    ctx.beginPath()
    ctx.moveTo(vfx.fromX + (vfx.toX - vfx.fromX) * Math.max(0, progress - 0.25), vfx.fromY + (vfx.toY - vfx.fromY) * Math.max(0, progress - 0.25) - 12)
    ctx.lineTo(px, py - 12)
    ctx.stroke()
  } else if (vfx.kind === 'sector') {
    const angle = Math.atan2(vfx.toY - vfx.fromY, vfx.toX - vfx.fromX)
    const halfRad = (vfx.angleDeg * Math.PI) / 360
    ctx.fillStyle = 'rgba(239, 68, 68, 0.28)'
    ctx.strokeStyle = '#f97316'
    ctx.lineWidth = 3
    ctx.beginPath()
    ctx.moveTo(vfx.fromX, vfx.fromY)
    ctx.arc(vfx.fromX, vfx.fromY, vfx.radius, angle - halfRad, angle + halfRad)
    ctx.closePath()
    ctx.fill()
    ctx.stroke()
  } else if (vfx.kind === 'line' || vfx.kind === 'channel') {
    const angle = Math.atan2(vfx.toY - vfx.fromY, vfx.toX - vfx.fromX)
    const len = vfx.radius || 420
    const hw = vfx.halfWidth || 40
    ctx.translate(vfx.fromX, vfx.fromY)
    ctx.rotate(angle)
    ctx.fillStyle = vfx.kind === 'channel' ? 'rgba(253, 224, 71, 0.32)' : 'rgba(56, 189, 248, 0.28)'
    ctx.strokeStyle = vfx.kind === 'channel' ? '#fde047' : '#38bdf8'
    ctx.lineWidth = 3
    ctx.fillRect(0, -hw, len, hw * 2)
    ctx.strokeRect(0, -hw, len, hw * 2)
  } else if (vfx.kind === 'ring') {
    ctx.fillStyle = 'rgba(192, 132, 252, 0.25)'
    ctx.strokeStyle = '#c084fc'
    ctx.lineWidth = 3.5
    ctx.beginPath()
    ctx.arc(vfx.fromX, vfx.fromY, vfx.radius, 0, Math.PI * 2)
    ctx.arc(vfx.fromX, vfx.fromY, Math.max(20, vfx.innerRadius), 0, Math.PI * 2, true)
    ctx.fill()
    ctx.beginPath()
    ctx.arc(vfx.fromX, vfx.fromY, vfx.radius, 0, Math.PI * 2)
    ctx.stroke()
    ctx.beginPath()
    ctx.arc(vfx.fromX, vfx.fromY, Math.max(20, vfx.innerRadius), 0, Math.PI * 2)
    ctx.stroke()
  } else if (vfx.kind === 'zone') {
    ctx.globalAlpha = 0.72
    const grad = ctx.createRadialGradient(cx, cy, 10, cx, cy, vfx.radius)
    if (vfx.friendly) {
      grad.addColorStop(0, 'rgba(74, 222, 128, 0.48)')
      grad.addColorStop(1, 'rgba(74, 222, 128, 0)')
    } else if (vfx.skillId === 1204) {
      grad.addColorStop(0, 'rgba(34, 197, 94, 0.5)')
      grad.addColorStop(1, 'rgba(16, 185, 129, 0)')
    } else {
      grad.addColorStop(0, 'rgba(255, 200, 60, 0.55)')
      grad.addColorStop(0.6, 'rgba(239, 68, 68, 0.32)')
      grad.addColorStop(1, 'rgba(239, 68, 68, 0)')
    }
    ctx.fillStyle = grad
    ctx.beginPath()
    ctx.arc(cx, cy, vfx.radius, 0, Math.PI * 2)
    ctx.fill()
  } else if (vfx.kind === 'trap') {
    ctx.globalAlpha = 0.85
    ctx.setLineDash([6, 4])
    ctx.strokeStyle = '#38bdf8'
    ctx.fillStyle = 'rgba(56, 189, 248, 0.14)'
    ctx.lineWidth = 2
    ctx.beginPath()
    ctx.arc(vfx.fromX, vfx.fromY, vfx.radius, 0, Math.PI * 2)
    ctx.fill()
    ctx.stroke()
    ctx.setLineDash([])
    ctx.fillStyle = '#bae6fd'
    ctx.font = 'bold 11px Microsoft YaHei'
    ctx.textAlign = 'center'
    ctx.fillText('❄ 陷阱', vfx.fromX, vfx.fromY + 4)
  } else if (vfx.kind === 'trapTrigger') {
    ctx.strokeStyle = '#38bdf8'
    ctx.fillStyle = 'rgba(56, 189, 248, 0.35)'
    ctx.lineWidth = 4
    ctx.beginPath()
    ctx.arc(vfx.fromX, vfx.fromY, vfx.radius * (0.4 + 0.6 * progress), 0, Math.PI * 2)
    ctx.fill()
    ctx.stroke()
  } else if (vfx.kind === 'chain' && vfx.points.length >= 2) {
    ctx.strokeStyle = '#38bdf8'
    ctx.lineWidth = 3.5
    ctx.beginPath()
    ctx.moveTo(vfx.points[0].x, vfx.points[0].y - 12)
    for (let i = 1; i < vfx.points.length; i++) {
      ctx.lineTo(vfx.points[i].x, vfx.points[i].y - 12)
    }
    ctx.stroke()
  } else if (vfx.kind === 'displace') {
    ctx.setLineDash([5, 5])
    ctx.strokeStyle = '#c084fc'
    ctx.lineWidth = 3
    ctx.beginPath()
    ctx.moveTo(vfx.fromX, vfx.fromY - 12)
    ctx.lineTo(vfx.toX, vfx.toY - 12)
    ctx.stroke()
    ctx.setLineDash([])
  } else if (vfx.skillId === 1103) {
    ctx.strokeStyle = '#38bdf8'
    ctx.lineWidth = 4
    ctx.beginPath()
    ctx.arc(cx, cy, vfx.radius * (0.35 + progress * 0.65), 0, Math.PI * 2)
    ctx.stroke()
  } else if (vfx.skillId === 1003 || vfx.skillId === 1504) {
    ctx.strokeStyle = '#4ade80'
    ctx.lineWidth = 3
    ctx.beginPath()
    ctx.arc(cx, cy, 34 + progress * 56, 0, Math.PI * 2)
    ctx.stroke()
  } else {
    ctx.strokeStyle = vfx.skillId === 1101 ? '#60a5fa' : '#f59e0b'
    ctx.lineWidth = 3.5
    ctx.beginPath()
    ctx.moveTo(vfx.fromX, vfx.fromY - 12)
    ctx.lineTo(cx, cy - 12)
    ctx.stroke()
  }
  ctx.restore()
}

onMounted(() => {
  lastFrameTime = performance.now()
  rafId = requestAnimationFrame(renderFrame)
})

onBeforeUnmount(() => {
  cancelAnimationFrame(rafId)
})
</script>

<template>
  <canvas
    ref="canvasRef"
    class="world-canvas"
    @click="handleCanvasClick"
    @contextmenu="handleContextMenu"
  ></canvas>
</template>

<style scoped>
.world-canvas {
  display: block;
  width: 100%;
  height: 100%;
  cursor: crosshair;
}
</style>
