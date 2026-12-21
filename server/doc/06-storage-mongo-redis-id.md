# 06. MongoDB、Redis、全局 ID 与脏存盘机制

## 1. MongoDB 集合封装（`mongodb-driver-sync` + POJO Codec）

在虚拟线程模型下直接使用 `mongodb-driver-sync` 同步驱动即可享受非阻塞调度性能：
- `Db` 按全局库（`mmo_global`）与 10 个独立区服库（`mmo_s1`~`mmo_s10`）维护核心集合：
  - `mmo_global.Global`（`DbGlobal`）：全集群自增序列发号器（跨服队伍 ID、跨服地图实例 ID）；
  - `mmo_global.Account`（`DbAccount`）：账号记录与当前在线 `gameNodeId` 原子占位（`tryOccupyLogin` / `releaseLoginIfMatches`）；
  - `mmo_s{1..10}.Global`（`DbGlobal`）：各区服角色与邮件自增 ID；
  - `mmo_s{1..10}.Role`（`DbRole`）：各区服物理隔离的传奇角色主档（单账号每服最多 3 角色，内嵌背包、5 槽装备、技能、任务、邮件、7 日签到、称号与跨天同步日 `lastModuleSyncDay`）。
- 自定义 `InstantCodec` 与 `LocalDateCodec` 保证时间字段在 BSON 中按原生 `DateTime`/ISO 格式准确序列化。

## 2. 5 分钟脏存盘与下线 5 次重试强落库

- 在线期间玩家主档由 `PlayerActor` 独占修改，绝不在每次资产变动时同步写库。
- `PlayerSaveManager` 在玩家上线时通过 `VirtualExecutors.scheduleAtFixedRate` 每 5 分钟向 `PlayerActor` 投递 `PlayerSaveProfileAsk`，在邮箱内比对 `lastSavedProfile` 快照仅变更时落库（Actor 关闭时自动取消定时任务）。
- 玩家下线或停服时调用 `saveProfileOnLogout`，强制落库且在 MongoDB 瞬断时最多重试 5 次。

## 3. Redis 同步命令与双维度排行榜（无 Lua 脚本）

- 底层采用 Lettuce 同步 `RedisCommands`，所有固定键前缀集中在 `RedisKeyEnum` 管理。
- **分服三维度排行榜**（`RankRedisService`）：按 `RankConfig` 与区服 `:s{sectorId}` 隔离维护 `战力榜`、`等级榜`、`财富榜` 三个 ZSet 及元数据 Hash；编码分值采用同分先达成靠前策略，分值未变时保留首次达成时间。
- **在线快照与逻辑时间偏移**：记录 `online:player:{playerId}`、`online:game:{gameNodeId}` 以及 `game:time:offset`（后者为唯一允许使用 `RedisManager.tryLock` 的系统元数据场景）。

## 4. 全局自增 ID（`IdService`）

基于 `GlobalDb.incrementSeq`（MongoDB `findOneAndUpdate` `$inc` 原子自增）生成全局或单服唯一的 `Role`、`Mail`、`Team`、`CrossMap` ID（`SeqType`），重启不回退。
