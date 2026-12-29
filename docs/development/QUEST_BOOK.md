# HN 任务页维护

适用于 GTNH 2.9.3 自带的 BetterQuesting 3.8.96-GTNH。玩家入口见[安装指南](../wiki/zh/installation.md#任务书)。

## 加载与存档

`BetterQuestingChapterMixin` 只在 BetterQuesting 存在时注册。新世界、世界自带的定义和管理员重载默认库都会进入 `QuestCommandDefaults.applyDatabase`。在 BQ 创建待用数据库、恢复已加载的进度和向客户端同步之前，HN 把自己的定义和布局追加到传入的 NBT。原版任务、设置以及其他章节的相对顺序保持原样。HN 没有自己的玩家进度文件。

HN 不编辑整合包的 `DefaultQuests.json.gz`，也不调用重置或导入命令。世界保存时 BetterQuesting 可以将新增章节写入世界自己的 `QuestDatabase.json`。卸载 HN 后不能保证已有世界中的章节随之移除。恢复安装前的完整状态需要备份。管理员手动重载默认库仍会执行 BQ 自身的替换行为，不能把它当作日常安装步骤。

## 编辑内容

- [任务文本、物品和布局](../../src/main/resources/assets/gtnh-hn/quests/chapter.json) 使用第五稿。五个同页原版节点和十个跨页引用仅保存原任务 UUID。R15 是完整 UUID，不能只读低 64 位。
- [HandyChapter](../../src/main/java/dev/structureterminal/quest/HandyChapter.java) 按固定前缀和永久 key 生成 UUID。改文案、移位置时不要重命名 key，不要把删除的 key 分给新任务。已有章节沿用原任务、检测序号和领奖记录。只更新原样保留的 alpha.3 标题和正文，分别比对 previousTitle 和正文 UTF-8 的 UUID.nameUUIDFromBytes 与 previousDescriptionId。管理员改了标题，仍可升级正文，反过来也一样。缺失的节点不补建。以后有新版文案时，保留此前所有公开版的识别信息。
- 排序以 AE 章节 UUID 的低位 35、高位 0 为锚点，不依赖翻译。BQ 按 order 构造有序映射，序号冲突会隐藏章节，所以插入后要连续编号。缺少 AE 章节时首次安装追加在末尾，已有 HN 保留位置。
- 不存在章节但有任务 ID 冲突、缺少原版前置或找不到物品时，跳过整章并记录日志。所有新增项都在追加前构建。二合一总线使用本服配置的 GT 机器编号。
- 地图数字以图标中心为准。背景同时包含标签，调整坐标时要同步更新 [chapter.png](../../src/main/resources/assets/gtnh-hn/textures/quests/chapter.png)。同页用普通可见箭头。制作任务只检测持有，奖励遵循 BQ 队伍单次领取规则。阅读页只需勾选。
- 升级 BetterQuesting 时，重新确认加载方法、新旧世界任务库、内存重载和同步。用带自建章节、已完成待领取、已领取以及只完成部分检测的存档做对照，再重启并比较 UUID、进度与领奖次数。构建单测入口为 `HandyChapterTest`。

## 图示与可读性

任务正文使用 BQ 主题的默认文字色。图内用浅底深字，同时用文字和形状区分各路原料。说明图使用 HN 素材和简化的方块符号。编辑 [diagrams.js](../../tools/quest-art/diagrams.js) 后，在有 Node、playwright-core、苹方和 Chromium 的开发机上，设置环境变量 `CHROME` 指向浏览器可执行文件，再从仓库根目录运行 `node tools/quest-art/render.cjs`。随模组分发的是 PNG，游戏不依赖上述工具。

逐页核对中文溢出、图标、方向与图例。检查深浅主题和有奖励的短文本栏，允许通过 BQ 滚动查看余文。配图命名应与任务正文里的图片路径一致，保留旧任务书中使用的资源路径。
