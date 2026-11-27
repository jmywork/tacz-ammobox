# 浮游炮（卫星枪）/ Satellite guns

> 加入版本：0.4.0｜最后核对：0.5.0（2026-11-24）
> 数值以本文表格与代码常量为准；历史姿态迭代见第 11 节。

## 1. 一句话

玩家随身携带一个「浮游炮挂架」，挂架里最多塞 10 把 TACZ 枪；这些枪会以枪扇的形式悬在玩家背后，**各自独立索敌并开火**，按 `X` 可以把整把扇子集火到一个目标上。

它不改 TACZ 的枪械数据，也不新增枪；渲染、弹道、热量、附件全部沿用 TACZ 自己的数据。

## 2. 两个物品

| 物品 | ID | 弹药 | 获取 | 配方 |
|---|---|---|---|---|
| 浮游炮挂架（彩蛋） | `taczammobox:satellite_rack` | 无限，不记账 | 创造模式物品栏；物品说明末尾标注「彩蛋物品」 | 无 |
| 制式浮游炮挂架 | `taczammobox:satellite_rack_upkeep` | 吃真实弹药，按弹种缓存 | 生存可合成 | 见下 |

制式版配方（`recipes/satellite_rack_upkeep.json`，有序合成）：

```
下界合金块  信标        下界合金块
龙息        供弹弹链(*)  龙息
下界合金块  龙头        下界合金块
```

(*) `taczammobox:ammo_chain`，即 0.4.0 的「供弹弹链」，不是 0.3.0 的「自动供弹弹链」。

两个物品都 `stacksTo(1)`，都受特性开关 `easterEggTab` 控制：关掉后整套系统（含制式版）停摆，已生成的浮游炮下一 tick 收起。

## 3. 数据与生效位置

挂架内容全部存在物品 NBT 里，所以挂架在主手和背包之间移动不会丢枪：

| NBT 键 | 类型 | 作用 |
|---|---|---|
| `Guns` | ListTag（10 个 ItemStack） | 每个槽位一把枪，空槽是 `ItemStack.EMPTY` |
| `GunsVersion` | Int | 每次 `setGun` +1；服务端靠它判断「枪列表变没变」，避免每 tick 反序列化 10 把枪 |
| `Focus` | UUID | 标记的目标；没有键就是自动索敌 |
| `Ammo` | CompoundTag（弹种 id → 发数） | 只制式版用：机架自己的弹药缓存 |

- 界面：右键打开 10 格，只能放 `IGun`（`SatelliteRackMenu`），每格一把，不要求同弹种。
- 生效位置：主手 → 背包 → Curios 背槽，按这个顺序找**第一个**挂架。
- Curios 未安装时跳过；装了但背槽为空时，这次查询结果按 10 tick 冷却，不会每 tick 做一次 capability 查询。
- 只要挂架在生效位置并且至少有一把枪，服务端就会给这个玩家生成对应数量的 `taczammobox:satellite_gun` 实体；枪被取走一格，对应实体就 `discard`（第 5 节的余弹会先退回挂架）。

## 4. 布局（枪扇）

实体本身不会动：服务端每 tick 把它们传送到算好的位置。

| 常量 | 值 | 含义 |
|---|---|---|
| `FAN_BACK_OFFSET` | 0.60 | 支点在玩家背后多远（沿视线反方向） |
| `FAN_PIVOT_HEIGHT` | 1.25 | 支点相对脚底的高度（后腰） |
| `FAN_RADIUS` | 1.10 | 每把枪离支点的距离 |
| `FAN_ARC` | 170° | 扇面总张角，以正上方为中心左右对称 |
| `FAN_ROLL` | 90° | 正中那把枪的侧倾，让枪身对着背后的人而不是竖成一根棍子 |
| `CENTER_HEIGHT` | 1.45 | 新实体第一次生成时的临时高度，布局那次 tick 就会被覆盖 |

- 第 i 把枪（共 n 把）落角 `-85° + i/(n-1) × 170°`；n = 1 时取 0.5，也就是正中间。
- 扇面在玩家「背后平面」内展开：从背后看每把枪都是侧面（枪身宽面朝外），整体像孔雀开屏而不是一对翅膀。
- 侧倾：支点左侧 `roll = 180°`、右侧 `0°`；奇数把枪时正中间那把改成 `90°`（不转的话它竖成一根棍子）。左侧翻 180° 是因为 TACZ 模型不以渲染原点为中心，不翻的话两半会一前一后，翻完两半落在同一平面、露同一侧。
- 待机时枪口沿自己那根「花瓣」朝外；锁定目标后枪口转向目标——**只是视觉**，子弹的朝向是另外算的（第 5 节）。

