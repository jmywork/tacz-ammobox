# Changelog

## 0.8.0（开发中）

定位：**纯优化版**，不加新功能。

- 清理冗余代码与被新实现取代的旧路径
- 把绕远路的写法换成更直接的实现（减少每 tick 分配与重复查询）
- 补齐文件 / JSON / 反射 / 第三方模组调用的异常处理
- Sable / Create 航空学 子层级支持（0.7.0 收尾后补）：渲染、tick、世界坐标瞄准与开火

## 0.7.0 (2026-11-30)

与 1.20.1 的 0.6.0-hotfix 功能对齐之后的 1.21.1 版本。本版主要内容：

### 与 1.20.1 对齐

- 指令系统（/taczammobox 全部子命令）、容量 API、白名单物品
- 枪械工作台自定义材料（自动击发弹匣的 3 个配方）
- 第三方弹种配方改为生成数据包、模型回退、配置检查
- 饰品佩戴模型（Curios 9.6）、TACZ 弹药库兼容
- 无限弹匣补弹、FTB Teams 软兼容

### 新内容：FE 能量（默认关闭）

- 三台机器与三个哨戒炮接入 Forge Energy：机器加工时按 tick 扣电，炮台按发扣电；配置在 taczammobox-common.toml 的 [features] energy，默认 false
- 每个方块在 [energy.machines.*] / [energy.sentries.*] 里单独配置 capacity、per_tick / per_shot
- 没电时机器进度暂停、炮台不开火；能量缓冲写进方块实体存档

### 配置系统

- 设置类配置改为 Forge 风格的 taczammobox-common.toml（双语注释、分节），/taczammobox reload 仍可热重载
- 数据类（自动击发等级表、弹种定义、装配配方）继续保留 JSON

### 修复

- **后进入视野的玩家看不到炮台上的枪**：同 1.20.1，在玩家开始追踪区块时补发方块实体数据

- **炮台音效**：首次锁定播 sentry_lock、切换目标播 sentry_transfer、丢失目标 2 秒后播 sentry_unlock；转火有约 3 秒冷却，同一目标持续锁定不响，群怪时不会连成一片

- **网络协议**：协议号改为跟随模组版本，客户端与服务端版本不一致时会直接拒绝连接（不再需要手动维护协议号）

## 0.6.0-hotfix (2026-11-27)

修复 0.6.0 发布后暴露的多人与渲染问题，功能与数值不变。

### 多人

- **其他玩家看不到枪**：枪只通过方块实体的 update tag 同步，而它此前仅在云台转动时发送。现在枪槽变化（放入 / 更换 / 取出）会立即触发方块更新
- **白名单按玩家 UUID 记录**：之前只记录实体类型（`minecraft:player`），等于豁免全部玩家；现在右键玩家写入 UUID + 名字，只豁免该玩家，旧的整类条目仍被识别
- **白名单仅对中立哨戒炮生效**，敌对哨戒炮不受影响
- **FTB Teams 软兼容**：`compat/FtbTeamsCompat` 反射调用 `arePlayersInSameTeam(uuidA, uuidB)`；未安装时完全跳过，无硬依赖

### 渲染

- **背面剔除**：`entityCutoutNoCull` → 剔除背面；因模型 `scale(1,-1,1)` 使绕序反转，在几何烘焙时反转每个四边形顶点顺序保证剔除方向正确
- **`solidModel` 配置项**（默认 `true`）：不透明模型改用 `entitySolid`，跳过逐片元 alpha 测试，出现黑边可关闭
- **破坏粒子紫黑修复**：补上 `textures/block/sentry_*.png` 与三个变体的 particle 模型
- **默认渲染距离**：炮台 32 格、枪 16 格（`rendering` 段可调）

### 网络

- 协议 **10 → 11**：0.6.0 发布时未提升协议，导致 0.5.0 客户端可连上 0.6.0 服务器却无法识别哨戒炮方块；本版修正，服务端与客户端需一起更新

## 0.6.0 (2026-11-26)

新增哨戒炮，把 TACZ 的枪装上炮台，并接入本模组的弹药体系。

### 新内容

