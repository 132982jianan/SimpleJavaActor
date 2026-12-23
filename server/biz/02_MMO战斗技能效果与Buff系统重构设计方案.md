# 02 MMO 战斗、技能、效果与 Buff 系统重构设计方案

> **文档状态**：已审核通过（6 职业 × 6 技能；第 10 章待确认事项均按“本方案默认取值”执行）  
> **参考蓝本**：`D:\video\MMO 服务器实战第一季\资料\code`（`136.effect` / `144.Buff` / `157.技能和战斗系统`）；GM 架构参考 `E:\work_wbs\server\GameLogic\...\module\gm`  
> **适用仓库**：`SimpleJavaActor`（配置表 `excel/`、协议 `protobuf/`、服务端 `server/common` & `server/game`、客户端 `client/`）

---

## 1. 背景、痛点与重构目标

### 1.1 现有战斗系统痛点
通过梳理当前 `server/game/.../map/engine/` 实现，现有战斗系统存在以下结构性瓶颈，难以支撑复杂 MMO 技能扩展与学习验证：

1. **硬编码 `switch (skillConfig.id)` 严重耦合**：`MapModCombat.executeSkillEffect` 直接按技能 ID（`1001~1204`）硬编码实现逻辑，每新增一个技能都必须修改核心战斗类，无法通过配置组合新技能。
2. **属性扁平、缺乏动态修饰与自动回滚**：`MapEntityBase` 仅持有 `attack / physDamageFactor / magicDamageFactor / speed` 等扁平字段；缺少分层数值公式，Buff 增减攻防/移速/暴击时无法安全叠加与自动撤销，极易出现属性残留或覆盖 Bug。
3. **Buff 系统近乎空白**：当前仅在 `MapEntityBase` 中硬编码了 3 个时间戳（`stunUntilMillis` / `shieldUntilMillis` / `poisonUntilMillis`），且 `MapBuffChangePush` 仅同步 `buffId=1/2`；不支持叠层、共存/互斥/覆盖、周期跳伤/回血、自然到期引爆、数值吸收护盾、控场细分（沉默/定身/缴械/霸体/无敌）、驱散净化、持久化与跨服携带。
4. **施法形态单一且缺少时间轴调度**：当前 `MapActorManager` 为 `200ms` 粗糙心跳，所有技能瞬发结算；缺少前摇（`actionTime`）、弹道飞行（`flySpeed`）、可打断引导（Channeling）、多段连招、多充能、扇形/直线/环形 AOE、地面触发陷阱、位移碰撞/击退牵引、事件触发被动与独立召唤物 AI。
5. **技能学习与快捷栏受限**：`DbRole.skillSlots` 与客户端快捷栏固定 4 槽，且技能受等级逐步解锁限制，不便于新建角色立刻体验完整的多样化战斗技能与 Buff 联动效果。

### 1.2 重构目标与设计共识
1. **引入四层解耦战斗引擎（吸收 `157` 课程精华 + Java 25 虚拟线程深度增强）**：
   - **Numeric 分层数值层**：`Base / Add / Pct / FinalAdd / FinalPct -> Final` 五层计算 + 状态位引用计数 + 脏同步。
   - **Effect 编译式效果层**：Luban 配置驱动 + `IEffectParam` 参数编译 + `IEffectExecutor` 执行器 + `IRevertibleEffect` 自动回滚。
   - **Buff 完整生命周期层**：叠层、共存策略、互斥/覆盖、周期 Tick、到期引爆、死亡移除、事件钩子、长效持久化与跨服携带。
   - **Skill 管线化战斗层**：条件校验 → 消耗/冷却/充能/连招 → 施法广播 → 前摇/弹道/引导调度 → 多几何选目标 → Self/Target Effect & Buff 触发 → 统一伤害结算与死亡/召唤联动。
2. **彻底消除 `switch (skillId)` 硬编码**：现有 12 个传奇经典技能全部迁移为 `SkillConfig + EffectConfig + BuffConfig` 纯配置组装，与新增复杂 MMO 技能共用同一套管线；怪物与世界 Boss 亦 100% 复用。
3. **新增 3 个职业、六职业均分全部技能机制，出生即全学**：在战士 / 法师 / 道士基础上新增 **刺客 / 游侠 / 神官**，将全部高阶战斗机制（共 **36 个技能**）按职业特色均分为 **6 职业 × 6 技能**，单职业技能少、界面清爽。角色一出生（及老角色登录自动补齐）即学会**本职业全部 6 个技能**，快捷栏为**单页 6 槽（快捷键 `1~6`，无需翻页）**并自动装配本职业主动技能；支持**技能面板一键直接施法**与被动/光环开关，并提供 GM `切换职业 1~6`，一个角色即可挨个职业测试。
4. **50ms 高精度单线程战斗调度**：地图心跳升级为 `50ms (20Hz)` + `MapWorldEngine` 内置单线程优先队列调度器（`SceneScheduler`），所有前摇/弹道/引导/陷阱/Buff 精确到期均在 `MapActor` 单条虚拟线程内串行无锁执行。
5. **高可读性分类 GM 系统与全栈可观测**：参考 `E:\work_wbs\server\GameLogic` 的 `AbstractGMCommand` 架构，重构 `server/game` GM 模块为 **按子包分类自动注册（战斗/养成/玩法/系统）+ 中文命令名与三段式帮助 + 英文别名兼容 + 客户端可视化 GM 列表按钮面板**；同时在比奇城外提供**战斗测试木桩**与前端多 Buff 图标/层数/护盾条/弹道与几何特效/召唤物渲染。

---

## 2. 总体架构与参考代码映射

### 2.1 参考代码（C# Fantasy 框架）到 `SimpleJavaActor`（Java 25 虚拟线程）的架构映射

| 能力模块 | `157` 课程参考实现（C#） | `SimpleJavaActor` 改造落地（Java 25） | 增强点 |
|---|---|---|---|
| **单线程场景并发载体** | `Scene` + `ThreadSynchronizationContext` | `MapActor`（独占 1 条 Java 25 虚拟线程）+ `MapWorldEngine` | 彻底无锁串行；禁止在战斗引擎内使用锁或跨线程回调 |
| **精确时间调度** | `Scene.TimerComponent.Net.WaitTillAsync / OnceTillTimer` | `SceneScheduler`（`MapWorldEngine` 内置 `PriorityQueue<ScheduledCombatTask>`，由 50ms 心跳驱动） | 支持任务句柄取消（打断前摇/引导/移除 Buff 定时器），零额外线程/协程开销，停服自动清理 |
| **分层数值系统** | `NumericComponent` + `NumericFamily/Field` + `NumericSyncComponent` | `NumericContainer` + `NumericType` + `NumericLayer`（嵌入 `MapEntityBase`） | 新增护盾吸收值、冷却缩减、物理/魔法穿透、吸血、反伤、状态位引用计数（`Stun`/`Silence`/`Root`/`Disarm`/`SuperArmor`/`Invincible`） |
| **效果系统** | `EffectComponent` + `IEffectParam` + `IEffectExecutor` + `EffectContext` | `EffectConfigModule`（`common` 编译注册）+ `EffectEngine`（`game` 执行）+ `IEffectParam` / `IEffectExecutor` / `IRevertibleEffect` | 支持 Luban 热重载原子编译 `effectId -> CompiledEffect`；从 3 种执行器扩展至 **22 种原子执行器** |
| **Buff 系统** | `BuffComponent` + `Buff` + `BuffHelper` + `BuffConfig` | `BuffContainer` + `BuffInstance` + `MapModBuff`（统一管理场景 Buff Tick、事件钩子与批量 AOI 同步） | 新增事件触发钩子（受击/攻击/暴击/击杀）、吸收护盾拦截、光环周期扩散、与 `DbRole` JSON 跨服直连无缝衔接 |
| **技能与战斗结算** | `SkillHelper` + `SkillConditionHelper` + `SkillTargetSelectorHelper` + `DamageSettlementHelper` | `MapModCombat` 拆分为 `SkillPipeline` / `SkillConditionChecker` / `SkillTargetSelector` / `DamageSettlementEngine` / `ZoneAndTrapManager` / `SummonManager` | 扩展扇形/直线/环形/链式选目标、引导技打断、连招窗口、多充能、地面陷阱、碰撞位移/击退拉扯、独立召唤物 AI |

### 2.2 四层核心执行流（数据与控制流）

```mermaid
flowchart TD
    Client["客户端 MapUseSkillReq / 怪物AI / 召唤物AI"] --> Cond["1. SkillConditionChecker\n校验存活/控场状态/冷却/充能/蓝量/目标/射程/安全区"]
    Cond --> Cost["2. 消耗与状态锁定\n扣蓝 / 进入CD或扣充能 / 推进连招段数 / 广播施法"]
    Cost --> Timing{"3. 施法时间形态"}
    Timing -->|瞬发| Select["4. SkillTargetSelector\n单体/自身/圆/扇形/直线/环形/链式"]
    Timing -->|前摇 ActionTime| Sched1["SceneScheduler 延迟触发\n（死亡或强控可打断）"] --> Select
    Timing -->|弹道 FlySpeed| Sched2["SceneScheduler 按距离/速度计算命中时刻\n推送弹道轨迹"] --> Select
    Timing -->|引导 Channel| Sched3["SceneScheduler 周期多跳触发\n（移动/强控立即打断）"] --> Select
    Select --> Exec["5. EffectEngine & BuffContainer\n执行 SelfEffects/SelfBuffs 与 TargetEffects/TargetBuffs"]
    Exec --> Dmg["6. DamageSettlementEngine\n命中闪避 → 攻防穿透 → 增减伤/斩杀/联动 → 暴击 → 无敌 → 护盾吸收 → 扣血 → 吸血 → 反伤 → 仇恨/死亡"]
    Dmg --> Hook["7. CombatEventBus（场景内同步钩子）\n触发被动/Buff 监听（击杀刷CD / 暴击回血 / 受击出盾 / 叠层引爆）"]
    Hook --> Sync["8. 批量状态同步\nMapSkillCastPush / MapSkillTickPush / MapSkillEffectPush / MapBuffChangePush / MapNumericSyncPush"]
```

---

## 3. 核心四层系统详细设计

### 3.1 第一层：分层数值与状态位系统（Numeric System）

参考 `157` 的 `NumericFamily` + `NumericField` 模型，在 `MapEntityBase` 中引入 `NumericContainer`，彻底取代零散属性字段。

#### 3.1.1 五层属性计算公式
每个数值属性（`NumericType`）内部维护 5 个累加槽位，实时重算 `Final` 值并缓存（千分比均以 `1000 = 100%` 定点整数表示，避免浮点误差）：

$$
\text{Final} = \left\lfloor \left( (\text{Base} + \text{Add}) \times \frac{1000 + \text{Pct}}{1000} + \text{FinalAdd} \right) \times \frac{1000 + \text{FinalPct}}{1000} \right\rfloor
$$

- **Base**：角色等级 + 装备 + 称号基础值（`applyInit` 写入）。
- **Add / Pct**：常规增益/减益 Buff（如力量祝福 +25% 攻击、破甲 -300 防御、嗜血狂暴 +40% 移速）。
- **FinalAdd / FinalPct**：终算修正（如光环终算增伤、虚弱终算降攻、装备特效）。
- **核心优势**：当任意 Buff 添加可回滚属性效果（`AddNumeric`）时，仅向对应槽位加减增量并保留回滚句柄；Buff 移除/覆盖/到期时执行 `revert()` 精确减去原增量，**多层/多来源 Buff 叠加与任意顺序移除绝对不漂移**。

#### 3.1.2 核心 `NumericType` 枚举清单

| 分类 | 属性枚举（`NumericType`） | 单位/精度 | 同步策略（`BroadcastType`） |
|---|---|---|---|
| **资源类** | `HP`, `HP_MAX`, `MP`, `MP_MAX`, `SHIELD`（当前护盾总值） | 整数 | `AOI_ALL`（血蓝盾全视野可见） |
| **攻防类** | `ATTACK`, `MAGIC_ATTACK`, `ARMOR_P`, `ARMOR_M`, `ARMOR_PEN_PCT`（护甲穿透千分比） | 整数 / 千分比 | `SELF_ONLY` |
| **战斗修正类** | `HIT_RATE`（基础 1000）, `DODGE_RATE`（上限 600）, `CRIT_RATE`, `CRIT_DAMAGE`（额外千分比，默认 750 即 1.75x） | 千分比 | `SELF_ONLY` |
| **增减伤与回复** | `DMG_INC_PCT`（全增伤）, `DMG_RED_PCT`（全减伤）, `HEAL_INC_PCT`（治疗加成）, `HEAL_RECV_PCT`（受疗修正，如重伤 -500）, `LIFESTEAL_PCT`（吸血千分比）, `REFLECT_PCT`（反伤千分比） | 千分比 | `SELF_ONLY` |
| **机动与施法** | `MOVE_SPEED`（默认 285）, `CDR_PCT`（冷却缩减，上限 500 即 50%）, `CAST_RANGE_ADD`（射程加成） | 像素/秒 / 千分比 | `MOVE_SPEED` 走 `AOI_ALL`，其余 `SELF_ONLY` |
| **状态控制位** | `STATE_STUN`（眩晕：禁移动/禁施法）, `STATE_SILENCE`（沉默：禁施法可移动）, `STATE_ROOT`（定身：禁移动可施法）, `STATE_DISARM`（缴械：禁普攻/物理技）, `STATE_SUPER_ARMOR`（霸体：免疫控制与位移）, `STATE_INVINCIBLE`（无敌：免疫一切伤害与负面）, `STATE_TAUNT`（嘲讽：强制攻击施法者）, `STATE_STEALTH`（潜行隐身） | **引用计数（>0 即生效）** | `AOI_ALL`（按位掩码 `stateFlags` 同步给前端渲染状态特效） |

