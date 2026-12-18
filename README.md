<div align="center">

# BiomeSense

**面向 Paper 26.4.1 与 Java 25 的意图感知型群系感官呈现系统**  
*Intent-Aware, Anti-Fatigue Sensory Biome Presence Engine for Modern Minecraft Servers*

[![Paper API](https://img.shields.io/badge/Paper_API-26.4.1-38BDF8?style=flat-square&logo=minecraft&logoColor=white)](https://papermc.io/)
[![Java](https://img.shields.io/badge/Java-25_LTS-F59E0B?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/25/)
[![Folia](https://img.shields.io/badge/Folia-Region_Thread_Safe-3FB950?style=flat-square)](https://papermc.io/software/folia)
[![Biomes](https://img.shields.io/badge/Biomes-68_Vanilla_%2B_Datapacks-A855F7?style=flat-square)](#5-paper-2641-全量-68-原版群系感官谱系)
[![Release](https://img.shields.io/badge/Release-v1.0.0-EC4899?style=flat-square)](https://github.com/obsidianplusplus/biome-sense/releases/tag/v1.0.0)

[设计哲学](#1-核心痛点与设计哲学) · [动态原理解析](#2-四大核心原理动画解析) · [七阶决策架构](#3-系统架构与七阶决策流水线) · [主动与隐式交互](#4-玩家意图捕获与原生交互体系) · [26.4.1 全量群系表](#5-paper-2641-全量-68-原版群系感官谱系) · [指令与配置](#6-指令权限与参数调优) · [构建与部署](#7-安装与源码构建)

</div>

---

## 1. 核心痛点与设计哲学

在开放世界 RPG（如《塞尔达传说：旷野之息》《艾尔登法环》《对马岛之魂》）中，地名与环境音效的揭示从不是简单的「坐标碰撞触发器」，而是一套高度契合**人类注意力曲线**的认知反馈系统。

传统 Minecraft 群系提示插件通常陷入以下两种极端：
1. **无脑瞬时触发**：只要脚下坐标跨过群系噪声边界立即弹出中央大标题——导致交界处建房往返刷屏、横穿十几格小河打断旅途、鞘翅滑翔连续轰炸、战斗时遮挡准星。
2. **一刀切死板长冷却**：为了防刷屏强加 `45s ~ 60s` 全局冷却——结果玩家刚通过 `/tp` 传送、穿过下界传送门、或从鞘翅滑翔降落到一片陌生花海，**最期待知道「这是哪儿」的瞬间却因为冷却而毫无反应**。

**BiomeSense** 的核心目标是达成如下感官平衡：

> **「玩家在主观上期待认知新环境的时刻，提示如呼吸般自然浮现；而在往返穿梭、交战挖掘、高速过境或边缘试探时，系统保持克制与静默。」**

### 典型游戏场景对比

| 真实游戏场景 | 传统群系提示插件 | BiomeSense 意图感知引擎 |
| :--- | :--- | :--- |
| **沿锯齿状群系边缘行走蹭角** | 进出 1~2 格碎块反复闪烁 Title | **五点定向空间共识**（$< 3/5$）直接判定为边缘噪声，完全静默 |
| **在交界处建基地 / 砍树反复横跳 (`A ↔ B`)** | 每次跨线或冷却一到就重复刷屏 | **88m 局域领地记忆圈**自动抑制已知群系往返；远行 $>180\text{m}$ 归来才触发「归乡」 |
| **跑步或划船横穿狭窄河流 / 沙滩** | 弹出「河流」再弹回「平原」，割裂感极强 | `RIVER_SHORE` **过渡走廊机制**：快速横穿静默，河畔停步垂钓或顺流泛舟才轻语提示 |
| **鞘翅高速滑翔 / 冰船疾驰掠过十余个群系** | 空中连续弹窗，音效叠音严重 | 自动进入 `IN_HIGH_SPEED_TRANSIT` **过境静默态**；**双脚落地停驻 $0.9\text{s}$ 瞬间**揭示终点 |
| **`/tp` 传送 / 跨维度传送门 / 死亡重生** | 若处于全局冷却期内则被吞掉不显示 | **高意图空间跃迁直通**：无视常规疲劳阈值，区块稳定后立即电影级揭示 |
| **晴朗雪坡地表经过浅层 3D 地下洞窟上方** | 在阳光雪地上误弹「冰晶洞窟 / 深暗之域」 | **3D 立体封闭度校验**：检测露天与天空光照（$\ge 12$），精准拦截浅层洞窟溢出 |
| **与怪物激战退入新群系** | 硕大字体直接糊在准星上干扰瞄准 | **战斗避让挂起**（`IN_ACTIVE_COMBAT`），待脱战安全后温和补现（`COMBAT_CLEAR_REVEAL`） |
| **同生态谱系微移（如 `森林 → 桦木森林`）** | 与跨维度同级的大标题，容易视觉审美疲劳 | **生态谱系降级**：自动采用不挡准星的快捷栏上方 **ActionBar 轻语 + 轻柔环境音** |
| **群系曾被静默，玩家停下脚步环顾四周风景** | 死寂无响应，除非手敲查询指令 | **隐式驻足环顾检测**：识别低速 + 水平平滑转头（累计 $\Delta\text{Yaw} \ge 78^\circ$）自动浮现轻语 |
| **玩家随时想确认当前所在群系与海拔** | 必须打开 F3 调试满屏乱码或输入指令 | **手持指南针 / 望远镜 / 地图**，或 **潜行 + 仰望天空 $0.8\text{s}$** 即刻唤出全息状态条 |

---

## 2. 四大核心原理动画解析

### 原理 01 · 五点定向空间共识采样与局域往返防刷屏

![五点空间共识采样与局域往返防刷屏](docs/assets/01-spatial-consensus-pingpong.gif)

Minecraft 的 Voronoi 群系边界常伴随 1~3 格宽的锯齿状噪点半岛。BiomeSense 不以单点坐标跳变作为触发依据，而是构建了**空间共识 + 运动学双阈值迟滞 + 局域记忆环**三层防线：

1. **五点定向空间共识（5-Point Oriented Consensus）**  
   以玩家当前水平朝向单位向量 $\hat{d} = (d_x, d_z)$ 与采样半径 $r = 3.0\text{m}$ 构建十字探针集合（中心、正前、正后、左侧、右侧）：

   $$P = \left\{ \mathbf{x},\ \mathbf{x} + r\hat{d},\ \mathbf{x} - r\hat{d},\ \mathbf{x} + r\hat{d}_{\perp},\ \mathbf{x} - r\hat{d}_{\perp} \right\}$$

   仅当已加载区块内与中心群系一致的采样点数 $C_5 \ge 3$ 时，才允许进入候选驻留计时，从根源剔除蹭角噪点。

2. **驻留时间与穿透深度双迟滞（Kinematic Dwell & Penetration Hysteresis）**  
   记录踏入候选群系的首个内部锚点 $\mathbf{x}_{\text{entry}}$ 与时刻 $t_{\text{entry}}$，满足以下三条人体运动学曲线之一方可确认抵达：
   - **常规漫步深入**：驻留 $\Delta t \ge 1500\text{ms}$ 且穿透位移 $\lVert \mathbf{x} - \mathbf{x}_{\text{entry}} \rVert \ge 3.5\text{m}$；
   - **踏入后驻足欣赏**：驻留 $\Delta t \ge 2175\text{ms}$ 且周围共识 $C_5 \ge 3$；
   - **大步直入腹地**：正前方探针一致，且 $\Delta t \ge 1050\text{ms}$、穿透位移 $\ge 4.9\text{m}$。
   - **狭窄过渡走廊特判**：若目标属于 `RIVER_SHORE`（河流、冻河、沙滩、积雪沙滩、石岸），要求持续驻留 $\ge 4200\text{ms}$ 或在岸边停步（$v \le 0.85\text{m/s}$ 且 $\Delta t \ge 2520\text{ms}$），确保横穿小河绝不弹窗。

3. **局域往返记忆与远行归乡判定（Local Turf Memory vs. Homecoming）**  
   会话为每个已揭示群系维护活动锚点 $\mathbf{x}_{\text{anchor}}$、最近在场时刻 $t_{\text{seen}}$ 及离开后的最大远行偏移 $D_{\max}$：
   - 若重返某已知群系时 $\Delta t_{\text{away}} \le 120\text{s}$ 且距上次锚点 $\le 88\text{m}$，判定为 `PING_PONG_FAMILIAR` **完全静默**；
   - 若离开时间 $\ge 180\text{s}$ 且期间最大远行半径 $D_{\max} \ge 180\text{m}$，则判定为 `HOMECOMING_RETURN`，重新赋予归乡呈现感。

---

### 原理 02 · 意图识别：高速过境静默、落定即现与驻足环顾

![意图识别：高速过境静默、落定即现与驻足环顾](docs/assets/02-intent-transit-landing.gif)

1. **高速过境挂起与落定揭示（Transit Suspension & Landing Settle）**  
   服务端通过相邻脉冲真实水平位移差分 $\Delta d_{xz} / \Delta t$ 测量地面/滑翔速度（避免服务端 `Player#getVelocity()` 对客户端预测移动失真的问题）：
   - 当 `player.isGliding()`、乘坐高速载具或水平速度 $v_{xz} \ge 10.5\text{m/s}$ 时，锁定起点群系 $B_{\text{origin}}$ 并进入 `IN_HIGH_SPEED_TRANSIT`，途中跨越一切群系均保持零弹窗；
   - 一旦玩家收翼落地或减速至常规步速并稳定满 `900ms`，若当前群系 $B_{\text{now}} \neq B_{\text{origin}}$，立即触发 `TRANSIT_LANDING` 揭示终点风物。

2. **隐式「驻足环顾」好奇心捕获（Implicit Sightseeing Gaze Detection）**  
   当玩家处于非战斗、非挖掘、非潜行且水平速度 $v_{xz} \le 1.35\text{m/s}$ 的驻足状态时，引擎对相邻脉冲的视角偏航角变化量进行限幅积分（单脉冲限幅 $45^\circ$ 以排除战斗甩鼠标，静止时自然衰减）：

   $$\Psi(t) = \sum \min\left(45^\circ,\ |\Delta \text{yaw}|\right)$$

   若当前群系此前因往返或高疲劳未做完整展示，当玩家停步平滑环顾四周累计达到 $\Psi(t) \ge 78^\circ$ 时，系统自动识别出「正在观察环境」的隐式意图，在快捷栏上方温和浮现 `AMBIENT_WHISPER` 轻语提示（单次驻留仅触发一次）。

---

### 原理 03 · 三级感官呈现阶梯与指数衰减疲劳预算桶

![三级感官呈现阶梯与指数衰减疲劳预算桶](docs/assets/03-sensory-tiers-fatigue.gif)

为了消除生硬的「有/无」二元冷却感，BiomeSense 引入连续时间的**漏桶疲劳积分器（Leaky-Integrator Fatigue Model）**：

$$E(t) = E(t_0)\cdot e^{-(t - t_0)/\tau}, \quad \tau = 36\text{s}$$

每次合法过渡根据 **初见探索加成 + 群系稀有度（`COMMON` / `DISTINCT` / `LANDMARK`）+ 生态谱系跨度** 计算显著度分值 $S$，并结合当前疲劳度 $E(t)$ 映射至多级感官通道：

| 呈现层级 | 视觉载体 | 听觉与微粒反馈 | 疲劳增量 | 适用时机 |
| :--- | :--- | :--- | :---: | :--- |
| **`CINEMATIC`**<br>电影级揭示 | 宽字距双色渐变主标题<br>`「 冰 晶 洞 窟 」` + 意境副标题 | 专属原版环境音效（`AMBIENT` 声道）+ 视野前方 9 颗仅本人可见飘落微粒 | $+0.55$ | 初踏新群系、进入 `LANDMARK` 地标奇景、跨生态谱系转换（且 $E < 0.62$）、传送/跨维度/重生 |
| **`AMBIENT_WHISPER`**<br>轻语级提示 | 快捷栏上方极简胶囊（ActionBar）<br>中央准星区域 100% 无遮挡 | $0.45\times$ 轻柔音量环境音 + 4 颗边缘微粒 | $+0.20$ | 同生态亚种微移（如 `森林 → 桦木林`）、连续探索 $0.62 \le E < 0.88$ 时的自动降级、专注挖掘中、驻足环顾触发 |
| **`PERIPHERAL_BREATH`**<br>纯境呼吸 | 无任何文字 UI | 仅播放群系特征环境音与微粒 | $+0.10$ | 玩家开启 `/biome mode audio` 纯境沉浸模式时 |
| **`HUD_INSPECT`**<br>主动全息感知 | 状态栏全息卡片（谱系 + 海拔 `Y` + 探索进度 `X/68`） | 紫水晶清脆共鸣泛音 `amethyst_block.chime` | $+0.00$ | 手持指南针/望远镜/地图、潜行仰望天空 $0.8\text{s}$、或执行 `/biome`（**随时穿透疲劳限制**） |

---

### 原理 04 · 3D 立体地下洞窟防地表穿透校验

![3D 立体地下群系防地表穿透校验](docs/assets/04-3d-subterranean-guard.gif)

自 Minecraft 引入 3D 立体群系直至 **26.2 硫磺洞窟 (`minecraft:sulfur_caves`)** 与 **26.4 冰晶洞窟 (`minecraft:ice_caves`)**，4×4×4 群系采样体素在浅层裂谷或山坡交界处常向上溢出数格，导致玩家明明走在阳光明媚的雪坡上，服务端 `World#getBiome(x, y, z)` 却返回地下洞窟。

BiomeSense 为全部 5 个地下生态群系（`ice_caves`、`sulfur_caves`、`deep_dark`、`lush_caves`、`dripstone_caves`）标注了 `subterranean = true` 属性，并在脉冲采样中执行**立体幽闭校验**：

$$\text{BleedBlocked} = \text{subterranean} \land \text{openSkyAbove} \land (\text{skyLight} \ge 12)$$

只有当玩家真正步入岩层遮蔽之下、天空光照衰减至洞窟幽闭区间（`< 12`）时，才会解锁地下群系的揭示与冰晶/孢子/硫磺气泡微粒。

---

## 3. 系统架构与七阶决策流水线

```mermaid
flowchart TD
    subgraph PaperFolia["Paper 26.4.1 / Folia Region Thread"]
        EVT["Bukkit 事件监听<br/>Teleport / Portal / Respawn / Combat / BlockWork / ToolHold"]
        PULSE["EntityScheduler 5-Tick (250ms) 感知脉冲<br/>无区块强加载检查 · 真实位移速度差分"]
    end

    EVT --> SNAP["SenseSnapshot 不可变感知快照"]
    PULSE --> SNAP

    subgraph Engine["BiomeSenseEngine 七阶纯函数式认知引擎"]
        G0["0. 主动意图手势检测<br/>指南针·望远镜·地图 / 潜行仰望 Pitch <= -68° (0.8s)"]
        G1["1. 高意图空间跃迁直通<br/>Teleport (>18m) / 跨维度 / Respawn 稳定 0.45s 直出"]
        G2["2. 高速过境状态机<br/>鞘翅·载具 v >= 10.5m/s 静默挂起 -> 落定 0.9s 揭示"]
        G3["3. 3D 地下防穿透校验<br/>拦截露天且 SkyLight >= 12 的浅层地下群系溢出"]
        G4["4. 五点定向空间共识 & 运动学迟滞<br/>5 点共识 >= 3 · 驻留 1.5s + 深入 3.5m · 河滩走廊 4.2s"]
        G5["5. 战斗避让 & 局域往返记忆环<br/>交战挂起脱战补现 · 88m/120s Ping-Pong 静默 · 180m 归乡重置"]
        G6["6. 显著度评分 & 漏桶疲劳分级 + 驻足环顾检测<br/>E(t) 指数衰减 -> CINEMATIC / AMBIENT_WHISPER / SILENT"]
    end

    SNAP --> G0 --> G1 --> G2 --> G3 --> G4 --> G5 --> G6

    subgraph Output["SensoryPresenter 多通道感官渲染 & PDC 持久化"]
        OUT_T["Adventure MiniMessage<br/>宽字距渐变 Title / ActionBar 胶囊"]
        OUT_S["AMBIENT 环境音声道<br/>尊重客户端环境音量滑条"]
        OUT_P["Player#spawnParticle<br/>视野前方单人可见自然微粒"]
        PDC["PersistentDataContainer<br/>个人偏好模式 & 已解锁群系图鉴持久化"]
    end

    G6 --> OUT_T & OUT_S & OUT_P & PDC
```

### 核心代码模块划分

```text
io.biomesense
├── BiomeSensePlugin.java              # 插件生命周期、配置生成与 Paper 26.4.1 Brigadier 指令挂载
├── catalog/
│   ├── BiomeFamily.java               # 24 大生态谱系划分与狭窄河滩过渡走廊标记
│   ├── BiomeRarity.java               # COMMON / DISTINCT / LANDMARK 显著度权重
│   ├── BiomeProfile.java              # Java 25 Record 群系多感官配置模型
│   ├── VanillaBiomes2641.java         # Paper 26.4.1 全量 68 个原版群系精调美学参数库
│   └── BiomeCatalogService.java       # YAML 热加载覆盖 + RegistryKey.BIOME 数据包动态拉取导出
├── engine/
│   ├── BiomeSenseEngine.java          # 与 Bukkit 解耦的纯确定性认知感知与防疲劳决策核心
│   ├── PlayerSenseSession.java        # 玩家空间记忆锚点、过境状态、环顾偏航积分与漏桶疲劳状态
│   ├── SenseSnapshot.java             # 单次采样运动学、光照与交互上下文快照
│   ├── SenseDecision.java             # 决策输出与可观测性调试原因 (TriggerCause)
│   └── SenseEngineConfig.java         # 全参数不可变配置模型
├── listener/
│   └── PlayerSenseListener.java       # Folia EntityScheduler 脉冲采样与事件桥接
├── presentation/
│   └── SensoryPresenter.java          # MiniMessage 渐变排版、AMBIENT 空间音效与单人微粒渲染
└── storage/
    └── PlayerPreferenceStore.java     # 基于 PersistentDataContainer 的零外部依赖持久化
```

---

## 4. 玩家意图捕获与原生交互体系

除了自动感知外，BiomeSense 提供了三种符合直觉的「随时想看即看」交互方式，且**均不受疲劳预算上限限制**：

1. **原生导航道具联动（RPG Tool Peek）**  
   将快捷栏切换至或右键使用 **指南针 (`COMPASS`)**、**追溯指南针 (`RECOVERY_COMPASS`)**、**望远镜 (`SPYGLASS`)**、**已绘制地图 (`FILLED_MAP`)** 时，立刻伴随紫水晶清脆泛音在快捷栏上方展示当前群系、生态谱系、实时海拔 `Y` 与个人群系探索进度。
2. **潜行仰望感知手势（Sky-Gaze Sense Gesture）**  
   在静止、非战斗、非建造状态下，**按住潜行（Shift）并抬头仰望天空/洞顶（俯仰角 `Pitch <= -68°`）保持 `0.8` 秒**，无需输入任何指令即可自然唤出当前群系全息状态栏。
3. **个性化展示模式切换（`/biome mode`）**  
   每位玩家可独立选择最适合自己游玩习惯的呈现风格（自动保存在玩家 `PersistentDataContainer` 中，跨服重启保留）：
   - `auto`（默认）：智能分级防打扰，电影标题与底部轻语动态协同；
   - `cinematic`：所有确认切换的群系均采用电影级渐变大标题；
   - `minimal`：彻底禁用中央 Title，所有提示统一收敛至快捷栏上方 ActionBar；
   - `audio`：纯境声效模式，不显示任何文字，仅通过专属环境音与微粒子传递风物变化；
   - `off`：关闭一切自动提示（仍可通过 `/biome` 手动查询）。

---

## 5. Paper 26.4.1 全量 68 原版群系感官谱系

插件已完整拉取并校对 `io.papermc.paper:paper-api:26.4.1.build.74-alpha` 中的全部 **68 个原版群系**（JUnit 单元测试通过反射与 `org.bukkit.block.Biome` 静态注册表进行 1:1 完整性断言），同时支持在运行时自动接管任意数据包（如 Terralith）注册的自定义群系。

### 2026 年度新版本与标志性奇景群系精选

| 引入版本 | 群系注册名 (`NamespacedKey`) | 中文译名 | 诗意副标题 | 生态谱系 | 渐变主辅色 | 原生环境音效 (`AMBIENT`) | 视野边缘微粒 |
| :---: | :--- | :--- | :--- | :--- | :---: | :--- | :--- |
| **26.4** | `minecraft:ice_caves` | **冰晶洞窟** | 凝霜垂冰 · 幽寒回响 | 极寒冰晶洞窟 (地下) | `#9EE8FF → #E6FAFF` | `block.ice_crystal.ambient` | `SNOWFLAKE` |
| **26.3** | `minecraft:dappled_forest` | **斑驳秋林** | 金杨落叶 · 秋光斑驳 | 金秋阔叶林 | `#F4A236 → #E25B3B` | `block.poplar_leaves.ambient` | `ORANGE_POPLAR_LEAVES` |
| **26.2** | `minecraft:sulfur_caves` | **硫磺洞窟** | 沸泉毒霭 · 硫火暗涌 | 硫磺地热洞窟 (地下) | `#F5DF4D → #C97A1E` | `block.potent_sulfur.noxious_gas` | `SULFUR_BUBBLES` |
| **1.21.4** | `minecraft:pale_garden` | **苍白之园** | 枯枝静寂 · 嘎枝潜影 | 苍白诡林 | `#D2D5D9 → #8E949E` | `block.creaking_heart.idle` | `PALE_OAK_LEAVES` |
| **1.20** | `minecraft:cherry_grove` | **樱花树林** | 绯云落瓣 · 春风入怀 | 落樱芳林 | `#FFB7D5 → #FF7EB6` | `block.amethyst_block.chime` | `CHERRY_LEAVES` |
| **1.19** | `minecraft:deep_dark` | **深暗之域** | 幽匿脉动 · 万籁俱寂 | 幽匿深渊 (地下) | `#178796 → #0A3A4A` | `block.sculk_catalyst.bloom` | `SCULK_SOUL` |
| **1.19** | `minecraft:mangrove_swamp` | **红树林沼泽** | 盘根错节 · 泥泽萤鸣 | 泥沼湿地 | `#5C9E63 → #8F6A48` | `block.moss.step` | `SPORE_BLOSSOM_AIR` |
| **1.18** | `minecraft:lush_caves` | **繁茂洞窟** | 孢花垂藤 · 萤光幽谷 | 喀斯特与繁茂洞窟 (地下) | `#7AE582 → #F7B2D9` | `entity.allay.ambient_without_item` | `SPORE_BLOSSOM_AIR` |

<details>
<summary><b>点击展开查看全部 68 个 Paper 26.4.1 原版群系完整目录</b></summary>

| 分类 | 包含群系 (`minecraft:*`) |
| :--- | :--- |
| **2026 & 近代特色 (5)** | `ice_caves` (冰晶洞窟), `dappled_forest` (斑驳秋林), `sulfur_caves` (硫磺洞窟), `pale_garden` (苍白之园), `cherry_grove` (樱花树林) |
| **地下洞窟生态 (3)** | `deep_dark` (深暗之域), `lush_caves` (繁茂洞窟), `dripstone_caves` (溶洞) |
| **原野与高山草甸 (3)** | `plains` (平原), `sunflower_plains` (向日葵平原), `meadow` (草甸) |
| **温带阔叶林地 (5)** | `forest` (森林), `flower_forest` (繁花森林), `birch_forest` (桦木森林), `old_growth_birch_forest` (原始桦木森林), `dark_forest` (黑森林) |
| **寒带针叶林 (3)** | `taiga` (针叶林), `old_growth_pine_taiga` (原始松木针叶林), `old_growth_spruce_taiga` (原始云杉针叶林) |
| **热带雨林与竹林 (3)** | `jungle` (丛林), `sparse_jungle` (稀疏丛林), `bamboo_jungle` (竹林) |
| **稀树草原 (3)** | `savanna` (热带草原), `savanna_plateau` (热带高原), `windswept_savanna` (风袭热带草原) |
| **大漠与恶地丹霞 (4)** | `desert` (沙漠), `badlands` (恶地), `wooded_badlands` (疏林恶地), `eroded_badlands` (风蚀恶地) |
| **泥沼湿地 (2)** | `swamp` (沼泽), `mangrove_swamp` (红树林沼泽) |
| **风袭高地 (3)** | `windswept_hills` (风袭丘陵), `windswept_forest` (风袭森林), `windswept_gravelly_hills` (风袭沙砾丘陵) |
| **雪域崇山 (5)** | `grove` (雪林), `snowy_slopes` (积雪山坡), `jagged_peaks` (尖峭山峰), `frozen_peaks` (冰封山峰), `stony_peaks` (裸岩山峰) |
| **冰原冻土 (3)** | `snowy_plains` (积雪平原), `snowy_taiga` (积雪针叶林), `ice_spikes` (冰刺之地) |
| **河滩水岸走廊 (5)** | `river` (河流), `frozen_river` (冻河), `beach` (沙滩), `snowy_beach` (积雪沙滩), `stony_shore` (石岸) |
| **九大温冷冻海洋 (9)** | `ocean` (海洋), `deep_ocean` (深海), `warm_ocean` (暖水海洋), `lukewarm_ocean` (温水海洋), `deep_lukewarm_ocean` (温水深海), `cold_ocean` (冷水海洋), `deep_cold_ocean` (冷水深海), `frozen_ocean` (冻洋), `deep_frozen_ocean` (冻洋深海) |
| **菌丝秘岛 (1)** | `mushroom_fields` (蘑菇岛) |
| **下界炼狱 (5)** | `nether_wastes` (下界荒地), `crimson_forest` (绯红森林), `warped_forest` (诡异森林), `soul_sand_valley` (灵魂沙峡谷), `basalt_deltas` (玄武岩三角洲) |
| **末地与虚空 (6)** | `the_end` (末地), `end_highlands` (末地高地), `end_midlands` (末地内陆), `small_end_islands` (末地小型岛屿), `end_barrens` (末地荒地), `the_void` (虚空) |

> 所有群系的译名、意境副标题、HEX 渐变色、音效 Key、音量音高及粒子均可在首次启动自动生成的 `plugins/BiomeSense/biomes-26.4.1.yml`（仓库内参考样本：`biomes-26.4.1.yml`）中自由定制并热重载。

</details>

---

## 6. 指令权限与参数调优

### 指令速查（主指令 `/biome`，别名 `/biomesense`、`/bs`）

| 指令 | 权限节点 | 默认归属 | 功能说明 |
| :--- | :--- | :---: | :--- |
| `/biome` 或 `/biome now` | `biomesense.use` | 全体玩家 | 立即在屏幕与聊天栏展示当前所在群系的全息卡片、海拔与图鉴收集进度 |
| `/biome mode [auto\|cinematic\|minimal\|audio\|off]` | `biomesense.use` | 全体玩家 | 查看或切换个人感官呈现偏好（支持聊天栏一键点击切换） |
| `/biome catalog [关键词\|版本号\|页码]` | `biomesense.use` | 全体玩家 | 分页检索全量群系图鉴（例如 `/biome catalog 26.4`），点击条目即可直接预览效果 |
| `/biome preview <群系ID>` | `biomesense.use` | 全体玩家 | 在游戏内实地预览指定群系的电影级标题、环境音与专属微粒子 |
| `/biome debug` | `biomesense.admin` | OP | 开启/关闭 ActionBar 实时感知遥测条（实时观察驻留计时、共识度、疲劳值与静默原因） |
| `/biome export` | `biomesense.admin` | OP | 从服务端实时 `RegistryKey.BIOME` 拉取全部原版+数据包群系并导出快照 YAML |
| `/biome reload` | `biomesense.admin` | OP | 热重载 `config.yml` 与 `biomes-26.4.1.yml` 全部参数 |

### 核心调优参数（`config.yml`）

| 配置路径 | 默认值 | 物理与感官含义 |
| :--- | :---: | :--- |
| `sampling.pulse-ticks` | `5` | 感知脉冲周期（`5 ticks = 250ms`），轻量且支持静止驻留与仰望计时 |
| `sampling.surround-sample-radius` | `3.0` | 五点空间共识探针水平采样半径（格） |
| `stability.base-dwell-ms` | `1500` | 常规步行进入新群系的最小驻留确认时间（毫秒） |
| `stability.transient-corridor-dwell-ms` | `4200` | 河流/沙滩等狭窄过渡走廊的驻留确认时间（毫秒） |
| `stability.min-penetration-blocks` | `3.5` | 自首个内部采样点算起的最小深入距离（格） |
| `stability.subterranean-max-open-sky-light` | `12` | 露天状态下的地下洞窟防穿透天空光拦截阈值 |
| `memory.local-turf-radius-blocks` | `88.0` | 局域往返记忆圈半径（格），圈内 `A ↔ B` 往返完全静默 |
| `memory.ping-pong-quiet-window-ms` | `120000` | 局域往返静默保持时间窗（毫秒） |
| `memory.homecoming-distance-blocks` | `180.0` | 触发「远游归乡」再次提示所需的最小远行半径（格） |
| `transit.high-speed-threshold-bps` | `10.5` | 进入高速过境静默态的水平速度阈值（格/秒） |
| `transit.landing-settle-ms` | `900` | 高速滑翔/载具减速落定后的揭示稳定时间（毫秒） |
| `fatigue.decay-tau-ms` | `36000.0` | 感官疲劳指数自然恢复时间常数 $\tau$（毫秒） |
| `fatigue.cinematic-ceiling` | `0.62` | 电影级大标题自动平滑降级为底部轻语的疲劳阈值 |
| `intent.sightseeing-accumulated-yaw-deg` | `78.0` | 驻足环顾风景触发隐式轻语提示的累计水平视角转动角度 |

---

## 7. 安装与源码构建

### 服务端运行要求
- **服务端核心**：[Paper](https://papermc.io/) `26.4.1`（或兼容同版本 API 的 Folia / Purpur 分支）
- **运行时环境**：**Java 25**（Minecraft 26.1+ 官方要求最低 JDK 25）

### 直接安装
1. 前往 [GitHub Releases](https://github.com/obsidianplusplus/biome-sense/releases/latest) 下载 `biome-sense-1.0.0.jar`。
2. 放入服务端 `plugins/` 目录并启动服务器。
3. 首次启动将自动生成 `plugins/BiomeSense/config.yml` 与包含全部 68 个原版群系的 `plugins/BiomeSense/biomes-26.4.1.yml`。

### 从源码构建与运行测试

```powershell
git clone https://github.com/obsidianplusplus/biome-sense.git
cd biome-sense

# 运行全套 JUnit 5 边界防打扰与 26.4.1 群系完整性单元测试并打包 JAR
.\gradlew.bat test build
```

构建产物输出路径：`build/libs/biome-sense-1.0.0.jar`。

---

## License

Released under the MIT License.