- **哨戒炮**（`taczammobox:sentry_friendly` / `sentry_neutral` / `sentry_hostile`，中文名 友善 / 中立 / 敌对哨戒炮）：命名与行为对齐 Unturned 的 `Sentry` / `Sentry_Friendly` / `Sentry_Hostile`
  - 界面三槽：枪、5 格弹药、白名单（仅中立使用）
  - 目标规则：友善只打敌对生物；中立打一切活体但放过主人、同队、宠物与白名单；敌对打玩家与敌对生物、放过动物与村民
  - **只在真正看得见的位置开火**：从枪口向目标碰撞箱的头 / 胸 / 腿 / 脚四点采样，取第一个无遮挡点，只露脚也能命中，且绝不隔墙锁定
  - **命中精度**：写入 TACZ 同步瞄准键（`AIMING_PROGRESS_KEY` / `IS_AIMING_KEY`），使 `InaccuracyType` 判为瞄准状态；假玩家每 tick 位移清零避免被判为移动射击

### 开火与供弹

- 开火走 TACZ 原生 `IGunOperator.shoot()`，弹道、伤害、音效与玩家一致
- **栓动枪自动拉栓**：`NEED_BOLT` / `IS_BOLTING` 时推弹入膛并清状态，按 `boltActionTime` 延迟
- **自动换弹**：`NO_AMMO` 时按枪型分流——弹匣枪从弹药槽补到容量上限并推弹入膛；背包弹药枪（加特林）把发数转成 TACZ 散装弹塞进假玩家背包
- 弹药来源：创造盒（无限、不动原件）、TACZ 弹药盒（扣发数）、盒装 / 箱装（拆解）、TACZ 散装弹

### 枪声与提示音

- 枪声走 TACZ「其他玩家开枪」路径：隐形的 `SentryAnchorEntity` 作为声源锚点，服务端发送 `ServerMessageSound`，客户端由 `EntityTrackingGunSoundInstance` 播放
  - 关键约束：锚点实体**不能静音**（`canPlay()` 检查 `!isSilent()`），且必须是对客户端可见的 `LivingEntity`
- 锁定 / 转火 / 脱锁三种提示音：转火带角度阈值与两级冷却；脱锁带 40 tick 保留窗口

### 配置

- 参数集中在 `config/taczammobox-sentry.json`，分组 `targeting` / `motion` / `audio` / `rendering`，每段带说明

### 变更与清理

- 方块、物品、方块实体、菜单、音效、语言键、配置文件与类名全链路统一为 `sentry`
- 调试输出收进 `com.taczammobox.util.Debug.ON`（发布版 `false`，编译期剔除）

## 0.5.0 (2026-11-17)

