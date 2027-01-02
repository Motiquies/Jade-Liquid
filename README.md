# Jade Liquid

Jade 的补丁模组（前置：Jade）。把 Jade 的高亮信息悬浮窗换成与服务器菜单同一套皮肤的**纸感卡片 + 青色流动光带**，并保留延迟入场动效。

- Minecraft 1.21.1 · NeoForge 21.1.x · Jade 15.10+（仅客户端）
- 不改动、不替换 Jade 本体：只通过 Jade 官方回调与主题样式挂接，删掉本模组即可完整回退。

## 定位

启动时先检索本机是否装有 Jade：

- `neoforge.mods.toml` 把 `jade` 声明为必需前置，缺失时 FML 会直接拦下启动并提示。
- 模组入口再做一层检索（`ModList.get().isLoaded("jade")`），没有 Jade 时不注册任何内容，只写一行日志。
- Mixin 配置为 `required: false`、`defaultRequire: 0`，单个挂接点失败不会阻止启动。
- 流动着色器加载失败、或任何绘制抛异常时，自动回退到 Jade 原样式，不会崩游戏。

## 流动效果

| 部位 | 效果 |
| --- | --- |
| 面板底纹 | 纸感底色上有一道斜向青色光带持续扫过，叠一层很淡的次级光带 |
| 边框 | 1 像素细线描边，沿圆角周长跑一段流光，转角处最亮 |
| 进度条 | 纯色进度条改成流动液面：2 像素一格沿条带推进，每格带行波与一道移动亮峰 |
| 血条 | 实体血条同样改成流动液面，掉血留拖尾 |
| Jade 配置界面 | 面板、按钮、滑块换成同一套皮肤，按钮悬停平滑过渡 |

三层流动都由同一个时间基准驱动，默认流速 110 像素/秒，光带与描边流光强度默认 1.0，肉眼一眼能看出在流。

范围只有 Jade 信息面板与 Jade 配置界面，不动物品栏与快捷栏。

## 皮肤

颜色全部取自整合包 `motiquies-menus` 的菜单主题（`WebsiteScene.Skin`），所以面板与服务器菜单永远同色。

- 默认 `AUTO`：读 `config/motiquies-menu-theme.txt` 里的 `dark` / `light`，最多每半秒读一次，在游戏里切换菜单主题后自动跟随。
- 可在配置里强制 `DARK` 或 `LIGHT`。

## 性能

面板底面是透明的（默认不透明度 0.55，能直接看到后面的世界），描边、流动光带与流光比底面更实，所以在透明底上流动依然一眼可见。圆角默认只有 2 像素。

一张四边形、一次绘制：不采样帧缓冲、不做模糊、不做离屏目标。面板不透明度、圆角、光带与流光强度都在片元着色器里按距离场算出来。嵌套框与分组框的光带减半、流光很淡。

## 安装

1. 装好 Jade（15.10.0 及以上）。
2. 把 `jadeliquid-0.1.0.jar` 放进实例的 `mods` 目录。

## 设置

- 游戏内：Jade 配置界面主页的「Jade Liquid 设置」按钮；或「模组」列表里 Jade Liquid 的「配置」按钮。
- 配置文件：`config/jadeliquid-client.toml`。

| 配置项 | 默认 | 范围 / 说明 |
| --- | --- | --- |
| general.enabled | true | 总开关 |
| flow.skin | AUTO | AUTO 跟随菜单主题 / DARK / LIGHT |
| flow.speed | 110 | 光带流速（像素每秒），10~400 |
| flow.band | 1.0 | 面板内斜向光带强度，0~2 |
| flow.edge | 1.0 | 描边流光强度，0~2 |
| flow.radius | 2 | 面板圆角半径（GUI 像素），0~8 |
| flow.opacity | 0.55 | 面板底面不透明度，越小越透明，0.1~1 |
| flow.textShadow | false | 文字投影；面板透明时投影会透出来看成重影，所以默认关 |
| motion.delayMs | 150 | 0~500，建议 120~180 |
| motion.entrance / exit / crossfade | true | 入场 / 退场 / 交叉淡化 |
| motion.adaptiveDelay | true | 自适应延迟 |
| motion.adaptiveThresholdMs | 1200 | 200~5000 |
| content.liquidProgress / liquidHealth | true | 进度条 / 血条流动液面 |
| gui.guiPanel / guiWidgets | true | 配置界面面板 / 按钮与滑块 |

## 构建

没有 Gradle，用 `build.ps1`：需要 JDK 21 和本机 Minecraft 实例的库。脚本从实例 `libraries` 取 NeoForge 与 Minecraft，从实例 `mods` 取 Jade。

    powershell -NoProfile -ExecutionPolicy Bypass -File jade-liquid\build.ps1
    powershell -NoProfile -ExecutionPolicy Bypass -File jade-liquid\build.ps1 -Deploy

产物是 `dist/jadeliquid-0.1.0.jar`，加 `-Deploy` 会顺手复制到实例的 `mods` 目录。脚本里的 `mcRootRel` 指向本机整合包路径（默认 `11\.minecraft`），换机器需要改。

着色器改动后可以离线校验（需要 `build/glslang/bin/glslang.exe`）：

    glslang jadeliquid_flow.fsh -S frag
    glslang jadeliquid_flow.vsh -S vert

## 目录

    build.ps1                     构建与部署脚本
    src/main/java/...             源码：theme 皮肤、flow 流动面板、liquid 流动液面、motion 动效、mixin 挂接、client 配置界面
    src/main/resources/...        模组元数据、Mixin 配置、流动着色器
    build/、dist/                 本地构建产物与参考文件（不进版本库）

## 已知限制

- 贴图式进度条（例如熔炉箭头）和带 overlay 的进度样式保持原样，不改成流动液面。
- 未知类型的 accessor 不做目标切换追踪，延迟只对首次出现生效。
- 菜单主题文件缺失或内容不是 `dark` / `light` 时按深色皮肤处理。
- 着色器与 Mixin 只做过离线校验和字节码核对，完整运行期表现需要在游戏里确认。

## 许可

本项目代码为 MIT（见根目录 `LICENSE`，`neoforge.mods.toml` 的 `license` 字段同为 MIT）。项目不包含 Jade 的任何代码；Jade 本身以 CC-BY-NC-SA-4.0 发布，版权归 Snownee 所有。
