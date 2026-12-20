# 06. MongoDB、Redis、全局 ID 与脏存盘机制

## 1. MongoDB 集合封装（`mongodb-driver-sync` + POJO Codec）

在虚拟线程模型下直接使用 `mongodb-driver-sync` 同步驱动即可享受非阻塞调度性能：
- `Db` 统一维护 4 个核心集合：
  - `Global`（`DbGlobal`）：全局区服自增序列发号器；
  - `Account`（`DbAccount`）：账号记录与当前在线 `gameNodeId` 原子占位（`tryOccupyLogin` / `releaseLoginIfMatches`）；
  - `Player`（`DbPlayer`）：玩家主档案（昵称、积分、豆子、五子棋战绩 `GomokuPlayerStats`、跨天同步日 `lastModuleSyncDay`）；
  - `GomokuReplay`（`DbGomokuReplay`）：终局五子棋棋谱归档（按逻辑时间保留 72 小时，列表查询使用 `Projections.exclude("actions")` 避免拉取动作数组）。
- 自定义 `InstantCodec` 与 `LocalDateCodec` 保证时间字段在 BSON 中按原生 `DateTime`/ISO 格式准确序列化。

## 2. 5 分钟脏存盘与下线 5 次重试强落库

- 在线期间玩家主档由 `PlayerActor` 独占修改，绝不在每次资产变动时同步写库。
- `PlayerSaveManager` 在玩家上线时通过 `VirtualExecutors.scheduleAtFixedRate` 每 5 分钟向 `PlayerActor` 投递 `PlayerSaveProfileAsk`，在邮箱内比对 `lastSavedProfile` 快照仅变更时落库（Actor 关闭时自动取消定时任务）。
- 玩家下线或停服时调用 `saveProfileOnLogout`，强制落库且在 MongoDB 瞬断时最多重试 5 次。

## 3. Redis 同步命令与双维度排行榜（无 Lua 脚本）

- 底层采用 Lettuce 同步 `RedisCommands`，所有固定键前缀集中在 `RedisKeyEnum` 管理。
- **双维度排行榜**（`RankRedisService`）：按 `RankConfig` 维护 `rank:score`（积分榜）与 `rank:beans`（豆子榜）两个 ZSet 及元数据 Hash；编码分值采用同分先达成靠前策略，分值未变时保留首次达成时间。
- **在线快照与逻辑时间偏移**：记录 `online:player:{playerId}`、`online:game:{gameNodeId}` 以及 `game:time:offset`（后者为唯一允许使用 `RedisManager.tryLock` 的系统元数据场景）。

## 4. 全局自增 ID（`IdService`）

基于 `GlobalDb.incrementSeq`（MongoDB `findOneAndUpdate` `$inc` 原子自增）生成全局唯一的玩家 ID、房间 ID 与棋谱 ID（`SeqType`），重启不回退。
