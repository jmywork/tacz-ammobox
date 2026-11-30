# Building / 构建

## Requirements / 需要

- JDK 17 —— 本机在 `D:\WorksTable\.tools\jdk-17.0.20.1+1`，**`java` 不在 PATH**，必须先设 `JAVA_HOME`
- Gradle 8.1.1 —— 本机在 `D:\WorksTable\.tools\gradle-8.1.1`（IDEA 的「Gradle 分发」也要指到这里，Gradle 9 不被 ForgeGradle 6 支持）
- Gradle 缓存 —— `GRADLE_USER_HOME=D:\WorksTable\.gradle-home`（2026-11-28 重装系统后重建；旧的 C 盘缓存已不存在，所以**新机器第一次构建不能加 `--offline`**，实测 9 分 09 秒；缓存建好后离线 `clean build` 24 秒）
- Git 2.56.1 —— 便携版在 `D:\WorksTable\.tools\PortableGit`（官方源被墙，用清华镜像装的）
- 环境脚本 —— `. D:\WorksTable\.tools\env.ps1` 一次性设好 `JAVA_HOME` / `JDK21_HOME` / `GRADLE_USER_HOME` / `PATH`
- Minecraft Forge 47.3.19（走 Gradle 缓存，缓存建好后可离线）
- TACZ `1.20.1-1.2.0-hotfix` —— `libs/tacz-forge-1.20.1-1.2.0-hotfix.jar`，编译与运行都用它
  （`libs/tacz-1.20.1-1.1.8-hotfix2.jar` 是 1.1.8 时代的旧依赖，`build.gradle` 已不再引用，留着只是存档）
- 可选 compile-only：Jade 11.13.3、WTHIT 8.21.1、Curios 5.14.1、JEI 15.59.0.210
- 可选运行时依赖（Create / Ponder / Flywheel）由 Gradle 从 `maven.createmod.net` 等仓库解析，已进本机缓存

## Steps / 步骤

1. 依赖 jar 放 `libs/`（整个目录被 `.gitignore` 忽略，不进仓库）。
   `libs/` 里另有 mixin 注解处理器离线需要的 `gson` / `guava` / `asm`，**不要删**。
2. 构建：

```powershell
$env:JAVA_HOME='D:\WorksTable\.tools\jdk-17.0.20.1+1'
$env:GRADLE_USER_HOME='D:\WorksTable\.gradle-home'
& 'D:\WorksTable\.tools\gradle-8.1.1\bin\gradle.bat' -p 'D:\WorksTable\tacz-ammobox' build --no-daemon --offline --max-workers=1
```

> 新机器 / 缓存被清空时：第一条命令**去掉 `--offline`**，先联网建缓存（约 9 分钟），之后再加回 `--offline`。
> 仓库 `maven.createmod.net` 在本机超时，Create / Ponder / Flywheel 已放进 `local-maven/`，`build.gradle` 里 `local-maven` 排第一。

3. 产物在 `build/libs/taczammobox-1.20.1-<版本>.jar`。

## 关于可复现性 / Reproducibility

- 同一台机器连续两次 clean build：**字节数相同，SHA-256 不同**（jar 内 zip 时间戳）。
  所以「构建一致」只能比字节数，别拿哈希比对；发布 jar 的哈希只用来核对下载下来的文件。
- 实测 2026-11-24：`BUILD SUCCESSFUL in 44s`，647,562 字节，与 `release/0.5.0/` 的 jar 同字节数。

## 本机工具链补充 / Local toolchain notes

- 本机**没有安装 Python**（`where python` 只命中 Microsoft Store 的 0 字节别名），
  所以 `tools/*.py`（资产生成、CF 封面等）要用 DSH 自带解释器：

```powershell
$py = 'C:\Users\jmy14\.dsh\dsh-runtimes\dsh-primary-runtime\dependencies\python\python.exe'
& $py 'D:\WorksTable\tacz-ammobox\tools\gen_assets.py'
```

  该解释器带 Pillow / numpy。`tools/gen_assets.py` 写 JSON 时已显式用 `newline="\n"`，
  否则 Windows 会写成 CRLF，与 `.gitattributes` 的 `* text=auto eol=lf` 打架。
- 部署到测试实例前先确认没在跑游戏（替换运行中的 jar 会 `NoClassDefFoundError`）。

## 测试实例部署路径 / Test instance mod folders

本机两个测试实例（PCL 启动器，实例根 `D:\MC\mod工程测试`）：

| 版本线 | 部署目录 | 当前 jar |
|---|---|---|
| 1.20.1（Forge 47.3.19） | `D:\MC\mod工程测试\versions\1.20.1-Forge_47.3.19\mods\` | `taczammobox-1.20.1-0.6.0-hotfix.jar`（**正式发布包**，742,667 B） |
| 1.21.1（NeoForge 21.1.268） | `D:\MC\mod工程测试\versions\1.21.1-NeoForge_21.1.268\mods\` | `taczammobox-1.21.1-0.7.0-dev.jar`（**开发构建**，611,595 B） |

- 两个 `mods\` 目录里**只能有一个** `taczammobox-*.jar`；换版本时把旧 jar 改名成 `.old` / `.disabled` / `.dev` / `.packaged`（加载器只认 `.jar`），不要直接删。
- **1.20.1 是唯一正式发布过的版本线**（`0.6.0-hotfix`）；1.21.1 还在移植、未验收、未发布，实例里放的是开发构建。
- 1.21.1 的产物由 `tacz-ammobox-1.21.1\tools\build.ps1` 生成（离线 javac），默认文件名是 `taczammobox-1.21.1-dev.jar`，拷进实例时按版本改名。
