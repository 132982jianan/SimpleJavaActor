# 07. 环境分层配置与 Luban 策划表热重载

## 1. 环境分层配置（`ConfigLoader`）

`conf/{mongo,nacos,net,redis}.yml` 随包内置于 `server/common/src/main/resources/conf/`，运行时按以下优先级自动合并：
1. 容器/进程环境变量（最高优先级，如 `RPC_CONFIG_PRIVATE_IP`、`RPC_CONFIG_PUBLIC_IP`、`RPC_CONFIG_PORT_OFFSET`）
2. Nacos 配置中心对应配置（`mongo_default.yml` / `redis_default.yml` / `net_default.yml`）
3. 随包内置默认 YAML 文件（兜底）

## 2. Luban 4.11.0 策划表导出与 6 个配置模块

`excel/` 目录内置自包含的 Luban 4.11.0（`.NET 8`）工具链与精简后的五子棋/排行榜表：
- `GlobalConfig.xlsx`（竖表全局常量：`boardSize=15`、`matchEntryFee=50`、`initBeans=1000`、`initScore=1000`、`scoreWinDelta=10`、`scoreLoseDelta=-10`、`scoreDrawDelta=0`、`winRewardBeans=0`、`drawRefundBeans=0`、`chatHistoryLimit=50`、`chatMaxContentLen=200`、`defaultSectorId=1`、`defaultSectorName="1服"`）
- `RankConfig.xlsx`（积分榜 `rankId=1`、豆子榜 `rankId=2`）

双击或运行 `excel/导出配置.bat` 即可一键生成：
- 服务端 Java 代码：`server/common/src/main/java/game/common/xls/`
- 服务端 JSON：`server/common/src/main/resources/config/json/`
- 客户端 TS/JSON：`client/src/config/gen/schema.ts` 与 `client/src/config/json/`

全部 6 个 `IConfigModule` 统一归属 `server/common`（`GlobalConfigModule`、`AccountConfigModule`、`PlayerConfigModule`、`GomokuConfigModule`、`ChatConfigModule`、`RankConfigModule`），保证 `game`/`center`/`room`/`insight` 读取完全一致的配置视图。

## 3. 全集群热重载与失败回滚

通过 Insight 控制台点击「全服热重载配置」（`POST /api/config/reload`）：
1. Insight 通过 `Cluster.callAllDaemon` 向所有在线节点下发 `DaemonReloadConfigAsk`；
2. 每个节点的 `ConfigManager` 重新解析 `config/json/` 并逐一验证所有 `IConfigModule`；
3. 若任意模块校验失败，保持旧 `volatile` 快照不变并返回错误原因，杜绝半截生效。