> **关键设计（控制状态引用计数）**：参考 `157` 与成熟 MMO 实践，控场状态位采用**计数器**而非布尔值。例如实体同时被两个眩晕 Buff 命中，`STATE_STUN` 计数为 `2`，第一个眩晕到期减 1 仍为 `1`（继续眩晕），直到全部眩晕结束归 `0` 才解除，彻底杜绝多个控制互相提前解控的经典 Bug。

#### 3.1.3 落地实现约定（定稿）
1. **当前资源值不进分层**：`HP` / `MP` 当前值仍为 `MapEntityBase` 普通字段；`SHIELD` 当前值由 `BuffContainer` 内 `ShieldEntry` 列表实时汇总。`NumericContainer` 只管理“属性类”与“状态位”。`HP_MAX` / `MP_MAX` 下降时当前值自动钳制。
2. **实体基础值（`Base` 层）**：

| 属性 | 玩家 | 怪物/Boss | 木桩 | 召唤物 |
|---|---|---|---|---|
| `ATTACK` / `MAGIC_ATTACK` | `computeRoleStats().attack`（两者相同） | `MonsterConfig.attack` | 0 | 主人攻击 × `inheritAtkPct` |
| `ARMOR_P` / `ARMOR_M` | `computeRoleStats().armorP/M` | `MonsterConfig.armorP/M` | 20 / 20 | 10 / 10 |
| `HP_MAX` / `MP_MAX` | `computeRoleStats()` | `MonsterConfig.hp/mp` | 100,000 / 0 | 主人血量 × `inheritHpPct` |
| `HIT_RATE` / `DODGE_RATE` | 1000 / 80（保持现有 8% 闪避） | 1000 / 80 | 1000 / 0 | 1000 / 50 |
| `CRIT_RATE` / `CRIT_DAMAGE` | 180（屠龙宝刀再 +180）/ 750 | 100 / 750 | 0 / 0 | 100 / 750 |
| `MOVE_SPEED` | 285 | 240（Boss 210） | 0 | 260 |

3. **状态位掩码 `stateFlags`**（下发前端）：`STUN=1`、`SILENCE=2`、`ROOT=4`、`DISARM=8`、`SUPER_ARMOR=16`、`INVINCIBLE=32`、`TAUNT=64`、`STEALTH=128`。
4. **控制状态语义**：`STUN`（禁移动+禁施法，打断前摇/引导）、`ROOT`（禁移动可施法，清空当前路径）、`SILENCE`（禁施法可移动，普攻 `category=1` 不受影响）、`DISARM`（禁普攻）；技能可通过 `allowInStun` / `allowInSilence` 豁免（如神圣净化）。
5. **护甲公式变更说明**：原公式为 `1 - armor/100`（护甲 85 → 承伤 15%），新公式为 `max(0.15, 1 - armor/(armor+100))`（护甲 85 → 承伤 54%），高护甲角色/Boss 会变得更“脆”，但技能效果更易观察。

---

### 3.2 第二层：配置编译式效果系统（Effect System）

完全继承 `157` 的 **“配置表 → 编译为不可变参数对象 → 绑定专用执行器 → 运行时零解析查表直调”** 架构：

#### 3.2.1 核心接口与数据结构（遵循 `SimpleJavaActor` `I`/`Abs` 命名规范）
- `EffectType`（枚举）：定义所有原子效果类型。
- `IEffectParam`（接口）：`EffectType getEffectType()` + `Object compile(EffectConfig config)`，负责在配置加载/热重载期将 `EffectConfig.params` 字符串数组解析为强类型不可变 `record`（配置错误在启动/热更期 fail-fast 拦截，绝不污染线上运行）。
- `IEffectExecutor<P>`（接口）：`EffectType getEffectType()` + `IRevertibleEffect execute(EffectContext ctx, P param)`。
- `IRevertibleEffect`（函数式接口）：`void revert()`。可回滚效果（如修改属性、增加状态计数、注册护盾/光环/事件监听器）返回回滚句柄，由所属 `BuffInstance` 持有并在移除时统一回滚；即时效果（伤害/治疗/位移/驱散/召唤）返回 `null`。
- `EffectContext`（上下文对象）：持有 `scene`、`caster`、`target`、`skillId`、`castX/castY`、`nowMillis`、`buffLayer`、`buffInstanceId`、`outHits`（收集本次施法所有命中记录供统一广播）以及 `triggerDamage`（用于被动/反伤链式上下文，带递归深度上限 `MAX_CHAIN_DEPTH = 4` 防止无限互相反伤死循环！）。
- `EffectConfigModule`（位于 `server/common`）：实现 `IConfigModule`，在 Luban 启动与全集群热重载时原子编译 `Map<Integer, CompiledEffect>`。

#### 3.2.2 22 种原子 `EffectType` 执行器清单（参数格式定稿）

`EffectConfig.params` 类型为 `(list#sep=,),string`，即 Excel 单元格内用**英文逗号**分隔参数；参数内部的 ID 列表用**英文分号**分隔（如 `2001;2002;2003`），**空列表写 `0`**；尾部可选参数省略时取默认值 `0`。所有百分比类参数统一为**千分比（1000 = 100%）**。

**执行目标约定**：效果一律作用于 `ctx.target`。`selfEffects` 执行时 `target = caster`；`targetEffects` 对几何选中的每个目标各执行一次；Buff 内效果 `caster = Buff 来源`、`target = Buff 持有者`；触发器效果 `caster = target = 触发器持有者`。另有 `ctx.skillTarget`（技能锁定的主目标）与 `ctx.castX/castY`（地面落点）供位移类效果使用。伤害/治疗类效果在 Buff Tick 中执行时数值自动 × `buffLayer`。

| 编号 | `EffectType` | 可回滚 | 参数格式（逗号分隔） | 示例 | 职责 |
|---|---|---|---|---|---|
| 1 | `MODIFY_NUMERIC` | 是 | `numericType, layer(ADD/PCT/FINAL_ADD/FINAL_PCT), value` | `ATTACK,PCT,150` | 修改数值槽位，增量 × `buffLayer`，Buff 结束自动回滚 |
| 2 | `SET_STATE_FLAG` | 是 | `stateType, count` | `STATE_STUN,1` | 增减状态引用计数；`STUN/ROOT` 清空路径，`STUN/SILENCE` 打断前摇与引导 |
| 3 | `DAMAGE_CALC` | 否 | `damageType(PHYS/MAGIC/TRUE), coef, flat, bonusCrit, ignoreArmor, lifesteal, executePerLost, executeCritBelowPct` | `PHYS,1500,20,0,0,0,12,30` | 统一伤害管线；`coef` 为攻击千分比；`executePerLost`=目标每损失 1% 血增伤 X‰；`executeCritBelowPct`=目标血量低于该百分比必暴 |
| 4 | `DAMAGE_PERCENT_HP` | 否 | `base(TARGET_MAX_HP/TARGET_LOST_HP/SELF_MAX_HP), pct, cap, damageType` | `TARGET_MAX_HP,80,3000,TRUE` | 百分比伤害（`cap` 为单次上限，0=不限） |
| 5 | `DAMAGE_BY_TARGET_BUFF` | 否 | `buffIds, coefWithBuff, coefPerLayer, consume(0/1), damageType, coefWithoutBuff, bonusCritWithBuff` | `2001;2002;2003,0,800,1,TRUE,0,0` | 按目标身上指定 Buff 总层数联动增伤，`consume=1` 时引爆后移除这些 Buff |
| 6 | `HEAL_CALC` | 否 | `coef, flat, maxHpPct` | `900,55,0` | 统一治疗（× `HEAL_INC_PCT` × 目标 `HEAL_RECV_PCT`） |
| 7 | `MODIFY_MP` | 否 | `flat, maxMpPct` | `20,100` | 即时回蓝（负数为烧蓝） |
| 8 | `ADD_SHIELD` | 是 | `flat, atkPct, maxHpPct` | `0,1200,300` | 向目标登记吸收护盾；护盾被打穿时自动移除所属 Buff（触发 `removeEffects`） |
| 9 | `ADD_BUFF` | 否 | `buffId, layer, durationOverrideMs, chance` | `1012,1,0,1000` | 按千分概率施加 Buff |
| 10 | `DISPEL_BUFF` | 否 | `kind(POSITIVE/NEGATIVE/CONTROL/DEBUFF_ALL), maxCount, specificBuffId` | `DEBUFF_ALL,3,0` | 驱散 `dispelPriority>0` 的 Buff，原因 `DISPEL`（不触发 `expireEffects`） |
| 11 | `TELEPORT` | 否 | `maxDist, mode(POINT/DIRECTION)` | `260,DIRECTION` | `POINT`=瞬移到落点（超距钳制），`DIRECTION`=朝落点方向固定距离；沿 `MapGrid` 16px 步进射线，停在最后可行走点 |
| 12 | `DASH_CHARGE` | 否 | `maxDist, stopBefore` | `400,60` | 朝 `ctx.skillTarget` 直线冲锋到其身前 `stopBefore` 像素（射线防穿墙） |
| 13 | `KNOCKBACK` | 否 | `distance, origin(CASTER/CENTER), wallStunBuffId` | `160,CASTER,3007` | 击退；霸体/无敌免疫；射线被墙截断时施加撞墙眩晕 Buff |
| 14 | `PULL_GATHER` | 否 | `pullRatio, origin(CASTER/CENTER)` | `900,CENTER` | 将目标向施法者或落点拉近 `pullRatio‰` 距离（霸体免疫） |
| 15 | `SPAWN_DOT_ZONE` | 否 | `anchor(GROUND/FOLLOW/TARGET), radius, durationMs, intervalMs, tickEffectIds, tickBuffIds, faction(ENEMY/ALLY)` | `FOLLOW,260,3000,500,104,,ENEMY` | 持续区域；`durationMs ≤ intervalMs` 时为**一次性范围爆发**（用于炎爆、冰霜爆裂） |
| 16 | `SPAWN_TRAP` | 否 | `triggerRadius, effectRadius, armDelayMs, durationMs, maxTraps, triggerEffectIds, triggerBuffIds` | `80,160,600,15000,3,309,3008;2009` | 地面陷阱；同一施法者超过 `maxTraps` 时顶掉最早的一个 |
| 17 | `CHAIN_BOUNCE` | 否 | `maxBounces, bounceRadius, decay, effectId, allowRepeat, firstTargetBuffId` | `5,240,120,212,0,2007` | 从 `ctx.target` 起逐跳搜索最近敌人执行 `effectId`，每跳伤害倍率 × `(1000-decay)‰` |
| 18 | `SUMMON_UNIT` | 否 | `summonConfigId, durationMs, maxCount, inheritAtkPct, inheritHpPct` | `1,30000,1,600,800` | 召唤独立实体；0 值参数回退到 `SummonConfig` |
| 19 | `REDUCE_COOLDOWN` | 否 | `scope(ALL/技能ID), reduceMs, reducePct` | `1009,0,1000` | 缩减或刷新冷却（`reducePct=1000` 即刷新），同时补 1 层充能 |
| 20 | `TAUNT` | 否 | `radius, durationMs` | `280,4000` | 半径内怪物强制锁定施法者；玩家目标附加嘲讽状态 Buff |
| 21 | `AURA_PULSE` | 否 | `radius, faction(ALLY/ENEMY), buffId` | `300,ALLY,1010` | 以 `ctx.target` 为中心为范围内单位刷新短效光环 Buff（友方=自己+同队玩家+自己的召唤物） |
| 22 | `REGISTER_TRIGGER` | 是 | `eventType, chance, internalCdMs, skillIdFilter, triggerEffectIds` | `ON_CRIT,1000,2000,0,121` | 注册战斗事件监听器；`skillIdFilter>0` 时仅响应该技能产生的事件；`ON_BEFORE_FATAL` 触发成功即拦截死亡（保留 1 血） |

---

### 3.3 第三层：完整生命周期 Buff 系统（Buff System）

完整吸收 `144` / `157` 的 `BuffComponent` 设计，并补充 MMO 常见的高阶机制：

