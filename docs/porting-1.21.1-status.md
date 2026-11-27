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

## 已完成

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

## 未完成

| 项 | 原因 |
|---|---|
| Mixin ×7 | 注入 TACZ 内部类，1.21 签名变化，需逐类核对；写错会崩启动 |
| 第三方配方生成 | 1.21 配方 id 由数据包路径决定，需改为生成 JSON 数据包 |
| 自动击发档位（`AutoFireTier`） | 目前是空实现（档位表 + 枪械数据改写未移植） |
| 实机验证 | **唯一阻塞项**：从未在 1.21.1 里完整启动过 |

## 1.21 适配要点（复用清单）

- 能力：`RegisterCapabilitiesEvent` + `Capabilities.ItemHandler.BLOCK`；`LazyOptional` 已移除
- 数据：物品 NBT → `DataComponents.CUSTOM_DATA`（见 `util/ItemData`）
- NBT 签名：方块实体带 `HolderLookup.Provider`；**实体不带**（用 `level().registryAccess()`）
- 事件：`ClientTickEvent.Post`、`PlayerTickEvent.Post`、`LivingIncomingDamageEvent`
- 渲染：`entityCutout` + 顶点构建器 `addVertex().setColor().setUv()...`；`renderToBuffer(..., int color)`
- 网络：`CustomPacketPayload` + `StreamCodec.composite` + `PayloadRegistrar`
- 杂项：`ResourceLocation.fromNamespaceAndPath`、`BuiltInRegistries.ITEM`、`ItemStack.isSameItemSameComponents`、`Block#codec()`

## 下一步建议

1. **启动验证**：看 `latest.log` 是否出现 `[taczammobox] loading on 1.21.1 / NeoForge` 且无 `Mod loading issue for: taczammobox`
2. 通过后再移植 Mixin（逐个：先 `GunDataShootIntervalMixin`，最后动画/声音类）
3. 最后重写配方生成器（输出数据包 JSON）

## 第 32–35 轮补齐（2026-11-27）

| 项 | 结果 |
|---|---|
| AutoFireTier / FeatureFlags | 原样编译通过，代码里的 true 占位全部改为真实配置 |
| 弹药箱 crate | 每弹种一个方块 + BlockItem，25 个箱子配方恢复 |
| Mixin ×10 | 目标类/方法先用 javap 在 TACZ 1.21.1 jar 里核对；配置 equired=false，注入失败只记日志 |
| 生成式配方 | 改为写 JSON 数据包（1.21 配方 id 由路径决定） |
| 当前规模 | 111 个源文件，605,707 字节 |
| 剩余 | 仅实机验证 |

注意：车万女仆 1.5.3 与 Sodium 0.8.14 存在 VertexBufferWriter API 冲突，测试本模组前需先移出女仆或升级它。
