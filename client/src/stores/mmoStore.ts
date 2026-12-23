import { defineStore } from 'pinia'
import { proto } from '../proto/game_proto'
import { GameSocket } from '../net/gameSocket'
import { buildServerWsUrl, fetchServerList, type IServerItem } from '../net/portalApi'
import { errorCodeText } from '../net/errorText'
import { getBuffConfig, getItemConfig, getMapConfig, getSkillConfig } from '../config/legendConfig'

export type ScreenStage = 'login' | 'roleSelect' | 'world'

export type ActiveModal =
  | null
  | 'bag'
  | 'skill'
  | 'shop'
  | 'team'
  | 'mail'
  | 'signin'
  | 'title'
  | 'rank'
  | 'gm'
  | 'inspect'

export interface LiveBuff {
  buffInstanceId: number
  buffConfigId: number
  layer: number
  expireAtMillis: number
  sourceEntityId: number
  durationMs: number
}

export interface LiveEntity {
  entityId: number
  type: number
  x: number
  y: number
  path: Array<{ x: number; y: number }>
  roleId: string
  sectorId: number
  heroId: number
  monsterId: number
  itemId: number
  itemNum: number
  name: string
  level: number
  hp: number
  hpMax: number
  titleId: number
  weaponId: number
  teamId: string
  stunned: boolean
  shield: number
  shieldMax: number
  stateFlags: number
  moveSpeed: number
  ownerEntityId: number
  summonId: number
  buffs: LiveBuff[]
  facing: 1 | -1
  shieldUntil: number
  hurtFlashUntil: number
}

export interface FloatingText {
  id: number
  x: number
  y: number
  text: string
  color: string
  big: boolean
  createdAt: number
}

export interface SpellVfx {
  id: number
  kind:
    | 'cast'
    | 'projectile'
    | 'sector'
    | 'line'
    | 'ring'
    | 'zone'
    | 'trap'
    | 'trapTrigger'
    | 'chain'
    | 'displace'
    | 'channel'
  skillId: number
  casterId: number
  objectId: number
  fromX: number
  fromY: number
  toX: number
  toY: number
  radius: number
  innerRadius: number
  angleDeg: number
  halfWidth: number
  friendly: boolean
  points: Array<{ x: number; y: number }>
  createdAt: number
  duration: number
}

export interface ToastItem {
  id: number
  text: string
  kind: 'info' | 'warn' | 'gold'
}

function toNum(v: number | { toString(): string } | null | undefined): number {
  if (v === null || v === undefined) return 0
  if (typeof v === 'number') return v
  return Number(v.toString())
}

function toIdStr(v: number | { toString(): string } | null | undefined): string {
  if (v === null || v === undefined) return '0'
  return typeof v === 'number' ? String(v) : v.toString()
}