#### 3.3.1 `BuffConfig` 核心字段设计（新增 `excel/Excels/BuffConfig.xlsx`）
| 字段 | 类型 | 说明 |
|---|---|---|
| `id` | `int` | Buff 唯一配置 ID |
| `name` | `string` | Buff 名称（前端悬浮提示显示） |
| `category` | `int` | 分类：`1=正面增益(Positive)`、`2=负面减益(Negative)`、`3=硬控(Control)`、`4=被动常驻(Passive)`、`5=光环(Aura)` |
| `icon` | `string` | 前端图标标识/色标 |
| `broadcastType` | `int` | `0=None`（仅服务端）、`1=SelfOnly`（仅自身可见）、`2=AoiAll`（AOI 视野全员可见） |
| `isSave` | `bool` | 离线/跨服时是否持久化写入 `DbRole.savedBuffs` |
| `offlineCountdown` | `bool` | 持久化 Buff 离线时是否继续倒计时（`true`=现实时间流逝，`false`=离线暂停冻结剩余时间） |
| `deathRemove` | `bool` | 角色死亡时是否自动移除（默认战斗 Buff 为 `true`，被动/经验药水类为 `false`） |
| `dispelPriority` | `int` | 可驱散等级（`0=不可驱散`，`1=普通可驱散`，`2=强效需高级净化`） |
| `durationMs` | `int` | 持续时长（毫秒；`0` 表示永久直到手动移除） |
| `maxLayer` | `int` | 最大叠加层数（默认 `1`） |
| `coexist` | `int` | 同配置 ID 共存规则：`0=独立多实例共存`、`1=叠加层数并刷新时长`、`2=仅刷新持续时长`、`3=移除旧实例后重新施加`、`4=已存在时拒绝覆盖` |
| `tickIntervalMs` | `int` | 周期触发间隔（毫秒；`0` 表示无周期 Tick） |
| `addEffects` | `list<int>` | 施加时（及叠层变动重算时）执行的效果 ID 列表（可回滚效果自动登记，移除时撤销） |
| `tickEffects` | `list<int>` | 每隔 `tickIntervalMs` 触发的效果 ID 列表（DoT/HoT/光环脉冲） |
| `removeEffects` | `list<int>` | 任意原因移除时触发的效果 ID 列表 |
| `expireEffects` | `list<int>` | **仅自然到期（Timeout）**时触发的效果 ID 列表（如延时定时炸弹、延迟回血印记；被驱散时不触发！） |
| `maxLayerEffects` | `list<int>` | **叠满 `maxLayer` 层瞬间**触发的效果 ID 列表（如 5 层流血自动引爆大出血） |
| `resetLayerOnMax` | `bool` | 触发 `maxLayerEffects` 后是否移除该 Buff（原因 `MAX_LAYER`，可重新叠层） |
| `mutexBuffIds` | `list<int>` | 互斥 Buff ID 列表（目标身上存在任一互斥 Buff 时本次添加直接拒绝，例如霸体互斥眩晕/定身） |
| `overlayBuffIds` | `list<int>` | 覆盖 Buff ID 列表（本次添加成功后自动移除目标身上对应的旧 Buff，例如高级护盾顶替低级护盾） |

#### 3.3.2 Buff 关键机制细节
0. **免疫规则（施加前校验）**：目标 `STATE_INVINCIBLE > 0` 时拒绝敌方施加的 `负面(2)` / `硬控(3)` Buff；目标 `STATE_SUPER_ARMOR > 0` 时拒绝 `硬控(3)` Buff；再校验 `mutexBuffIds`。被拒绝时在命中飘字中显示“免疫”。
1. **叠层重算原子化**：当 `coexist == 1`（叠层）使 `layer` 从 `k` 变为 `k+1` 时，先对旧 `revertEffects` 执行 `revert()`，再以新 `layer` 重新执行 `addEffects`，确保属性增益严格等于 `单层增益 × 当前层数`，绝不出现叠加漂移。
2. **自然到期 vs 驱散区分（`BuffRemoveReason`）**：
   - `TIMEOUT`：执行 `removeEffects` + `revertEffects` + `expireEffects`。
   - `DISPEL` / `MANUAL` / `OVERLAY` / `DEATH`：执行 `removeEffects` + `revertEffects`，**不触发** `expireEffects`（例如净化掉敌人的“延时炎爆印记”即可免于爆炸，形成真正的战术博弈！）。
3. **长效 Buff 持久化与跨服直连携带**：
   - 在 `DbRole` 新增 `List<SavedBuffDoc> savedBuffs`（包含 `buffConfigId / layer / sourceRoleId / expireAtMillis / remainMillis / tickElapsedMillis`）。
   - 因为跨服迁移使用 Jackson JSON 序列化完整 `DbRole`（见 `01_游戏服与跨服统一架构改造方案.md`），`savedBuffs` 天然支持零改造跨服直连携带！
   - 玩家离开场景/下线时，`BuffContainer.exportPersistentBuffs(nowMillis)` 仅导出 `isSave == true` 的长效 Buff（`offlineCountdown == false` 时记录 `remainMillis`），短效战斗 Buff 自动清理；进入新场景/重登时 `BuffContainer.restorePersistentBuffs(savedBuffs, nowMillis)` 自动恢复定时器与属性加成。

---

### 3.4 第四层：管线化技能、多形态施法与统一伤害结算（Skill & Combat System）

#### 3.4.1 `SkillConfig` 升级设计（升级 `excel/Excels/SkillConfig.xlsx`）
将原 9 列简陋配置表升级为完整的 MMO 技能声明表，彻底配置化：

| 字段分组 | 字段名 | 说明 |
|---|---|---|
| **基础信息** | `id`, `name`, `desc`, `icon`, `category`, `heroId`, `fxType` | 技能 ID、名称、描述、图标色、分类（`1=普攻 2=主动 3=被动 4=开关光环 5=连招子段(不展示)`）、所属职业（`0=怪物/召唤物专用`）、前端特效类型（`slash/projectile/lightning/sector/line/ring/circle/zone/trap/chain/channel/buff/summon/dash/blink`） |
| **冷却与充能** | `cdMs`, `gcdMs`, `maxCharges`, `chargeRecoverMs`, `mpCost`, `hpCostPct` | 冷却（毫秒，受 CDR 影响）、公共冷却、最大充能层数（默认 1）、充能恢复时间、耗蓝、耗血比例 |
| **连招配置** | `comboNextSkillId`, `comboWindowMs` | 释放后在 `comboWindowMs` 内可将本槽位切换为下一段连招技能（如三段剑气） |
| **施法目标与射程** | `releaseType`, `castRange`, `allowInSilence`, `allowInStun` | 释放方式：`1=自身瞬发 2=锁定单体目标 3=地面坐标点 4=方向向量`；最大施法距离；免控解控技允许 `allowInStun=true` |
| **选目标几何** | `selectShape`, `shapeParams`, `targetFaction`, `maxTargets` | 几何形状：`1=自身 2=锁定单体 3=自身圆(r) 4=目标/落点圆(r) 5=扇形(r,angle) 6=直线矩形(len,halfWidth) 7=环形(innerR,outerR) 8=链式(r,bounces)`；阵营过滤：`1=敌方 2=友方含自己 3=仅队友 4=自身`；最大命中人数上限 |
| **时间轴与引导** | `actionTimeMs`, `flySpeed`, `channelDurationMs`, `channelTickMs`, `interruptByMove`, `interruptByControl` | 前摇延迟（毫秒）、弹道速度（像素/秒，0=无弹道）、引导总时长、引导跳间隔、是否移动/被控打断 |
| **效果与 Buff 挂载** | `selfEffects`, `selfBuffs`, `targetEffects`, `targetBuffs`, `passiveBuffs` | 命中结算时触发的自身/目标效果与 Buff ID 列表；被动技能挂载的永久 `passiveBuffs` |

> 原字段 `cd`（秒）/ `damage` / `targetType` / `targetDistance` / `range` 全部废弃，分别由 `cdMs`、Effect 参数、`releaseType + targetFaction`、`castRange`、`shapeParams` 取代（前后端引用同步修改）。

#### 3.4.1.1 施法规则定稿
1. **执行顺序**：校验 → 扣蓝/进 CD/扣充能 → 广播 `MapSkillCastPush`（施法开始）→ 等待前摇 → 等待弹道飞行（`距离 / flySpeed`）→ **命中结算**：`selfEffects` → `selfBuffs` → 几何选目标 → 对每个目标执行 `targetEffects` → `targetBuffs` → 广播命中结果。
2. **目标回退**：`releaseType=2` 且 `targetFaction=友方` 时，若未选中或选中敌人则自动以自己为目标；`releaseType=4`（方向）优先取选中目标方向，否则取鼠标落点方向。
3. **连招**：客户端始终发送槽位上的**基础技能 ID**（如 `1301`）；服务端若存在未过期的连招窗口，则自动解析为下一段（`1311` → `1312`），子段绕过基础技能 CD；窗口超时或打完最后一段即重置。`MapUseSkillResp` 返回 `comboNextSkillId` 与 `comboExpireAtMillis` 供前端高亮。
4. **充能**：`maxCharges > 1` 时不走 `cdMs`，每次施放扣 1 层，按 `chargeRecoverMs` 逐层恢复（受 `CDR_PCT` 影响）；无层数返回 `MapSkillNoCharges`。
5. **引导**：`channelDurationMs > 0` 时施法后进入引导态，每 `channelTickMs` 重新选目标并执行 `targetEffects`；引导中移动（`interruptByMove`）、被眩晕/沉默（`interruptByControl`）、死亡、主动取消（`MapInterruptSkillReq`）均立即中断并推送引导结束；引导中释放其他技能返回 `MapSkillChanneling`。
6. **冷却缩减**：实际 CD = `cdMs × (1000 - min(CDR_PCT, 500)) / 1000`。
7. **怪物/召唤物**复用同一管线（跳过技能拥有校验与扣蓝），现有怪物技能列表（1001/1003/1004/1101/1103/1104/1204）保持不变。

#### 3.4.2 统一伤害与护盾结算管线（`DamageSettlementEngine`）
所有技能伤害、DoT 跳伤、陷阱伤害、弹射伤害、召唤物攻击全部汇聚至单一结算函数，保证行为完全一致且易于调试观察：

1. **前置拦截**：检查目标是否存活；若目标 `STATE_INVINCIBLE > 0`，直接返回 `immune=true` 零伤害结果。
2. **命中与闪避判定**：真伤/必中技能跳过；否则 `hitChance = clamp(attacker.HIT_RATE - min(defender.DODGE_RATE, 600), 100, 1000)`（眩晕目标不可闪避）。
3. **攻防与穿透计算**：
   - 物理伤读取 `ATTACK` vs `ARMOR_P`，魔法伤读取 `MAGIC_ATTACK` vs `ARMOR_M`，真实伤害无视护甲；
   - 穿透后有效护甲 `effArmor = armor * (1000 - ignoreArmorPct - attacker.ARMOR_PEN_PCT) / 1000`；
   - 护甲减伤系数 `armorFactor = max(0.15, 1.0 - effArmor / (effArmor + 100.0))`（平滑曲线，避免高防溢出 0 伤）。
4. **增伤/减伤与条件倍率**：叠加 `1000 + attacker.DMG_INC_PCT - defender.DMG_RED_PCT`、技能倍率、斩杀/联动倍率、±8% 浮动区间。
5. **暴击判定**：`critRate = clamp(attacker.CRIT_RATE + skillBonusCrit + 屠龙武器加成, 0, 1000)`；暴击乘以 `(1000 + attacker.CRIT_DAMAGE) / 1000`。
6. **护盾优先吸收**：按剩余到期时间升序遍历目标 `BuffContainer` 中的护盾队列，逐个扣减护盾吸收值，记录 `absorbed`；护盾耗尽时自动移除对应护盾 Buff 并触发其 `removeEffects`（如“寒冰护盾破碎爆炸”！）。
7. **扣血与事件钩子**：
   - 剩余伤害扣除 `HP`；
   - 攻击者吸血回复 `HP`（按 `LIFESTEAL_PCT` 与技能吸血参数，受重伤影响）；
   - 目标反伤结算（`defender.REFLECT_PCT > 0` 且当前 `chainDepth < MAX_CHAIN_DEPTH` 时反向结算一次不可再反伤的真实伤害）；
   - 发布场景内同步战斗事件：`ON_HIT` / `ON_CRIT` / `ON_DAMAGED` / `ON_BEFORE_FATAL`（不屈/复活被动拦截致死！）/ `ON_KILL`。
8. **仇恨、Boss 统计与死亡处理**：记录怪物仇恨/Boss 伤害榜、触发测试木桩 DPS 统计、若血量归零执行 `DeathForRemove` 清理 Buff 并进入死亡/掉落/复活流程。

#### 3.4.3 50ms 高精度调度器（`SceneScheduler`）与地图心跳改造
- `MapActorManager.TICK_INTERVAL_MILLIS` 从 `200` 调整为 `50`（20Hz）：
  - **战斗/位移/前摇/弹道/陷阱/Buff 到期**：每 `50ms` 驱动一次，手感丝滑且时间误差 ≤ 50ms；
  - **怪物 AI 决策 & AOI 同步节流**：`MapModMonster` 保持内部累加器每 `200ms` 做一次 AI 状态机决策（移动插值每 `50ms` 平滑推进），`MapModAoi` 玩家坐标同步节流保持低频，**CPU 与带宽开销可控**；
  - **`SceneScheduler`**：每个 `MapWorldEngine` 持有一个轻量级 `PriorityQueue<ScheduledTask>`，支持 `scheduleAt(execTimeMillis, runnable)` 返回 `long taskId` 与 `cancel(taskId)`（惰性标记取消）。完全运行在 `MapActor` 虚拟线程内，零并发竞争、零额外线程池。

#### 3.4.4 独立召唤物实体（`MapSummonEntity`）
- 新增 `MapEntityType.EntitySummon = 4`，继承 `MapEntityBase`，复用完整的 `NumericContainer`、`BuffContainer`、`SkillPipeline`。
- 核心属性：`ownerEntityId`、`ownerRoleId`、`ownerTeamId`、`expireAtMillis`、继承主人一定比例的攻击/血量。
- 阵营判定：召唤物与主人/同队玩家互为友方，敌对目标与主人一致；继承比奇安全区 PK 保护规则。
- 简明 AI 状态机：优先攻击主人当前攻击目标 → 索敌周边 360px 敌对怪物 → 距主人超过 240px 自动跟随回主人身边 → 距主人超过 900px 瞬移回主人身边；主人死亡、离图或持续时间到期自动销毁并通知 AOI 移除。

---

## 4. 六大职业技能均分规划（36 技能：6 职业 × 6 技能，出生即全学）

为避免单角色技能过多、界面按钮臃肿，同时完整覆盖 **22 种 Effect 执行器、完整 Buff 生命周期、7 种在用几何选目标与前摇/弹道/引导/连招/充能全部施法形态**，将全部 **36 个技能**均分给 **6 个职业（每职业正好 6 个技能）**：保留传奇经典的 **战士 / 法师 / 道士**，新增 MMO 常见的 **刺客 / 游侠 / 神官**。