- 盒堆放置时跟随玩家朝向：新增 `facing` 水平四向方块状态（默认 north），方块实体渲染器同时旋转 2×3 的箱子排布与每只箱子的模型，带标签的一面朝向放置者；旧存档里已放置的盒堆保持原朝向，重新放置即可
- 兼容层兜底：`AmmoBoxHelper.capacity` 与 Create 部署器 mixin 的 `canFill` / 填充回调捕获 `Throwable`，第三方容量 API 或兼容类异常时只记一次日志并跳过该物品，不再带崩服务端 tick
- 网络协议 9 → 10：盒堆新增方块状态会让方块状态 id 整体位移，0.4.0 / 0.4.0-hotfix 不能与 0.5.0 混用
- **性能**：浮游炮机架在没有卫星实体时不再每 tick 查实体、背包扫描降到 5 tick 一次（`easterEggTab` 关闭时完全跳过），且**没有目标时也按节拍重扫**（和平区域从每 tick 每枪一次降到约 2 次/tick）；供弹弹链记住命中格并给 Curios 查询加 5 tick 重试，交火中不再每 tick 全背包扫描；动态箱渲染按弹种缓存贴图 id，不再每帧拼字符串。细节见 `docs/performance.md`，负载预估见 `docs/performance-estimate.md`
- **彩蛋弹匣：1200 RPM + 无限弹药**：1000 RPM 的间隔是 60 ms，和 50 ms 的 tick 不对齐，实际会 50/100 ms 交替（听感是「突突…突突」）；改成 1200 RPM 后正好一发一个 tick。`autofire.json` 的档位新增 `infinite`（彩蛋档默认 `true`）：服务端不扣弹、两端每 tick 回满，不会再打空进换弹。无限档**不再强制弹容**，改用枪自身的弹容 + III 级扩容弹匣效果（`AttachmentDataUtils.getAmmoCountWithAttachment`），`capacity` 只作回退值。顺带修好了档位参数同步只发 3 档、客户端直接丢弃的问题
- **盒堆信息显示**：Jade / WTHIT 现在会显示盒堆里的弹种、盒数（x/12）和合计发数；此前只覆盖动态箱和机器，盒堆只有方块名。
- **全弹种收藏家成就**：新增「TACZ：弹药压制」成就页，根部成就进游戏即得，挑战成就要在背包里集齐 25 种内置弹药盒（`inventory_changed` 判定，第三方弹种不参与）。
- **适配 TACZ 1.2.0-hotfix**：hotfix 改了 15 个客户端 class（`InteractKey`、`ClientPreventGunClick`、Bedrock 模型/粒子/渲染配置等）并把内置 `simplebedrockmodel` 升到 2.6.3；本模组的 mixin 目标与启动自检项都不在其中，所以不需要改代码。构建依赖换成 `libs/tacz-forge-1.20.1-1.2.0-hotfix.jar`，`mods.toml` 的 `[1.2.0,)` 实测接受两个版本。⚠ 哨戒动力臂 0.3.6 因 `InteractKey.interactBlock` 多了 `boolean` 参数，与 hotfix 启动即崩，需要停用或等更新

## 0.4.0-hotfix (2026-11-09)

修复 0.4.0 发布后暴露的问题，功能与数值不变。

- **标准弹匣在枪械工作台不显示**：TACZ 的所有配件都是同一个 `tacz:attachment` 物品、靠 NBT 里的附件 id 区分，0.4.0 的配方按独立物品书写，加载时被判成未知物品而整条丢弃。新增按附件 id 匹配的自定义原料 `taczammobox:attachment`，三条标准弹匣配方与升级链恢复正常
- **工作台预览区显示「错误 / ID: …」**：生成的 TACZ 枪包缺少 `gunpack_info.json`，工作台查不到包信息时用红字兜底。现在会自动生成该文件（名称、描述、作者、许可、日期、版本），并补了对应的中英文语言键
- 网络协议 8 → 9：配方里带上了自定义原料，0.4.0 客户端无法解析，服务端与客户端必须一起更新

升级方式：直接用 0.4.0-hotfix 的 jar 替换 0.4.0，存档与配置无需改动。

## 0.4.0 (2026-11-09)

本版定位：**把已有的自动供弹链路做稳、做可配，再补新内容**。

### 新内容

- **供弹弹链**（`taczammobox:ammo_chain`）：生存可合成。携带后枪械换弹不再需要 TACZ 弹药盒，直接从我们的盒装/箱装弹药、TACZ 原生弹药盒或散装弹药中取弹，余弹缓存在弹链 NBT 中；换弹动作与冷却保持原版，没有“无需换弹”的效果
- 弹药来源覆盖背包、Curios 与精妙背包的一层容器，嵌套背包不计入

- **标准自动击发弹匣**（`auto_sear_normal` / `auto_sear_normal_2` / `auto_sear_normal_3`）：可合成的正常版，弹容 10 / 20 / 30、射速 200 / 400 / 600 RPM，在 TACZ 枪械工作台按「狙击扩容弹匣 III → I → II → III」链式合成：
  - 狙击扩容弹匣 III + 下界合金锭 ×4 + 下界之星 ×4 → 标准 I
  - 标准 I + 下界合金锭 ×4 + 下界之星 ×4 → 标准 II
  - 标准 II + 下界合金块 ×8 → 标准 III
  彩蛋版只保留 III 级（`auto_sear_3`）：创造限定、弹容 300、射速 1000 RPM、**无后座**（附件数据把后座 multiplier 置 0），说明里标注「彩蛋物品」；原来的 I / II 级已删除

