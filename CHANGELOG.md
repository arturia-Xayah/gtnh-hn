# 更新日志 / Changelog

## 0.4.5-alpha.4 — GTNH 2.9.3 · 预发布 / Pre-release · 2026-12-29

- 任务书的「GTNH-HN · 自动化与建造」现在紧跟在 AE 章节下方。重写了 52 个任务的标题和说明，放大了总览文字，正文颜色随任务书主题切换。
- 50 个任务配有图示，包括聚合器分层搭建、装配线子网接线、三种限制卡的安装位置和 P2P 分料示例。
- 从 alpha.3 升级时保留任务进度、前置、奖励与领取记录。管理员自行修改过的标题或正文按字段保留。无需重载任务库。

The Chinese HN chapter now follows AE. All 52 quests have clearer names and instructions. The map has larger labels, the prose follows the quest book theme, and 50 pages include illustrations. Existing alpha.3 worlds retain prerequisites, progress, rewards, claims and individually edited titles or descriptions. No manual reload is needed.

## 0.4.5-alpha.3 — GTNH 2.9.3 · 预发布 / Pre-release · 2026-12-28

### 传送门实时画面

- 新放置的投影主机默认开启实时画面，已有门保留原设置。站在门前左右移动时，出口附近的方块会随视角移动。门内画面按门形裁切，远端生物移动更平滑。
- 在「传送设置」里为每扇门单独调整 **FPS 和分辨率**，两项默认 Auto。实时画面会根据门在屏幕上的大小调整清晰度。GT 闪存可以复制这两项设置。
- 客户端在后台准备地形，只重建受变化影响的区域。多扇门同时可见时会轮流处理更新，准备好再切换画面。快照仍每 200 tick 更新一次。
- 修复开门时服务端短暂卡顿，导致门内只剩波纹、目的地画面要多等约 4 秒才出现的问题。

### 任务书新增「GTNH-HN · 少点几下」

新世界和旧存档都会在原版任务书末尾加入这一章，无需手动导入或重载任务库。**52 个新任务**沿用 15 个原版任务的前置进度。17 个任务只检查背包里的物品，另外 35 个说明任务读完打勾即可。

完成 ME 元件聚合存储器主机任务后，可领取 **4096k 物品元件和流体元件各 2 个**，同时解锁六篇说明，包括吸收元件、共享容量和退回空元件。

### 安装与回退

适用于 **GTNH 2.9.3**。请先备份世界和配置，客户端与服务端都替换为本次的 JAR，每端只保留一个 HN。使用过同名本地测试包的玩家也请手动替换。

如果门内画面异常，在客户端 `config/structureterminal.cfg` 的 `client` 区段设置 `B:asyncPortalMeshes=false` 并重启，可保留新视角和画质设置。设置 `B:experimentalPortal=false` 并重启可恢复旧渲染。任务书章节会随世界保存，换回旧版不保证移除该章。完整回退请还原备份。

