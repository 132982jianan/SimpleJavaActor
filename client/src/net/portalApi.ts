export interface IServerItem {
  sectorId: number
  sectorName: string
  status: number
  online: boolean
  ip: string
  port: number
}

export interface IServerListResponse {
  servers: IServerItem[]
  crossReady: boolean
}

export async function fetchServerList(portalBaseUrl = ''): Promise<IServerListResponse> {
  const base = portalBaseUrl.trim().replace(/\/+$/, '')
  const url = base ? `${base}/servers` : '/servers'
  const response = await fetch(url, { method: 'GET' })
  if (!response.ok) {
    throw new Error(`请求 Portal 区服列表失败: HTTP ${response.status}`)
  }
  const data = (await response.json()) as IServerListResponse
  return {
    servers: Array.isArray(data.servers) ? data.servers : [],
    crossReady: Boolean(data.crossReady),
  }
}

export function buildServerWsUrl(server: IServerItem): string {
  const host = server.ip.includes(':') && !server.ip.startsWith('[') ? `[${server.ip}]` : server.ip
  return `ws://${host}:${server.port}/ws`
}