- **`.300 BLK`**：跟进 TACZ 1.2.0 新增弹种，提供盒装、箱装与拆盒配方（一盒 50 发），配方解锁与其它弹种一致
- 盒/箱顶面图标改用 TACZ 1.2.0 的原生 32×32 弹药图标直接合成，不再缩放，文字条不再发糊

- **弹药装配机**（`taczammobox:ammo_assembler`）：配方驱动。界面分「弹药 / 配方 / 产物」三列，配方直接来自 TACZ 枪械工作台，不新增任何物品或合成表；机器没有玩家合成槽，靠六面输入输出与红石控制，会自动从「入」面的容器抽取配方所需材料，材料齐全才开工，可选锁定当前配方

- **浮游炮机架**（`taczammobox:satellite_rack`，彩蛋物品）：最多挂 10 把 TACZ 枪，在玩家背后展开成一把枪扇——所有枪从一个支点向上、向外辐射，像华为图标或孔雀开屏。**每把枪各自索敌**：在 24 格内独立挑看得见的敌人，优先挑还没被其他枪认领的目标，按键标记后十把枪一起集火该目标（40 格）；枪身始终保持在扇面里，不跟着目标转，子弹自己瞄准（转向会把整把扇子拧成一团）。子弹由模组按原枪数据自建（TACZ 1.2.0 的供弹检查不接受假玩家），伤害、装弹量、热量都按原枪结算；射速取原枪的扳机间隔，并把拉栓/蓄力等动作时间算进去（弹链自带的三级自动击发弹匣按自身射速）；打空且背包没有对应弹药时，在聊天栏按弹种提示。每次换枪会在日志里打一行实际射速，便于核对

- **制式浮游炮机架**（`taczammobox:satellite_rack_upkeep`）：生存可合成（下界合金块 ×4 + 信标 + 弹链 + 龙息 ×2 + 龙头）。自带按弹种分组的弹药缓存，先吃缓存、再吃背包里的盒装/箱装弹药与散装弹药，余弹留在缓存里不浪费

- **彩蛋物品同栏展示**：自动供弹弹链与三级自动击发弹匣不再单独开创造分类，和普通物品放在一起，物品说明里标注「彩蛋物品」；仍然不提供任何合成表
- 尝试过的 TACZ 风格「正常 / 彩蛋」侧栏已移除：原版创造栏的列表会被 TACZ 自己的枪包筛选覆盖，做不出稳定效果，两个分类反而更难找

### 稳定性

- 适配 **TACZ 1.2.0**（`tacz-forge-1.20.1-1.2.0`）；0.4.0 起不再兼容 1.1.8
- 新增 `config/taczammobox/features.json` 特性开关：`autoFire`、`capacityOverride`、`rpmOverride`、`belt`、`ammoChain`、`ammoFactory`、`easterEggTab`、`createCompat`、`safeMode`，默认全开，行为与 0.3.0 一致
- 新增 `FeatureGuard`：任一挂钩首次抛出意外异常时只停用该特性并记录一条日志，不再刷屏或拖垮游戏
- 新增启动自检 `CompatSelfCheck`：反射校验 TACZ 关键方法与字段，缺失时自动关闭 auto-fire 并打印缺失项
- 8 个 TACZ/Create mixin 全部受特性开关控制，`safeMode` 可整体退回「原版 TACZ + 我们的物品」
- `/taczammobox doctor` 输出特性表与已停用特性
- 浮游炮的开火表现只保留 TACZ 自身的枪口火光：不再为每发子弹额外发送烟雾/火焰粒子包，同时去掉每 tick 重建假玩家状态的冗余开销
- 移除浮游炮遗留的废弃字段与访问器（旧的后坐力同步、瞄准缓存、未使用的几何常量等）
- 性能：浮游炮挂架内容按版本缓存，不再每 tick 反序列化 10 把枪、也不再每 tick 重算枪型签名；玩家背包没有挂架时不再每 tick 查询 Curios；供弹弹链在弹匣已满时不再遍历背包；装配机空闲时不再每 tick 查询四周容器、也不再每 tick 标脏区块
- 清理工程内的失效 import 与无用字段/方法（9 处 import、死常量、重复 UUID 导入等）

