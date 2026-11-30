# 1.21.1 移植状态（分支 `1.21.1`）

> 工作区：`D:\WorksTable\tacz-ammobox-1.21.1`　目标实例：`D:\MC\mod工程测试\versions\1.21.1-NeoForge_21.1.268`

## 构建方式

NeoGradle 不可用（本机无法访问 `maven.neoforged.net`），改为**离线 javac**：

```
tools\build.ps1            # 自动挑选已缓存的 NeoForge、自动定位 mods 目录
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\build.ps1
```

- JDK 21：`D:\WorksTable\.tools\jdk-21.0.13.1+2`
- 产物：`build\libs\taczammobox-1.21.1-dev.jar`
- 部署：复制到实例 mods（**务必在游戏关闭时复制**，覆盖运行中的 jar 会造成 class 加载失败）
- 脚本注意点：UTF-8 BOM（PS 5.1 读中文路径）、argfile 需 UTF-8 无 BOM 且路径用正斜杠

## 1.20.1 差距补齐（2026-11-30）

按功能对照后补齐了这些原来缺的模块：

| 模块 | 实现方式 |
|---|---|
| 指令系统（24 个子命令：reload/doctor/cleanup/priority/capacity…） | 移植 `AmmoBoxCommand` + `AmmoDoctor` + `OrphanCleanup` + `AmmoScanner` + `FeatureGuard` + `CompatSelfCheck` |
| 容量 API | `api/AmmoBoxCapacityApi` + `AmmoBoxCapacityProvider`，并接进 `AmmoBoxHelper.capacity()` |
| 白名单物品 | `entity_whitelist` 注册进 `ModItems` 与创造栏 |
| 枪械工作台材料 | `taczammobox:attachment` 自定义原料（NeoForge `ICustomIngredient` + 注册 `IngredientType`） |
| 第三方弹种配方 | 改为写进生成数据包（9 盒→箱、箱→9 盒、盒→散弹），不再运行时注入 |
| 无限弹匣 | `TierMagazineHelper` 每 tick 把彩蛋弹匣补回容量（1.21 的 TACZ 自己扣弹，不再手动扣） |
| 模型回退 | `ModelFallback`（配置新增弹种自动套通用模型；1.21 的烘焙表键是 `ModelResourceLocation`） |
| 配置检查 | `ConfigCheck` |
| 饰品佩戴模型 | `AmmoBeltWornModel` + `AmmoBeltCurioRenderer`（Curios 9.6 新版 `ICurioRenderer`，自己建 buffer 渲染） |
| TACZ 弹药库兼容 | `AmmoStorageCompat`（右键把盒/箱倒进 TACZ 1.2.0 的弹药库方块） |

**刻意没做的**：

- WTHIT 兼容——1.21.1 实例没装 WTHIT，动态信息由 Jade 覆盖；
- `ClientConfigCheck`——其作用已被 `SettingsPacket` + `PlayerJoinHandler` 取代；
- `SentryBlockItem`——1.21.1 里客户端物品渲染已由 `ClientSetup` 的 `RegisterClientExtensionsEvent` 统一注册；
- DCSharp 兼容——用户确认 1.21.1 不做。

## 验收记录

### 已验收（用户 2026-11-30 确认）

| 功能 | 结论 |
|---|---|
| 弹药盒堆叠放置（盒堆） | 通过 |
| 弹药箱放置（静态箱 / 动态箱 / 25 种弹种箱） | 通过 |
| 三台机器（打包机、装填机、装配机） | 通过 |
| 三个炮台（友善 / 中立 / 敌对哨戒炮） | 通过 |

### 待验收

| 项 | 说明 |
|---|---|
| `DeployerHandlerMixin` | 10 个 Mixin 里 9 个已确认注入；这个目标类（Create 的 `DeployerHandler`）在 11-27 那局没加载，要用 Create 部署器实测装弹/装盒 |
| 弹链 / 腰带（Curios） | 饰品槽识别与佩戴模型 |
| 浮游炮 | 实体、机架、`X` 集火 |
| 快捷键 | `V` 装填、`H` 一键装盒 |
| 命令与配置 | `/taczammobox` 系列、`reload` 热重载 |
| 生成式资源包 / 数据包 | TACZ 在 11-27 14:42 警告 `taczammobox_autofire` 未声明支持 1.21.1，需确认影响 |
| 多人 | 专用服务器双端同步 |
| 占位音效 | 沿用 1.20.1 的 UN 原始 ogg，0.6.0 起就说好不替换 |

