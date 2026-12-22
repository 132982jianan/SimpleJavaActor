import { proto } from '../proto/game_proto'
import { CryptClientCodec } from './cryptClientCodec'

export type MsgListener = (msgId: number, body: Uint8Array) => void

export class GameSocket {
  private static readonly HEARTBEAT_INTERVAL_MS = 5_000

  private ws: WebSocket | null = null
  private codec: CryptClientCodec | null = null
  private heartbeatTimer: number | null = null
  private heartbeatWorker: Worker | null = null
  private heartbeatWorkerUrl: string | null = null
  private listeners: Set<MsgListener> = new Set()
  private closeListeners: Set<(reason: string) => void> = new Set()

  public onMessage(listener: MsgListener): () => void {
    this.listeners.add(listener)
    return () => {
      this.listeners.delete(listener)
    }
  }

  public onClose(listener: (reason: string) => void): () => void {
    this.closeListeners.add(listener)
    return () => {
      this.closeListeners.delete(listener)
    }
  }

  public connect(wsUrl: string): Promise<void> {
    this.disconnect()

    return new Promise((resolve, reject) => {
      let settled = false
      const codec = new CryptClientCodec()
      this.codec = codec

      const ws = new WebSocket(wsUrl)
      ws.binaryType = 'arraybuffer'
      this.ws = ws

      ws.onopen = () => {
        try {
          const handshakeFrame = codec.createHandshakeFrame()
          ws.send(handshakeFrame)
        } catch (err) {
          if (!settled) {
            settled = true
            reject(err)
          }
          ws.close()
        }
      }

      ws.onmessage = (event: MessageEvent) => {
        if (!(event.data instanceof ArrayBuffer)) {
          return
        }
        try {
          const chunk = new Uint8Array(event.data)
          const { handshakeJustFinished, payloads } = codec.feedChunk(chunk)
          if (handshakeJustFinished && !settled) {
            settled = true
            this.startHeartbeat()
            resolve()
          }
          for (const rawClientMsg of payloads) {
            const clientMsg = proto.ClientMsg.decode(rawClientMsg)
            const msgId = clientMsg.msgId ?? 0
            const body = clientMsg.body ?? new Uint8Array(0)
            for (const fn of this.listeners) {
              fn(msgId, body)
            }
          }
        } catch (err) {
          if (!settled) {
            settled = true
            reject(err)
          }
          ws.close()
        }
      }

      ws.onerror = () => {
        if (!settled) {
          settled = true
          reject(new Error(`WebSocket 连接失败: ${wsUrl}`))
        }
      }

      ws.onclose = (ev) => {
        this.stopHeartbeat()
        if (!settled) {
          settled = true
          reject(new Error(`WebSocket 在握手完成前关闭 (code=${ev.code})`))
        }
        for (const fn of this.closeListeners) {
          fn(ev.reason || `连接已断开 (code=${ev.code})`)
        }
      }
    })
  }

  public send(msgId: number, bodyBytes: Uint8Array = new Uint8Array(0)): void {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN || !this.codec?.isHandshakeDone()) {
      throw new Error('网络连接尚未就绪')
    }
    const packet = proto.ClientMsg.encode(
      proto.ClientMsg.create({
        msgId,
        body: bodyBytes,
      }),
    ).finish()
    const frame = this.codec.encodeFrame(packet)
    this.ws.send(frame)
  }

  public disconnect(): void {
    this.stopHeartbeat()
    if (this.ws) {
      const old = this.ws
      this.ws = null
      old.onopen = null
      old.onmessage = null
      old.onerror = null
      old.onclose = null
      if (old.readyState === WebSocket.OPEN || old.readyState === WebSocket.CONNECTING) {
        old.close()
      }
    }
    this.codec = null
  }

  private sendHeartbeat(): void {
    if (this.ws && this.ws.readyState === WebSocket.OPEN && this.codec?.isHandshakeDone()) {
      const body = proto.HeartBeatReq.encode(
        proto.HeartBeatReq.create({ clientTime: Date.now() }),
      ).finish()
      this.send(proto.MsgId.MsgHeartBeatReq, body)
    }
  }

  private startFallbackHeartbeat(): void {
    if (this.heartbeatTimer !== null) {
      clearInterval(this.heartbeatTimer)
    }
    this.heartbeatTimer = window.setInterval(() => {
      this.sendHeartbeat()
    }, GameSocket.HEARTBEAT_INTERVAL_MS)
  }

  private startHeartbeat(): void {
    this.stopHeartbeat()
    if (typeof Worker !== 'undefined' && typeof Blob !== 'undefined' && typeof URL !== 'undefined') {
      try {
        const workerSource = [
          'let timer = null;',
          'self.onmessage = (e) => {',
          '  const data = e.data || {};',
          '  if (data.type === "start") {',
          '    if (timer !== null) clearInterval(timer);',
          '    timer = setInterval(() => self.postMessage("tick"), data.intervalMs);',
          '  } else if (data.type === "stop") {',
          '    if (timer !== null) { clearInterval(timer); timer = null; }',
          '  }',
          '};',
        ].join('\n')
        const blob = new Blob([workerSource], { type: 'application/javascript' })
        const workerUrl = URL.createObjectURL(blob)
        const worker = new Worker(workerUrl)
        this.heartbeatWorkerUrl = workerUrl
        this.heartbeatWorker = worker
        worker.onmessage = () => {
          this.sendHeartbeat()
        }
        worker.onerror = () => {
          this.stopHeartbeat()
          this.startFallbackHeartbeat()
        }
        worker.postMessage({ type: 'start', intervalMs: GameSocket.HEARTBEAT_INTERVAL_MS })
        return
      } catch {
        this.stopHeartbeat()
      }
    }
    this.startFallbackHeartbeat()
  }

  private stopHeartbeat(): void {
    if (this.heartbeatWorker) {
      this.heartbeatWorker.onmessage = null
      this.heartbeatWorker.onerror = null
      this.heartbeatWorker.terminate()
      this.heartbeatWorker = null
    }
    if (this.heartbeatWorkerUrl) {
      URL.revokeObjectURL(this.heartbeatWorkerUrl)
      this.heartbeatWorkerUrl = null
    }
    if (this.heartbeatTimer !== null) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }
}