### 修复

- 给生成的 TACZ 枪包补上 gunpack_info.json，修复枪械工作台预览区显示「错误 / ID: …」（缺包信息）的问题
- 修复标准弹匣的枪械工作台配方不显示：TACZ 的所有附件都存放在同一个 `tacz:attachment` 物品里、靠 NBT 里的附件 id 区分，原配方按独立物品书写，加载时被判定为未知物品；现改用按附件 id 匹配的自定义原料（`taczammobox:attachment`）
- 修复装上自动击发弹匣后拉栓枪只有标称一半射速：客户端膛内状态与服务端不同步，每隔一发被判成「需要拉栓」，现在客户端在开火前按服务端同样的规则校正膛内标志
- 修复全自动开火被物品同步打断、变成多发点射：AUTO 只写在客户端栈上，服务端同步会把它覆盖回去；现在服务端也强制 AUTO 并主动同步
- 浮游炮射速改为按 TACZ 原始数据计算，含拉栓/蓄力时间，不再固定按 tick 估算

### 配置

- 新增 `config/taczammobox/autofire.json`：四档弹匣的 `capacity` / `rpm` / `level` 可配，默认彩蛋 300/1000，标准 10/200、20/400、30/600，射速上限 1200；按 id 匹配，删除的档位会自动从生成的枪包中清理
- `settings.json` 新增 `beltMaxStore`：弹链最多缓存多少发，0 为不限
- `/taczammobox reload` 现在重载 `settings.json`、`features.json`、`autofire.json`，重跑自检并重新生成 TACZ 枪包文件
- 特性开关与弹匣参数随登录和 reload 同步给客户端，客户端不再使用与服务端不同的配置；协议版本升至 6，双端需一起更新

### JEI

- 新增「自动击发弹匣」分类：展示实际加载的拉栓枪与四档弹匣的弹容/射速对应关系

### 文档

- 新增 `docs/automation.md`：包装 → 装填 → 弹链 → 弹匣 → 哨戒臂的完整链路图
- 新增 `docs/compat.md`：mixin 矩阵、开关与降级说明、TACZ 更新后的处理顺序
- 新增 `docs/troubleshooting.md`：按症状分类的排查表与反馈所需信息

## 0.3.0

0.3.0 合并了原计划单独发布的 0.2.1 盒堆，两者一起发布。中文名正式定为「TACZ：弹药压制」，英文名保持「TACZ Ammo Box」。

### 新增

- 自动供弹弹链 `taczammobox:ammo_belt` 原型
- 主手 TACZ 枪低于满弹匣时从背包/Curios 的压缩弹药盒/箱自动补弹
- 不触发换弹动作、不按 R；弹匣不归零
- 内部储备缓存：整盒/整箱拆出的余弹保存在弹链 NBT，不会因为弹匣容量小浪费
- 弹链耗尽后恢复正常换弹
- 武器过热锁定后停止自动供弹
- 目前仅创造模式/指令获得，不提供合成表
- 弹链图标重画为金属链板 + 黄铜弹；装在 Curios 时用 3D 模型绕身佩戴，不再是平面贴图
- 弹链补弹上限改为按实际弹容计算：装了自动击发弹匣时按 30/45/60 补，不再卡在原版 `ammo_amount`

### 自动击发弹匣（TACZ 配件）

