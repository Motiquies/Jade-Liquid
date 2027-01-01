# Jade Liquid

Jade 的补丁模组（前置：Jade）。给 Jade 的高亮信息悬浮窗换上延迟入场动效与液态玻璃外观。

- Minecraft 1.21.1 · NeoForge 21.1.x · Jade 15.10+（仅客户端）
- 不改动、不替换 Jade 本体：只通过 Jade 官方回调与主题样式挂接，删掉本模组即可完整回退。

## 定位

启动时先检索本机是否装有 Jade：

- `neoforge.mods.toml` 把 `jade` 声明为必需前置，缺失时 FML 会直接拦下启动并提示。
- 模组入口再做一层检索（`ModList.get().isLoaded("jade")`），没有 Jade 时不注册任何内容，只写一行日志。
- Mixin 配置为 `required: false`、`defaultRequire: 0`，单个挂接点失败不会阻止启动。

## 功能

| 能力 | 说明 |
| --- | --- |
| 驻留延迟 | 准星落到新目标后先等 120~180 毫秒（默认 150）再显示，等待期间零绘制 |
| 弹簧入场 | 220 毫秒，缩放 0.94 → 1 带过冲，同时下移 6 像素 |
| 交叉淡化 | 同类目标之间切换时内容交叉淡化（100 毫秒），不整块重播入场 |
| 退场淡出 | 目标消失后 120 毫秒淡出并微缩 |
| 自适应延迟 | 盯住一个目标超过 1200 毫秒后再换目标，不再延迟 |
| 液态玻璃面板 | 凸透镜模型的真折射（斯涅尔定律 + 三通道色散 + 菲涅尔 + 背光内阴影），圆角用连续曲率。边缘取清晰拷贝做折射、中心按配置混入模糊拷贝（默认 28%），观感是「边缘通透、中心轻微磨砂」；高光是受光侧宽光带 + 转角镜面细线 + 背光侧冷色边缘光，色散只出现在最陡的边缘。档位 关 / 轻量（不磨砂）/ 标准 / 高（+ 流光） |
| 液态进度条与血条 | 纯色进度条与实体血条改成液态玻璃管，液面轻微摆动，掉血留拖尾 |
| 配置界面玻璃化 | Jade 配置界面的面板、按钮、滑块玻璃化，悬停平滑提亮 |
| 自动降档 | 帧耗时持续偏高时自动降一档，恢复后再升回（不超过你选的档位）；只在玻璃最近真的画过时才判定，别的卡顿不会连累玻璃 |

性能约束：不做整屏后处理；玻璃只处理面板所在矩形（半分辨率降采样，标准与高档位再加四分之一分辨率模糊），最终只画一张四边形，片元里最多 4 次贴图取样（清晰 3 次 + 模糊 1 次）；延迟期间不绘制。

## 安装

1. 装好 Jade（15.10.0 及以上）。
2. 把 `jadeliquid-0.1.0.jar` 放进实例的 `mods` 目录。

## 设置

- 游戏内：Jade 配置界面主页的「Jade Liquid 设置」按钮；或「模组」列表里 Jade Liquid 的「配置」按钮。
- 配置文件：`config/jadeliquid-client.toml`。

| 配置项 | 默认 | 范围 / 说明 |
| --- | --- | --- |
| general.enabled | true | 总开关 |
| glass.tier | HIGH | OFF / LITE / STANDARD / HIGH |
| glass.autoDowngrade | true | 卡顿自动降档 |
| glass.refraction | true | 边缘折射（各档位都生效） |
| glass.shimmer | true | 高档位的流光 |
| glass.frost | 0.28 | 中心磨砂量 0~1，边缘始终通透 |
| glass.modernUiBlurLink | true | 界面里 ModernUI 已模糊背景时，磨砂量自动降到 35% |
| glass.cornerRadius | 3 | 面板圆角半径（GUI 像素），0~10 |
| glass.bevelWidth | 7 | 边缘斜面宽度（GUI 像素），2~20；越大透镜感越强、边缘越圆润 |
| motion.delayMs | 150 | 0~500，建议 120~180 |
| motion.entrance / exit / crossfade | true | 入场 / 退场 / 交叉淡化 |
| motion.adaptiveDelay | true | 自适应延迟 |
| motion.adaptiveThresholdMs | 1200 | 200~5000 |
| content.liquidProgress / liquidHealth | true | 液态进度条 / 血条 |
| gui.guiGlass / guiButtons | true | 配置界面玻璃化 / 按钮玻璃化 |

## 构建

没有 Gradle，用 `build.ps1`：需要 JDK 21 和本机 Minecraft 实例的库。脚本从实例 `libraries` 取 NeoForge 与 Minecraft，从实例 `mods` 取 Jade。

    powershell -NoProfile -ExecutionPolicy Bypass -File jade-liquid\build.ps1
    powershell -NoProfile -ExecutionPolicy Bypass -File jade-liquid\build.ps1 -Deploy

产物是 `dist/jadeliquid-0.1.0.jar`，加 `-Deploy` 会顺手复制到实例的 `mods` 目录。脚本里的 `mcRootRel` 指向本机整合包路径（默认 `11\.minecraft`），换机器需要改。

## 目录

    build.ps1                     构建与部署脚本
    src/main/java/...             源码：glass 玻璃、motion 动效、liquid 液态条、mixin 挂接、client 配置界面
    src/main/resources/...        模组元数据、Mixin 配置、着色器、Jade 主题
    build/、dist/                 本地构建产物与参考文件（不进版本库）

## 已知限制

- 贴图式进度条（例如熔炉箭头）和带 overlay 的进度样式保持原样，不改成液态。
- 未知类型的 accessor 不做目标切换追踪，延迟只对首次出现生效。
- 折射率与色散强度是固定的材质参数（见 `GlassParams`）；圆角半径与斜面宽度已做成配置项（`glass.cornerRadius`、`glass.bevelWidth`），渲染时统一取配置值。
- ModernUI 的整屏模糊开关是用反射读 `icyllis.modernui.mc.BlurHandler` 的字段，没装 ModernUI 时视为未开启；只按总开关判断，没有区分 ModernUI 的屏幕黑名单。
- 还没有在运行期做过完整验证：着色器加载、Mixin 应用、动效时序都只核对过源码与字节码。

## 参考

- [I Rebuilt Apple's Liquid Glass for the Web](https://www.sorrell.info/blog/liquid-glass-lens-effect)：凸透镜剖面、斯涅尔折射的位移公式，以及色散与菲涅尔高光的分层做法。
- [How Apple's Liquid Glass (probably) works](https://imadrahmoune.com/liquid-glass)：用 SDF 梯度伪造法线，再按玻璃折射率 1.52 做折射与反射。

## 许可

本项目代码为 MIT（见根目录 `LICENSE`，`neoforge.mods.toml` 的 `license` 字段同为 MIT）。项目不包含 Jade 的任何代码；Jade 本身以 CC-BY-NC-SA-4.0 发布，版权归 Snownee 所有。
