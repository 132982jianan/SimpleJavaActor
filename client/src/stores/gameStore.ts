import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { proto } from '../proto/game_proto'
import { GameSocket } from '../net/gameSocket'
import { fetchGameWsUrl } from '../net/portalApi'
import { decodeView, type ProtoView } from '../net/protoView'
import { errorCodeText } from '../net/errorText'
import { globalConfig } from '../config/globalConfig'
import { createReplayHistory } from './replayHistory'

export type SceneName = 'login' | 'lobby' | 'room'

const BOARD_CELLS = globalConfig.boardSize * globalConfig.boardSize

function toNum(v: number | { toNumber(): number } | null | undefined): number {
  if (v === null || v === undefined) {
    return 0
  }
  return typeof v === 'number' ? v : v.toNumber()
}

export const useGameStore = defineStore('game', () => {
  const socket = new GameSocket()

  const scene = ref<SceneName>('login')
  const connecting = ref(false)
  const portalUrl = ref('')
  const wsUrl = ref('')
  const accountId = ref('')
  const loginName = ref('')
  const myPlayer = ref<ProtoView<proto.IPlayerBrief> | null>(null)
  const serverTimeBase = ref(Date.now())
  const serverTimeSyncedAt = ref(performance.now())

  const toastMessage = ref('')
  const toastIsError = ref(false)
  let toastTimer: number | null = null

  // 匹配状态
  const isMatching = ref(false)
  const matchQueueSize = ref(0)

  // 五子棋房间状态
  const roomId = ref('')
  const myMatchedColor = ref<number>(proto.GomokuPieceColor.GomokuPieceNone)
  const roomPlayers = ref<ProtoView<proto.IGomokuRoomPlayerInfo>[]>([])
  const board = ref<number[]>(new Array(BOARD_CELLS).fill(0))
  const currentTurn = ref<number>(proto.GomokuPieceColor.GomokuPieceNone)
  const lastMove = ref<ProtoView<proto.IGomokuMoveRecord> | null>(null)
  const totalSteps = ref(0)
  const roomFinished = ref(false)
  const pendingDrawOfferBy = ref('')
  const incomingDrawOffer = ref<ProtoView<proto.IGomokuDrawOfferPush> | null>(null)
  const gameOverData = ref<ProtoView<proto.IGomokuGameOverPush> | null>(null)

  // 房间内聊天
  const roomChats = ref<ProtoView<proto.IChatMessage>[]>([])
  const hasChatUnread = ref(false)

  // 排行榜
  const rankType = ref<number>(proto.RankType.RankScore)
  const rankEntries = ref<ProtoView<proto.IRankEntry>[]>([])
  const myRank = ref(0)
  const myRankScore = ref(0)

  // 72 小时回放
  const replay = createReplayHistory(socket)

  const myPlayerId = computed(() => myPlayer.value?.playerId || '')
  const myRoomPlayer = computed(
    () => roomPlayers.value.find((p) => p.brief?.playerId === myPlayerId.value) || null,
  )
  const myColor = computed(() => myRoomPlayer.value?.color ?? myMatchedColor.value)
  const isMyTurn = computed(
    () =>
      scene.value === 'room' &&
      !roomFinished.value &&
      myColor.value !== proto.GomokuPieceColor.GomokuPieceNone &&
      myColor.value === currentTurn.value,
  )

  function currentLogicalTime(): number {
    return Math.round(serverTimeBase.value + (performance.now() - serverTimeSyncedAt.value))
  }

  function syncServerClock(serverTimeMillis: number) {
    if (!serverTimeMillis || serverTimeMillis <= 0) {
      return
    }
    serverTimeBase.value = serverTimeMillis
    serverTimeSyncedAt.value = performance.now()
    replay.clockChanged(serverTimeMillis)
  }

  function showToast(msg: string, isError = false) {
    toastMessage.value = msg
    toastIsError.value = isError
    if (toastTimer !== null) {
      clearTimeout(toastTimer)
    }
    toastTimer = window.setTimeout(() => {
      if (toastMessage.value === msg) {
        toastMessage.value = ''
      }
    }, 3500)
  }

  function resetRoomState() {
    roomId.value = ''
    myMatchedColor.value = proto.GomokuPieceColor.GomokuPieceNone
    roomPlayers.value = []
    board.value = new Array(BOARD_CELLS).fill(0)
    currentTurn.value = proto.GomokuPieceColor.GomokuPieceNone
    lastMove.value = null
    totalSteps.value = 0
    roomFinished.value = false
    pendingDrawOfferBy.value = ''
    incomingDrawOffer.value = null
    gameOverData.value = null
    roomChats.value = []
    hasChatUnread.value = false
  }

  function resetAllToLogin(reason?: string) {
    socket.disconnect()
    scene.value = 'login'
    connecting.value = false
    accountId.value = ''
    myPlayer.value = null
    isMatching.value = false
    matchQueueSize.value = 0
    resetRoomState()
    replay.close()
    if (reason) {
      showToast(reason, true)
    }
  }

  socket.onClose((reason) => {
    if (scene.value !== 'login') {
      resetAllToLogin(reason)
    }
  })

  socket.onMessage((msgId, body) => {
    const M = proto.MsgId
    switch (msgId) {
      case M.MsgHeartBeatResp: {
        const resp = proto.HeartBeatResp.decode(body)
        syncServerClock(toNum(resp.serverTime))
        break
      }
      case M.MsgGameTimeSyncPush: {
        const push = proto.GameTimeSyncPush.decode(body)
        syncServerClock(toNum(push.serverTime))
        showToast('服务端逻辑时间已同步更新')
        break
      }
      case M.MsgAccountFailPush: {
        const push = proto.AccountFailPush.decode(body)
        connecting.value = false
        showToast(push.message || errorCodeText(push.code), true)
        socket.disconnect()
        break
      }
      case M.MsgAccountLogoutPush: {
        const push = proto.AccountLogoutPush.decode(body)
        resetAllToLogin(push.message || '账号已下线')
        break
      }
      case M.MsgAccountLoginResp: {
        const resp = proto.AccountLoginResp.decode(body)
        accountId.value = resp.accountId
        const sectorId = resp.defaultSector?.sectorId || globalConfig.defaultSectorId
        socket.send(
          M.MsgPlayerLoginReq,
          proto.PlayerLoginReq.encode(proto.PlayerLoginReq.create({ sectorId })).finish(),
        )
        break
      }
      case M.MsgPlayerLoginResp: {
        const resp = decodeView(proto.PlayerLoginResp, body)
        connecting.value = false
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(errorCodeText(resp.code), true)
          socket.disconnect()
          return
        }
        myPlayer.value = resp.player ?? null
        syncServerClock(toNum(resp.serverTime))
        scene.value = 'lobby'
        break
      }
      case M.MsgPlayerLoginFinishPush: {
        const push = decodeView(proto.PlayerLoginFinishPush, body)
        if (push.inRoom && push.roomId) {
          roomId.value = push.roomId
          scene.value = 'room'
          showToast('检测到未结束的五子棋对局，正在恢复棋盘...')
        } else {
          scene.value = 'lobby'
          fetchRankList(rankType.value)
        }
        break
      }
      case M.MsgPlayerInfoPush: {
        const push = decodeView(proto.PlayerInfoPush, body)
        if (push.player) {
          myPlayer.value = push.player
        }
        break
      }
      case M.MsgPlayerDayChangedPush: {
        const push = decodeView(proto.PlayerDayChangedPush, body)
        syncServerClock(toNum(push.serverTime))
        if (push.player) {
          myPlayer.value = push.player
        }
        showToast('已进入新业务日，数据已同步')
        break
      }
      case M.MsgGomokuMatchStartResp: {
        const resp = proto.GomokuMatchStartResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          isMatching.value = false
          showToast(errorCodeText(resp.code), true)
          return
        }
        isMatching.value = true
        matchQueueSize.value = resp.queueSize
        if (myPlayer.value) {
          myPlayer.value = { ...myPlayer.value, beans: resp.remainBeans }
        }
        showToast(`已加入五子棋匹配队列（当前排队 ${resp.queueSize} 人）`)
        break
      }
      case M.MsgGomokuMatchCancelResp: {
        const resp = proto.GomokuMatchCancelResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(errorCodeText(resp.code), true)
          return
        }
        isMatching.value = false
        matchQueueSize.value = 0
        if (myPlayer.value) {
          myPlayer.value = { ...myPlayer.value, beans: resp.remainBeans }
        }
        showToast('已取消匹配并全额退还入场豆')
        break
      }
      case M.MsgGomokuMatchSuccessPush: {
        const push = decodeView(proto.GomokuMatchSuccessPush, body)
        isMatching.value = false
        matchQueueSize.value = 0
        roomId.value = push.roomId || ''
        if (push.myColor) {
          myMatchedColor.value = push.myColor
        }
        gameOverData.value = null
        incomingDrawOffer.value = null
        scene.value = 'room'
        showToast(`匹配成功！对手：${push.opponentName}`)
        break
      }
      case M.MsgGomokuRoomSnapshotPush: {
        const push = decodeView(proto.GomokuRoomSnapshotPush, body)
        roomId.value = push.roomId
        roomPlayers.value = push.players
        board.value = push.board.length === BOARD_CELLS ? [...push.board] : new Array(BOARD_CELLS).fill(0)
        currentTurn.value = push.currentTurn || proto.GomokuPieceColor.GomokuPieceBlack
        lastMove.value = push.lastMove && (push.lastMove.step ?? 0) > 0 ? push.lastMove : null
        totalSteps.value = push.totalSteps
        roomFinished.value = push.finished
        pendingDrawOfferBy.value = push.pendingDrawOfferBy
        roomChats.value = [...push.recentChats]
        if (pendingDrawOfferBy.value && pendingDrawOfferBy.value !== myPlayerId.value) {
          const opp = roomPlayers.value.find((p) => p.brief?.playerId === pendingDrawOfferBy.value)
          incomingDrawOffer.value = {
            roomId: push.roomId,
            fromPlayerId: pendingDrawOfferBy.value,
            fromNickname: opp?.brief?.nickname || pendingDrawOfferBy.value,
          }
        } else {
          incomingDrawOffer.value = null
        }
        scene.value = 'room'
        break
      }
      case M.MsgGomokuMoveResp: {
        const resp = proto.GomokuMoveResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(errorCodeText(resp.code), true)
        }
        break
      }
      case M.MsgGomokuMovePush: {
        const push = decodeView(proto.GomokuMovePush, body)
        if (push.move) {
          const idx = (push.move.y ?? 0) * globalConfig.boardSize + (push.move.x ?? 0)
          const nextBoard = [...board.value]
          nextBoard[idx] = push.move.color ?? 0
          board.value = nextBoard
          lastMove.value = push.move
          totalSteps.value = push.move.step ?? 0
        }
        currentTurn.value = push.nextTurn
        break
      }
      case M.MsgGomokuResignResp: {
        const resp = proto.GomokuResignResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(errorCodeText(resp.code), true)
        }
        break
      }
      case M.MsgGomokuDrawOfferResp: {
        const resp = proto.GomokuDrawOfferResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(errorCodeText(resp.code), true)
        } else {
          pendingDrawOfferBy.value = myPlayerId.value
          showToast('已向对手发送求和申请')
        }
        break
      }
      case M.MsgGomokuDrawOfferPush: {
        const push = decodeView(proto.GomokuDrawOfferPush, body)
        pendingDrawOfferBy.value = push.fromPlayerId
        if (push.fromPlayerId !== myPlayerId.value) {
          incomingDrawOffer.value = push
        }
        break
      }
      case M.MsgGomokuDrawRespondResp: {
        const resp = proto.GomokuDrawRespondResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(errorCodeText(resp.code), true)
        }
        break
      }
      case M.MsgGomokuDrawResultPush: {
        const push = decodeView(proto.GomokuDrawResultPush, body)
        pendingDrawOfferBy.value = ''
        incomingDrawOffer.value = null
        if (!push.accepted) {
          showToast('求和申请已被拒绝，对局继续')
        }
        break
      }
      case M.MsgGomokuPlayerStatusPush: {
        const push = decodeView(proto.GomokuPlayerStatusPush, body)
        roomPlayers.value = roomPlayers.value.map((p) =>
          p.brief?.playerId === push.playerId ? { ...p, online: push.online } : p,
        )
        break
      }
      case M.MsgGomokuGameOverPush: {
        const push = decodeView(proto.GomokuGameOverPush, body)
        roomFinished.value = true
        pendingDrawOfferBy.value = ''
        incomingDrawOffer.value = null
        gameOverData.value = push
        break
      }
      case M.MsgChatSendResp: {
        const resp = proto.ChatSendResp.decode(body)
        if (resp.code !== proto.ErrorCode.ErrOk) {
          showToast(errorCodeText(resp.code), true)
        }
        break
      }
      case M.MsgChatHistoryResp: {
        const resp = decodeView(proto.ChatHistoryResp, body)
        if (resp.code === proto.ErrorCode.ErrOk) {
          roomChats.value = [...resp.messages]
        }
        break
      }
      case M.MsgChatMessagePush: {
        const push = decodeView(proto.ChatMessagePush, body)
        if (push.message) {
          roomChats.value = [...roomChats.value, push.message].slice(-globalConfig.chatHistoryLimit)
          if (push.message.senderId !== myPlayerId.value) {
            hasChatUnread.value = true
          }
        }
        break
      }
      case M.MsgRankListResp: {
        const resp = decodeView(proto.RankListResp, body)
        if (resp.code === proto.ErrorCode.ErrOk) {
          rankType.value = resp.rankType
          rankEntries.value = [...resp.entries]
          myRank.value = resp.myRank
          myRankScore.value = toNum(resp.myScore)
        }
        break
      }
      case M.MsgGomokuReplayListResp: {
        replay.receiveList(body, currentLogicalTime())
        break
      }
      case M.MsgGomokuReplayPlayResp: {
        replay.receivePlay(body)
        break
      }
    }
  })

  async function login(name: string, customPortalUrl = '') {
    const trimmed = name.trim()
    if (!trimmed) {
      showToast('请输入账号昵称', true)
      return
    }
    connecting.value = true
    loginName.value = trimmed
    portalUrl.value = customPortalUrl
    try {
      const targetWsUrl = await fetchGameWsUrl(customPortalUrl)
      wsUrl.value = targetWsUrl
      await socket.connect(targetWsUrl)
      const body = proto.AccountLoginReq.encode(
        proto.AccountLoginReq.create({
          loginType: proto.LoginType.LoginDebug,
          loginName: trimmed,
          token: '',
        }),
      ).finish()
      socket.send(proto.MsgId.MsgAccountLoginReq, body)
    } catch (err) {
      connecting.value = false
      showToast(err instanceof Error ? err.message : String(err), true)
    }
  }

  function logout() {
    resetAllToLogin('已主动退出登录')
  }

  function startMatch() {
    socket.send(proto.MsgId.MsgGomokuMatchStartReq)
  }

  function cancelMatch() {
    socket.send(proto.MsgId.MsgGomokuMatchCancelReq)
  }

  function makeMove(x: number, y: number) {
    socket.send(
      proto.MsgId.MsgGomokuMoveReq,
      proto.GomokuMoveReq.encode(proto.GomokuMoveReq.create({ x, y })).finish(),
    )
  }

  function resignGame() {
    socket.send(proto.MsgId.MsgGomokuResignReq)
  }

  function offerDraw() {
    socket.send(proto.MsgId.MsgGomokuDrawOfferReq)
  }

  function respondDraw(accept: boolean) {
    incomingDrawOffer.value = null
    socket.send(
      proto.MsgId.MsgGomokuDrawRespondReq,
      proto.GomokuDrawRespondReq.encode(proto.GomokuDrawRespondReq.create({ accept })).finish(),
    )
  }

  function leaveFinishedRoom() {
    resetRoomState()
    scene.value = 'lobby'
    fetchRankList(rankType.value)
  }

  function sendRoomChat(content: string) {
    const trimmed = content.trim()
    if (!trimmed) {
      return
    }
    socket.send(
      proto.MsgId.MsgChatSendReq,
      proto.ChatSendReq.encode(
        proto.ChatSendReq.create({
          channel: proto.ChatChannel.ChatRoom,
          content: trimmed,
        }),
      ).finish(),
    )
  }

  function fetchRoomChatHistory() {
    socket.send(
      proto.MsgId.MsgChatHistoryReq,
      proto.ChatHistoryReq.encode(
        proto.ChatHistoryReq.create({
          channel: proto.ChatChannel.ChatRoom,
        }),
      ).finish(),
    )
  }

  function clearChatUnread() {
    hasChatUnread.value = false
  }

  function fetchRankList(type: number = proto.RankType.RankScore, topN = 20) {
    rankType.value = type
    socket.send(
      proto.MsgId.MsgRankListReq,
      proto.RankListReq.encode(proto.RankListReq.create({ rankType: type, topN })).finish(),
    )
  }

  return {
    scene,
    connecting,
    portalUrl,
    wsUrl,
    accountId,
    loginName,
    myPlayer,
    myPlayerId,
    toastMessage,
    toastIsError,
    isMatching,
    matchQueueSize,
    roomId,
    roomPlayers,
    myRoomPlayer,
    myColor,
    board,
    currentTurn,
    lastMove,
    totalSteps,
    roomFinished,
    isMyTurn,
    pendingDrawOfferBy,
    incomingDrawOffer,
    gameOverData,
    roomChats,
    hasChatUnread,
    rankType,
    rankEntries,
    myRank,
    myRankScore,
    replay,
    currentLogicalTime,
    showToast,
    login,
    logout,
    startMatch,
    cancelMatch,
    makeMove,
    resignGame,
    offerDraw,
    respondDraw,
    leaveFinishedRoom,
    sendRoomChat,
    fetchRoomChatHistory,
    clearChatUnread,
    fetchRankList,
  }
})

if (import.meta.hot) {
  import.meta.hot.accept(() => {
    window.location.reload()
  })
}