- 新增创造模式分类「TACZ 弹药盒装 · 彩蛋」：弹链与三级自动击发弹匣都归入此分类，**不提供任何合成表**（明显影响平衡，生存配方交给整合包/玩家自己写数据包）
- 三个等级的扩展弹匣配件：I `taczammobox:auto_sear`（400 RPM / 30 发）、II `auto_sear_2`（600 RPM / 45 发）、III `auto_sear_3`（1200 RPM / 60 发）
- 由模组在 `游戏目录/tacz/taczammobox_autofire/` 生成一个最小枪包，TACZ 启动时加载；配件走原生改枪界面装卸
- 所有 `manual_action` 拉栓枪自动兼容这三个配件，不改动任何枪包
- 射速由 `GunData.getShootInterval` 覆写，容量由 `AttachmentDataUtils.getAmmoCountWithAttachment` 覆写
- 拉栓状态机对玩家跳过：不播拉栓动画、不响拉栓声，射击节奏不再被拉栓门切成爆发
- 弹药仍按每发 1 颗从弹匣扣除，打空后正常停火与换弹
- 哨戒动力臂兼容：`FakePlayer` 走原生拉栓流程，弹匣与消耗都正常，射速为哨戒臂自身的拉栓节奏
- 目前仅创造模式获得，且刻意不提供合成表

### 盒堆（原 0.2.1）

- 弹药盒可以放置成「弹药盒堆」方块 `taczammobox:box_pile`，每堆最多 12 盒（2 层 × 2 列 × 3 排）
- 11 盒时底层 6 盒、顶层 5 盒，顶层缺右后角，避免居中 5 盒卡模型
- 潜行右键方块放置一盒；普通右键方块不再触发拆弹
- 右键盒堆取一盒：空手进手，同种盒未满叠到手上，否则先进背包同类未满堆、再找空槽
- 潜行右键同种盒堆放入一盒，满 12 盒时在上方放新堆
- 盒堆保留弹种，每盒显示对应标签；取走最后一盒时方块消失
- 挖掘、爆炸等破坏方式按堆内数量掉回盒子
- 盒模型高度由 6 像素改为 12 像素，盒堆渲染按中轴线对称摆放

## 0.2.0

0.2.0 正式版。

### 新增

- 一键打包：`H` / `/taczammobox pack` 把满组散弹打包成新盒
- 一键打包开关：`oneKeyPack` + `/taczammobox packtoggle`，默认开启
- 打包机/装填机弹种过滤槽
- 过滤槽改为标记槽：不消耗物品、不可取出、破坏不掉落
- JEI 打包机/装填机加工关系分类
- 容量 Provider API（`AmmoBoxCapacityApi`）
- `ammo_boxes.json` 数据驱动容量：`capacity` / `capacityMultiplier`
- 自动探测按等级写入 `物品#等级` 倍率
- 固定第三方 `itemName`，`scan` 只追加
- `/taczammobox clean` 直接清理失效条目
- `/taczammobox cleanup [半径]` 直接清理孤儿盒/箱
- `/taczammobox doctor` 自检
- `/taczammobox reloadrecipes` 配方重载
- 盒/箱最大堆叠默认 64，可配置 1–64
- 旧打包机 2 槽 / 装填机 3 槽 NBT 自动迁移

### 修复

- 自动输入误填过滤槽并消耗 1 个物品
- 一键打包每格生成一盒、不与已有盒子堆叠
- 旧机器 NBT 槽位数量导致 `Slot 2 not in valid range`
- 装填机/打包机界面枚举 switch 合成类导致的 `NoClassDefFoundError`
- 过滤槽标记不能取出/掉落

### 升级说明

1. 关闭游戏/服务器
2. 替换为 `taczammobox-1.20.1-0.2.0.jar`
3. 不要删除 `config/taczammobox/`
4. 服务端和所有客户端必须一起更新
5. 正常更新不要执行 `clean` / `cleanup`

## 0.1.0-beta

首个内测版本。

### 新增