## 5. 索敌

### 5.1 自动索敌（没有标记时）

每把枪独立找一个目标，规则依次是：

1. 范围：以**枪自己**的包围盒外扩 24 格（不是玩家），只考虑仍然存活、非观察者、不在其他维度的实体。
2. 只打 `Enemy`：不碰玩家、不碰 owner 自己的宠物、不碰已驯服的 `TamableAnimal`。
3. 可见性：从枪自身位置（+0.2 格）到目标眼睛做一次 `COLLIDER` 方块射线，被墙挡住就不打——躲在墙后的枪会安静。
4. 分摊：同一 tick 里已经有人认领的目标会排在后面，所以 10 把枪会散开打一群怪，而不是把 10 根枪管叠在同一个怪身上。
5. 成本控制：只对最近的 6 个候选做射线检测（射线是这里最贵的部分），命中后再按「认领数最少 → 距离最近」选一个。

结果（包括「什么都没找到」）会缓存 4–7 tick：基础间隔是 4 tick，再按槽位做 `slot mod 4` 的错开，避免 10 把枪同一 tick 一起扫。没有目标时也照样按节拍重扫，所以和平区域的开销是每人每 4–7 tick 一次包围盒查询，而不是每 tick。

### 5.2 标记集火

- 按 `X`（`key.taczammobox.focus`，可改键）标记准星指向的实体；准星 64 格内都能选中（先用手柄式的 `crosshairPickEntity`，没有再自己打一条 64 格射线）。
- 服务端只接受 40 格内的标记（`FOCUS_RANGE`），玩家、观察者、死亡实体、跨维度的都不算。
- 有标记时**所有枪**优先打这个目标，枪口也一起转过去；标记目标死亡、消失或走出 40 格后标记自动清空，全部回到自动索敌。
- 标记存在 `Focus` 里，换手、放回背包都不会丢。

## 6. 开火

### 6.1 为什么不直接调 TACZ 的 `shoot()`

`IGunOperator.shoot()` 前面有一整套「真人门禁」：射击时间戳的网络窗口、拔枪动画、拉栓状态、弹匣计数。假玩家收不到客户端的时间戳同步，随便哪一项都会让这一枪被静默拒绝（日志里是 `NETWORK_FAIL`）。所以这里直接构造 TACZ 同款的 `EntityKineticBullet`，把门禁绕过去，弹药由我们自己补。

具体做法（`SatelliteRackManager#fire`）：

1. 每把枪一个常驻 `FakePlayer`（`satellite.shooter(level)`），先 `moveTo` 到枪的位置并同步朝向，再把枪放进主手。
2. 预置 TACZ 的 `ShooterDataHolder`：所有时间戳写 `-1`（TACZ 里 `-1` 就是「从没开过枪」，正是我们要的状态），`reloadStateType = NOT_RELOADING`，`isBolting = false`，`setCurrentGunItem` 指向这份枪。
3. **不要动 `baseTimestamp`**：TACZ 用 `GunTime.nowMillis() - baseTimestamp` 算冷却，`baseTimestamp` 在那个时钟域里；曾经写成 `System.currentTimeMillis()`，结果时间戳变成巨大的负数，冷却看起来像一百万毫秒。
4. `operator.aim(true)` 收紧散布；`getCacheProperty()` 为空时补一次 `AttachmentPropertyManager.postChangeEvent`（假玩家永远收不到建缓存的那个事件）。这两个调用都可能换掉 `tacz$data`，所以时间戳要在它们**之后**重新盖一遍。
5. 最后不调 `shoot()`，直接走 `spawnBullet`：`new EntityKineticBullet(...)` + 自己设速度。
6. 这一切包在 `try/catch (Throwable)` 里，失败只打一条 warn 并关掉本次，不会把服务端 tick 带崩。

### 6.2 弹道

- 枪口 = 枪实体位置 + 0.35 格 + 朝向 × 0.6 格。
- 有目标时：瞄目标的**包围盒中心**（躯干），再按飞行时间加提前量 `min(6 秒, 距离 / 速度) × 目标速度`，然后**直接 `setDeltaMovement`**。不走「角度射击」是因为扇面在玩家背后，角度约定和真实枪口差得多；直接给速度向量可以完全绕开 yaw/pitch 约定不一致。
- 没有目标时（理论上只在极端情况下）退回 `shootFromRotation`。
- 子弹的 owner 设成玩家本人（构造时先让假玩家当 shooter 建好附件缓存，再改 owner）：伤害算玩家的，子弹也不会在玩家身上炸开。