- 角色创建（及老角色登录）即自动学会**本职业全部 6 个技能**；
- 快捷栏为**单页 6 槽**（快捷键 `1~6`，无需翻页），自动装配本职业全部主动技能；被动/光环技能自动生效，在技能面板中可开关；
- 每个职业专注验证一组引擎能力，按职业挨个测试即可（可用 GM `切换职业 1~6` 在同一角色上快速切换）。

| 职业 | HeroId | 定位 | 本职业重点验证的引擎能力 |
|---|---|---|---|
| 战士 | 1 | 重甲坦克 | 吸血、点位瞬移、可回滚减伤、跟随持续区域、嘲讽、反伤（防死循环）、致死拦截 |
| 法师 | 2 | 元素爆发 | 前摇、弹道、叠层 DoT、硬控、定点持续区域、环形选目标、到期引爆 vs 驱散 |
| 道士 | 3 | 符毒召唤 | 弹道、定身、Buff 层数联动引爆、叠层易伤、独立召唤物 AI、常驻属性被动 |
| 刺客 | 4 | 影刃爆发 | 3 段连招、冲锋位移、霸体、多充能闪现、扇形、满层引爆、斩杀与击杀刷新 CD、事件被动 |
| 游侠 | 5 | 远程控场 | 直线穿透与护甲穿透、击退撞墙、地面陷阱、链式弹射、团队光环、受击触发护盾 |
| 神官 | 6 | 圣光秘术 | 可打断引导、聚怪牵引、沉默与禁锢、吸收护盾破碎、友方群疗 HoT、被控解控驱散、无敌 |

### 4.1 战士（`HeroId = 1`，5 主动 + 1 被动）
| 技能 ID | 技能名 | 分类 | 核心机制与验证的引擎能力 |
|---|---|---|---|
| `1001` | **基本剑术** | 普攻 | 单体物理伤害 + 10% 吸血（`DAMAGE_CALC` 吸血参数） |
| `1002` | **野蛮冲撞** | 主动 | 瞬移到落点（`TELEPORT POINT` 射线防穿墙）+ 落点 150px 圆形法伤 + 3s 眩晕（`STATE_STUN`） |
| `1003` | **金钟回血** | 主动 | 自身/友军治疗（`HEAL_CALC`）+ 5s 金钟罩（`DMG_RED_PCT +300`，到期自动回滚） |
| `1004` | **烈火旋风** | 主动 | 跟随自身持续区域 3s/6 跳（`SPAWN_DOT_ZONE FOLLOW`，r=260）+ 10% 吸血 |
| `1005` | **荆棘反甲** | 主动 | **嘲讽** 280px 内怪物（`TAUNT`）+ 6s 荆棘（`REFLECT_PCT +350`、`ARMOR_P +40%`），反伤不可再反伤（`chainDepth` 防死循环） |
| `1006` | **不屈意志** | 被动 | `ON_BEFORE_FATAL`：受致命伤保留 1 血，获得 **2s 无敌 + 40% 最大血量护盾**（30s 内置 CD） |

> 测试建议：对木桩用金钟/荆棘后用 `stats` 观察属性层；双人互开荆棘互砍验证反伤不死循环；`addbuff` 给自己挂流血后残血观察不屈触发。

### 4.2 法师（`HeroId = 2`，6 主动）
| 技能 ID | 技能名 | 分类 | 核心机制与验证的引擎能力 |
|---|---|---|---|
| `1101` | **雷电术** | 普攻 | **前摇 200ms**（`actionTimeMs`）+ 远程单体法伤 |
| `1102` | **烈焰火球** | 主动 | **前摇 300ms + 弹道 650px/s**（`flySpeed`），命中落点 90px 圆形法伤 + **灼烧（最多 3 层，每 0.5s 跳伤 × 层数）** |
| `1103` | **冰咆哮** | 主动 | **前摇 250ms** + 目标 130px 圆形法伤 + 3s 冰冻（`STATE_STUN`） |
| `1104` | **火墙术** | 主动 | 地面定点持续区域 3s/6 跳（`SPAWN_DOT_ZONE GROUND`，r=180）+ 灼烧 |
| `1105` | **震荡星环** | 主动 | **环形选目标（内径 120 / 外径 280，内圈安全）** + 3s 减速 40%（`MOVE_SPEED PCT -400`） |
| `1106` | **炎爆印记** | 主动 | 贴 4s 延时印记：**自然到期触发 `expireEffects` 范围大爆炸**；被神官「神圣净化」等驱散则**不爆炸** |

> 测试建议：连续 3 发火球观察灼烧叠层与跳伤；对另一名玩家贴炎爆印记，让对方（神官）净化，对比爆与不爆。

### 4.3 道士（`HeroId = 3`，5 主动 + 1 被动）
| 技能 ID | 技能名 | 分类 | 核心机制与验证的引擎能力 |
|---|---|---|---|
| `1201` | **灵魂火符** | 普攻 | **远程弹道 700px/s** 单体法伤 |
| `1202` | **困魔咒** | 主动 | 单体法伤 + **3s 定身（`STATE_ROOT`：禁移动可施法）** |
| `1203` | **引爆剧毒** | 主动 | 目标 160px 内敌人：**读取中毒/流血/灼烧总层数，全部消耗并按每层 80% 攻击造成真伤**（`DAMAGE_BY_TARGET_BUFF`） |
| `1204` | **群体施毒术** | 主动 | 地面毒雾 3s/6 跳 + **破防蚀毒（最多 5 层，每层易伤 12% + 每秒中毒真伤 × 层数）** |
| `1205` | **召唤烈焰神兽** | 主动 | **独立召唤物（`SUMMON_UNIT`）**：继承 60% 攻 / 80% 血，持续 30s，独立血条、跟随主人、自动索敌、释放火焰喷吐 |
| `1206` | **道法自然** | 被动 | 常驻 `MODIFY_NUMERIC`：冷却缩减 +15%、治疗加成 +20%、法力上限 +20%（技能面板开关后 `stats` 对比） |

> 测试建议：在木桩上叠满 5 层蚀毒再放引爆剧毒，观察层数被消耗与真伤金字；召唤神兽后走远观察跟随/瞬移回身边。

### 4.4 刺客（`HeroId = 4`，5 主动 + 1 被动）
| 技能 ID | 技能名 | 分类 | 核心机制与验证的引擎能力 |
|---|---|---|---|
| `1301` | **三绝斩（连招）** | 普攻 | **3 段限时连招（窗口 4s）**：① 疾风斩 → ② 破甲挑斩（`1311`，破甲 -30% 双抗）→ ③ 裂地终结（`1312`，对破甲目标 200% 且必暴）；同一槽位自动切段 |
| `1302` | **影袭** | 主动 | 锁定敌人**直线冲锋至身前**（`DASH_CHARGE` 防穿墙）+ 伤害 + 1.5s 眩晕 + **自身 3s 霸体**（`STATE_SUPER_ARMOR` 免控） |
| `1303` | **暗影闪现** | 主动 | **2 层充能（每 6s 恢复 1 层）**，向鼠标方向瞬移 260px（`TELEPORT DIRECTION`）+ 2s 移速 +35% |
| `1304` | **半月弯刀** | 主动 | **前方 120° 扇形**（r=220）物理伤害 + **流血（最多 5 层，叠满触发 `maxLayerEffects` 大出血：8% 最大血量真伤）** |
| `1305` | **断头斩** | 主动 | **斩杀**：目标每损失 1% 血量增伤 1.2%，血量 < 30% 必暴；**击杀立即刷新本技能 CD**（`REGISTER_TRIGGER ON_KILL` + `REDUCE_COOLDOWN`） |
| `1306` | **嗜血狂怒** | 被动 | `ON_CRIT` 回复 6% 最大血量（2s 内置 CD）；`ON_KILL` 全部主动技能 CD -2s |

> 测试建议：对木桩连按 `1` 观察三段切换与连招高亮；半月弯刀叠 5 层流血看大出血；残血怪物用断头斩击杀后 CD 立即清零。

### 4.5 游侠（`HeroId = 5`，4 主动 + 1 光环 + 1 被动）
| 技能 ID | 技能名 | 分类 | 核心机制与验证的引擎能力 |
|---|---|---|---|
| `1401` | **穿云箭** | 普攻 | **直线矩形穿透（长 420 × 宽 100）** 物理伤害 + **30% 护甲穿透**（`ignoreArmor`） |
| `1402` | **震退射击** | 主动 | 自身 180px 内敌人**击退 160px**（`KNOCKBACK`），**撞墙额外眩晕 1.5s**，霸体/无敌免疫 |
| `1403` | **冰霜爆裂陷阱** | 主动 | **地面陷阱**（`SPAWN_TRAP`：预热 0.6s、持续 15s、最多 3 个），敌人踩入 80px 引爆 160px 伤害 + 2.5s 定身 + **重伤（受疗 -50%）** |
| `1404` | **弹射箭** | 主动 | **链式弹射**（`CHAIN_BOUNCE`：最多 5 目标、跳距 240px、逐跳衰减 12%）+ 首目标「破绽」易伤 15% |
| `1405` | **鹰眼光环** | 光环 | **开关光环**（`AURA_PULSE`）：每 1s 为自己、300px 内同队队友及召唤物维持 攻击 +15%、暴击 +10% |
| `1406` | **风之护佑** | 被动 | `ON_DAMAGED`：受击 25% 概率获得 15% 最大血量护盾（8s 内置 CD） |

> 测试建议：靠墙的怪物用震退射击观察撞墙眩晕；在木桩群中心放弹射箭观察折线与衰减飘字；组队后观察队友身上的光环 Buff。

### 4.6 神官（`HeroId = 6`，6 主动）
| 技能 ID | 技能名 | 分类 | 核心机制与验证的引擎能力 |
|---|---|---|---|
| `1501` | **圣光洪流** | 主动 | **可打断引导技**（3s，每 0.4s 一跳共 7 跳）直线光束（480 × 80）；**移动或被眩晕/沉默立即中断**（`MapInterruptSkillReq` 可主动取消） |
| `1502` | **审判之环** | 主动 | 落点 260px 内敌人**聚拢至中心**（`PULL_GATHER`）+ 伤害 + **2s 沉默 + 2s 禁锢** |
| `1503` | **圣盾术** | 主动 | **吸收护盾**（`ADD_SHIELD`：30% 最大血量 + 120% 攻击，8s）；护盾被打破或到期时触发 `removeEffects` **圣光爆发**（220px 伤害 + 减速） |
| `1504` | **群体治愈术** | 主动 | 自身 280px 内友方群疗（含自己与队友）+ 4s 回春 HoT |
| `1505` | **神圣净化** | 主动 | **被控也能放**（`allowInStun` / `allowInSilence`），驱散自身最多 3 个负面/硬控 Buff + 2.5s 霸体 + 回蓝 10% |
| `1506` | **圣光无敌** | 主动 | **3s 无敌**（`STATE_INVINCIBLE`：免疫伤害与负面 Buff）+ 每秒回复 8% 最大血量 |

> 测试建议：引导中移动观察打断；被冰冻/眩晕时释放神圣净化验证被控可放；开圣盾让怪物打破观察爆发。

> **说明**：6 职业合计 `6 × 6 = 36` 个技能；另有三绝斩二/三段子技能 `1311`、`1312`（`category=5`，不在技能列表展示）与召唤物专用技能 `9001`。怪物继续使用 `1001/1003/1004/1101/1103/1104/1204`，ID 与原配置保持一致。

---

## 5. 配置表、协议与数据结构设计

### 5.1 Luban 配置表新增与升级（`excel/Excels/`）
1. **新增 `EffectConfig.xlsx`**（`TbEffectConfig`）：`id / name / effectType(string) / params((list#sep=,),string) / desc`。
2. **新增 `BuffConfig.xlsx`**（`TbBuffConfig`）：涵盖 3.3.1 节全部字段（叠层/共存/互斥/覆盖/Tick/4类效果槽/持久化/广播），列表字段类型为 `(list#sep=;),int`。
3. **新增 `SummonConfig.xlsx`**（`TbSummonConfig`）：`id / name / inheritHpPct / inheritAtkPct / baseSpeed / attackRange / skills((list#sep=;),int) / durationMs / maxCount`。
4. **升级 `SkillConfig.xlsx`**（`TbSkillConfig`）：替换为 3.4.1 节全部字段。
5. **升级 `HeroConfig.xlsx` 与 `HeroLvConfig.xlsx`**：职业由 3 个扩展为 6 个（新增刺客 4 / 游侠 5 / 神官 6），`skills` 改为本职业 6 个技能，`skillUnlockLvs` 全部置 `1`（保留字段兼容前端）；等级表新增职业 4~6 各 10 级成长（见附录 D）。
6. **配置加载归口 `server/common`**：在 `game.common.modules.combat.config` 下新增 `CombatConfigModule`（实现 `IConfigModule`），负责加载并编译 `EffectConfig / BuffConfig / SummonConfig / SkillConfig`，启动期校验全部交叉引用（技能→效果/Buff、Buff→效果、效果→Buff/效果/召唤、职业→技能），热重载校验失败自动保留旧快照。`LegendConfigModule.getSkill()` 改为委托给 `CombatConfigModule`。
7. 配置表完整数据见**附录 A~D**。

### 5.2 Protobuf 协议扩展（严格遵守 `Req 奇数 / Resp&Push 偶数`）