- TACZ 默认 24 种弹药的盒/箱包装
- `config/taczammobox/ammo_boxes.json` 支持第三方枪包弹种
- `/taczammobox scan` 自动补充新弹种、清理已移除弹种
- `/taczammobox dump` 导出当前弹种
- 9 盒 ↔ 1 箱、1 盒 → 一组散弹配方
- 配方书解锁：74 个配方 advancement
- 按 `stack_size` 计算的盒容量
- `V` 键装填弹药盒：支持盒/箱和散装弹药（可改键）
- 统一浪费开关 `/taczammobox waste <true|false>`
- 打包机：打包/拆包、GUI、六面配置、红石控制、自动上下料
- 装填机：三槽、GUI、六面配置、红石控制、自动上下料
- 打包机/装填机比较器输出（0 空闲、1–14 进度、15 有成品）
- 打包机产物缓存，避免每 tick 重建/分配
- 自动上下料改为批量搬运，减少 `IItemHandler` 调用
- 动态箱 BER 纹理缓存，避免每帧查资源
- 生成资源包增量判断，未变化时跳过重建
- 空闲机器降频到每 10 tick，库存/红石变化唤醒
- 登录时校验双端弹种配置，不一致明确断开
- `V` 键手动填充增加 2 tick 服务端冷却，防连点刷包
- 背包界面悬停弹药按 `V` 直接装填；主手耗尽自动补货
- 散装弹药装填会聚合背包/精妙背包/Curios 同类弹药，不浪费
- 兼容第三方修改容量的弹药盒：自动探测 + `ammoBoxCapacity` 覆盖
- 修复主背包/主手弹药盒在背包界面装填不生效（改为直接写回玩家背包）
- 修复精妙背包装备在饰品栏/背部时，内部弹药盒无法装填
- 新增 A5：按 `H` 或 `/taczammobox pack` 一键把背包、Curios、当前打开容器里的满组散弹打包成新盒
- 新增 A6：装填目标自动跳过满盒、弹种不匹配盒和创造模式盒
- 新增 C1：公开容量 Provider API（`AmmoBoxCapacityApi`）
- 新增 C2：`ammo_boxes.json` 支持 `capacity` / `capacityMultiplier` 按等级数据配置
- 新增 C3：自动探测按 `物品#等级` 写入倍率
- 新增 C7：`/taczammobox doctor` 自检
- 新增 C8：`/taczammobox reloadrecipes` 热重载配方
- 固定第三方 `itemName`，`scan` 只追加；`clean` 直接删除失效条目；`doctor` 报告孤儿条目
- 新增 `oneKeyPack` 开关和 `/taczammobox packtoggle`，默认开启一键打包
- 盒/箱最大堆叠默认改为 64，可通过 `boxStackSize` / `crateStackSize` 配置为 1–64
- 自动探测：干净倍数写物品级倍率，非整数倍写绝对容量，避免取整误差
- 支持 1.25 等小数倍率，新增 `capacityRounding` 和 `capacity rounding` 指令
- 配置文件内嵌中英示例，新增 `/taczammobox help`
- `autoRefill` 开关，可关闭主手自动补货以兼容其他补货模组
- 新增 `/taczammobox autorefill [true|false]` 指令
- 盒/箱装填也会聚合背包/精妙背包/Curios 同类包装，按浪费开关决定最后一包
- 新增容量倍率配置与 `heldmult` / `mult` / `multall` / `setammomult` 指令
- 新增 `/taczammobox capacity` 指令，可直接设置/清理/查看容量覆盖
- 容量覆盖支持 `物品#等级#弹种`，兼容 TACZ 铁/金/钻石三档和不同弹种容量
- 新增 `capacity heldlevel`，只按当前等级写容量
- 第三方配方改为数据包生成，运行时注入作为回退
- 机器速率可配置：`packerTicks` / `loaderTicks`（单位 tick，20 tick = 1 秒）
- `/taczammobox reload` 热重载 `settings.json` 并同步客户端
- 可选 Jade / WTHIT 显示机器模式、红石、进度和动态箱弹种
- `V` 键搜索精妙背包和 Curios 饰品栏里的弹药盒
- 中英双文说明文档：配置、指令、第三方枪包、服务端同步
- Create 部署器兼容（盒/箱灌弹药盒）
- 第三方弹种自动模型、正面标签、顶面图标
- 第三方箱动态可放置方块，弹种存方块实体，破坏掉回对应箱
- 中英文语言、创造模式标签页、GPL-3.0-only

### 已知限制

- 未在专用服务器上完成完整回归
- 第三方配方通过运行时注入，依赖资源重载顺序
- 第三方弹种图标依赖枪包 `textures/ammo/slot/<id>.png`
- 第三方箱子的方块模型是通用木箱 + BER 标签/图标
- 配置需要在服务端和客户端手动同步