### 6.3 上限

| 限制 | 值 | 目的 |
|---|---|---|
| `MAX_BULLETS_PER_TICK` | 32 发 / 玩家 / tick | 纯安全阀，正常射速碰不到 |
| `MAX_LIVE_BULLETS` | 10 发 / 枪 | 真正的 TPS 保护：枪周围 16 格内自己名下的子弹到 10 发就先停，等落地再打（每 10 tick 查一次） |
| `MIN_INTERVAL_TICKS` | 1 tick | 1200 RPM 正好 1 tick 一发，不需要更长 |

### 6.4 热量与弹匣

- **热量**：枪有 `GunHeatData` 时按 `heatPerShot` 累积；到 `heatMax` 就清空并锁 `max(10 tick, overHeatTime/50)`，和真人过热一致（否则能量枪会无限泼弹）。冷却延迟（`coolingDelay`）过后每 tick 按 `inventoryCoolingPerTick`（至少 0.05）衰减。
- **弹匣**：制式版打空就从缓存/背包取**一整匣**（`gunData.getAmmoAmount()`）进实体，打一发减一；换枪/拆架时剩下的退回挂架缓存。彩蛋版每发都当作满膛（`setCurrentAmmoCount(999)`），不做任何弹药记账。

## 7. 射速

`shotIntervalTicks` 用 TACZ 的 `gunData.getShootInterval(...)` 当基准，再补上真人要做、浮游炮也必须付的时间：

| 情况 | 处理 |
|---|---|
| 普通枪 | 用扳机间隔 |
| `BURST` | 不跑 TACZ 的连发状态机，按「一次连发的平均速率」`max(间隔, max(50ms, 连发间隔) / 发数)` 算 |
| 拉栓枪 | `max(间隔, (boltActionTime + boltFeedTime) × 1000ms)`——玩家要拉完栓才能再打；`boltFeedTime < 0` 时复用 action 时间 |
| 蓄力枪 | `max(间隔, ceil(fireThreshold / increasePerTick) × 50ms)` |
| 我们的档位弹匣（I/II/III） | 按弹匣自己改写的射速，且跳过拉栓/蓄力补偿（弹匣本来就把拉栓去掉了） |
| 数据读不出来 / 脚本枪（多数能量武器，LUA 驱动） | 固定 4 tick（约 300 RPM） |
| 下限 | 1 tick |

结果按 tick 向上取整——浮游炮只会比枪慢，不会比枪快。每把枪的射速第一次算出来时会往 `latest.log` 打一行：

```
[taczammobox] satellite tacz:ak47 cadence: 2 tick(s) ~ 600 RPM
```

1000 RPM 这类值和 50ms tick 不对齐（会 50/100ms 交替），这是全模组已知问题，不是浮游炮独有。

## 8. 弹药（仅制式版）

取弹分三级，先近后远，**不浪费**：

1. 挂架自己的 `Ammo` 缓存（按弹种 id 存发数）。
2. 玩家背包里的盒/箱（`PackagedAmmo` 子类）：一次拆一整件，`roundsPerBox(type) × boxesPerItem()` 发，用不完的进缓存。
3. 散装 TACZ 弹药（`IAmmo`）：1 个 = 1 发。

只扫**玩家主背包**，不看 Curios、不看精妙背包（这点和供弹弹链不同，写在这里避免误判为 bug）。

其它细节：

- 某种弹种打空时，聊天栏按 10 秒冷却提示缺哪个弹种，用枪包里的正式译名（`CommonAmmoIndex.getPojo().getName()`），拿不到才退回 id。
- 实体被移除（取枪、收架、下线、切维度）时，实体里没打完的弹匣会退回挂架缓存。
- 玩家下线时清掉全部按玩家索引的缓存表（`SPAWN_BUDGET`、`GUN_CACHE`、`ACTIVE`、`RACK_RETRY` 等），长开服不会堆积。

## 9. 渲染