[传送门画质与回退](docs/wiki/zh/portal-projector.md) · [任务书与升级](docs/wiki/zh/installation.md#任务书)

---

### English

**Live portals.** New projectors start in Live mode. Existing gates keep their settings. The view follows your eye position, clips to the gate shape and smooths entity movement. Set FPS and resolution per gate or leave both on Auto. GT Data Sticks copy both settings. The client prepares terrain in the background and shares updates across visible gates. Snapshots still refresh every 200 ticks. A brief server stall during opening no longer leaves only ripples visible for roughly four extra seconds.

**Quest book.** New and existing worlds get the Chinese chapter **GTNH-HN · 少点几下** automatically. Its 17 non-consuming item checks and 35 reading tasks reuse progress from 15 GTNH quests. The vault controller quest awards two 4096k item cells and two 4096k fluid cells and unlocks six guides.

**Upgrade.** Back up your world and settings. Replace HN on both client and server, including local builds with the same filename. No quest import or reset is needed. You can switch off background terrain preparation or restore the previous renderer. The chapter can persist in a saved world after a downgrade. Restore your backup for a full rollback.

[Portal settings and rollback](docs/wiki/en/portal-projector.md) · [Installation and quest book](docs/wiki/en/installation.md#quest-book)

## 0.4.4 — GTNH 2.9.3 · 2026-12-21

### 中文

本正式版汇总了 0.4.4 系列的预发布改动，包括接收端数量限制卡、批量发配限制、ME 接口 P2P 批次分配、电力调试负载和旧注册 ID 迁移。与 RC3 相比，本次修复了以下界面问题。

- 无线频道在滚动列表或删除目标失效时取消确认，防止误删之前选中的频道。从详情返回时立即恢复列表按钮。
- 退回存储元件时，缩放窗口保留已填数量和焦点。等待响应时不能重复提交。
- 批量和数量限制卡使用不同图标。改善深色背景上的文字与错误提示，缩放后保留输入并重新定位按钮。关闭弹窗时拦截对应的鼠标松开动作。
- 数量卡只校验启用的条件。关闭条件时，若输入无效，保留上次有效阈值。
- 提高下单优化、元件聚合存储器和电力调试界面的文字对比度。结构终端为长状态消息留出空间，无线与电力面板适配小窗口。

请在升级前备份世界，联机两端同时安装对应 GTNH 2.9.3 的版本。使用 0.2.x 聚合器的玩家请先阅读[迁移说明](docs/wiki/zh/installation.md)。

### English

This stable release includes the 0.4.4 previews' receiving network quantity limits, dispatch caps, ME interface P2P batch distribution, power debug load and legacy ID migration. Changes since RC3 include the following fixes.

- Scrolling or losing the selected wireless channel cancels a pending deletion. Returning from details restores list controls immediately.
- Resizing preserves the amount and focus in the storage cell return dialog. Duplicate submissions are blocked while a request is pending.
- The batch and quantity editors now have distinct icons and readable labels and errors on dark backgrounds. Controls follow the resized window without losing input, and closing a dialog consumes the matching mouse release.
- An invalid threshold on a disabled condition keeps its previous valid value. Enabled conditions still require valid input.
- Improved text contrast in the order optimizer, storage vault and power debug screens. Long status messages have dedicated space in the structure terminal. Wireless and power controls fit smaller windows.

Back up your world and install the same GTNH 2.9.3 build on both client and server. For 0.2.x vaults, read the [migration instructions](docs/wiki/en/installation.md) first.

## 0.4.4-rc.3（RC3）— GTNH 2.9.3 · 2026-12-20

- 适配 GTNH 2.9.3。跨整合包版本升级请同时更换客户端和服务器上的 HN。
- 对接新版 GT 的 ME 输出接口，二合一输出总线按客户端语言显示流体名称，单位跟随 GT 设置。
- Updated for GTNH 2.9.3. Replace HN on both client and server when changing pack versions.
- Adapted the dual ME output bus to the new GT interface. Fluid names use the client language and units follow GT settings.

- 修复 P2P「批次轮询（顺序优先）」在限制卡拆批后重复返回最高优先级出口的问题，同批余量继续尝试后续出口。
- 修复无线输出错误拒绝 GT 导线，支持经原生导线向能源仓和调试负载供电，连接方向与覆盖板仍遵循 GT 规则。
- 新增协处理器成型贴图在资源加载时合并 AE 底纹，避免透明像素；所有四档沿用原图案。
- 高级终端主面板位置固定，材料侧栏向右展开；翻页正常关闭侧栏。
- Fixed capped P2P first-available batches restarting at the first output; remaining crafts continue to later outputs.
- Wireless outputs now recognize GT cables and retain native connection/cover checks.
- Formed HN coprocessor inlays are flattened onto the AE base at resource load to eliminate transparent pixels.
- Terminal sidebars open on the right without moving the main panel and close on page changes.

## 0.4.4-rc.2（RC2）— GTNH 2.9.1 · 2026-12-01

### 中文

- 内部注册命名空间统一为 `gtnh-hn`，游戏显示名称为 **GTNH-HN**；原四个模块合并为一个入口。
- 打开旧世界时自动映射旧物品、方块和机器实体 ID，保留现有机器设置、AE 元件库存、集成样板、无线频道及功率控制配置。
- 聚合器继续使用原有 UUID、外部库存文件和库存身份，保留容量、物品与流体数量；无需逐条重写库存。原配置文件与资源路径保留，避免重置设置。
- 统一 GUI 路由；更新检查同时识别旧服务器 ID 与新 ID。
- 升级时替换旧 JAR，客户端与服务器使用相同版本。请先备份完整世界；升级后回退旧版应恢复升级前备份。

### English

- Unified registrations under `gtnh-hn`, displayed as **GTNH-HN**, with one mod entry point replacing the four internal modules.
- Existing worlds automatically remap legacy item, block and tile IDs, preserving machine settings, AE cell contents, integrated patterns, wireless channels and power controls.
- Vault UUIDs, external files, resource identities, capacity and item/fluid quantities remain intact without a full inventory rewrite. Configuration filenames and resource paths are retained.
- Consolidated GUI routing; update checks recognize both old and new server IDs.
- Replace the previous JAR on both client and server. Back up the complete world before upgrading; restore the pre-upgrade backup if downgrading.

## 0.4.4-rc.1（RC1）— GTNH 2.9.1 · 2026-12-01

### 中文

- 新增**接收端数量限制卡**，与高级阻挡卡搭配使用。物品和流体可独立启用，并分别选择总和或每类阈值；启用条件固定为 AND。允许整批投料越过阈值，下一次检查才阻挡；保留智能阻挡同配方续料可能跳过检查的原版行为。统计按目标网络共享，合并库存变化刷新，适合小型投料子网。
- 简化数量限制卡、限制批量发配卡和种类限制卡的说明；仅数量限制卡保留性能提醒。
- 修复多配方检查重复提示，保留点击产物定位样板的功能。
- 修复自定义 P2P 分配忽略输出端本地优先级的问题。“批次轮询（顺序优先）”每批从最高优先级开始；“批次轮询（接续上次）”沿优先级降序依次推进，完整走完一轮后等待 10 tick。输出端批量限制仍按单次发配生效。
- 无线线缆记住上次打开的队伍／私人分页。新增可滚动端点详情，显示维度、坐标、失效原因及 5 秒／60 秒／60 分钟／24 小时传输统计；同维度可点击高亮。补充 WAILA 信息，并兼容 OmniOcular-Unofficial 的共用数据接口。
- 新增创造模式调试方块**电力调试负载**：仅一个面持续接收普通 GT EU，可启停和切换输入面，无生存配方。以大整数记录实际接收的能量，显示 1／5／60 秒、5 分钟／60 分钟／24 小时统计，不直接扣取 GT 无线电网余额。
- 电力调试界面使用浅色面板和平面圆角按钮，每秒刷新；均压显示原版配色的电压等级等效，MAX 以上按四倍逐级扩展。数字使用 M/G/T/P/E 与科学计数法，保留两位小数。历史在区块卸载或重启后清空。

### English

- Added the receiving **Quantity Limit Card**, requiring an Advanced Blocking Card. Items and fluids have independent enable switches and total/per-type thresholds, combined with AND. An accepted batch may exceed the threshold; native smart-blocking same-pattern continuation can bypass the check. Statistics are shared per destination network and coalesce changes; small input subnets are recommended.
- Simplified the three limit-card tooltips; only the Quantity Limit Card carries a performance warning.
- Fixed duplicate multi-recipe diagnostics while preserving clickable provider locations.
- Custom ME Interface P2P dispatch now honors local output priorities. First-available starts at the highest priority each batch; resumed round-robin traverses descending priorities and waits 10 ticks after a complete pass. Output batch limits still apply per dispatch.
- Wireless Cables remember the last Team/Private tab. Scroll through endpoint dimensions, coordinates, failure reasons and 5-second/60-second/60-minute/24-hour traffic statistics; click to highlight same-dimension endpoints. Added WAILA data compatible with OmniOcular-Unofficial's shared provider.
- Added the creative-only **Debug Power Load**, continuously consuming ordinary GT EU through one configurable face with start/stop controls. Exact BigInteger accounting supports 1/5/60-second, 5-minute, 60-minute and 24-hour statistics. No survival recipe or direct wireless-pool withdrawal.
- The debug screen uses a light panel and flat rounded buttons, refreshed once per second. Average voltage has native-colored tier equivalents, extending beyond MAX in factors of four. M/G/T/P/E units and scientific notation retain two decimal places. History resets on chunk unload or restart.

## 0.4.4-gamma — GTNH 2.9.1 · 2026-11-30

### 中文

- 无线线缆更换为与传送门主机同系的 32×32 蓝灰材质。输入端使用青蓝箭头与圆心，输出端使用浅金色；侧面、顶面与底面共用对称面板，横条统一沿端口前后方向延伸，背面使用独立圆环纹样。物品图标与世界内方块同步更新，贴图方向跟随端口朝向。
- 无线线缆配方改为中央 1 个 ME 控制器、四边 4 个普通 ME P2P、四角 4 个致密能量单元，一次产出 2 个。
- 更新检查器支持 gamma 版本，排序为 alpha → beta → gamma → rc → 正式版，并保持 GTNH 版本匹配与预发布筛选。
- **升级提示：旧版更新检查器不识别 gamma 后缀，本次请手动下载 JAR，替换旧版；客户端与服务器使用相同版本。**

### English

- Wireless Cables now use 32×32 blue-gray textures matching the Portal Projector family. Cyan arrows and core mark the input; pale gold marks the output. Symmetric side/top/bottom panels have stripes aligned along the port axis, with a separate circular back face. Inventory and world rendering use the new textures and follow port orientation.
- The recipe now uses one ME Controller in the center, four ordinary ME P2P tunnels on the edges, and four Dense Energy Cells in the corners; output remains two.
- The updater recognizes gamma versions in the order alpha → beta → gamma → rc → stable, preserving GTNH compatibility and prerelease filtering.
- **Upgrade note: older updaters do not recognize the gamma suffix. Download this JAR manually and replace the previous version on both client and server.**

## 0.4.4-beta — GTNH 2.9.1 · 2026-11-30

### 中文

- 新增 **无线线缆**，独立转发普通 GT EU，不依赖 AE 网络。只有正面有效，可在 GUI 切换输入／输出，分别以蓝色、橙色能源口区分；支持单输入、多输出及跨维度连接，两端均需加载。沿用 GT EU P2P 的损耗配置，不自动变压。
- 无线线缆提供队伍／私人频道两页滚动列表，可创建、改名、删除和加入频道。名称支持汉字、大小写英文、数字及下划线。同频道后加入的输入无效并显示红色叹号；服务器重启保留配置和输入顺序。队伍频道使用 ServerUtilities 队伍，队伍改名或成员换队不会迁移已有线路。
- 修复点击下单检查报告中的产物时，片状普通／二合一 ME 接口提示“此样板提供者未提供方块坐标”的问题，包括私人维度内的定位。
- GitHub 新增中英 Bug 反馈、功能建议和使用问题表单，补充无线线缆使用手册。高级激光无线线缆目前仅有设计文档，未加入游戏。

### English

- Added the **Wireless Cable** for ordinary GT EU, independent of AE networks. Only its front connects; select Input/Output in the GUI, with cyan/amber port textures. Supports one input, multiple outputs and cross-dimensional connections while both endpoints are loaded. Native GT EU P2P loss applies; there is no automatic voltage conversion.
- Browse Team and Private channels in two scrolling tabs. Create, rename, delete and join channels using Chinese characters, case-sensitive ASCII letters, digits and underscores. Later inputs on an occupied channel are disabled with a red warning. Server restarts preserve settings and input order. Team channels use ServerUtilities teams; renaming a team or changing membership does not migrate existing connections.
- Fixed missing provider coordinates when clicking products in crafting diagnostics for cable-mounted normal and dual ME Interfaces, including in PersonalSpace dimensions.
- Added bilingual GitHub forms for bugs, feature requests and usage questions, plus a Wireless Cable guide. The advanced laser edition remains design-only and has no in-game item.

## 0.4.4-alpha — GTNH 2.9.1 · 2026-11-30

### 中文

- 新增四档 AE2 合成协处理器，分别提供 **16,384、65,536、262,144 和 1,048,576 核**，可与原版混装。组装机用 1 个合成单元和 2 个对应等级的电路加工 5 秒，四档依次使用 UIV、UMV、UXV、MAX 电路。拆包机可回收材料。
- 优化器每批最多发配的套数跟随执行订单的合成 CPU，移除固定的 4096 套上限。限制批量发配卡新增「每批套数」设置，与单种物品和流体上限共同生效，取其中最小值。填 0 可关闭该项限制。
- 新增 **ME 库存转存器**。绑定无线 ME 网络后，潜行右键可将 GT 总线、仓室、超级箱、超级缸和 ME 箱子中的物品或流体转入网络。转存遵守访问权限、可用电量和剩余容量。
- 批量限制、元件退回数量、功率控制等数值框支持表达式，例如 `（2+3）*64` 和 `2^20`。聚合器的退回弹窗提高了亮度，退完该型号的最后一个元件时自动关闭。
- 高级结构终端翻主页时会保留展开的选项栏。传送门在玩家触及门面时即会泛起波纹，跨维度到达时也能看到抵达特效。
- 使用手册补充了 ME 接口 P2P 的样板放置位置、批量限制示例和新旧协处理器贴图对照。

### English

- Added four AE2 crafting coprocessors with **16,384, 65,536, 262,144 and 1,048,576 cores**. Mix them with native units in the same CPU. Each takes one Crafting Unit and two UIV, UMV, UXV or MAX circuits in an Assembler for five seconds. An Unpackager recovers the components.
- The optimizer now uses the executing CPU’s coprocessor count as its batch ceiling, including above 4,096 crafts. The Batch Dispatch Limit Card can also cap crafts per batch. The lowest enabled item, fluid or craft limit applies. Zero disables that limit.
- Added the **ME Inventory Transfer Tool**. Bind it to a wireless ME network and sneak-right-click a supported GT bus, hatch, Super Chest, Super Tank or ME Chest to move items and fluids. Transfers respect access permissions, available power and storage capacity.
- Numeric fields for batch limits, cell ejection, power settings and other controls accept expressions such as `(2+3)*64` and `2^20`. The vault’s ejection dialog is brighter and closes when the last unit of the selected type is returned.
- The Advanced Structure Terminal keeps its selection panel open when changing main pages. Portal surfaces now ripple on contact, and the arrival effect follows the player across dimensions.
- The guide now shows where to insert ME Interface P2P patterns, how batch limits interact, and how all eleven coprocessor tiers look.

## 0.4.3 — GTNH 2.9.1 · 2026-11-25

### 中文

- 新增 **种类限制卡**，可装入 ME 物品、流体和二合一存储总线。首种写入的材料占用名额，清空后可自动换料。二合一总线的物品和流体共用一个名额，各编号的 GT 编程电路均可通过。修复二合一总线连接 ME 接口时对子网库存的识别。
- ME 接口 P2P 新增 **批次轮询（顺序优先）**，每批都从首选出口尝试，遇忙顺延。原轮询更名为 **批次轮询（接续上次）**，各模式均有悬停说明。
- 普通和进阶二合一 ME 输入总线新增可选无序配方。在 `config/gtnh-hn-recipes.cfg` 中启用 `shapelessDualMEInputs` 并重启，即可用同档 ME 物品输入总线和流体输入仓合成。默认沿用 EV 组装机配方。
- 传送门投影主机新增工作台配方，中央放 ME 量子链接仓，四边放 ME 量子环，四角放任意 IV 级电路。用 GT 闪存左键复制设置、右键粘贴，目标保留自己的频率。应用或粘贴的门形若与已开启的门重叠，主机会保存新设置并关闭本门。
- 穿门时，入口与出口会从接触点泛起水纹。主机可设置传送静音和 0–100% 透明度。调整目的地画面与门面特效的绘制顺序，修复边缘和波纹重叠处的闪烁。

### English

- Added the **Type Limit Card** for item, fluid and dual ME storage buses. The first material written claims the destination until it empties. A dual bus shares one slot across items and fluids. All GT programmed circuits pass freely. Fixed subnet inventory detection when a dual bus connects to an ME interface.
- Added a preferred-output round-robin mode for ME Interface P2P. Each batch starts at the first output and skips busy outputs. The existing round-robin mode resumes where the previous batch left off. Hover over any mode for its routing rules.
- Both dual ME input bus tiers can now be crafted from a matching ME item input bus and fluid input hatch. Enable `shapelessDualMEInputs` in `config/gtnh-hn-recipes.cfg` and restart to switch from the default EV assembler recipes.
- Craft a Portal Projector with an ME Quantum Link Chamber in the center, four ME Quantum Rings on the edges and four IV-tier circuits in the corners. Left-click with a GT Data Stick to copy settings and right-click to paste. The target keeps its frequency. Applying or pasting an overlapping shape saves the new settings and closes the affected gate.
- Portal crossings send ripples across both gate surfaces. Each projector now has a mute option and 0–100% transparency. Updated scene and effect layering to fix flicker where the destination view met the rim or ripples.

## 0.4.2 — GTNH 2.9.1 · 2026-11-24

### 中文

- 二合一 ME 输入总线改用可堆叠的存储组件。普通版消耗 1 个 ME 存储输入总线、4 个 IV 电路、16 个 16k 物品组件和 16 个 16k 流体组件。进阶版消耗 1 个普通版、16 个 IV 电路、8 个 64k 物品组件和 8 个 64k 流体组件。两张配方均为 EV 组装机配方，分别耗时 60 秒和 120 秒。
- 将已配置的二合一输入总线单独放入背包或工作台合成栏，即可清空输入设置，保留名称、覆盖板、升级和手动槽物品。界面沿用 GT 的 ME 输入总线样式。
- 新增 ME 二合一存储总线，一个频道可同时存取物品和流体，共用过滤列表。二合一输出总线新增独立流体元件槽，两类缓冲可分别扩容，Waila 分别显示物品和流体储量。
- ME 接口 P2P 支持默认、批次均分、批次轮询。普通和二合一接口 P2P 均可在各输出端安装限制批量发配卡，独立设定限额。调整发配卡和 P2P 控件样式。
- 修复进阶发信器的库存总量重复计数，以及装配线从 NEI 导入重复材料时的自动改名和样板生成。
- 聚合器将写入锁与库存日志分开，解决 Windows 文件锁可能阻碍 ServerUtilities 在线备份的问题。调整谐振外壳外观和 NEI 分层预览，统一仓室的模组来源显示。
- 修复 BC 范围预览后重开界面丢失草稿，以及传送门投影主机界面打开冲突。

### English

- Both dual ME stocking input buses now use stackable storage components in an EV assembler. The basic bus takes one ME stocking input bus, four IV circuits and sixteen each of the 16k item and fluid components in 60 seconds. The advanced bus takes one basic bus, sixteen IV circuits and eight each of the 64k components in 120 seconds.
- Craft a configured dual input bus alone to reset its input settings. Its name, covers, upgrades and manual-slot items are retained. Both tiers use the GT stocking bus UI.
- The new Dual ME Storage Bus exposes item and fluid storage on one channel with a shared filter list. Dual ME Output Buses have separate item and fluid cell slots, and Waila shows both stored amounts.
- ME Interface P2P inputs support default routing, even splitting and round robin. Each standard or dual P2P output can use its own Batch Dispatch Limit Card and limits. Updated the card and P2P controls.
- Fixed double counting in Advanced Level Emitter totals and restored automatic renaming and pattern generation for repeated assembly-line inputs imported from NEI.
- The vault writer lock is now separate from inventory journals so ServerUtilities can read them during online backups on Windows. Updated casing textures, layered NEI previews and machine attribution.
- Fixed BuildCraft range drafts after preview and a GUI conflict on the Portal Projector.

## 0.4.1 — GTNH 2.9.1 · 2026-11-23

### 中文

- 新增 **ME 谐振外壳**，替代聚合器结构中的原生 LuV 机器外壳；与主机共用蓝白紫材质、成型连续表面和照明渲染。
- 工作台有序合成：四角 ME 驱动器、四边 LuV 机器方块、中心超导线圈，每次产出 1 个外壳。同步更新 NEI 结构预览、终端自动搭建及中英文提示。
- 已有聚合器需更换 23 个外壳；安装普通元件退回总线时为 22 个。保留主机及库存绑定，更换后重新检测成型。

### English

- Add **ME Resonance Casing** as the vault's dedicated structure material, replacing native LuV casings and sharing the controller's white/cyan/violet surface and formed-shell lighting.
- Shaped recipe: ME Drives in the four corners, LuV Machine Casings on the four edges, and a Superconducting Coil Block in the center; yields one casing. Update NEI previews, terminal construction and localized tooltips.
- Existing vaults need 23 replacement casings, or 22 with the optional cell-return bus. Keep the controller and inventory binding, then recheck the structure.

## 0.4.0 — GTNH 2.9.1 · 2026-11-23

### 中文

- 项目更名为 **GTNH: Handy & Nimble（GTNH-HN）**，仓库及新发行文件前缀改为 `gtnh-hn`；统一 Mod 列表、更新入口与中英说明。保留存档注册 ID、配置和数据路径。
- 更新器使用新仓库并兼容历史 JAR 文件名；旧版需手动换装一次，之后恢复游戏内更新。历史 Release 文件不改名。
- GitHub 首页终端图标改为游戏内原贴图的循环动画，保留原帧序、颜色和速度。
- 适配 GTNH 2.9.1，更新 GT、AE2、BuildCraft、ModularUI2 等依赖，并适配 AE 记忆卡复制接口的变更。
- ME 进阶发信器的六行条件可独立选择指定物品／流体、全部物品或全部流体；同网共享统计，库存变化时增量更新。
- 新增普通与进阶二合一 ME 输入总线，共享 16 个物品／流体标记槽。进阶自动拉取同时支持两类原料，保留编程电路、手动槽和配置复制。
- 新增二合一 ME 输出总线：共用 AE 节点，物品与流体独立缓存；仅能用于同一格同时允许输出仓与输出总线的位置。原生过滤、配置复制、保存与输出防丢接入双通道。
- 优化器网络中的原生 ME 输出总线／仓及二合一输出总线允许已开工配方的产出临时超过缓存容量，后续配方仍按原上限检查。
- 优化器界面新增“ME 输出临时超限”独立开关，默认开启、按网络保存；关闭后保留并正常输出已有超额缓存，下单计算、批量发配和重命名不受影响。
- 修复多个 ME 输出端的分配问题：先尝试仍有空间的正常输出端，剩余产物才进入优化器端的紧急缓存；防止首仓持续膨胀、后仓闲置导致配方不断开工。覆盖物品、流体、二合一、过滤端和普通输出端混用。
- 修复临时超额缓存下严格容量检查可能计算负接收量的问题，原生物品／流体输出与二合一输出一起覆盖，关闭保护后留下的超额缓存也能正确处理。
- 新增限制批量发配卡：发送接口可独立设置每种物品／流体的单批最大投料量，0 为无限制；仅下单网络有优化器且接口安装卡片时生效。重复原料合计，上限不足一套时暂停，配置随接口保存。
- 限制批量发配卡沿用 AE 原生升级机制及高级阻挡卡的可安装设备列表，加入 AE 创造栏；补充用途、设置方法、Shift 详细说明及本地化设备列表。
- 移除强制清空子网的额外保护，恢复 AE 原生严格／智能阻挡规则；安装新卡后，严格阻挡支持整批投料再等待清空，智能阻挡可连续发配。
- BC 范围设置保留未应用草稿，预览后自动关闭界面并显示世界线框，支持自由移动镜头；新增重置到当前实际范围。
- 传送门增加穿越音效、抵达光环和粒子；目的地画面按门的比例渲染，默认最长边 1024 像素，分辨率和实时帧率可配置。

### English

- Rename the project to **GTNH: Handy & Nimble (GTNH-HN)** and the repository/new JAR prefix to `gtnh-hn`. Refresh mod/menu labels and bilingual documentation while preserving registry IDs, configuration and data paths.
- Point updates at the new repository and accept historical JAR names. Old installed updaters require a one-time manual replacement; existing Release assets remain unchanged.
- Animate the README terminal icon from the actual in-game sprite, preserving its frame order, colours and timing.
- Target GTNH 2.9.1 with updated GT, AE2, BuildCraft and ModularUI2 dependencies; adapt integrated-pattern copying to the new AE Memory Card API.
- Six independent Advanced Level Emitter targets: specific item/fluid, all items or all fluids, with shared per-network incremental counts.
- Basic and Advanced Dual ME Stocking Input Buses share 16 item/fluid filter slots. Advanced auto-pull handles both channels; manual/circuit slots and configuration copying are retained.
- Add the Dual ME Output Bus: one AE node, independent native item/fluid caches, and position-level validation requiring both output roles. Retains native filtering, configuration copying, persistence and completion overflow.
- Native ME outputs and the Dual ME Output Bus on optimizer-enabled networks retain in-flight completions beyond their configured buffer capacity; new recipe checks retain normal limits.
- Add an independent, persistent per-network ME output overflow switch to the optimizer, default ON. OFF keeps and flushes existing excess without changing planning, batch dispatch or renaming.
- Fix multi-output routing: try normal destinations with space before emergency overflow. Prevent a full first ME output from monopolizing completions while empty peers keep new recipes eligible. Covers item/fluid, combined, filtered and ordinary outputs.
- Clamp negative acceptance amounts during strict checks of overfilled outputs, including native item/fluid hatches and excess remaining after protection is switched off.
- Add the Batch Dispatch Limit Card: independent per-item-type and per-fluid-type caps on a sending interface, with 0 meaning unlimited. Requires a card plus an optimizer on the ordering grid. Merge repeated inputs, pause if a single recipe exceeds its cap, and persist interface settings.
- Align the limit card with native AE upgrade registration and Advanced Blocking Card hosts; add it to the AE creative tab and document its purpose, controls and Shift details with localized device names.
- Remove the forced-empty subnet guard. Preserve native Strict/Smart Blocking: a card allows a complete batch before strict waiting, while Smart Blocking may send consecutive batches.
- BC range drafts persist without applying. Preview closes the menu for free camera movement; Reset restores the actual working area.
- Portal travel sounds, arrival pulse and particles; aspect-correct destination images default to a 1024-pixel longest edge, with configurable resolution and live frame rate.

## 0.3.8-alpha — GTNH 2.9.0 · 2026-11-20

### 中文

- **传送门投影主机**　自定义门形、尺寸和配色，两台同频主机可双向跨维度传送。可设置站名、门顶显示的目的站名和抵达朝向。
- **目的地画面**　默认关闭。开启后，玩家在入口中心 16 格范围内可以透过门看到出口前方最多 16 格内已加载的场景。视野内的多扇门可同时显示各自的目的地。实时模式随玩家视角位置变化，快照模式朝向出口正前方，每 200 个游戏 tick 更新。

### English

- **Portal Projector**　Customize the gate’s shape, size and colours. Pair two projectors on the same frequency for two-way travel between dimensions. Set station names, the destination label above the gate and the arrival direction.
- **Destination views**　Enable this option on each projector to see loaded scenery up to 16 blocks ahead of its exit while within 16 blocks of the entrance centre. All eligible gates in view display their own destinations. Live views follow the player’s eye position. Snapshots face forward from the exit and refresh every 200 game ticks.

## 0.3.7-alpha — GTNH 2.9.0 · 2026-11-19

### 中文

- **更新入口**　修复 GTNH 自定义主菜单清理更新按钮的问题。右上角现在始终保留「现代化升级 · 检查更新」，关闭启动检查后也可手动检查。
- **BuildCraft 范围设置**　填充机和建筑师工作台都可以从正前方第一格设置工作范围。宽、高可填负数，深度为正数。先预览边框，再应用。机器忙时会在当前作业完成后切换到最近一次确认的范围。
- **搬迁与复制**　挖下机器会将已确认的范围保存在掉落物上。重新放置后按新朝向计算。使用物质操纵者复制、水平旋转或阵列粘贴时，蓝色线框显示每台目标机器的工作范围。

### English

- **Update button**　Fixed the missing button on GTNH’s custom main menu. **Check mod updates** stays in the upper right and remains available when startup checks are off.
- **BuildCraft work ranges**　Set the Filler or Architect Table’s range from the first block in front of the machine. Width and height accept negative values. Depth must be positive. Preview the outline before applying. Busy machines finish their current job before switching to the last confirmed range.
- **Moving and copying machines**　Mining a machine saves the confirmed dimensions on its dropped item. Placing it again anchors the range to its new front. When copying with the Matter Manipulator, blue outlines show each destination machine’s work range, including horizontal rotations and arrays.

## 0.3.6-alpha — GTNH 2.9.0 · 2026-11-17

- 下单检查明确标注多配方、回环、多输出和其他计算错误；保留主产物点击定位，多配方仍只报告、不打断下单。 / Explicit diagnostic types with clickable products; alternative recipes remain non-blocking.
- 修复成型聚合器的原生外壳在 Angelica 下重复叠加光照，统一外壳、主机与仓室的底纹亮度，保留正常环境明暗。 / Prevent double lighting of formed native casings under Angelica, matching controller and hatch skin shading while retaining world lighting.

## 0.3.5-alpha — GTNH 2.9.0 · 2026-11-11

- 修复终端材料列表末页重复上一页条目；滚轮与方向键按固定分页定位，并校正通道中文名称。 / Fixed overlapping terminal material pages and aligned wheel/keyboard navigation; corrected Chinese channel labels.

- 高级终端新增四页原生通道设置，材料图标列表、通道名悬停提示、尺寸输入和辅助开关；修复附加通道在搭建计划中被清除，并接入原生投影错误标记。 / Four additional native-channel pages with item selectors, channel-name tooltips, dimensions and toggles; preserve subchannels in build plans and enable native hint-error highlighting.

- 聚合器物品图标与世界外观统一为白蓝紫材质；修正主机、ME 接口在渲染缓存中的成型外观。 / White/blue/violet vault item and formed surfaces, including controller and ME ports in cached chunk rendering.
- 高级终端增加本地深色模式，降低浅色亮度，修正材料图标照明；背包键（默认 E）关闭界面。 / Persistent dark mode, subdued light palette, corrected material-icon lighting and inventory-key close.
- 玻璃按功能性电压等级分组，同级变体使用二级菜单和按等级 Auto。 / Tiered glass groups with variant submenus and per-tier Auto.
- 取消保留仓室后按原版拆卸规则移除仓室，主机保留；不额外保存流体或打包库存，原生物品掉落走背包／AE 回收。 / Optional hatch removal follows native drops, retaining the controller without extra inventory/fluid packaging.
- AE 网络工具同时统计聚合器的物品与流体存储、已用类型及共享空闲容量。 / Native AE network-tool statistics include both vault storage channels.
- 优化器多配方报告简化为主产物与配方数；循环报告显示主产物链，彩色下划线链接定位样板方块并短暂高亮，跨维度显示名称和坐标。 / Compact clickable recipe/cycle reports with provider coordinates and temporary same-dimension highlights.

## 0.3.4-alpha — GTNH 2.9.0 · 2026-11-09

- 拆除新增“保留仓室”选项；关闭后回收空的基础 GT 仓室。AE 模式拆除只回收到网络，满仓／无连接时保留方块，实际存入被拒绝的余料保存在终端中供重试。 / Optional hatch retention and AE-only demolition recovery, including capacity checks and a persistent pending-return journal.
- 终端物品图标和完整提示改用 NEI 渲染与提示接口；新增建造／替换／拆除模式单选，支持仅替换线圈、材料返还、背包容量和拆除权限检查。 / Native NEI item rendering and full tooltips; exclusive Build/Swap/Remove modes with coil-only replacement, material recovery, inventory capacity and protection checks.
- 终端设置改为蓝白淡紫圆角界面：布尔勾选框、可展开的线圈／玻璃图标单选列表、悬停名称与翻页；玻璃选择接入 GTNH 原生通道。 / Rounded terminal UI with checkboxes, expandable coil/glass item selectors, hover names and paging; glass selections use native GTNH channels.
- 高级终端按 GTMThings-gto `1.5.4-GTO-Port` 公开实现重写：原版高级终端贴图、基础设置、右键投影与 Shift 右键同 tick 搭建；缺料位置继续跳过，支持无仓室模式与仅线圈替换。
- Reworked the advanced terminal against the public GTMThings-gto `1.5.4-GTO-Port` implementation: original advanced sprite, basic settings, right-click projection and same-tick sneak building; skip unavailable positions, suppress optional hatches and replace heating coils only.

- 修复集成样板右键后立即关闭：等待原版处理手持物品副本后再打开 4×9 容器，保留手持槽保护与即时保存。
- Fixed Integrated Pattern closing immediately after right-click: open after vanilla replaces the held stack, retaining held-slot protection and immediate saving.
- 聚合器原生 LuV 外壳改用 GT 的表面覆盖接口，与主机、仓室共用整面连续底纹；同步成型、拆除和区块卸载状态，保留功能图案。
- Route formed LuV casings through GT’s native surface overlay API with the same continuous skin as the controller and ports; refresh on formation, dismantling and chunk unload while retaining functional markings.

## 0.3.3-alpha — GTNH 2.9.0 · 2026-11-04

包含此前未独立发布的 0.3.1／0.3.2 开发改动。Includes the previously unpublished 0.3.1/0.3.2 development changes.

- 新增 4×9 集成样板：真实保存 36 张已编码样板，普通／二合一接口（方块与薄片）按原生配方展开；接口终端整包存取及内部输入／输出搜索，记忆卡按空容器和空白样板计费。合成为 4 空白样板、4 二合一接口、1 任意 IV 电路；普通样板风格图标增加集成标识。
- Added a 4×9 Integrated Pattern holding 36 real encoded patterns. Native recipe expansion for normal/dual interface blocks and parts, whole-holder terminal operations and child input/output search, and cost-aware Memory Card copying. Recipe: four blanks, four Dual Interfaces and one IV circuit.

- 新增 ME 打包胶带：沿用 GTO 使用的 ExtendedAE 原版胶带／包装物贴图、64 次耐久和 GTO 配方，支持单独打包薄片接口及完整接口、二合一接口、ME 驱动器；保留原生库存与配置，检查 AE／领地权限，失败不消费包装物。
- Added ExtendedAE-style ME Packing Tape with unchanged upstream assets, 64 uses and the GTO recipe. Supports individual interface parts, normal/dual interface blocks and ME drives, retaining native contents/settings and honoring placement/security checks.

- 装配线导入新增可选的改名样板自动生成：立即生成 1→1 加工样板放入背包，从终端、背包或 AE 网络消耗空白样板；检查当前网络和背包中的精确重复样板，缺料或空间不足时保留原配方，部分网络提取退回终端槽。
- Added opt-in generation of 1:1 renaming patterns on assembly-line import, with blank-pattern costs, exact deduplication, inventory-space checks and lossless handling of partial ME extraction.

- ME 下单优化元件新增默认关闭的“装配线自动重命名”：NEI 导入时保留首份原料，重复输入依次使用“重命名1、2…”；与成型机名称模具产物一致，保留数量和原有 NBT，并按终端所在网络启用。
- Added opt-in assembly-line input renaming on NEI import, controlled by the terminal's own optimizer grid. Duplicate items receive fixed Forming Press-compatible names while preserving counts and original NBT.

- 终端物品直接使用 GTO 原版贴图，保留两帧、每帧 6 tick 的动画；Mod 图标与 README 使用原图第一帧。
- 移除废弃 `aestoragevault:casing` 的方块和物品注册、名称及创建分支；不再出现在创造物品栏与 NEI。旧实例不再保留，原生 LuV 外壳、主机和仓库库存不受影响。
- Restored the original GTO terminal sprite with its two-frame, six-tick-per-frame animation. Mod logos and README use the unchanged first frame.
- Removed the retired `aestoragevault:casing` block/item registration and names. Old instances are not retained; native LuV casings, controllers and vault inventory are unaffected.

- 聚合器成型外壳改为整面连续的蓝白紫平滑材质；主机、ME 端口、原生输入／输出总线共用同一底纹与绘制方式，保留功能标识。相邻区域共享纹理坐标与 mipmap，四边使用一致底色。
- Added a continuous smooth blue/white/violet formed vault skin. Casings, controller, ME ports and native buses share the same surface renderer while retaining functional overlays; shared UV boundaries/mipmaps and matching edge colors prevent texture seams.

- 新增客户端异步更新器，兼容 GTNH Custom Main Menu；提供中英双语更新界面、说明滚动、下载进度、取消与跳过选项。
- 连接较新服务器失败后查询其 Forge 状态，按服务器的确切版本查找兼容发行包；可选择自动下载，保留严格版本校验。
- 新增 SHA-256、JAR 元数据和重复安装检查。独立助手等待游戏完全退出后备份旧包并原子替换；安装保持原文件名，原启动器负责重启。
- CI 生成带 GTNH 版本的安装包；包内更新描述与实际 Mod 版本一起生成、校验。

- Added asynchronous client updates integrated with GTNH Custom Main Menu, with bilingual notes, progress, cancellation and skip controls.
- Resolve the exact newer server release from public Forge status after connection rejection; optional automatic download preserves strict compatibility checks.
- Verify SHA-256, embedded compatibility metadata and duplicate installs. An independent helper waits for process exit, backs up and atomically replaces the installed JAR; restart through the original launcher.
- Generate version-bound updater metadata and correctly named installation assets in CI.

### 同时发布的结构与存储改进 / Structure and storage improvements

- 终端快捷操作改为：右键主机投影、Shift＋右键主机立即搭建、Shift＋右键空气打开配置。正常搭建取消每 6 tick／25 方块的等待，在一个服务端 tick 内完成原生搭建轮次；缺料、障碍和安全上限仍会停止。
- 对照 GTO 界面重排配置卡，采用原版 Ore UI 与工具栏图标，加入开关控件、缩略图和工具提示，保留部件与位置选择。
- 聚合器注册 StructureLib 结构，接入原生 NEI 多方块预览及结构终端搭建，提供三种布局示例；保留已安装组件与主机方向。
- 聚合器主机与 ME 端口改用 GT 原生像素材质，成型后采用上文统一平滑外观；修复客户端成型外观依赖服务端仓室数据的问题，成型状态变化立即同步。
- 沿用 0.3.0 的 AVS6 库存格式、注册 ID 和容量记录，无需重新建立 0.3.0 聚合器。

- Right-click controller to project; sneak-right-click controller for immediate construction; sneak-right-click air for settings. Native build rounds drain within one server tick instead of waiting six ticks per 25-block batch, stopping on shortages, obstructions or safety limits.
- Reworked GTO-style configuration cards with original Ore UI/tool icons, switches, minimap and tooltips, retaining part/position choices.
- Registered the vault with StructureLib for native NEI multiblock previews and terminal construction, with three example layouts and preserved existing components/controller orientation.
- Reused native GT pixel-art controller/port icons, with the unified smooth formed skin described above. Formed rendering now uses synchronized client state instead of server-only hatch inspection; state transitions sync immediately.
- Retains 0.3.0 AVS6 inventories, registration IDs and capacity ledgers.

## 0.3.0-alpha · GTNH 2.9.0

### 中文

- **元件退回**：聚合器可额外安装一个普通 GT 物品输出总线。在元件明细中点击类型，输入数量或点击“全部”，将容量来源退回为空元件。空闲容量或总线空间不足时部分退回，保留仓库库存；更新数量、容量及占比。加入持久化退回凭据与重启恢复。
- **元件贡献明细**：新增原生分页界面，显示元件图标、剩余吸收数量、累计贡献字节和占总容量比例，支持小窗口布局。
- **容量来源规则**：数字奇点物品／流体元件仅接收空库存，贡献 `(原容量 + 1) / 32768`；人造宇宙物品／流体元件仅接收空库存，贡献完整原容量。支持空的 Avaritia Addons 无尽箱子，单个贡献 2,147,483,646 字节。普通非空元件仍迁移物品、流体及升级卡。
- **超 long 库存**：实际物品／流体数量、容量和占用采用 BigInteger；AE 可见数量饱和到 long 上限，超出部分继续保留。手持物品潜行右键主机，可查询精确库存；流体容器同时查询内部流体。
- **读取优化与缓存配置**：复用类型索引、原生库存视图与解码原型，减少重复遍历、解码和临时复制。新增 `config/gtnh-modernization.cfg`，可调整 LRU 条数、局部／全局缓存权重预算与单条准入上限。
- 更新中英使用说明及开发验证文档。结构终端、AE 下单优化、原料“＋”标记及锻炉／聚变功率控制继续包含在同一安装包中。

**升级说明**：客户端与服务器安装相同版本，移除旧整合包及重复的独立模块 JAR。聚合器使用新的 AVS6 外部库存格式，可读取此前本地开发版 AVS5，**不能直接读取 0.2.x 的 AVS2／AVS3／AVS4**。已有旧版聚合器需先在旧版导出库存，再升级、新建仓库并重新投入容量来源。请停服备份完整世界；不要单独回滚外部库存或主机 NBT。

**使用退回功能**：在 3×3×3 结构中用一个普通 GT 物品输出总线替换外壳，保留原输入总线及一个 ME 链接仓／ME 主动输出总线；此时使用 22 个 LuV 外壳。普通输出总线也必须独占。退回空元件，不恢复原库存、升级卡或过滤配置；相关物品仍在仓库中。

[使用指南](docs/features/STORAGE.md) · [缓存配置](docs/features/CACHE_CONFIGURATION.md) · [测试与开发记录](docs/development/VALIDATION.md)

### English

- **Return capacity sources** through one optional ordinary GT item output bus. Click a row in Cell details, enter a quantity or use All. Returns are limited by free capacity and physical output room, report partial deliveries, preserve stored stock and update contribution totals. Durable debit/delivery receipts support restart recovery.
- **Paged contribution UI** with native item icons, remaining absorbed counts, credited bytes and capacity shares, including compact layout support.
- **Capacity rules**: empty-only item/fluid Singularity cells credit `(nominal bytes + 1) / 32768`; empty-only Universe cells credit full nominal bytes. Empty Avaritia Addons Infinity Chests contribute 2,147,483,646 bytes each. Ordinary filled cells still migrate stock and upgrade cards.
- **BigInteger stock** for exact item/fluid quantities, capacity and usage. Native AE quantities saturate at signed-long maximum without discarding the reserve. Sneak-right-click while holding an item/container to query exact item/fluid stock.
- **Read-path optimization and configurable caches**: reused type indexes, native inventory views and decoded prototypes reduce repeated enumeration, decoding and copying. Configure LRU entries, local/global cache weights and per-entry admission in `config/gtnh-modernization.cfg`.
- Updated bilingual player guides and developer evidence. The Structure Terminal, AE planner/dispatch changes, craftable-input badges and forge/fusion controls remain bundled.

**Upgrade**: install the same JAR on clients and server; remove previous combined/duplicate standalone modules. AVS6 reads local-development AVS5 files but **does not migrate AVS2/AVS3/AVS4 from 0.2.x**. Export old stock before upgrading, then create a new vault and supply capacity sources. Back up the complete stopped world; never restore external inventory files or controller NBT independently.

**Returning cells**: replace one casing with one ordinary GT item output bus, leaving 22 LuV casings. Keep the input bus and exactly one Storage Link Hatch / ME Export Bus. The physical output bus must be exclusive. Returned sources are empty; original stock and upgrade cards stay in the vault, and source filter/configuration NBT is not reconstructed.

[Player guide](docs/features/STORAGE.md#english) · [Cache configuration](docs/features/CACHE_CONFIGURATION.md#english) · [Validation](docs/development/VALIDATION.md)

## 0.2.6-alpha · GTNH 2.9.0

适配 GTNH 2.9.0 正式版，更新依赖并验证后台存档升级。 / Updated compatibility and dependencies for GTNH 2.9.0 stable, with dedicated-server saved-world upgrade checks.

[历史发布 / Previous release](https://github.com/arturia-Xayah/gtnh-hn/releases/tag/v0.2.6-alpha-GTNH-2.9.0)