#### 5.2.1 `protobuf/client/msgId.proto` 新增消息号
- `MsgMapInterruptSkillReq = 223` / `MsgMapInterruptSkillResp = 224`：主动取消当前引导/前摇施法。
- `MsgSkillTogglePassiveReq = 319` / `MsgSkillTogglePassiveResp = 320`：开启/关闭指定被动或光环技能（便于对照测试）。
- `MsgSkillEquipBatchReq = 321` / `MsgSkillEquipBatchResp = 322`：批量保存单页 6 槽快捷栏配置。
- `MsgGmListReq = 323` / `MsgGmListResp = 324`：拉取按分类排序的 GM 命令列表（分类名、中文命令名、英文别名、三段式帮助说明）。
- `MsgMapSkillEffectPush = 272`：推送非即时形态表现（弹道飞行起止与飞行时长、引导开始/结束、地面持续区/陷阱生成与销毁、链式弹射路径点列表、位移/击退/牵引坐标）。结构：`SkillEffectKind kind`（`Projectile / ChannelStart / ChannelEnd / ZoneSpawn / ZoneEnd / TrapSpawn / TrapTrigger / TrapEnd / Chain / Displace`）、`casterId`、`skillId`、`targetEntityId`、`fromX/fromY/toX/toY`、`durationMs`、`radius`、`objectId`（区域/陷阱实例 ID）、`repeated MapPoint points`（链式路径）、`repeated int32 entityIds`。
- `MsgMapNumericSyncPush = 274`：属性与状态位增量同步。AOI 广播部分：`entityId / shield / shieldMax / stateFlags / moveSpeed`；仅发给自己的部分：`repeated NumericValue panel`（攻击、护甲、暴击、增减伤、冷却缩减等 Final 值）。服务端每个 50ms Tick 末尾合并脏实体后批量下发。
- `MsgMapSkillStatePush = 276`：仅发给施法者本人的技能运行态变化（被 `REDUCE_COOLDOWN`、GM `重置技能CD` 修改后的 `skillId / cdEndMillis / charges / chargeRecoverEndMillis`），保证前端冷却遮罩准确。

#### 5.2.2 既有结构平滑增强（`map.proto` & `error.proto`）
- `MapEntityType` 新增 `EntitySummon = 4`（召唤物）、`EntityDummy = 5`（测试木桩）；`MapEntity.heroId` 等所有职业字段注释更新为 `1战士 2法师 3道士 4刺客 5游侠 6神官`。
- `MapEntity` 新增字段：`int32 shield = 20`、`int32 stateFlags = 21`、`int32 moveSpeed = 22`、`repeated MapBuffSnapshot buffs = 23`、`int32 ownerEntityId = 24`、`int32 shieldMax = 25`、`int32 summonId = 26`；保留 `stunned = 19`（由 `stateFlags & STUN` 推导，兼容旧逻辑）。
- `MapBuffChangePush` 升级为批量增量结构（对齐 `157` 的 `M2C_BuffChange`）：`int32 entityId` + `repeated MapBuffChange changes`，每条含 `BuffChangeOp op(Add/Update/Remove)`、`buffInstanceId`、`buffConfigId`、`layer`、`expireAtMillis`、`sourceEntityId`、`removeReason`。旧字段 `buffId / added` 删除（前端同步改造）。
- `MapSkillCastPush` 新增字段：`int32 dirX = 7`、`int32 dirY = 8`（方向类技能朝向）、`int32 actionTimeMs = 9`、`bool isHit = 10`（`false`=施法开始仅播动作，`true`=命中结算携带 `hits`）。
- `MapSkillTickPush` 复用为持续区域/引导/Buff DoT 周期结算，新增 `int32 objectId = 6`、`int32 buffConfigId = 7`。
- `SkillHitEffect` 新增字段：`int32 absorbed = 9`（护盾吸收量）、`bool isImmune = 10`（无敌免疫）、`bool isReflect = 11`（反伤来源）、`int32 damageType = 12`（1物 2法 3真）。
- `MapUseSkillResp` 新增字段：`int32 chargesLeft = 3`、`int64 chargeRecoverEndMillis = 4`、`int32 comboNextSkillId = 5`、`int64 comboExpireAtMillis = 6`。
- `ErrorCode` 新增：`MapRoleSilenced = 215`、`MapRoleDisarmed = 216`、`MapSkillNoCharges = 217`、`MapSkillChanneling = 218`、`MapRoleRooted = 219`（定身中移动被拒）、`SkillNotPassive = 305`（开关的不是被动/光环）、`GmCommandNotFound = 306`、`GmParamInvalid = 307`。

#### 5.2.3 `role.proto` 新增/改造协议
- `SkillEquipReq.slotIndex` 范围扩为 `0~5`；`SkillLearnReq/Resp` 保留（出生全学后仅作幂等兼容，直接返回成功）。
- `SkillEquipBatchReq { repeated int32 skillSlots = 1; }` / `SkillEquipBatchResp { ErrorCode code = 1; repeated int32 skillSlots = 2; }`。
- `SkillTogglePassiveReq { int32 skillId = 1; bool enable = 2; }` / `SkillTogglePassiveResp { ErrorCode code = 1; int32 skillId = 2; bool enable = 3; }`。
- `GmCommandReq { string command = 1; }`：命令行文本，首个词为中文命令名或英文别名，其余为空格分隔参数（如 `添加Buff 2001 5` 或 `addbuff 2001 5`）。`GmCommandResp { ErrorCode code = 1; string output = 2; string help = 3; }`（失败时回传该命令帮助）。
- `GmListReq {}` / `GmListResp { ErrorCode code = 1; repeated GmCommandInfo commands = 2; }`，`GmCommandInfo { string category = 1; string name = 2; string alias = 3; string help = 4; string paramHint = 5; }`。
- `PlayerDetail`（`common.proto`）新增 `repeated int32 disabledPassives`。

### 5.3 数据库与跨服迁移适配（`DbRole`）
- `DbRole.skillSlots` 容量从 `4` 扩至 `6`（单页 6 槽，老角色自动补齐至 6 并默认填入本职业全部主动技能）。
- `DbRole` 新增：
  - `List<Integer> disabledPassives`（玩家手动关闭的被动/光环 ID 列表，默认空即全开）；
  - `List<SavedBuffDoc> savedBuffs`（长效持久化 Buff 快照，随 `RoleSnapshotCodec` 自动跨服携带）。
- **长效 Buff 回写链路**：玩家离图（切图/下线/跨服）时 `MapWorldEngine.leavePlayer` 调用 `BuffContainer.exportPersistentBuffs()`，经 `GameMapCallbackAsk(CALLBACK_SYNC_STATE)` 新增字段 `repeated SavedBuffInfo savedBuffs` + `bool savedBuffsValid` 回写 `DbRole.savedBuffs`；进图时 `MapPlayerInit` 新增 `repeated SavedBuffInfo savedBuffs`、`repeated int32 learnedSkills`、`repeated int32 disabledPassives` 由场景恢复。
- **出生即全学本职业技能**：
  - `AccountActorManager` 创角时直接将 `HeroConfig.skills` 中本职业全部 **6 个技能**写入 `role.getLearnedSkills()`，并自动将本职业全部主动技能预填至 6 槽快捷栏（被动/光环技能自动生效，不占快捷栏）；创角校验改为只要 `HeroConfig` 存在即可（支持 1~6）；
  - `PlayerLoginEventData` 登录事件中做幂等补齐（保证老角色重新登录也立即学会本职业全部 6 技能并补齐快捷栏，旧版已废弃的技能 ID 自动清理）。
- **被动/光环开关**：`SkillTogglePassiveReq` 修改 `disabledPassives` 后走现有 `syncFullPlayerState(player, true)` 重发 `MapPlayerInit`，场景对比当前已挂载的被动 Buff 进行增删（原因 `MANUAL`）。

### 5.4 地图内部协议（`actor_internal.proto`）
- `MapActorUseSkillAnswer` 新增 `chargesLeft / chargeRecoverEndMillis / comboNextSkillId / comboExpireAtMillis`。
- 新增 `MapActorInterruptSkillAsk { mapIndex, roleId }` / `MapActorInterruptSkillAnswer { code }`。
- 新增 `MapActorGmCombatAsk { mapIndex, roleId, string op, repeated string args, int32 targetEntityId }` / `MapActorGmCombatAnswer { bool ok, string message }`，供战斗类 GM 命令在地图虚拟线程内串行执行（`op` 取值：`resetcd / full / addbuff / delbuff / stats / dummy / dps`）。
- `MapActorTickAsk.dtMillis` 注释改为 50ms。

---

## 6. 服务端代码包规划（严格遵循 `AGENTS.md` 分层与单文件单类规范）

```text
server/common/src/main/java/game/common/
├── db/model/
│   └── SavedBuffDoc.java                        # 持久化长效 Buff 内嵌文档
└── modules/combat/config/
    ├── CombatConfigModule.java                  # Luban Effect/Buff/Summon/Skill 加载与编译模块
    ├── EffectType.java                          # 22 种原子效果枚举
    ├── NumericType.java                         # 数值属性与状态控制位枚举
    ├── NumericLayer.java                        # Base/Add/Pct/FinalAdd/FinalPct 层级枚举
    ├── IEffectParam.java                        # 效果参数标记接口（所有参数 record 实现，提供 getEffectType）
    ├── EffectParamReader.java                   # 逗号参数读取器（类型转换/默认值/分号列表/出错定位 effectId）
    ├── CompiledEffect.java                      # 编译后的效果（effectId + EffectType + 强类型参数）
    └── param/                                   # 22 个强类型不可变 XxxParam record（每类 1 文件，含 static compile(EffectParamReader)）

server/game/src/main/java/game/game/modules/map/engine/
├── scheduler/
│   ├── SceneScheduler.java                      # 单线程优先队列高精度战斗调度器（50ms驱动）
│   └── ScheduledTask.java                       # 可取消定时任务条目
├── numeric/
│   ├── NumericContainer.java                    # 五层属性容器 + 脏标记 + 状态引用计数
│   └── NumericSlot.java                         # 单属性 5 槽计算单元
├── event/
│   ├── CombatEventType.java                     # ON_HIT / ON_CRIT / ON_DAMAGED / ON_BEFORE_FATAL / ON_KILL
│   ├── CombatEvent.java                         # 同步战斗事件上下文
│   └── ICombatEventListener.java                # 战斗事件监听器接口
├── effect/
│   ├── EffectEngine.java                        # 效果执行分发引擎
│   ├── EffectContext.java                       # 效果执行上下文（含 chainDepth 防死循环）
│   ├── IEffectExecutor.java                     # 效果执行器接口
│   ├── IRevertibleEffect.java                   # 可回滚效果句柄
│   └── executor/                                # 22 个原子执行器（每个执行器独立单文件）
├── buff/
│   ├── BuffContainer.java                       # 实体 Buff 容器（叠层/共存/互斥/覆盖/护盾/持久化）
│   ├── BuffInstance.java                        # Buff 运行时实例（含 revertEffects 与定时器 ID）
│   ├── BuffRemoveReason.java                    # MANUAL / TIMEOUT / OVERLAY / DISPEL / DEATH
│   └── ShieldEntry.java                         # 护盾吸收条目
├── skill/
│   ├── SkillRuntimeState.java                   # 实体技能 CD、充能层数、连招窗口、当前引导态
│   ├── SkillConditionChecker.java               # 施法条件与阵营/安全区/控制状态校验
│   ├── SkillTargetSelector.java                 # 8 种几何选目标算法（含扇形/直线/环形/链式）
│   ├── SkillPipeline.java                       # 统一施法管线（瞬发/前摇/弹道/引导/连招）
│   └── DamageSettlementEngine.java              # 统一伤害/暴击/闪避/护盾吸收/吸血/反伤/死亡结算
├── zone/
│   ├── ActiveDotZone.java                       # 重构为配置驱动的持续区域（支持敌伤/友疗）
│   └── ActiveTrapZone.java                      # 地面预热触发式陷阱
├── MapSummonEntity.java                         # 独立召唤物实体（含跟随/协战 AI）
├── MapDummyEntity.java                          # 测试木桩实体（超高血量、脱战秒回、DPS统计）
└── module/
    ├── MapModCombat.java                        # 精简为门面组件，协调 SkillPipeline/Buff/Zone/Summon
    ├── MapModBuff.java                          # 场景级 Buff 批量同步窗口与离线/死亡钩子管理
    └── MapModTraining.java                      # 比奇城测试木桩刷新、脱战回满与 DPS 统计（仅 mapId=1 装配）

server/game/src/main/java/game/game/modules/gm/
├── GmService.java                               # 领域入口（命令执行 / 命令列表）
├── abs/AbsGmCommand.java                        # GM 命令抽象基类（implements IService，onAfterInit 自动注册）
├── cmd/zhandou/GM_xxx.java                      # 战斗类命令（每命令 1 文件）
├── cmd/yangcheng/GM_xxx.java                    # 养成类命令
├── cmd/wanfa/GM_xxx.java                        # 玩法类命令
├── cmd/xitong/GM_xxx.java                       # 系统类命令
├── handler/MsgGmCommandHandler.java / MsgGmListHandler.java
├── manager/GmManager.java                       # 注册表（中文名+别名双索引、重名 fail-fast）、分发、参数异常与帮助回传
└── model/GmCommandContext.java / GmCommandResult.java
```

---

## 7. 客户端改造与测试便利性设计

