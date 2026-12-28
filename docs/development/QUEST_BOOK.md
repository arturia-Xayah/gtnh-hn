# HN 任务页维护

适用于 GTNH 2.9.3 自带的 BetterQuesting 3.8.96-GTNH。玩家入口见[安装指南](../wiki/zh/installation.md#任务书)。

## 加载与存档

`BetterQuestingChapterMixin` 只在 BetterQuesting 存在时注册。新世界、世界自带的定义和管理员重载默认库都会进入 `QuestCommandDefaults.applyDatabase`。在 BQ 创建待用数据库、恢复已加载的进度和向客户端同步之前，HN 把自己的定义和布局追加到传入的 NBT。原版定义、章节顺序与设置保持原样。HN 没有自己的玩家进度文件。

HN 不编辑整合包的 `DefaultQuests.json.gz`，也不调用重置或导入命令。世界保存时 BetterQuesting 可以将新增章节写入世界自己的 `QuestDatabase.json`。卸载 HN 后不能保证已有世界中的章节随之移除。恢复安装前的完整状态需要备份。管理员手动重载默认库仍会执行 BQ 自身的替换行为，不能把它当作日常安装步骤。

## 编辑内容

- [任务文本、物品和布局](../../src/main/resources/assets/gtnh-hn/quests/chapter.json) 使用第四稿。五个同页原版节点和十个跨页引用仅保存原任务 UUID。R15 是完整 UUID，不能只读低 64 位。
- [HandyChapter](../../src/main/java/dev/structureterminal/quest/HandyChapter.java) 按固定前缀和永久 key 生成 UUID。改文案、移位置时不要重命名 key，不要把删除的 key 分给新任务。已经保存整章的世界保留其版本及管理员编辑。若未来要更新旧版 HN 章节，需另做定向升级，保留任务、内部检测序号和领奖记录。
- 已有章节 ID 直接跳过。不存在章节但有任务 ID 冲突、缺少原版前置或找不到物品时，跳过整章并记录日志。所有新增项都在追加前构建。二合一总线使用本服配置的 GT 机器编号。
- 地图数字以图标中心为准。背景同时包含标签，调整坐标时要同步更新 [chapter.png](../../src/main/resources/assets/gtnh-hn/textures/quests/chapter.png)。同页用普通可见箭头。制作任务只检测持有，奖励遵循 BQ 队伍单次领取规则。阅读页只需勾选。
- 升级 BetterQuesting 时，重新确认加载方法、新旧世界任务库、内存重载和同步。用带自建章节、已完成待领取、已领取以及只完成部分检测的存档做对照，再重启并比较 UUID、进度与领奖次数。构建单测入口为 `HandyChapterTest`。