export const useMmoStore = defineStore('mmo', {
  state: () => ({
    stage: 'login' as ScreenStage,
    connecting: false,
    errorBanner: '',

    servers: [] as IServerItem[],
    crossReady: false,
    selectedSectorId: 1,
    loginName: 'shacheng1',
    accountId: '',
    currentSectorId: 1,
    currentSectorName: '1服',
    isCrossServer: false,
    connectedNodeId: 1,
    transferring: false,
    transferHint: '',

    roles: [] as proto.IRoleSummary[],
    lastRoleId: '0',
    randomNameSuggestion: '',

    player: null as proto.IPlayerDetail | null,
    serverTimeOffset: 0,

    // Map & Combat state
    mapId: 1,
    mapIndex: '1',
    lineId: 1,
    isCrossMap: false,
    mapLines: [] as proto.IMapLineInfo[],
    mapLineMax: 0,
    linePanelOpen: false,
    lineListLoading: false,
    lineSwitchCdEndMillis: 0,
    meEntityId: 0,
    entities: {} as Record<number, LiveEntity>,
    selectedTargetId: 0,
    skillCdEnds: {} as Record<number, number>,
    skillCharges: {} as Record<number, { charges: number; recoverEndMillis: number }>,
    skillCombos: {} as Record<number, { nextSkillId: number; expireAtMillis: number }>,
    channelState: null as { skillId: number; startedAt: number; durationMs: number } | null,
    numericPanel: {} as Record<string, number>,
    bossStatus: null as proto.IMapBossStatusPush | null,
    deadInfo: null as proto.IMapPlayerDeadPush | null,
    copyMatchingDoorId: 0,
    autoBattle: false,

    // Canvas visual effects
    floatingTexts: [] as FloatingText[],
    spellVfxList: [] as SpellVfx[],
    nextFxId: 1,

    // Social, Team, System
    team: null as proto.ITeamInfo | null,
    teamList: [] as proto.ITeamInfo[],
    pendingInvite: null as proto.ITeamInvitePush | null,
    chatChannel: proto.ChatChannel.ChatWorld as number,
    chatMessages: [] as proto.IChatMessage[],
    marquees: [] as Array<{ id: number; text: string; category: string }>,
    mails: [] as proto.IMailInfo[],
    rankId: 1,
    rankData: null as proto.IRankListResp | null,
    inspectedPlayer: null as proto.IMapInspectPlayerResp | null,
    activeShopId: 1,
    gmOutput: '',
    gmHelp: '',
    gmCommands: [] as proto.IGmCommandInfo[],

    // UI overlays
    activeModal: null as ActiveModal,
    toasts: [] as ToastItem[],
    nextToastId: 1,

    socket: null as GameSocket | null,
  }),

  getters: {
    meEntity(state): LiveEntity | null {
      return state.meEntityId > 0 ? state.entities[state.meEntityId] ?? null : null
    },
    selectedTarget(state): LiveEntity | null {
      return state.selectedTargetId > 0 ? state.entities[state.selectedTargetId] ?? null : null
    },
    isTeamLeader(state): boolean {
      if (!state.team || !state.player) return false
      return toIdStr(state.team.leaderRoleId) === toIdStr(state.player.roleId)
    },
    claimableQuestCount(state): number {
      return (state.player?.quests ?? []).filter((q) => (q.state ?? 0) === 1).length
    },
    canSignInToday(state): boolean {
      return Boolean(state.player && !state.player.signIn?.signedToday)
    },
    serverNowMillis(state): number {
      return Date.now() + state.serverTimeOffset
    },
  },

  actions: {
    pushToast(text: string, kind: 'info' | 'warn' | 'gold' = 'info') {
      const id = this.nextToastId++
      this.toasts.push({ id, text, kind })
      window.setTimeout(() => {
        this.toasts = this.toasts.filter((t) => t.id !== id)
      }, 3600)
    },

    addFloatingText(x: number, y: number, text: string, color: string, big = false) {
      const id = this.nextFxId++
      this.floatingTexts.push({ id, x, y, text, color, big, createdAt: performance.now() })
      if (this.floatingTexts.length > 80) {
        this.floatingTexts.splice(0, this.floatingTexts.length - 80)
      }
    },

    addSpellVfx(
      skillId: number,
      casterId: number,
      fromX: number,
      fromY: number,
      toX: number,
      toY: number,
      radius = 90,
      duration = 650,
      opts?: Partial<Omit<SpellVfx, 'id' | 'skillId' | 'casterId' | 'fromX' | 'fromY' | 'toX' | 'toY' | 'radius' | 'duration' | 'createdAt'>>,
    ) {
      const id = this.nextFxId++
      this.spellVfxList.push({
        id,
        kind: opts?.kind ?? 'cast',
        skillId,
        casterId,
        objectId: opts?.objectId ?? 0,
        fromX,
        fromY,
        toX,
        toY,
        radius,
        innerRadius: opts?.innerRadius ?? 0,
        angleDeg: opts?.angleDeg ?? 120,
        halfWidth: opts?.halfWidth ?? 45,
        friendly: opts?.friendly ?? false,
        points: opts?.points ?? [],
        createdAt: performance.now(),
        duration,
      })
      if (this.spellVfxList.length > 90) {
        this.spellVfxList.splice(0, this.spellVfxList.length - 90)
      }
    },

    async loadServers() {
      try {
        const res = await fetchServerList()
        this.servers = res.servers
        this.crossReady = res.crossReady
        if (this.servers.length > 0 && !this.servers.some((s) => s.sectorId === this.selectedSectorId && s.online)) {
          const firstOnline = this.servers.find((s) => s.online)
          if (firstOnline) {
            this.selectedSectorId = firstOnline.sectorId
          }
        }
      } catch (err) {
        this.errorBanner = err instanceof Error ? err.message : String(err)
      }
    },

    async connectAndLogin(loginName: string, sectorId: number) {
      const target = this.servers.find((s) => s.sectorId === sectorId)
      if (!target || !target.online) {
        this.errorBanner = `${sectorId}服当前维护中，请选择状态为「流畅」的区服`
        return
      }
      const trimmed = loginName.trim()
      if (!trimmed) {
        this.errorBanner = '请输入账号名'
        return
      }
      this.loginName = trimmed
      this.selectedSectorId = sectorId
      this.connecting = true
      this.errorBanner = ''

      this.disconnect()
      this.isCrossServer = false
      this.connectedNodeId = sectorId
      this.transferring = false
      this.transferHint = ''
      const sock = new GameSocket()
      this.socket = sock
      sock.onMessage((msgId, body) => this.onServerMessage(msgId, body))
      sock.onClose((reason) => {
        if (this.transferring) {
          return
        }
        if (this.stage !== 'login') {
          this.errorBanner = `已与 ${this.currentSectorName} 断开连接：${reason}`
          this.stage = 'login'
          this.player = null
          this.entities = {}
          this.autoBattle = false
          this.isCrossServer = false
        }
      })

      try {
        await sock.connect(buildServerWsUrl(target))
        this.sendMsg(
          proto.MsgId.MsgAccountLoginReq,
          proto.AccountLoginReq.encode(
            proto.AccountLoginReq.create({
              loginType: proto.LoginType.LoginDebug,
              loginName: trimmed,
              token: '',
            }),
          ).finish(),
        )
      } catch (err) {
        this.errorBanner = err instanceof Error ? err.message : String(err)
        this.connecting = false
      }
    },

    disconnect() {
      if (this.socket) {
        this.socket.disconnect()
        this.socket = null
      }
      this.autoBattle = false
    },

    logoutToLogin() {
      this.transferring = false
      this.transferHint = ''
      this.isCrossServer = false
      this.disconnect()
      this.stage = 'login'
      this.player = null
      this.entities = {}
      this.team = null
      this.deadInfo = null
      this.activeModal = null
      this.linePanelOpen = false
      this.mapLines = []
      this.loadServers()
    },

    sendMsg(msgId: number, body: Uint8Array = new Uint8Array(0)) {
      if (!this.socket) return
      try {
        this.socket.send(msgId, body)
      } catch (err) {
        this.pushToast(err instanceof Error ? err.message : '发送失败', 'warn')
      }
    },

    async performCrossTransfer(push: proto.ICrossTransferPush) {
      const targetUrl = push.targetWsUrl ?? ''
      const transferToken = push.transferToken ?? ''
      if (!targetUrl || !transferToken) {
        this.pushToast('跨服传送参数异常，请重试', 'warn')
        return
      }
      const targetMapCfg = getMapConfig(push.targetMapId ?? 0)
      const targetMapName = targetMapCfg?.name ?? `地图#${push.targetMapId ?? 0}`
      const lineSuffix = (push.targetLineId ?? 0) > 0 ? ` ${push.targetLineId}线` : ''
      const directionLabel = push.isCross ? '跨服传送' : '返回本服'

      this.transferring = true
      this.transferHint = `正在${directionLabel}至【${targetMapName}${lineSuffix}】...`
      this.autoBattle = false
      this.deadInfo = null
      this.linePanelOpen = false
      this.copyMatchingDoorId = 0
      this.entities = {}
      this.selectedTargetId = 0
      this.connectedNodeId = push.targetNodeId ?? this.currentSectorId

      if (!this.socket) {
        const sock = new GameSocket()
        this.socket = sock
        sock.onMessage((msgId, body) => this.onServerMessage(msgId, body))
        sock.onClose((reason) => {
          if (this.transferring) {
            return
          }
          if (this.stage !== 'login') {
            this.errorBanner = `已断开连接：${reason}`
            this.stage = 'login'
            this.player = null
            this.entities = {}
            this.autoBattle = false
            this.isCrossServer = false
          }
        })
      }

      try {
        await this.socket.connect(targetUrl)
        this.sendMsg(
          proto.MsgId.MsgTransferLoginReq,
          proto.TransferLoginReq.encode(
            proto.TransferLoginReq.create({
              transferToken,
              roleId: push.roleId,
            }),
          ).finish(),
        )
        this.pushToast(`已直连目标服，正在进入【${targetMapName}${lineSuffix}】`, 'gold')
      } catch (err) {
        this.transferring = false
        this.transferHint = ''
        this.isCrossServer = false
        const msg = err instanceof Error ? err.message : String(err)
        this.errorBanner = `跨服直连失败：${msg}`
        this.stage = 'login'
      }
    },

    // ==================== 角色管理请求 ====================
    requestRandomName(heroId: number) {
      this.sendMsg(
        proto.MsgId.MsgRoleRandomNameReq,
        proto.RoleRandomNameReq.encode(proto.RoleRandomNameReq.create({ heroId })).finish(),
      )
    },

    requestCreateRole(heroId: number, nickname: string) {
      this.sendMsg(
        proto.MsgId.MsgRoleCreateReq,
        proto.RoleCreateReq.encode(proto.RoleCreateReq.create({ heroId, nickname })).finish(),
      )
    },

    requestDeleteRole(roleId: string) {
      this.sendMsg(
        proto.MsgId.MsgRoleDeleteReq,
        proto.RoleDeleteReq.encode(proto.RoleDeleteReq.create({ roleId: Number(roleId) })).finish(),
      )
    },

    requestEnterWithRole(roleId: string) {
      this.sendMsg(
        proto.MsgId.MsgPlayerLoginReq,
        proto.PlayerLoginReq.encode(proto.PlayerLoginReq.create({ roleId: Number(roleId) })).finish(),
      )
    },

    // ==================== 地图与战斗请求 ====================
    requestMapEnter() {
      this.sendMsg(proto.MsgId.MsgMapEnterReq, proto.MapEnterReq.encode(proto.MapEnterReq.create({})).finish())
    },

    requestMove(x: number, y: number, path: Array<{ x: number; y: number }>) {
      this.sendMsg(
        proto.MsgId.MsgMapMoveReq,
        proto.MapMoveReq.encode(proto.MapMoveReq.create({ x: Math.round(x), y: Math.round(y), path })).finish(),
      )
    },

    requestUseSkill(skillId: number, targetEntityId: number, x: number, y: number) {
      this.sendMsg(
        proto.MsgId.MsgMapUseSkillReq,
        proto.MapUseSkillReq.encode(
          proto.MapUseSkillReq.create({
            skillId,
            targetEntityId,
            x: Math.round(x),
            y: Math.round(y),
          }),
        ).finish(),
      )
    },

    requestInterruptSkill() {
      this.sendMsg(
        proto.MsgId.MsgMapInterruptSkillReq,
        proto.MapInterruptSkillReq.encode(proto.MapInterruptSkillReq.create({})).finish(),
      )
    },

    requestChangeMap(doorId: number) {
      this.sendMsg(
        proto.MsgId.MsgMapChangeMapReq,
        proto.MapChangeMapReq.encode(proto.MapChangeMapReq.create({ doorId })).finish(),
      )
    },

    requestPickItem(entityId: number) {
      this.sendMsg(
        proto.MsgId.MsgMapPickItemReq,
        proto.MapPickItemReq.encode(proto.MapPickItemReq.create({ entityId })).finish(),
      )
    },

    requestInspectPlayer(entityId: number) {
      this.sendMsg(
        proto.MsgId.MsgMapInspectPlayerReq,
        proto.MapInspectPlayerReq.encode(proto.MapInspectPlayerReq.create({ entityId })).finish(),
      )
    },

    requestCopyMatchStart(doorId = 2) {
      this.sendMsg(
        proto.MsgId.MsgMapCopyMatchStartReq,
        proto.MapCopyMatchStartReq.encode(proto.MapCopyMatchStartReq.create({ doorId })).finish(),
      )
    },

    requestCopyMatchCancel() {
      this.sendMsg(
        proto.MsgId.MsgMapCopyMatchCancelReq,
        proto.MapCopyMatchCancelReq.encode(proto.MapCopyMatchCancelReq.create({})).finish(),
      )
    },

    requestRespawn(inPlace: boolean) {
      this.sendMsg(
        proto.MsgId.MsgMapRespawnReq,
        proto.MapRespawnReq.encode(proto.MapRespawnReq.create({ inPlace })).finish(),
      )
    },

    requestMapLineList(mapId = 0) {
      this.lineListLoading = true
      this.sendMsg(
        proto.MsgId.MsgMapLineListReq,
        proto.MapLineListReq.encode(proto.MapLineListReq.create({ mapId })).finish(),
      )
    },

    requestSwitchLine(targetLineId: number, followTeamLeader = false) {
      this.sendMsg(
        proto.MsgId.MsgMapSwitchLineReq,
        proto.MapSwitchLineReq.encode(
          proto.MapSwitchLineReq.create({ targetLineId, followTeamLeader }),
        ).finish(),
      )
    },

    toggleLinePanel() {
      this.linePanelOpen = !this.linePanelOpen
      if (this.linePanelOpen) {
        this.requestMapLineList(0)
      }
    },

    // ==================== 背包、装备、技能、商店、GM ====================
    requestEquipItem(index: number, itemType: number) {
      this.sendMsg(
        proto.MsgId.MsgBagEquipItemReq,
        proto.BagEquipItemReq.encode(proto.BagEquipItemReq.create({ index, itemType })).finish(),
      )
    },

    requestDropItem(index: number) {
      this.sendMsg(
        proto.MsgId.MsgBagDropItemReq,
        proto.BagDropItemReq.encode(proto.BagDropItemReq.create({ index })).finish(),
      )
    },

    requestDeleteItem(index: number) {
      this.sendMsg(
        proto.MsgId.MsgBagDeleteItemReq,
        proto.BagDeleteItemReq.encode(proto.BagDeleteItemReq.create({ index })).finish(),
      )
    },

    requestUsePotion(isHp: boolean) {
      this.sendMsg(
        proto.MsgId.MsgUsePotionReq,
        proto.UsePotionReq.encode(proto.UsePotionReq.create({ isHp })).finish(),
      )
    },

    requestLearnSkill(skillId: number) {
      this.sendMsg(
        proto.MsgId.MsgSkillLearnReq,
        proto.SkillLearnReq.encode(proto.SkillLearnReq.create({ skillId })).finish(),
      )
    },

    requestEquipSkill(skillId: number, slotIndex: number) {
      this.sendMsg(
        proto.MsgId.MsgSkillEquipReq,
        proto.SkillEquipReq.encode(proto.SkillEquipReq.create({ skillId, slotIndex })).finish(),
      )
    },

    requestEquipSkillBatch(skillSlots: number[]) {
      this.sendMsg(
        proto.MsgId.MsgSkillEquipBatchReq,
        proto.SkillEquipBatchReq.encode(proto.SkillEquipBatchReq.create({ skillSlots })).finish(),
      )
    },

    requestTogglePassive(skillId: number, enable: boolean) {
      this.sendMsg(
        proto.MsgId.MsgSkillTogglePassiveReq,
        proto.SkillTogglePassiveReq.encode(proto.SkillTogglePassiveReq.create({ skillId, enable })).finish(),
      )
    },

    requestShopBuy(shopItemId: number, count = 1) {
      this.sendMsg(
        proto.MsgId.MsgShopBuyReq,
        proto.ShopBuyReq.encode(proto.ShopBuyReq.create({ shopItemId, count })).finish(),
      )
    },

    requestGmCommand(command: string) {
      this.sendMsg(
        proto.MsgId.MsgGmCommandReq,
        proto.GmCommandReq.encode(proto.GmCommandReq.create({ command })).finish(),
      )
    },

    requestGmList() {
      this.sendMsg(proto.MsgId.MsgGmListReq, proto.GmListReq.encode(proto.GmListReq.create({})).finish())
    },

    // ==================== 聊天、跨服组队、系统、排行 ====================
    requestChatSend(channel: number, content: string) {
      this.sendMsg(
        proto.MsgId.MsgChatSendReq,
        proto.ChatSendReq.encode(proto.ChatSendReq.create({ channel, content })).finish(),
      )
    },

    requestChatHistory(channel = proto.ChatChannel.ChatWorld) {
      this.sendMsg(
        proto.MsgId.MsgChatHistoryReq,
        proto.ChatHistoryReq.encode(proto.ChatHistoryReq.create({ channel, limit: 40 })).finish(),
      )
    },

    requestTeamList(goalMapId = 0) {
      this.sendMsg(
        proto.MsgId.MsgTeamListReq,
        proto.TeamListReq.encode(proto.TeamListReq.create({ goalMapId })).finish(),
      )
    },

    requestTeamCreate(teamName: string, goalMapId = 3) {
      this.sendMsg(
        proto.MsgId.MsgTeamCreateReq,
        proto.TeamCreateReq.encode(proto.TeamCreateReq.create({ teamName, goalMapId })).finish(),
      )
    },

    requestTeamJoin(teamId: string) {
      this.sendMsg(
        proto.MsgId.MsgTeamJoinReq,
        proto.TeamJoinReq.encode(proto.TeamJoinReq.create({ teamId: Number(teamId) })).finish(),
      )
    },

    requestTeamLeave() {
      this.sendMsg(proto.MsgId.MsgTeamLeaveReq, proto.TeamLeaveReq.encode(proto.TeamLeaveReq.create({})).finish())
    },

    requestTeamKick(targetRoleId: string) {
      this.sendMsg(
        proto.MsgId.MsgTeamKickReq,
        proto.TeamKickReq.encode(proto.TeamKickReq.create({ targetRoleId: Number(targetRoleId) })).finish(),
      )
    },

    requestTeamTransferLeader(targetRoleId: string) {
      this.sendMsg(
        proto.MsgId.MsgTeamTransferLeaderReq,
        proto.TeamTransferLeaderReq.encode(
          proto.TeamTransferLeaderReq.create({ targetRoleId: Number(targetRoleId) }),
        ).finish(),
      )
    },

    requestTeamInvite(targetRoleId: string, targetSectorId: number) {
      this.sendMsg(
        proto.MsgId.MsgTeamInviteReq,
        proto.TeamInviteReq.encode(
          proto.TeamInviteReq.create({ targetRoleId: Number(targetRoleId), targetSectorId }),
        ).finish(),
      )
    },

    requestRespondInvite(teamId: string, accept: boolean) {
      this.sendMsg(
        proto.MsgId.MsgTeamRespondInviteReq,
        proto.TeamRespondInviteReq.encode(
          proto.TeamRespondInviteReq.create({ teamId: Number(teamId), accept }),
        ).finish(),
      )
      this.pendingInvite = null
    },

    requestQuestClaim(questId: number) {
      this.sendMsg(
        proto.MsgId.MsgQuestClaimReq,
        proto.QuestClaimReq.encode(proto.QuestClaimReq.create({ questId })).finish(),
      )
    },

    requestMailList() {
      this.sendMsg(proto.MsgId.MsgMailListReq, proto.MailListReq.encode(proto.MailListReq.create({})).finish())
    },

    requestMailClaim(mailId: string, claimAll: boolean) {
      this.sendMsg(
        proto.MsgId.MsgMailClaimReq,
        proto.MailClaimReq.encode(proto.MailClaimReq.create({ mailId: Number(mailId), claimAll })).finish(),
      )
    },

    requestMailDelete(mailId: string) {
      this.sendMsg(
        proto.MsgId.MsgMailDeleteReq,
        proto.MailDeleteReq.encode(proto.MailDeleteReq.create({ mailId: Number(mailId) })).finish(),
      )
    },

    requestSignInClaim() {
      this.sendMsg(
        proto.MsgId.MsgSignInClaimReq,
        proto.SignInClaimReq.encode(proto.SignInClaimReq.create({})).finish(),
      )
    },

    requestTitleEquip(titleId: number) {
      this.sendMsg(
        proto.MsgId.MsgTitleEquipReq,
        proto.TitleEquipReq.encode(proto.TitleEquipReq.create({ titleId })).finish(),
      )
    },

    requestRankList(rankId = 1) {
      this.rankId = rankId
      this.sendMsg(
        proto.MsgId.MsgRankListReq,
        proto.RankListReq.encode(proto.RankListReq.create({ rankId, limit: 30 })).finish(),
      )
    },

    openModal(modal: ActiveModal) {
      this.activeModal = modal
      if (modal === 'mail') this.requestMailList()
      if (modal === 'team') this.requestTeamList(0)
      if (modal === 'rank') this.requestRankList(this.rankId)
      if (modal === 'gm' && this.gmCommands.length === 0) this.requestGmList()
    },

    // ==================== 服务端下行消息总分发 ====================
    onServerMessage(msgId: number, body: Uint8Array) {
      const M = proto.MsgId
      switch (msgId) {
        case M.MsgHeartBeatResp: {
          const resp = proto.HeartBeatResp.decode(body)
          this.serverTimeOffset = toNum(resp.serverTime) - Date.now()
          break
        }
        case M.MsgGameTimeSyncPush: {
          const push = proto.GameTimeSyncPush.decode(body)
          this.serverTimeOffset = toNum(push.serverTime) - Date.now()
          this.pushToast('分布式逻辑时钟已同步更新', 'gold')
          break
        }
        case M.MsgAccountFailPush: {
          const push = proto.AccountFailPush.decode(body)
          this.connecting = false
          this.errorBanner = push.message || errorCodeText(push.code)
          break
        }
        case M.MsgAccountLogoutPush: {
          const push = proto.AccountLogoutPush.decode(body)
          this.errorBanner = push.message || '账号已被踢下线'
          this.logoutToLogin()
          break
        }
        case M.MsgAccountLoginResp: {
          const resp = proto.AccountLoginResp.decode(body)
          this.connecting = false
          this.accountId = resp.accountId
          this.currentSectorId = resp.sectorId
          this.currentSectorName = resp.sectorName || `${resp.sectorId}服`
          this.roles = resp.roles ?? []
          this.lastRoleId = toIdStr(resp.lastRoleId)
          this.stage = 'roleSelect'
          this.requestRandomName(1)
          break
        }
        case M.MsgRoleRandomNameResp: {
          const resp = proto.RoleRandomNameResp.decode(body)
          this.randomNameSuggestion = resp.nickname
          break
        }
        case M.MsgRoleCreateResp: {
          const resp = proto.RoleCreateResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          } else if (resp.role) {
            this.roles = [...this.roles, resp.role]
            this.pushToast(`角色【${resp.role.nickname}】创建成功！`, 'gold')
            this.requestRandomName(resp.role.heroId ?? 1)
          }
          break
        }
        case M.MsgRoleDeleteResp: {
          const resp = proto.RoleDeleteResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          } else {
            const delId = toIdStr(resp.roleId)
            this.roles = this.roles.filter((r) => toIdStr(r.roleId) !== delId)
            this.pushToast('角色已删除', 'info')
          }
          break
        }
        case M.MsgPlayerLoginResp: {
          const resp = proto.PlayerLoginResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
            break
          }
          this.player = resp.player ?? null
          this.isCrossServer = false
          this.connectedNodeId = resp.sectorId || this.currentSectorId
          this.serverTimeOffset = toNum(resp.serverTime) - Date.now()
          this.stage = 'world'
          this.requestChatHistory(proto.ChatChannel.ChatWorld)
          break
        }
        case M.MsgTransferLoginResp: {
          const resp = proto.TransferLoginResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.transferring = false
            this.transferHint = ''
            this.pushToast(errorCodeText(resp.code), 'warn')
            this.errorBanner = errorCodeText(resp.code)
            this.stage = 'login'
            break
          }
          this.player = resp.player ?? null
          this.isCrossServer = Boolean(resp.isCrossServer)
          if (resp.sectorId) {
            this.currentSectorId = resp.sectorId
            this.currentSectorName = `${resp.sectorId}服`
          }
          this.serverTimeOffset = toNum(resp.serverTime) - Date.now()
          this.stage = 'world'
          break
        }
        case M.MsgCrossTransferPush: {
          const push = proto.CrossTransferPush.decode(body)
          void this.performCrossTransfer(push)
          break
        }
        case M.MsgPlayerLoginFinishPush: {
          const push = proto.PlayerLoginFinishPush.decode(body)
          this.mapId = push.mapId
          this.mapIndex = toIdStr(push.mapIndex)
          this.lineId = push.lineId ?? 0
          this.isCrossMap = Boolean(push.isCrossMap)
          this.requestMapEnter()
          break
        }
        case M.MsgPlayerInfoPush: {
          const push = proto.PlayerInfoPush.decode(body)
          if (push.player) {
            this.player = push.player
          }
          break
        }
        case M.MsgPlayerDayChangedPush: {
          const push = proto.PlayerDayChangedPush.decode(body)
          this.serverTimeOffset = toNum(push.serverTime) - Date.now()
          if (push.player) {
            this.player = push.player
          }
          this.pushToast('玛法大陆已跨入新的一天，每日签到已刷新！', 'gold')
          break
        }
        case M.MsgMapEnterResp: {
          const resp = proto.MapEnterResp.decode(body)
          this.transferring = false
          this.transferHint = ''
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
            break
          }
          this.mapId = resp.mapId
          this.mapIndex = toIdStr(resp.mapIndex)
          this.lineId = resp.lineId ?? 0
          this.isCrossMap = Boolean(resp.isCross)
          this.linePanelOpen = false
          this.meEntityId = resp.meEntityId
          this.selectedTargetId = 0
          this.deadInfo = null
          this.bossStatus = resp.bossStatus && resp.bossStatus.monsterId ? resp.bossStatus : null
          const nextEntities: Record<number, LiveEntity> = {}
          for (const e of resp.entities ?? []) {
            const live = this.toLiveEntity(e)
            nextEntities[live.entityId] = live
          }
          this.entities = nextEntities
          break
        }
        case M.MsgMapEntityChangePush: {
          const push = proto.MapEntityChangePush.decode(body)
          for (const e of push.addEntities ?? []) {
            const live = this.toLiveEntity(e)
            this.entities[live.entityId] = live
          }
          for (const delId of push.delEntityIds ?? []) {
            delete this.entities[delId]
            if (this.selectedTargetId === delId) {
              this.selectedTargetId = 0
            }
          }
          break
        }
        case M.MsgMapMovePush: {
          const push = proto.MapMovePush.decode(body)
          const ent = this.entities[push.entityId]
          if (ent) {
            const nextPath = (push.path ?? []).map((p) => ({ x: p.x ?? 0, y: p.y ?? 0 }))
            const destX = nextPath.length > 0 ? nextPath[0].x : push.x
            const dx = destX - ent.x
            if (Math.abs(dx) > 1) {
              ent.facing = dx < 0 ? -1 : 1
            }
            ent.x = push.x
            ent.y = push.y
            ent.path = nextPath
          }
          break
        }
        case M.MsgMapUseSkillResp: {
          const resp = proto.MapUseSkillResp.decode(body)
          const baseSkillId = resp.skillId ?? 0
          if (resp.code !== proto.ErrorCode.ErrOk) {
            if (resp.cdEndMillis && baseSkillId > 0) {
              this.skillCdEnds[baseSkillId] = toNum(resp.cdEndMillis)
            }
            this.pushToast(errorCodeText(resp.code), 'warn')
            break
          }
          if (baseSkillId > 0) {
            const cfg = getSkillConfig(baseSkillId)
            if (cfg && cfg.maxCharges > 1) {
              this.skillCharges[baseSkillId] = {
                charges: resp.chargesLeft ?? 0,
                recoverEndMillis: toNum(resp.chargeRecoverEndMillis),
              }
            } else if (toNum(resp.cdEndMillis) > 0) {
              this.skillCdEnds[baseSkillId] = toNum(resp.cdEndMillis)
            }
            if ((resp.comboNextSkillId ?? 0) > 0 && toNum(resp.comboExpireAtMillis) > 0) {
              this.skillCombos[baseSkillId] = {
                nextSkillId: resp.comboNextSkillId ?? 0,
                expireAtMillis: toNum(resp.comboExpireAtMillis),
              }
            } else {
              delete this.skillCombos[baseSkillId]
            }
          }
          break
        }
        case M.MsgMapInterruptSkillResp: {
          this.channelState = null
          break
        }
        case M.MsgMapSkillCastPush: {
          const push = proto.MapSkillCastPush.decode(body)
          const caster = this.entities[push.casterId]
          const skill = getSkillConfig(push.skillId)
          if (caster) {
            if (push.x && Math.abs(push.x - caster.x) > 2) {
              caster.facing = push.x < caster.x ? -1 : 1
            }
            const shape = skill?.selectShape ?? 2
            const params = skill?.shapeParams ?? []
            const toX = push.dirX || push.x || caster.x
            const toY = push.dirY || push.y || caster.y
            if (shape === 5) {
              this.addSpellVfx(push.skillId, push.casterId, caster.x, caster.y, toX, toY, params[0] ?? 220, 480, {
                kind: 'sector',
                angleDeg: params[1] ?? 120,
              })
            } else if (shape === 6) {
              this.addSpellVfx(push.skillId, push.casterId, caster.x, caster.y, toX, toY, params[0] ?? 420, 460, {
                kind: 'line',
                halfWidth: params[1] ?? 50,
              })
            } else if (shape === 7) {
              this.addSpellVfx(push.skillId, push.casterId, caster.x, caster.y, caster.x, caster.y, params[1] ?? 280, 620, {
                kind: 'ring',
                innerRadius: params[0] ?? 120,
              })
            } else if (push.isHit) {
              this.addSpellVfx(
                push.skillId,
                push.casterId,
                caster.x,
                caster.y,
                push.x || caster.x,
                push.y || caster.y,
                Math.max(70, params[0] ?? 95),
                520,
              )
            }
          }
          this.applySkillHits(push.hits ?? [], caster)
          break
        }
        case M.MsgMapSkillTickPush: {
          const push = proto.MapSkillTickPush.decode(body)
          const caster = this.entities[push.casterId]
          this.applySkillHits(push.hits ?? [], caster)
          break
        }
        case M.MsgMapSkillEffectPush: {
          const push = proto.MapSkillEffectPush.decode(body)
          const K = proto.SkillEffectKind
          const kind = push.kind ?? K.FxNone
          if (kind === K.FxProjectile) {
            this.addSpellVfx(
              push.skillId ?? 0,
              push.casterId ?? 0,
              push.fromX ?? 0,
              push.fromY ?? 0,
              push.toX ?? 0,
              push.toY ?? 0,
              18,
              Math.max(100, push.durationMs ?? 350),
              { kind: 'projectile' },
            )
          } else if (kind === K.FxChannelStart) {
            const dur = Math.max(400, push.durationMs ?? 3000)
            if (push.casterId === this.meEntityId) {
              this.channelState = { skillId: push.skillId ?? 0, startedAt: performance.now(), durationMs: dur }
            }
            this.addSpellVfx(
              push.skillId ?? 0,
              push.casterId ?? 0,
              push.fromX ?? 0,
              push.fromY ?? 0,
              push.toX ?? 0,
              push.toY ?? 0,
              480,
              dur,
              { kind: 'channel', halfWidth: 40 },
            )
          } else if (kind === K.FxChannelEnd) {
            if (push.casterId === this.meEntityId) {
              this.channelState = null
            }
            this.spellVfxList = this.spellVfxList.filter(
              (v) => !(v.kind === 'channel' && v.casterId === (push.casterId ?? 0)),
            )
          } else if (kind === K.FxZoneSpawn) {
            this.addSpellVfx(
              push.skillId ?? 0,
              push.casterId ?? 0,
              push.fromX ?? 0,
              push.fromY ?? 0,
              push.toX ?? push.fromX ?? 0,
              push.toY ?? push.fromY ?? 0,
              Math.max(60, push.radius ?? 160),
              Math.max(400, push.durationMs ?? 3000),
              { kind: 'zone', objectId: push.objectId ?? 0, friendly: Boolean(push.friendly) },
            )
          } else if (kind === K.FxZoneEnd) {
            const oid = push.objectId ?? 0
            if (oid > 0) {
              this.spellVfxList = this.spellVfxList.filter((v) => !(v.kind === 'zone' && v.objectId === oid))
            }
          } else if (kind === K.FxTrapSpawn) {
            this.addSpellVfx(
              push.skillId ?? 0,
              push.casterId ?? 0,
              push.fromX ?? 0,
              push.fromY ?? 0,
              push.toX ?? push.fromX ?? 0,
              push.toY ?? push.fromY ?? 0,
              Math.max(50, push.radius ?? 80),
              Math.max(1000, push.durationMs ?? 15000),
              { kind: 'trap', objectId: push.objectId ?? 0 },
            )
          } else if (kind === K.FxTrapTrigger || kind === K.FxTrapEnd) {
            const oid = push.objectId ?? 0
            if (oid > 0) {
              this.spellVfxList = this.spellVfxList.filter((v) => !(v.kind === 'trap' && v.objectId === oid))
            }
            if (kind === K.FxTrapTrigger) {
              this.addSpellVfx(
                push.skillId ?? 0,
                push.casterId ?? 0,
                push.fromX ?? 0,
                push.fromY ?? 0,
                push.toX ?? push.fromX ?? 0,
                push.toY ?? push.fromY ?? 0,
                Math.max(80, push.radius ?? 160),
                600,
                { kind: 'trapTrigger' },
              )
            }
          } else if (kind === K.FxChain) {
            const pts = (push.points ?? []).map((p) => ({ x: p.x ?? 0, y: p.y ?? 0 }))
            this.addSpellVfx(push.skillId ?? 0, push.casterId ?? 0, 0, 0, 0, 0, 0, Math.max(350, push.durationMs ?? 450), {
              kind: 'chain',
              points: pts,
            })
          } else if (kind === K.FxDisplace) {
            this.addSpellVfx(
              push.skillId ?? 0,
              push.casterId ?? 0,
              push.fromX ?? 0,
              push.fromY ?? 0,
              push.toX ?? 0,
              push.toY ?? 0,
              0,
              380,
              { kind: 'displace' },
            )
          }
          break
        }
        case M.MsgMapBuffChangePush: {
          const push = proto.MapBuffChangePush.decode(body)
          const ent = this.entities[push.entityId]
          if (ent) {
            const Op = proto.BuffChangeOp
            for (const ch of push.changes ?? []) {
              const instId = ch.buffInstanceId ?? 0
              const cfgId = ch.buffConfigId ?? 0
              const buffCfg = getBuffConfig(cfgId)
              if (ch.op === Op.BuffOpRemove) {
                ent.buffs = ent.buffs.filter((b) => b.buffInstanceId !== instId)
              } else {
                const nextBuff: LiveBuff = {
                  buffInstanceId: instId,
                  buffConfigId: cfgId,
                  layer: ch.layer ?? 1,
                  expireAtMillis: toNum(ch.expireAtMillis),
                  sourceEntityId: ch.sourceEntityId ?? 0,
                  durationMs: ch.durationMs ?? 0,
                }
                const existingIdx = ent.buffs.findIndex((b) => b.buffInstanceId === instId)
                if (existingIdx >= 0) {
                  ent.buffs.splice(existingIdx, 1, nextBuff)
                } else {
                  ent.buffs.push(nextBuff)
                }
                if (ch.op === Op.BuffOpAdd && buffCfg && buffCfg.category !== 4) {
                  const col = buffCfg.category === 3 ? '#fbbf24' : buffCfg.category === 2 ? '#f87171' : '#38bdf8'
                  this.addFloatingText(ent.x, ent.y - 46, buffCfg.name, col, false)
                }
              }
            }
          }
          break
        }
        case M.MsgMapNumericSyncPush: {
          const push = proto.MapNumericSyncPush.decode(body)
          for (const st of push.entities ?? []) {
            const ent = this.entities[st.entityId ?? 0]
            if (ent) {
              ent.shield = st.shield ?? 0
              ent.shieldMax = st.shieldMax ?? 0
              ent.stateFlags = st.stateFlags ?? 0
              ent.moveSpeed = st.moveSpeed ?? ent.moveSpeed
              ent.stunned = (ent.stateFlags & 1) !== 0
            }
          }
          if ((push.panel ?? []).length > 0) {
            const nextPanel: Record<string, number> = {}
            for (const nv of push.panel ?? []) {
              if (nv.name) {
                nextPanel[nv.name] = nv.value ?? 0
              }
            }
            this.numericPanel = nextPanel
          }
          break
        }
        case M.MsgMapSkillStatePush: {
          const push = proto.MapSkillStatePush.decode(body)
          if (push.resetAll) {
            this.skillCdEnds = {}
            this.skillCharges = {}
            this.skillCombos = {}
          }
          for (const sk of push.skills ?? []) {
            const sid = sk.skillId ?? 0
            if (sid <= 0) continue
            this.skillCdEnds[sid] = toNum(sk.cdEndMillis)
            if ((sk.charges ?? 0) > 0 || toNum(sk.chargeRecoverEndMillis) > 0) {
              this.skillCharges[sid] = {
                charges: sk.charges ?? 0,
                recoverEndMillis: toNum(sk.chargeRecoverEndMillis),
              }
            }
          }
          break
        }
        case M.MsgMapEntityStatPush: {
          const push = proto.MapEntityStatPush.decode(body)
          const ent = this.entities[push.entityId]
          if (ent) {
            ent.hp = push.hp
            ent.hpMax = push.hpMax
            if (push.level > 0) ent.level = push.level
            ent.titleId = push.titleId
            ent.weaponId = push.weaponId
          }
          if (push.entityId === this.meEntityId && this.player) {
            this.player.hp = push.hp
            this.player.hpMax = push.hpMax
            this.player.mp = push.mp
            this.player.mpMax = push.mpMax
          }
          break
        }
        case M.MsgMapSwitchPush: {
          const push = proto.MapSwitchPush.decode(body)
          this.mapId = push.mapId
          this.mapIndex = toIdStr(push.mapIndex)
          this.lineId = push.lineId ?? 0
          this.isCrossMap = Boolean(push.isCross)
          this.linePanelOpen = false
          this.copyMatchingDoorId = 0
          this.deadInfo = null
          if (push.reason) {
            this.pushToast(push.reason, 'gold')
          }
          this.requestMapEnter()
          break
        }
        case M.MsgMapLineListResp: {
          this.lineListLoading = false
          const resp = proto.MapLineListResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
            break
          }
          this.mapLines = resp.lines ?? []
          this.mapLineMax = resp.maxLines ?? 0
          if ((resp.currentLineId ?? 0) > 0 && resp.mapId === this.mapId) {
            this.lineId = resp.currentLineId ?? this.lineId
          }
          break
        }
        case M.MsgMapSwitchLineResp: {
          const resp = proto.MapSwitchLineResp.decode(body)
          if (resp.cdEndMillis) {
            this.lineSwitchCdEndMillis = toNum(resp.cdEndMillis)
          }
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          }
          break
        }
        case M.MsgMapCopyMatchStartResp: {
          const resp = proto.MapCopyMatchStartResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          } else {
            this.copyMatchingDoorId = resp.doorId
            this.pushToast('已加入【魔龙巢穴】跨服匹配队列（满2人秒开，6秒超时自动开启）', 'gold')
          }
          break
        }
        case M.MsgMapCopyMatchCancelResp: {
          this.copyMatchingDoorId = 0
          this.pushToast('已取消跨服副本匹配', 'info')
          break
        }
        case M.MsgMapCopyMatchSuccessPush: {
          this.copyMatchingDoorId = 0
          this.pushToast('跨服副本匹配成功！正在进入魔龙巢穴...', 'gold')
          break
        }
        case M.MsgMapBossStatusPush: {
          this.bossStatus = proto.MapBossStatusPush.decode(body)
          break
        }
        case M.MsgMapPlayerDeadPush: {
          this.deadInfo = proto.MapPlayerDeadPush.decode(body)
          this.autoBattle = false
          break
        }
        case M.MsgMapRespawnResp: {
          const resp = proto.MapRespawnResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          } else {
            this.deadInfo = null
            this.pushToast('复活成功！满血重返沙场！', 'gold')
          }
          break
        }
        case M.MsgMapPickItemResp: {
          const resp = proto.MapPickItemResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          } else {
            const cfg = getItemConfig(resp.itemId)
            this.pushToast(`拾取【${cfg?.name ?? resp.itemId}】x${resp.num}`, cfg && cfg.quality >= 4 ? 'gold' : 'info')
          }
          break
        }
        case M.MsgMapInspectPlayerResp: {
          const resp = proto.MapInspectPlayerResp.decode(body)
          if (resp.code === proto.ErrorCode.ErrOk) {
            this.inspectedPlayer = resp
            this.activeModal = 'inspect'
          }
          break
        }
        case M.MsgBagEquipItemResp:
        case M.MsgBagDeleteItemResp:
        case M.MsgBagDropItemResp:
        case M.MsgSkillLearnResp:
        case M.MsgSkillEquipResp:
        case M.MsgSkillEquipBatchResp:
        case M.MsgSkillTogglePassiveResp:
        case M.MsgShopBuyResp:
        case M.MsgQuestClaimResp:
        case M.MsgTitleEquipResp: {
          const generic = proto.ShopBuyResp.decode(body)
          if (generic.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(generic.code), 'warn')
          } else if (msgId === M.MsgShopBuyResp) {
            this.pushToast('购买成功！', 'gold')
          } else if (msgId === M.MsgQuestClaimResp) {
            this.pushToast('任务奖励已领取！', 'gold')
          }
          break
        }
        case M.MsgUsePotionResp: {
          const resp = proto.UsePotionResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          } else if (this.meEntity) {
            this.addFloatingText(this.meEntity.x, this.meEntity.y - 36, `+${resp.recover}`, '#4ade80', false)
          }
          break
        }
        case M.MsgGmListResp: {
          const resp = proto.GmListResp.decode(body)
          if (resp.code === proto.ErrorCode.ErrOk) {
            this.gmCommands = resp.commands ?? []
          }
          break
        }
        case M.MsgGmCommandResp: {
          const resp = proto.GmCommandResp.decode(body)
          this.gmOutput = resp.output || errorCodeText(resp.code)
          this.gmHelp = resp.help || ''
          this.pushToast(this.gmOutput, resp.code === proto.ErrorCode.ErrOk ? 'gold' : 'warn')
          break
        }
        case M.MsgChatSendResp: {
          const resp = proto.ChatSendResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          }
          break
        }
        case M.MsgChatHistoryResp: {
          const resp = proto.ChatHistoryResp.decode(body)
          this.chatMessages = resp.messages ?? []
          break
        }
        case M.MsgChatMessagePush: {
          const push = proto.ChatMessagePush.decode(body)
          if (push.message) {
            this.chatMessages = [...this.chatMessages.slice(-79), push.message]
          }
          break
        }
        case M.MsgSystemMarqueePush: {
          const push = proto.SystemMarqueePush.decode(body)
          const id = this.nextToastId++
          this.marquees = [...this.marquees.slice(-4), { id, text: push.text, category: push.category }]
          this.pushToast(push.text, 'gold')
          break
        }
        case M.MsgTeamListResp: {
          const resp = proto.TeamListResp.decode(body)
          this.teamList = resp.teams ?? []
          break
        }
        case M.MsgTeamCreateResp:
        case M.MsgTeamJoinResp:
        case M.MsgTeamRespondInviteResp: {
          const resp = proto.TeamCreateResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          } else if (resp.team) {
            this.team = resp.team
          }
          break
        }
        case M.MsgTeamLeaveResp:
        case M.MsgTeamKickResp:
        case M.MsgTeamTransferLeaderResp:
        case M.MsgTeamInviteResp: {
          const resp = proto.TeamLeaveResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          } else if (msgId === M.MsgTeamInviteResp) {
            this.pushToast('已发送跨服组队邀请！', 'gold')
          }
          break
        }
        case M.MsgTeamUpdatePush: {
          const push = proto.TeamUpdatePush.decode(body)
          this.team = push.inTeam ? (push.team ?? null) : null
          if (push.reason) {
            this.pushToast(push.reason, 'gold')
          }
          break
        }
        case M.MsgTeamInvitePush: {
          this.pendingInvite = proto.TeamInvitePush.decode(body)
          this.pushToast(`收到来自 [${this.pendingInvite.inviterSectorId}服]${this.pendingInvite.inviterName} 的组队邀请`, 'gold')
          break
        }
        case M.MsgMailListResp: {
          const resp = proto.MailListResp.decode(body)
          this.mails = resp.mails ?? []
          break
        }
        case M.MsgMailNewPush: {
          const push = proto.MailNewPush.decode(body)
          if (push.mail) {
            this.mails = [push.mail, ...this.mails]
            this.pushToast(`收到新邮件：【${push.mail.title}】`, 'gold')
          }
          break
        }
        case M.MsgMailClaimResp: {
          const resp = proto.MailClaimResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          } else {
            this.pushToast(`成功领取 ${resp.claimedIds.length} 封邮件附件！`, 'gold')
            this.requestMailList()
          }
          break
        }
        case M.MsgMailDeleteResp: {
          const resp = proto.MailDeleteResp.decode(body)
          if (resp.code === proto.ErrorCode.ErrOk) {
            const delId = toIdStr(resp.mailId)
            this.mails = this.mails.filter((m) => toIdStr(m.mailId) !== delId)
          }
          break
        }
        case M.MsgSignInClaimResp: {
          const resp = proto.SignInClaimResp.decode(body)
          if (resp.code !== proto.ErrorCode.ErrOk) {
            this.pushToast(errorCodeText(resp.code), 'warn')
          } else {
            this.pushToast(`第 ${resp.rewardDay} 天签到成功！奖励已发放！`, 'gold')
          }
          break
        }
        case M.MsgQuestUpdatePush: {
          const push = proto.QuestUpdatePush.decode(body)
          if (this.player) {
            this.player.quests = push.quests ?? []
          }
          break
        }
        case M.MsgRankListResp: {
          this.rankData = proto.RankListResp.decode(body)
          break
        }
        default:
          break
      }
    },

    applySkillHits(hits: proto.ISkillHitEffect[], caster?: LiveEntity) {
      for (const hit of hits) {
        const target = this.entities[hit.targetEntityId ?? 0]
        if (!target) continue
        const offset = (Math.random() - 0.5) * 18
        if (hit.isImmune) {
          this.addFloatingText(target.x + offset, target.y - 40, '免疫', '#fde68a', false)
          continue
        }
        if (hit.isDodge) {
          this.addFloatingText(target.x + offset, target.y - 36, '闪避', '#cbd5e1', false)
          continue
        }
        target.hp = hit.hpAfter ?? target.hp
        if (hit.isHeal) {
          if ((hit.value ?? 0) > 0) {
            this.addFloatingText(target.x + offset, target.y - 38, `+${hit.value}`, '#4ade80', false)
          }
        } else {
          target.hurtFlashUntil = performance.now() + 200
          if ((hit.absorbed ?? 0) > 0) {
            this.addFloatingText(target.x + offset, target.y - 52, `盾吸收 ${hit.absorbed}`, '#38bdf8', false)
          }
          if ((hit.value ?? 0) > 0) {
            const dmgType = hit.damageType ?? 1
            const baseCol = hit.isReflect
              ? '#fb923c'
              : dmgType === 3
                ? '#facc15'
                : dmgType === 2
                  ? '#c084fc'
                  : '#f8fafc'
            const prefix = hit.isReflect ? '反伤 ' : hit.isCrit ? '暴击 ' : dmgType === 3 ? '真伤 ' : ''
            this.addFloatingText(
              target.x + offset,
              target.y - (hit.isCrit ? 46 : 34),
              `${prefix}-${hit.value}${hit.isCrit ? '!' : ''}`,
              hit.isCrit ? '#ffb703' : baseCol,
              Boolean(hit.isCrit),
            )
          }
          if ((hit.lifesteal ?? 0) > 0 && caster) {
            this.addFloatingText(caster.x + 14, caster.y - 34, `吸血 +${hit.lifesteal}`, '#34d399', false)
          }
        }
      }
    },

    toLiveEntity(e: proto.IMapEntity): LiveEntity {
      const stateFlags = e.stateFlags ?? 0
      return {
        entityId: e.entityId ?? 0,
        type: e.type ?? 0,
        x: e.x ?? 0,
        y: e.y ?? 0,
        path: (e.path ?? []).map((p) => ({ x: p.x ?? 0, y: p.y ?? 0 })),
        roleId: toIdStr(e.roleId),
        sectorId: e.sectorId ?? 1,
        heroId: e.heroId ?? 1,
        monsterId: e.monsterId ?? 0,
        itemId: e.itemId ?? 0,
        itemNum: e.itemNum ?? 1,
        name: e.name ?? '',
        level: e.level ?? 1,
        hp: e.hp ?? 1,
        hpMax: e.hpMax ?? 1,
        titleId: e.titleId ?? 0,
        weaponId: e.weaponId ?? 0,
        teamId: toIdStr(e.teamId),
        stunned: Boolean(e.stunned) || (stateFlags & 1) !== 0,
        shield: e.shield ?? 0,
        shieldMax: e.shieldMax ?? 0,
        stateFlags,
        moveSpeed: e.moveSpeed ?? 285,
        ownerEntityId: e.ownerEntityId ?? 0,
        summonId: e.summonId ?? 0,
        buffs: (e.buffs ?? []).map((b) => ({
          buffInstanceId: b.buffInstanceId ?? 0,
          buffConfigId: b.buffConfigId ?? 0,
          layer: b.layer ?? 1,
          expireAtMillis: toNum(b.expireAtMillis),
          sourceEntityId: b.sourceEntityId ?? 0,
          durationMs: b.durationMs ?? 0,
        })),
        facing: 1,
        shieldUntil: 0,
        hurtFlashUntil: 0,
      }
    },
  },
})