### 7.1 前端客户端改造（`client/src/`）
1. **单页 6 槽快捷栏（`WorldView.vue`）**：
   - 底部技能栏扩容为 6 格（快捷键 `1~6`），每个职业的主动技能不超过 6 个，无需翻页；
   - 显示冷却遮罩、**充能层数角标**（如闪现 `2`）与**连招高亮边框+倒计时**（如三绝斩二/三段）；
   - 显示当前引导进度条（如奥术洪流，移动自动打断）。
2. **本职业技能面板支持一键测试（`ModalsPanel.vue`）**：
   - 清晰展示当前职业全部 **6 个技能**（区分普攻/主动/光环/被动与详细机制标签及第 4 章的“测试建议”）；
   - 每个主动技能支持**“装配到槽位”**或直接点击**“立即施放”**（无需换槽即可顺手测试）；
   - 每个被动/光环技能提供**开关拨片**，方便对比开启前后属性与战斗效果差异。
3. **实体 Buff 栏、护盾条与 Canvas 2D 战斗特效（`MapCanvas.vue`）**：
   - 血条上方叠加绘制**白色/青色护盾吸收条**；实体下方绘制实时 **Buff 图标 + 层数角标 + 剩余时间扇形/秒数**（鼠标悬停可查看 Buff 名称与来源）；
   - 新增 Canvas 2D 特效渲染：飞行弹道（火球/火符）、扇形刀光（半月弯刀）、直线剑气/引导激光、环形冲击波、闪电链折线、地面陷阱预警圈、击退/聚怪残影、召唤神兽实体与无敌金光/霸体红边/沉默禁言标志；
   - 飘字区分为：物理白字、魔法紫字、真实伤害金字、暴击大字、护盾吸收青字、治疗绿字、闪避/无敌提示字。

### 7.2 战斗测试木桩与高可读性分类 GM 系统（参考 `E:\work_wbs\server\GameLogic`）
1. **常驻测试木桩（比奇城安全区外东侧刷出 3 个木桩）**：
   - **单体高血量木桩**（HP 100,000，测试单点爆发/斩杀/叠层流血/DPS）；
   - **聚怪群攻木桩群**（3 个间距 180px 的木桩，测试闪电链/黑洞聚怪/扇形/直线/陷阱/击退）；
   - 脱战 5 秒自动满血，并在系统聊天框输出本次战斗总伤害、持续时间与 **DPS**。
2. **分类插件式 GM 架构（`server/game/.../modules/gm/`）**：
   - 抽象基类 **`AbsGmCommand implements IService`**（对标 `GameLogic` 的 `AbstractGMCommand`）：`onInit()` 为 `final`，统一绑定 `GmManager` 后调用子类 `doOnInit()` 注入依赖；`onAfterInit()` 为 `final`，自动 `gmManager.gmRegister(this)`。子类只需实现 `gmCmdName()`（中文名，全服唯一）、`gmAlias()`（英文别名，全服唯一）、`gmHelp()`（三段式：`功能:... 参数:...   说明：...`，无参数写 `参数:无参数`）与 `gmExecute(GmCommandContext)`。
   - **分类由子包决定**：`cmd.zhandou` → 战斗、`cmd.yangcheng` → 养成、`cmd.wanfa` → 玩法、`cmd.xitong` → 系统；不在分类子包、重名、缺帮助均启动期 fail-fast。
   - **统一异常与帮助回传**：参数解析失败抛 `IllegalArgumentException` → 返回 `GmParamInvalid` + 该命令 `gmHelp()`；未知命令返回 `GmCommandNotFound` 并列出全部命令名；其他异常记录日志并返回“GM命令「xxx」执行失败：原因”。
   - **GM 命令清单**（既有 7 条全部迁移 + 新增 8 条战斗调试）：

| 分类 | 中文命令名 | 别名 | 参数 | 功能说明 |
|---|---|---|---|---|
| 战斗 | 重置技能CD | `resetcd` | 无 | 清空自身全部技能冷却、补满充能、重置连招 |
| 战斗 | 一键满状态 | `full` | 无 | 满血满蓝并驱散全部负面/硬控 Buff |
| 战斗 | 添加Buff | `addbuff` | `buffId [层数=1] [目标=self/target]` | 给自己或当前选中目标挂任意 Buff（帮助中列出常用 Buff ID） |
| 战斗 | 移除Buff | `delbuff` | `buffId或all [目标=self/target]` | 按 `MANUAL` 原因移除指定/全部 Buff |
| 战斗 | 查看战斗属性 | `stats` | `[目标=self/target]` | 输出 `NumericContainer` 五层明细、状态位、护盾与 Buff 列表 |
| 战斗 | 召唤测试木桩 | `dummy` | `[数量=1]` | 在脚下周围召唤临时木桩（任意地图，5 分钟后消失） |
| 战斗 | 木桩伤害统计 | `dps` | `[reset]` | 查看/重置自己对木桩的累计伤害与 DPS |
| 战斗 | 切换职业 | `hero` | `1~6` | 切换当前角色职业并重新学会该职业 6 技能、重排快捷栏（一个角色挨个测试六职业） |
| 养成 | 添加金币 | `addgold` | `数量` | 增减金币（负数为扣除） |
| 养成 | 添加经验 | `addexp` | `数量` | 增加经验并自动升级 |
| 养成 | 添加道具 | `additem` | `道具ID [数量=1]` | 发放道具（背包满转邮件） |
| 玩法 | 召唤世界Boss | `spawnboss` | 无 | 立即复活当前地图世界 Boss |
| 玩法 | 切换分线 | `line` | `分线号` | 切换到指定分线 |
| 玩法 | 查看分线状态 | `sublines` | 无 | 查看当前地图活跃分线摘要 |
| 系统 | 发送测试邮件 | `mail` | 无 | 发送一封带附件的测试邮件 |

   - **前端 GM 面板**：打开时发送 `MsgGmListReq`，左侧分类页签（战斗/养成/玩法/系统），右侧为中文命令按钮；点击命令后显示三段式帮助与参数输入框（预填示例参数），点“执行”发送 `中文名 + 参数`；底部保留命令行输入框（中文名/英文别名皆可，兴容前缀 `/`）与执行结果日志。
   - **权限**：当前项目为学习验证项目，延续现状不做正式服开关（如需可后续在 `GlobalConfig` 增加 `gmEnabled`）。

---

## 8. 分阶段实施步骤与验收计划

整个改造按 **由底向上、每阶段均可独立编译并通过单测验证** 的原则拆分为 7 个阶段：

| 阶段 | 实施内容 | 核心产出与修改位置 | 阶段验收标准 |
|---|---|---|---|
| **Phase 1：配置表与配置编译底座** | 新增 `EffectConfig.xlsx` / `BuffConfig.xlsx` / `SummonConfig.xlsx`，升级 `SkillConfig.xlsx`、`HeroConfig.xlsx` 与 `HeroLvConfig.xlsx`（6 职业各 6 技能，共 36 技能 + 2 连招子段及配套 Effect/Buff，新增职业 4~6 成长）；运行 `excel/导出配置.bat` 生成前后端代码；在 `server/common` 实现 `CombatConfigModule`、`NumericType/Layer`、`EffectType`、`IEffectParam` 与全部参数编译类 | `excel/Excels/*.xlsx`、`server/common/.../combat/config/**` | Luban 导出零报错；新增 `CombatConfigCompileTest` 验证全部 36 技能、Effect、Buff 交叉引用完整且热重载失败可回滚 |
| **Phase 2：Numeric + Scheduler + Buff 核心引擎** | 在 `server/game` 实现 `SceneScheduler`（`MapActorManager` 心跳升级为 50ms）、`NumericContainer`（五层属性 + 状态引用计数）、`BuffContainer`（叠层/共存/互斥/覆盖/护盾/4 类效果槽/持久化）、`CombatEventBus` 与 `MapModBuff` | `server/game/.../map/engine/{scheduler,numeric,buff,event}/**`、`DbRole.java`、`SavedBuffDoc.java` | 新增 `NumericContainerTest`、`BuffLifecycleTest` 覆盖五层叠加与回滚、多眩晕引用计数、叠层刷新、互斥覆盖、Timeout vs Dispel 差异、持久化恢复 |
| **Phase 3：22 种原子 Effect 执行器与统一伤害结算** | 实现 `EffectEngine`、`EffectContext`、`DamageSettlementEngine` 与全部 22 个原子执行器（伤害/百分比/状态联动/治疗/护盾/控场/驱散/网格防穿墙位移与击退牵引/区域/陷阱/弹射/减CD/嘲讽/光环/事件触发/召唤） | `server/game/.../map/engine/effect/**`、`DamageSettlementEngine.java` | 新增 `DamageAndEffectTest` 覆盖护盾吸收与破碎触发、无敌免疫、霸体免控、反伤递归 depth 上限、撞墙眩晕、斩杀刷新 CD、5 层流血引爆、不屈拦截致死 |
| **Phase 4：Skill 管线、Zone/Trap、召唤物与木桩集成** | 实现 `SkillConditionChecker`、`SkillTargetSelector`（8 种几何）、`SkillPipeline`（前摇/弹道/引导打断/连招/充能）、`ActiveTrapZone`、`MapSummonEntity`、`MapDummyEntity`；重构 `MapModCombat` 彻底删除 `switch(skillId)`，怪物与 Boss 全部接入新管线 | `server/game/.../map/engine/{skill,zone}/**`、`MapModCombat.java`、`MapModMonster.java` | 新增 `SkillPipelineTest` 覆盖前摇打断、弹道延迟命中、引导被移动/眩晕打断、3 段连招超时重置、2 层充能恢复、扇形/直线/环形/链式命中、召唤物生命周期 |
| **Phase 5：出生全学本职业技能、协议升级与分类 GM 系统** | 扩展 `protobuf/client/*.proto` 并运行 `protobuf/导出协议.bat`；改造 `AccountActorManager` / `SkillManager` / `PlayerLogin` 实现出生即学会本职业全部 6 技能与单页 6 槽自动装配、创角支持 6 职业；参考 `GameLogic` 重构 `gm` 模块为 `AbsGmCommand` 分类自动注册 + `MsgGmListReq/Resp`；适配 `RoleSnapshotCodec` 跨服携带 `savedBuffs` | `protobuf/client/*.proto`、`SkillManager.java`、`modules/gm/**`、`AccountActorManager.java` | 全服 Gradle 编译通过；`ClientMsgRoutingTest` & `DomainServiceBoundaryTest` 全部绿灯；跨服切图长效 Buff 无损携带 |
| **Phase 6：客户端 UI 与 Canvas 2D 特效改造** | 改造 `WorldView.vue`（单页 6 槽、充能角标、连招高亮、引导条）、`RoleSelectView.vue`（创角展示 6 职业）、`ModalsPanel.vue`（本职业 6 技能面板、一键施法、被动开关、可视化分类 GM 面板）、`MapCanvas.vue`（新职业外观色、护盾条、多 Buff 图标与层数、弹道/扇形/直线/环形/闪电链/陷阱/召唤物/木桩与彩色飘字） | `client/src/stores/mmoStore.ts`、`client/src/components/{WorldView,ModalsPanel,MapCanvas}.vue` | `client` `npm run build` 零报错；页面交互流畅无报错 |
| **Phase 7：全集群联调与六职业 36 技能端到端实战验收** | 通过 `deploy/start.bat` 启动全集群，按第 4 章“测试建议”用 GM `切换职业` 挨个体验六职业，在比奇城木桩区、盟重荒野 Boss 与沙巴克跨服秘境逐类实测：连招、引导打断、2 层充能闪现、撞墙击退、聚怪沉默、护盾破碎、延时炸弹 vs 净化、5 层流血引爆、不屈抗死、陷阱触发、召唤神兽与跨服 Buff 保留 | 全集群运行验收 + `robot` 压测回归（机器人随机 1~6 职业） | 六职业 36 个技能前后端表现一致，50ms 心跳下 `MapActor` CPU 与内存平稳无异常 |

---

## 9. 风险与关键约束检查清单

1. **反伤/触发链防死循环**：`EffectContext` 强制携带 `chainDepth`（上限 `4`），反伤伤害标记 `isReflect=true` 不可再次触发反伤与吸血，彻底杜绝双人互开反伤甲导致栈溢出。
2. **位移与击退防穿墙卡死**：`TELEPORT`、`DASH_CHARGE`、`KNOCKBACK`、`PULL_GATHER` 统一复用 `MapGrid` 步进射线采样，只落点于合法可行走网格，杜绝穿入障碍物或越出地图边界。
3. **跨服单写主权与长效 Buff 一致性**：短效战斗 Buff、陷阱、持续区域、召唤物均严格绑定当前 `MapWorldEngine` 生命周期，切图/跨服时自动清理；仅 `isSave=true` 的长效 Buff 经 `DbRole.savedBuffs` 随主权迁移同步，确保跨服零脏数据。
4. **架构守卫合规**：所有配置类严格归口 `server/common/.../combat/config/`，所有地图战斗运行时类严格归口 `server/game/.../map/engine/`，保证 `portal`/`center`/`insight` 零污染并通过 `DomainServiceBoundaryTest`。
5. **逻辑时间统一**：战斗内所有 CD、充能、前摇、弹道、Buff 到期、引导心跳一律使用 `GameClock.nowMillis()`，确保与 `insight` 分布式逻辑时间调整完全兼容。
6. **协议不兼容变更**：`MapBuffChangePush` 结构与 `SkillConfig` 字段均为破坏性修改，前后端与 `robot` 压测工具必须同批发布；老角色数据通过登录幂等补齐自动迁移，无需清库。
7. **50ms 心跳开销**：怪物 AI 决策仍按 200ms 节流、玩家 10s 脏同步回 Game 不变；`MapNumericSyncPush` 每 Tick 合并下发，无变化不发送。

---

## 10. 待审核确认事项