- 没有自定义模型：直接用 TACZ 的物品渲染器以 `ItemDisplayContext.FIXED` 画挂架里那把枪，所以**任何枪包、任何皮肤都能显示**。
- 变换顺序：`YP(180 - yaw)` → `XP(-pitch)` → `YP(-90)` → `XP(roll)`，再缩放到 0.5。TACZ 的枪在 FIXED 下枪托朝 +X、枪口朝 -X，先转 +X 到 +Z，pitch 才能正确抬枪口。
- 枪口火光不是我们画的：把 TACZ 的 `ThirdPersonMuzzleParticleManager.currentEntity` 临时指向玩家，画完再还原，TACZ 自己的粒子/闪光贴图就会出现在这把浮游炮的枪口。服务端每开一枪把 `FLASH` 设为 2，客户端每 tick 递减，客户端渲染时消费掉起始标记。
- 实体 `noCulling = true`（扇面边缘不能因为视锥裁剪突然消失）、`noPhysics = true`、`setNoGravity(true)`、不可拾取、不可碰撞。

## 10. 性能预算

每 tick、每个有挂架的玩家的固定开销：

| 项 | 频率 |
|---|---|
| 找挂架（主手 + 背包） | 每 tick；没有挂架时 5 tick 一次 |
| Curios 查询 | 仅背包里没有挂架时；10 tick 一次 |
| 反序列化枪列表 | 仅 `GunsVersion` 变化时 |
| AABB 索敌 + 射线 | 每把枪 4–7 tick 一次，最多 6 条射线 |
| 子弹数查询 | 每把枪 10 tick 一次（16 格范围） |
| 热量/弹匣 | 开火时 |

粗算：10 把枪的满配玩家平均每 tick 约 2 次索敌（`10 / 5`），每次最多 6 条射线，也就是交火时上界约 12 条射线/tick；和平区域没有候选，退化成同样频率的包围盒查询，不产生射线。多人叠加的线性风险和上限分析见 [performance-estimate.md](performance-estimate.md) 第 4 节。

## 11. 已知限制

1. **TPS**：成本随「人数 × 枪数 × 射速」线性增长；`MAX_LIVE_BULLETS = 10` 只限制每把枪，不限制总人数。压力场景优先减枪数或降射速。
2. **命中**：近处和高速移动目标仍可能擦边；前置量上限 6 秒，超过就按 6 秒算。
3. **脚本枪**：LUA 驱动的枪（多数能量武器）固定 4 tick，无法还原脚本里的特殊逻辑。
4. **制式版弹药来源**：只认主背包，不含 Curios / 精妙背包。
5. **弹匣容量**：取 `gunData.getAmmoAmount()` 原始值，不叠加玩家身上的附件扩容效果。
6. **服务端权威**：所有索敌、开火、弹药都在服务端，客户端只负责渲染和发标记请求；卡顿时表现为「枪还在，但不开火」。

## 12. 设计沿革（姿态）

| 日期 | 版本 | 形态 |
|---|---|---|
| 11-08 08:00 | 立环 | 竖着的圆环 |
| 11-08 12:00 | 枪口朝前 / 指哪打哪 | 环整体转向 |
| 11-08 17:48 | 能天使式翅膀 | 左右两片 |
| 11-08 19:37 | 贴背 + 剑匣展开 | 用户要求收小 |
| 11-08 20:01 | 剑匣展开 | — |
| 11-08 23:26 | 华为图标 / 孔雀开屏 | 单一支点放射，落到 0.4.0 |
| 11-09 01:16–01:43 | 修「竖着像棍子」/ 左右一前一后 | `708666f`：左半边 roll 180°，两半同平面 |

## 13. 相关文件

| 主题 | 文件 |
|---|---|
| 索敌 / 布局 / 开火 / 性能缓存 | `src/main/java/com/taczammobox/util/SatelliteRackManager.java` |
| 实体与同步字段 | `src/main/java/com/taczammobox/entity/SatelliteGunEntity.java` |
| 挂架物品与 NBT | `src/main/java/com/taczammobox/item/SatelliteRackItem.java` |
| 制式版取弹 / 退弹 | `src/main/java/com/taczammobox/util/SatelliteAmmo.java` |
| 渲染与枪口火光 | `src/main/java/com/taczammobox/client/SatelliteGunRenderer.java` |
| 10 格界面 | `src/main/java/com/taczammobox/menu/SatelliteRackMenu.java`、`client/SatelliteRackScreen.java` |
| 标记包 | `src/main/java/com/taczammobox/network/FocusTargetPacket.java` |
| 按键与准星选取 | `src/main/java/com/taczammobox/client/ClientInput.java`、`client/ModKeyMappings.java` |
| 配方 | `src/main/resources/data/taczammobox/recipes/satellite_rack_upkeep.json` |
