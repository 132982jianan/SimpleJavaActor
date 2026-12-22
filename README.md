# SimpleJavaActor · 沙城霸业（5 服分布式传奇 MMORPG）

> 基于纯 **Java 25 LTS 虚拟线程（Virtual Threads，含 JEP 491 消除 `synchronized` Pinning）+ `BlockingQueue` 邮箱 + 同步阻塞 I/O** 构建的 **5 服一服一进程分布式热血传奇 MMORPG 服务端与 Vue 3 Canvas 2D 客户端**（支持静态大世界与跨服公共地图动态分线）。

[![Java](https://img.shields.io/badge/Java-25%20LTS-orange.svg)](https://openjdk.org/projects/jdk/25/)
[![Gradle](https://img.shields.io/badge/Gradle-9.2.0-02303A.svg)](https://gradle.org/)
[![Netty](https://img.shields.io/badge/Netty-4.1.112-green.svg)](https://netty.io/)
[![gRPC](https://img.shields.io/badge/gRPC--Java-1.68.1-244c5a.svg)](https://grpc.io/)
[![Vue 3](https://img.shields.io/badge/Vue-3.5-42b883.svg)](https://vuejs.org/)

> [!IMPORTANT]
> ### 🔥 欢迎加入技术交流 QQ 群
>
> [![点击一键加入 QQ 交流群](https://img.shields.io/badge/%E7%82%B9%E5%87%BB%E4%B8%80%E9%94%AE%E5%8A%A0%E5%85%A5%20QQ%20%E4%BA%A4%E6%B5%81%E7%BE%A4-1134247984-FF5722?style=for-the-badge&logo=qq&logoColor=white&labelColor=12B7F5)](https://qm.qq.com/q/JaZyZ28ywW)
> &nbsp;
> ![作者 QQ](https://img.shields.io/badge/%E4%BD%9C%E8%80%85%20QQ-1072772483-24292F?style=for-the-badge&logo=qq&logoColor=white&labelColor=EB1923)
>
> - **官方 QQ 交流群**：**[👉 点击这里一键加入「SimpleKtActor分布式游戏服务器」（群号：`1134247984`）](https://qm.qq.com/q/JaZyZ28ywW)**
> - **作者 QQ**：**`1072772483`**（欢迎交流游戏服务端架构、Actor 模型设计与本地部署问题）

---

## 系统架构总览（5 类节点 · 5 服一服一进程 · 地图分线 · 独立跨服 Map）

```text
                    ┌────────────────────────────────────────┐
                    │   Vue 3 + Canvas 2D 暗黑鎏金传奇客户端  │
                    └──────┬──────────────────────────┬──────┘
         HTTP GET /servers │                          │ WS /ws (RSA+AES + Protobuf)
                           ▼                          ▼
                    ┌─────────────┐   ┌──────────────────────────────────────┐
                    │   Portal    │   │  Game ×5（一服一进程：1服 ~ 5服）      │
                    │ HTTP: 20000 │   │  WS: 20100~20104 | RPC: 21200~21204  │
                    └─────────────┘   │  Session / Account / Player Actor    │
                                      │  LocalMapActor (map1/map2 多分线)    │
                                      │  独立库: MongoDB mmo_s1 ~ mmo_s5     │
                                      └──────────┬───────────────┬───────────┘
                                                 │ gRPC          │ gRPC
                                                 ▼               ▼
                           ┌──────────────────────────┐  ┌──────────────────────────────┐
                           │     Center (单实例)       │  │      Map (独立跨服地图服)     │
                           │     RPC: 21300           │  │      RPC: 21400+             │
                           │  TeamActor (跨服组队/换队长)│  │  CrossMapActor:              │
                           │  CrossMatchActor (跨服副本)│  │   - map4 沙巴克跨服秘境(常驻) │
                           │  CenterPlayerService      │  │   - map3 魔龙巢穴(动态副本)   │
                           └──────────────────────────┘  └──────────────────────────────┘
                                                 ▲
                    ┌────────────────┐  gRPC     │ DaemonRpcService (全集群广播)
                    │ Insight + Web  ├───────────┴──► 分布式逻辑时钟 / 11容器状态巡检 / Luban热重载
                    │  HTTP: 20900   │
                    └────────────────┘
                       底层依赖：Nacos 3.1.0 · MongoDB 5.0 (mmo_global + mmo_s1~s5) · Redis 7.0
```

---

## 核心玩法与工程特性

- **5 服一服一进程 + 物理数据隔离**：
  - `Portal` 通过 `GET /servers` 聚合 Nacos 在线状态返回 **`1服` ~ `5服`** 列表与状态（流畅/维护）；
  - 每服独立进程（`game1`~`game5`）、独立 MongoDB 逻辑库（`mmo_s1`~`mmo_s5`）、按区服隔离的 Redis 排行榜（`战力榜` / `等级榜` / `财富榜`），每账号在每个区服支持最多 **3 个角色**；
  - 全局账号库 `mmo_global` 保留跨服原子占位与 gRPC 顶号互踢机制。
- **静态地图多线分流与动态扩缩容（`SubLineRegistry`）**：
  - 本服大世界（`map1` 比奇主城、`map2` 盟重荒野）与跨服公共地图（`map4` 沙巴克跨服秘境）统一接入分线系统：启动预开 3 条基础线，满载自动动态扩线至上限，超出基础线的空闲分线在保护期 + 空闲超时后自动回收；
  - 支持客户端左上角分线面板查看负载（流畅/繁忙/爆满）、在线人数与分线 Boss 存活状态，原地保留坐标切线（带冷却校验）、进图自动跟随队长分线与一键跟线、重登自动恢复原分线。
- **独立跨服 Map + Center 跨服社交与匹配**：
  - 本服大世界（`map1` 比奇主城安全区、`map2` 盟重荒野）由各 `Game` 内的 `LocalMapActor` 承载；
  - 跨服公共地图（`map4` 沙巴克跨服秘境，1~5 服玩家同屏相遇、PK、抢世界 Boss `暗之魔龙教主`）与跨服动态副本（`map3` 魔龙巢穴）由独立 `Map` 节点 `CrossMapActor` 承载；
  - `Center` 提供 `TeamActor`（支持 1~5 服跨服建队、入队、退队、踢人、**转让队长/离线顺延**、跨服邀请、跨服队聊）与 `CrossMatchActor`（单人或整队跨服副本匹配，满 2 人秒开、超时 6 秒自动发车）。
- **深度热血传奇战斗引擎（`game.common.mapengine`）**：
  - `LocalMapActor` 与 `CrossMapActor` 100% 复用同一套 A* 寻路 + 灯塔 AOI + 200ms 实时战斗心跳引擎；
  - **战法道三职业 × 4 技能（12 个特色技能）**：战士（烈火剑法、野蛮冲撞眩晕、金钟护盾、烈火旋风吸血）、法师（火球术、冰咆哮、闪电术、火墙术持续灼烧）、道士（灵魂火符、治愈术、困魔咒、群体施毒术破甲）；
  - **深化战斗公式**：8% 闪避、18% 暴击（装备传世神兵 `屠龙宝刀` 额外 +18% 暴击，1.75x 伤害）、战士技能 10% 吸血、护盾 30% 减伤、毒雾 +20% 易伤、±10% 伤害浮动；
  - **经典传奇规则**：比奇安全区禁 PVP、野外/跨服自由 PK、穿戴 `屠龙宝刀` 阵亡必爆落地面并全服跑马灯、双复活（5 秒安全区免费复活 / 50 金币原地满血复活）、世界 Boss 伤害榜 Top10 自动邮件发奖。
- **完整商业 MMO 外围系统**：
  - 16 格背包与 5 槽装备、NPC 商店、8 条事件驱动主线/日常任务、邮件箱与附件一键领取、7 日签到（受 `Insight` 分布式逻辑时钟驱动跨天刷新）、5 档传世称号（头顶炫彩展示 + 属性加成）、世界/地图/跨服队伍三频道聊天与全服跑马灯、随机传奇昵称与敏感词过滤、GM 调试台。
- **暗黑鎏金传奇 Vue 3 + Canvas 2D 客户端（`client/`）**：
  - 原生 HTML5 Canvas 2D 实时渲染：地形网格、安全区光环、传送门旋涡、A* 路径移动插值、角色/怪物血条与称号、暴击/闪避/吸血飘字、火墙/毒雾/旋风/雷电技能特效、高品质装备掉落光柱；
  - 经典传奇底部红蓝双球 HUD、`1~4` 技能快捷键、`Q/W` 快捷喝药、一键自动挂机、跨服组队与换队长面板。

---

## 快速开始

### 1. 环境准备

- **Docker Desktop**（宿主机无需安装 JDK 25，编译、单测、打包与 11 容器全集群运行均在 `eclipse-temurin:25-jdk-noble` 容器内完成）
- **Node.js 20+**（运行 `client/` 传奇前端与 `server/insight_web/` 运维台）
- **.NET 8 Runtime**（仅在修改 `excel/Excels/*.xlsx` 后重新运行 `excel\导出配置.bat` 时需要）

### 2. 一键启动 5 服全集群（11 个 Docker 容器）

```powershell
copy deploy\.env.example deploy\.env
deploy\start.bat
```

启动顺序：`mongodb / redis / nacos -> center -> map1 + game1~game5 -> portal / insight`（单 Game 节点 `-Xms64m -Xmx256m`，轻量省内存）。
常用参数：`deploy\start.bat --skip-test`、`deploy\start.bat --skip-build`；逆序优雅停服：`deploy\stop.bat`。

服务地址（均由 `deploy/.env` 统一管理）：
- Portal 1服~5服区服列表：`http://127.0.0.1:20000/servers`
- Portal 集群健康检查：`http://127.0.0.1:20000/health`
- Insight 运维接口：`http://127.0.0.1:20900/api/game-time`
- Nacos 控制台：`http://127.0.0.1:38080`

### 3. 启动传奇前端与运维台

```powershell
# 传奇游戏客户端（默认 http://127.0.0.1:5173）
cd client
npm install
npm run dev

# 运维控制台（默认 http://127.0.0.1:5174）
cd server\insight_web
npm install
npm run dev
```

### 4. 运行虚拟线程多服压测机器人

```powershell
docker run --rm --network host `
  -v "${PWD}:/workspace" -v simplejavaactor-gradle-cache:/gradle-cache `
  -e GRADLE_USER_HOME=/gradle-cache -w /workspace/server `
  swr.cn-north-4.myhuaweicloud.com/ddn-k8s/docker.io/eclipse-temurin:25-jdk-noble `
  ./gradlew --no-daemon :robot:run --args="--portal=http://127.0.0.1:20000 --robots=30 --duration=30"
```

---

## 文档导航

- 架构与编码总规范：[AGENTS.md](./AGENTS.md)
- 服务端框架深度指南：[server/doc/README.md](./server/doc/README.md)