| # | 事项 | 本方案默认取值 | 备选 |
|---|---|---|---|
| 1 | 职业与技能均分 | 6 职业 × 6 技能（战士/法师/道士/刺客/游侠/神官，见第 4 章） | 4 职业 × 9 技能；或调整个别技能归属/职业名 |
| 2 | 快捷栏形态 | 单页 6 槽（`1~6`） | — |
| 3 | 一个角色体验六职业 | 新增 GM `切换职业`（`hero 1~6`） | 只能分别建角色（单服每账号最多 3 个角色） |
| 4 | 新职业美术 | 前端复用现有立绘/精灵并按职业染色区分（刺客暗紫、游侠翠绿、神官金白） | 新增独立立绘素材 |
| 5 | 护甲公式 | 改用平滑曲线 `armor/(armor+100)` | 保留原 `armor/100` 线性公式 |
| 6 | 木桩位置 | 比奇城安全区东侧外（中心 `(1280,1856)` 向东约 520px，落地前按网格校正到可行走点） | 其他位置 |
| 7 | GM 权限 | 不加开关（学习项目） | 增加 `gmEnabled` 配置 |

---

## 附录 A：`SkillConfig` 完整配置（36 技能 + 2 连招子段 + 1 召唤物技能）

列说明：`类`=category（1普攻 2主动 3被动 4光环 5连招子段）；`释`=releaseType（1自身 2单体 3地面 4方向）；`形`=selectShape(shapeParams)（1自身 2单体 3自身圆 4目标/落点圆 5扇形 6直线 7环形）；`阵`=targetFaction（1敌 2友 4自身）；E=Effect、B=Buff。

### A.1 战士（heroId=1）
| ID | 名称 | 类 | CD(ms) | 蓝 | 释 | 射程 | 形 | 阵/上限 | 时间轴/特殊 | self E/B | target E/B |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1001 | 基本剑术 | 1 | 800 | 1 | 2 | 200 | 2 | 1/1 | — | — | E101 |
| 1002 | 野蛮冲撞 | 2 | 3000 | 5 | 3 | 380 | 4(150) | 1/8 | — | E115 | E102 / B3001 |
| 1003 | 金钟回血 | 2 | 6000 | 6 | 2 | 200 | 2 | 2/1 | 无目标则自己 | — | E103 / B1001 |
| 1004 | 烈火旋风 | 2 | 9000 | 10 | 1 | 0 | 1 | 4/1 | — | E130 | — |
| 1005 | 荆棘反甲 | 2 | 15000 | 10 | 1 | 0 | 1 | 4/1 | — | E112 / B1005 | — |
| 1006 | 不屈意志 | 3 | — | — | — | — | — | — | passiveBuffs B4002 | — | — |

### A.2 法师（heroId=2）
| ID | 名称 | 类 | CD(ms) | 蓝 | 释 | 射程 | 形 | 阵/上限 | 时间轴/特殊 | self E/B | target E/B |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1101 | 雷电术 | 1 | 1000 | 2 | 2 | 480 | 2 | 1/1 | 前摇 200 | — | E201 |
| 1102 | 烈焰火球 | 2 | 3000 | 6 | 2 | 520 | 4(90) | 1/5 | 前摇 300 + 弹道 650px/s | — | E202 / B2002 |
| 1103 | 冰咆哮 | 2 | 6000 | 8 | 2 | 360 | 4(130) | 1/8 | 前摇 250 | — | E203 / B3003 |
| 1104 | 火墙术 | 2 | 9000 | 10 | 3 | 420 | 1 | 4/1 | — | E230 | — |
| 1105 | 震荡星环 | 2 | 7000 | 9 | 1 | 0 | 7(120,280) | 1/12 | — | — | E205 / B2005 |
| 1106 | 炎爆印记 | 2 | 9000 | 10 | 2 | 460 | 2 | 1/1 | — | — | E218 / B2008 |

### A.3 道士（heroId=3）
| ID | 名称 | 类 | CD(ms) | 蓝 | 释 | 射程 | 形 | 阵/上限 | 时间轴/特殊 | self E/B | target E/B |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1201 | 灵魂火符 | 1 | 1000 | 2 | 2 | 440 | 2 | 1/1 | 弹道 700px/s | — | E301 |
| 1202 | 困魔咒 | 2 | 6000 | 7 | 2 | 380 | 2 | 1/1 | — | — | E303 / B3004 |
| 1203 | 引爆剧毒 | 2 | 8000 | 8 | 2 | 400 | 4(160) | 1/8 | — | — | E305 |
| 1204 | 群体施毒术 | 2 | 8000 | 9 | 3 | 400 | 1 | 4/1 | — | E330 | — |
| 1205 | 召唤烈焰神兽 | 2 | 20000 | 15 | 1 | 0 | 1 | 4/1 | — | E310 | — |
| 1206 | 道法自然 | 3 | — | — | — | — | — | — | passiveBuffs B4004 | — | — |

### A.4 刺客（heroId=4）
| ID | 名称 | 类 | CD(ms) | 蓝 | 释 | 射程 | 形 | 阵/上限 | 时间轴/特殊 | self E/B | target E/B |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1301 | 三绝斩·疾风斩 | 1 | 1500 | 2 | 2 | 220 | 2 | 1/1 | combo→1311，窗口 4000 | — | E108 |
| 1311 | 三绝斩·破甲挑斩 | 5 | 0 | 2 | 2 | 220 | 2 | 1/1 | combo→1312，窗口 4000 | — | E109 / B2004 |
| 1312 | 三绝斩·裂地终结 | 5 | 0 | 3 | 2 | 220 | 2 | 1/1 | — | — | E110 |
| 1302 | 影袭 | 2 | 8000 | 8 | 2 | 400 | 2 | 1/1 | — | E116 / B1002 | E107 / B3002 |
| 1303 | 暗影闪现 | 2 | 0 | 4 | 4 | 0 | 1 | 4/1 | **2 层充能，6000ms/层** | E206 / B1004 | — |
| 1304 | 半月弯刀 | 2 | 4000 | 6 | 4 | 0 | 5(220,120) | 1/10 | — | — | E105 / B2001 |
| 1305 | 断头斩 | 2 | 10000 | 8 | 2 | 220 | 2 | 1/1 | — | B1013 | E111 |
| 1306 | 嗜血狂怒 | 3 | — | — | — | — | — | — | passiveBuffs B4001 | — | — |

### A.5 游侠（heroId=5）
| ID | 名称 | 类 | CD(ms) | 蓝 | 释 | 射程 | 形 | 阵/上限 | 时间轴/特殊 | self E/B | target E/B |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1401 | 穿云箭 | 1 | 1200 | 2 | 4 | 0 | 6(420,50) | 1/10 | — | — | E106 |
| 1402 | 震退射击 | 2 | 8000 | 8 | 1 | 0 | 3(180) | 1/12 | — | — | E208, E207 |
| 1403 | 冰霜爆裂陷阱 | 2 | 3000 | 6 | 3 | 400 | 1 | 4/1 | — | E308 | — |
| 1404 | 弹射箭 | 2 | 5000 | 8 | 2 | 460 | 2 | 1/1 | — | — | E211 |
| 1405 | 鹰眼光环 | 4 | — | — | — | — | — | — | passiveBuffs B5001（可开关） | — | — |
| 1406 | 风之护佑 | 3 | — | — | — | — | — | — | passiveBuffs B4003 | — | — |

### A.6 神官（heroId=6）
| ID | 名称 | 类 | CD(ms) | 蓝 | 释 | 射程 | 形 | 阵/上限 | 时间轴/特殊 | self E/B | target E/B |
|---|---|---|---|---|---|---|---|---|---|---|---|
| 1501 | 圣光洪流 | 2 | 6000 | 10 | 2 | 480 | 6(480,40) | 1/8 | **引导 3000/400，移动&控制打断** | — | E210 |
| 1502 | 审判之环 | 2 | 12000 | 12 | 3 | 420 | 4(260) | 1/12 | — | — | E219, E209 / B3005, B3006 |
| 1503 | 圣盾术 | 2 | 18000 | 12 | 1 | 0 | 1 | 4/1 | — | B1007 | — |
| 1504 | 群体治愈术 | 2 | 4000 | 6 | 1 | 0 | 3(280) | 2/10 | — | — | E302 / B1011 |
| 1505 | 神圣净化 | 2 | 12000 | 6 | 1 | 0 | 1 | 4/1 | **allowInStun / allowInSilence** | E306, E431 / B1003 | — |
| 1506 | 圣光无敌 | 2 | 25000 | 15 | 1 | 0 | 1 | 4/1 | — | B1006 | — |

### A.7 召唤物专用
| ID | 名称 | 类 | CD(ms) | 释 | 射程 | 形 | 阵/上限 | target E |
|---|---|---|---|---|---|---|---|---|
| 9001 | 火焰喷吐 | 2 | 2500 | 2 | 160 | 5(180,90) | 1/5 | E901 |

> 实现注意：形状 `8=链式` 未被任何技能使用（弹射箭使用能表达逐跳衰减的 `CHAIN_BOUNCE` 效果），仅在 `SkillTargetSelector` 中实现并单测覆盖。

---

## 附录 B：`EffectConfig` 完整配置

> Effect ID 仅为唯一编号（按原始分组编号），与职业无强绑定。