## 已完成（代码层面）

| 模块 | 说明 |
|---|---|
| 注册体系 | `DeferredRegister` / `DeferredBlock` / `DeferredItem` / `DeferredHolder` |
| 哨戒炮 | 方块、方块实体、菜单、BER/模型/物品渲染、锚点实体、提示音、白名单、开火与换弹链路 |
| 弹药物品 | 25 种盒装（`AmmoType`/`AmmoTypes`），右键拆包 |
| 机器 | 打包机、装填机、装配机（含界面与配方查询） |
| 容器 | 盒堆、静态箱、动态箱 |
| 配置 | `WasteSettings`、`AmmoFactorySettings`、`SentryConfig` |
| 网络 | `SettingsPacket`、`FillPacket`、`SortPacket`、`AssemblerTransferPacket`（CustomPacketPayload） |
| 快捷键 | V 装填 / H 一键装盒 / X 集火 |
| 饰品 | 弹链、腰带、浮游炮机架（Curios 9.6 API 兼容） |
| 浮游炮 | 实体、管理器、机架物品/菜单/界面 |
| 兼容 | JEI 插件、Jade 信息、Curios、生成式资源包（`PackLocationInfo` + `PathResourcesSupplier`） |
| Mixin | 10 个（TACZ 7 + Create 1 + 客户端 3），11-27 实机确认 9 个注入 |
| 自动击发档位 | `AutoFireTier` 档位表已恢复，实机日志确认加载 |
| 配方 | 第三方与配置弹种的配方改为 JSON 数据包生成 |

## 1.21 适配要点（复用清单）

- 能力：`RegisterCapabilitiesEvent` + `Capabilities.ItemHandler.BLOCK`；`LazyOptional` 已移除
- 数据：物品 NBT → `DataComponents.CUSTOM_DATA`（见 `util/ItemData`）
- NBT 签名：方块实体带 `HolderLookup.Provider`；**实体不带**（用 `level().registryAccess()`）
- 事件：`ClientTickEvent.Post`、`PlayerTickEvent.Post`、`LivingIncomingDamageEvent`
- 渲染：`entityCutout` + 顶点构建器 `addVertex().setColor().setUv()...`；`renderToBuffer(..., int color)`
- 网络：`CustomPacketPayload` + `StreamCodec.composite` + `PayloadRegistrar`
- 杂项：`ResourceLocation.fromNamespaceAndPath`、`BuiltInRegistries.ITEM`、`ItemStack.isSameItemSameComponents`、`Block#codec()`

## 下一步建议

1. 按上面「待验收」表逐项过：先补 `DeployerHandlerMixin`（Create 部署器），再验饰品、浮游炮、快捷键、命令与多人。
2. 处理 TACZ 对 `taczammobox_autofire` 资源包的 1.21.1 版本声明警告。
3. 全部通过后再补 `CHANGELOG.md` 的对应版本段、定正式版本号并打包。

## 第 32–35 轮补齐（2026-11-27）

| 项 | 结果 |
|---|---|
| AutoFireTier / FeatureFlags | 原样编译通过，代码里的 true 占位全部改为真实配置 |
| 弹药箱 crate | 每弹种一个方块 + BlockItem，25 个箱子配方恢复 |
| Mixin ×10 | 目标类/方法先用 javap 在 TACZ 1.21.1 jar 里核对；配置 `required=false`，注入失败只记日志 |
| 生成式配方 | 改为写 JSON 数据包（1.21 配方 id 由路径决定） |
| 当前规模 | 112 个源文件 |
| 剩余 | 见「待验收」表（实机验收已于 2026-11-27 / 11-30 部分完成） |

注意：车万女仆 1.5.3 与 Sodium 存在 VertexBufferWriter API 冲突（`13.11.24` / `14.09.58` 两份崩溃报告分别来自女仆和 simplebedrockmodel），测试本模组前需先移出女仆或升级它。