| ID | 名称 | EffectType | params |
|---|---|---|---|
| 101 | 基本剑术伤害 | DAMAGE_CALC | `PHYS,1000,5,0,0,100` |
| 102 | 野蛮冲撞伤害 | DAMAGE_CALC | `MAGIC,1000,28` |
| 103 | 金钟回血治疗 | HEAL_CALC | `800,50,0` |
| 104 | 烈火旋风跳伤 | DAMAGE_CALC | `PHYS,500,12,0,0,100` |
| 105 | 半月弯刀伤害 | DAMAGE_CALC | `PHYS,1400,20` |
| 106 | 穿云箭伤害 | DAMAGE_CALC | `PHYS,1300,15,0,300` |
| 107 | 影袭伤害 | DAMAGE_CALC | `PHYS,1200,20` |
| 108 | 疾风斩伤害 | DAMAGE_CALC | `PHYS,900,10` |
| 109 | 破甲挑斩伤害 | DAMAGE_CALC | `PHYS,1100,10` |
| 110 | 裂地终结（破甲联动） | DAMAGE_BY_TARGET_BUFF | `2004,2000,0,0,PHYS,1200,1000` |
| 111 | 断头斩伤害 | DAMAGE_CALC | `PHYS,1500,20,0,0,0,12,30` |
| 112 | 荆棘嘲讽 | TAUNT | `280,4000` |
| 113 | 大出血 | DAMAGE_PERCENT_HP | `TARGET_MAX_HP,80,3000,TRUE` |
| 114 | 流血跳伤 | DAMAGE_CALC | `TRUE,150,0` |
| 115 | 野蛮冲撞瞬移 | TELEPORT | `380,POINT` |
| 116 | 影袭冲锋 | DASH_CHARGE | `400,60` |
| 118 | 刷新断头斩 | REDUCE_COOLDOWN | `1305,0,1000` |
| 119 | 断头斩击杀监听 | REGISTER_TRIGGER | `ON_KILL,1000,0,1305,118` |
| 120 | 嗜血·暴击监听 | REGISTER_TRIGGER | `ON_CRIT,1000,2000,0,121` |
| 121 | 嗜血回血 | HEAL_CALC | `0,0,60` |
| 122 | 嗜血·击杀监听 | REGISTER_TRIGGER | `ON_KILL,1000,0,0,123` |
| 123 | 全技能减 CD 2 秒 | REDUCE_COOLDOWN | `ALL,2000,0` |
| 124 | 不屈·濒死监听 | REGISTER_TRIGGER | `ON_BEFORE_FATAL,1000,30000,0,125;126` |
| 125 | 施加不屈无敌 | ADD_BUFF | `1008,1,0,1000` |
| 126 | 施加不屈护盾 | ADD_BUFF | `1009,1,0,1000` |
| 130 | 烈火旋风区域 | SPAWN_DOT_ZONE | `FOLLOW,260,3000,500,104,0,ENEMY` |
| 201 | 雷电术伤害 | DAMAGE_CALC | `MAGIC,1000,8` |
| 202 | 火球伤害 | DAMAGE_CALC | `MAGIC,1300,15` |
| 203 | 冰咆哮伤害 | DAMAGE_CALC | `MAGIC,1100,40` |
| 204 | 火墙跳伤 | DAMAGE_CALC | `MAGIC,600,15` |
| 205 | 星环伤害 | DAMAGE_CALC | `MAGIC,1600,20` |
| 206 | 闪现位移 | TELEPORT | `260,DIRECTION` |
| 207 | 震退击退 | KNOCKBACK | `160,CASTER,3007` |
| 208 | 震退射击伤害 | DAMAGE_CALC | `PHYS,600,10` |
| 209 | 审判聚拢 | PULL_GATHER | `900,CENTER` |
| 210 | 圣光洪流跳伤 | DAMAGE_CALC | `MAGIC,400,10` |
| 211 | 弹射箭弹射 | CHAIN_BOUNCE | `5,240,120,212,0,2007` |
| 212 | 弹射箭伤害 | DAMAGE_CALC | `PHYS,1000,10` |
| 213 | 圣盾吸收 | ADD_SHIELD | `0,1200,300` |
| 214 | 圣光爆发 | SPAWN_DOT_ZONE | `TARGET,220,0,0,215,2006,ENEMY` |
| 215 | 圣光爆发伤害 | DAMAGE_CALC | `MAGIC,500,10` |
| 216 | 炎爆 | SPAWN_DOT_ZONE | `TARGET,200,0,0,217,0,ENEMY` |
| 217 | 炎爆伤害 | DAMAGE_CALC | `MAGIC,3000,50` |
| 218 | 印记施加伤害 | DAMAGE_CALC | `MAGIC,500,5` |
| 219 | 审判之环伤害 | DAMAGE_CALC | `MAGIC,1200,10` |
| 220 | 灼烧跳伤 | DAMAGE_CALC | `MAGIC,120,5` |
| 230 | 火墙区域 | SPAWN_DOT_ZONE | `GROUND,180,3000,500,204,2002,ENEMY` |
| 301 | 灵魂火符伤害 | DAMAGE_CALC | `MAGIC,1000,6` |
| 302 | 群体治愈 | HEAL_CALC | `900,55,0` |
| 303 | 困魔咒伤害 | DAMAGE_CALC | `MAGIC,900,25` |
| 304 | 毒雾跳伤 | DAMAGE_CALC | `MAGIC,400,10` |
| 305 | 引爆剧毒 | DAMAGE_BY_TARGET_BUFF | `2001;2002;2003,0,800,1,TRUE,0,0` |
| 306 | 净化驱散 | DISPEL_BUFF | `DEBUFF_ALL,3,0` |
| 307 | 圣光回血 | HEAL_CALC | `0,0,80` |
| 308 | 埋设冰霜陷阱 | SPAWN_TRAP | `80,160,600,15000,3,309,3008;2009` |
| 309 | 陷阱伤害 | DAMAGE_CALC | `MAGIC,1200,20` |
| 310 | 召唤烈焰神兽 | SUMMON_UNIT | `1,30000,1,600,800` |
| 311 | 鹰眼光环脉冲 | AURA_PULSE | `300,ALLY,1010` |
| 312 | 风之护佑·受击监听 | REGISTER_TRIGGER | `ON_DAMAGED,250,8000,0,313` |
| 313 | 施加风之护盾 | ADD_BUFF | `1012,1,0,1000` |
| 314 | 回春跳疗 | HEAL_CALC | `200,0,30` |
| 315 | 中毒跳伤 | DAMAGE_CALC | `TRUE,60,0` |
| 330 | 毒雾区域 | SPAWN_DOT_ZONE | `GROUND,190,3000,500,304,2003,ENEMY` |
| 401 | 眩晕 | SET_STATE_FLAG | `STATE_STUN,1` |
| 402 | 定身 | SET_STATE_FLAG | `STATE_ROOT,1` |
| 403 | 沉默 | SET_STATE_FLAG | `STATE_SILENCE,1` |
| 404 | 霸体 | SET_STATE_FLAG | `STATE_SUPER_ARMOR,1` |
| 405 | 无敌 | SET_STATE_FLAG | `STATE_INVINCIBLE,1` |
| 406 | 嘲讽标记 | SET_STATE_FLAG | `STATE_TAUNT,1` |
| 411 | 金钟减伤 | MODIFY_NUMERIC | `DMG_RED_PCT,ADD,300` |
| 412 | 疾行移速 | MODIFY_NUMERIC | `MOVE_SPEED,PCT,350` |
| 413 | 荆棘反伤 | MODIFY_NUMERIC | `REFLECT_PCT,ADD,350` |
| 414 | 荆棘护甲 | MODIFY_NUMERIC | `ARMOR_P,PCT,400` |
| 415 | 光环攻击 | MODIFY_NUMERIC | `ATTACK,PCT,150` |
| 416 | 光环法攻 | MODIFY_NUMERIC | `MAGIC_ATTACK,PCT,150` |
| 417 | 光环暴击 | MODIFY_NUMERIC | `CRIT_RATE,ADD,100` |
| 418 | 蚀毒易伤/层 | MODIFY_NUMERIC | `DMG_RED_PCT,ADD,-120` |
| 419 | 破甲·物防 | MODIFY_NUMERIC | `ARMOR_P,PCT,-300` |
| 420 | 破甲·魔防 | MODIFY_NUMERIC | `ARMOR_M,PCT,-300` |
| 421 | 星环减速 | MODIFY_NUMERIC | `MOVE_SPEED,PCT,-400` |
| 422 | 圣光减速 | MODIFY_NUMERIC | `MOVE_SPEED,PCT,-500` |
| 423 | 破绽易伤 | MODIFY_NUMERIC | `DMG_RED_PCT,ADD,-150` |
| 424 | 重伤减疗 | MODIFY_NUMERIC | `HEAL_RECV_PCT,ADD,-500` |
| 425 | 道法·冷却缩减 | MODIFY_NUMERIC | `CDR_PCT,ADD,150` |
| 426 | 道法·治疗加成 | MODIFY_NUMERIC | `HEAL_INC_PCT,ADD,200` |
| 427 | 道法·法力上限 | MODIFY_NUMERIC | `MP_MAX,PCT,200` |
| 428 | 战意·攻击 | MODIFY_NUMERIC | `ATTACK,PCT,100` |
| 429 | 不屈护盾 | ADD_SHIELD | `0,0,400` |
| 430 | 风之护盾 | ADD_SHIELD | `0,0,150` |
| 431 | 净化回蓝 | MODIFY_MP | `20,100` |
| 901 | 火焰喷吐伤害 | DAMAGE_CALC | `MAGIC,1000,10` |

---

## 附录 C：`BuffConfig` 完整配置

列说明：`类` 1正面 2负面 3硬控 4被动 5光环；`共存` 0独立 1叠层刷新 2仅刷新 3移除重加 4拒绝；`驱`=dispelPriority；`死移`=deathRemove；广播默认 `2=AOI`。

| ID | 名称 | 类 | 时长(ms) | 层 | 共存 | Tick(ms) | 驱 | 死移 | addEffects | tickEffects | remove/expire/maxLayer | 备注 |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1001 | 金钟罩 | 1 | 5000 | 1 | 2 | 0 | 1 | 是 | 411 | — | — | 战士 |
| 1002 | 影袭霸体 | 1 | 3000 | 1 | 2 | 0 | 0 | 是 | 404 | — | — | 刺客 |
| 1003 | 净化霸体 | 1 | 2500 | 1 | 2 | 0 | 0 | 是 | 404 | — | — | 神官 |
| 1004 | 疾行 | 1 | 2000 | 1 | 2 | 0 | 1 | 是 | 412 | — | — | 刺客 |
| 1005 | 荆棘反甲 | 1 | 6000 | 1 | 2 | 0 | 1 | 是 | 413, 414 | — | — | 战士 |
| 1006 | 圣光无敌 | 1 | 3000 | 1 | 4 | 1000 | 0 | 是 | 405 | 307 | — | 神官 |
| 1007 | 圣盾术 | 1 | 8000 | 1 | 3 | 0 | 1 | 是 | 213 | — | remove: 214 | 神官；破盾/到期均触发圣光爆发 |
| 1008 | 不屈无敌 | 1 | 2000 | 1 | 2 | 0 | 0 | 是 | 405 | — | — | 战士 |
| 1009 | 不屈护盾 | 1 | 6000 | 1 | 3 | 0 | 0 | 是 | 429 | — | — | 战士；overlayBuffIds=1012 |
| 1010 | 鹰眼光环增益 | 5 | 1500 | 1 | 2 | 0 | 0 | 是 | 415, 416, 417 | — | — | 游侠光环脉冲持续刷新 |
| 1011 | 回春 | 1 | 4000 | 1 | 2 | 1000 | 1 | 是 | — | 314 | — | 神官 |
| 1012 | 风之护盾 | 1 | 5000 | 1 | 3 | 0 | 1 | 是 | 430 | — | — | 游侠 |
| 1013 | 断头斩击杀监听 | 1 | 500 | 1 | 2 | 0 | 0 | 是 | 119 | — | — | 刺客；broadcastType=0 |
| 2001 | 流血 | 2 | 6000 | 5 | 1 | 1000 | 1 | 是 | — | 114 | maxLayer: 113，resetLayerOnMax | 5 层引爆大出血 |
| 2002 | 灼烧 | 2 | 3000 | 3 | 1 | 500 | 1 | 是 | — | 220 | — | |
| 2003 | 破防蚀毒 | 2 | 4000 | 5 | 1 | 1000 | 1 | 是 | 418 | 315 | — | 易伤随层数线性增长 |
| 2004 | 破甲 | 2 | 5000 | 1 | 2 | 0 | 1 | 是 | 419, 420 | — | — | |
| 2005 | 星环减速 | 2 | 3000 | 1 | 2 | 0 | 1 | 是 | 421 | — | — | |
| 2006 | 圣光减速 | 2 | 3000 | 1 | 2 | 0 | 1 | 是 | 422 | — | — | |
| 2007 | 破绽 | 2 | 5000 | 1 | 2 | 0 | 1 | 是 | 423 | — | — | |
| 2008 | 炎爆印记 | 2 | 4000 | 1 | 4 | 0 | 1 | 是 | — | — | expire: 216 | 驱散则不爆炸 |
| 2009 | 重伤 | 2 | 5000 | 1 | 2 | 0 | 1 | 是 | 424 | — | — | |
| 2010 | 嘲讽 | 3 | 3000 | 1 | 2 | 0 | 1 | 是 | 406 | — | — | TAUNT 对玩家目标施加 |
| 3001 | 眩晕 | 3 | 3000 | 1 | 2 | 0 | 1 | 是 | 401 | — | — | |
| 3002 | 影袭眩晕 | 3 | 1500 | 1 | 2 | 0 | 1 | 是 | 401 | — | — | |
| 3003 | 冰冻 | 3 | 3000 | 1 | 2 | 0 | 1 | 是 | 401 | — | — | 前端蓝色冰封表现 |
| 3004 | 困魔定身 | 3 | 3000 | 1 | 2 | 0 | 1 | 是 | 402 | — | — | |
| 3005 | 审判沉默 | 3 | 2000 | 1 | 2 | 0 | 1 | 是 | 403 | — | — | |
| 3006 | 审判禁锢 | 3 | 2000 | 1 | 2 | 0 | 1 | 是 | 402 | — | — | |
| 3007 | 撞墙眩晕 | 3 | 1500 | 1 | 2 | 0 | 1 | 是 | 401 | — | — | |
| 3008 | 冰霜定身 | 3 | 2500 | 1 | 2 | 0 | 1 | 是 | 402 | — | — | |
| 4001 | 嗜血狂怒 | 4 | 0 | 1 | 4 | 0 | 0 | 否 | 120, 122 | — | — | 刺客被动；broadcastType=1 |
| 4002 | 不屈意志 | 4 | 0 | 1 | 4 | 0 | 0 | 否 | 124 | — | — | 战士被动；broadcastType=1 |
| 4003 | 风之护佑 | 4 | 0 | 1 | 4 | 0 | 0 | 否 | 312 | — | — | 游侠被动；broadcastType=1 |
| 4004 | 道法自然 | 4 | 0 | 1 | 4 | 0 | 0 | 否 | 425, 426, 427 | — | — | 道士被动；broadcastType=1 |
| 5001 | 鹰眼光环 | 5 | 0 | 1 | 4 | 1000 | 0 | 否 | — | 311 | — | 游侠光环；死亡期间脉冲暂停 |
| 9001 | 战意药剂 | 1 | 1800000 | 1 | 2 | 0 | 0 | 否 | 428 | — | — | **isSave=true、offlineCountdown=false**，GM 添加后验证切图/下线/跨服持久化 |

> 所有硬控 Buff（3001~3008、2010）的 `mutexBuffIds` 留空，免控由 3.3.2 第 0 条统一的霸体/无敌规则处理。

---

## 附录 D：`SummonConfig`、`HeroConfig` 与 `HeroLvConfig`

| SummonConfig ID | 名称 | inheritHpPct | inheritAtkPct | baseSpeed | attackRange | skills | durationMs | maxCount |
|---|---|---|---|---|---|---|---|---|
| 1 | 烈焰神兽 | 800 | 600 | 260 | 140 | 9001 | 30000 | 1 |

| HeroConfig ID | 职业 | 称号 | initSkill | skills（6 个） | 自动装配快捷栏（取 category 1/2） | 出生点 |
|---|---|---|---|---|---|---|
| 1 | 战士 | 玛法战神 | 1001 | 1001~1006 | 1001~1005（5 槽） | (1280,1856) |
| 2 | 法师 | 元素魔导 | 1101 | 1101~1106 | 1101~1106（6 槽） | (1320,1856) |
| 3 | 道士 | 玄门天师 | 1201 | 1201~1206 | 1201~1205（5 槽） | (1240,1856) |
| 4 | 刺客 | 影刃修罗 | 1301 | 1301~1306 | 1301~1305（5 槽） | (1360,1856) |
| 5 | 游侠 | 苍穹神射 | 1401 | 1401~1406 | 1401~1404（4 槽；1405 光环在面板开关） | (1200,1856) |
| 6 | 神官 | 圣光祭司 | 1501 | 1501~1506 | 1501~1506（6 槽） | (1280,1816) |

> 出生点落地前按 `MapGrid` 校正到最近可行走点。

`HeroLvConfig` 新增职业 4~6 各 10 级成长（主键 `heroId×100+lv`），以现有数值为基准派生：
- **刺客**：攻击 = 战士 × 1.15，血量 = 战士 × 0.85，蓝量/双抗同战士；
- **游侠**：攻击 = 法师 × 1.05，血量 = 法师 × 1.10，蓝量 = 法师 × 0.85，双抗同法师；
- **神官**：攻击 = 道士 × 0.90，血量 = 道士 × 1.10，蓝量 = 道士 × 1.15，魔抗 = 道士 + 3。
