# GTNH-HN 命名空间迁移

## 范围

本次将四个旧 FML 入口合并为一个 `gtnh-hn`，显示名 `GTNH-HN`。18 种注册物品（含 9 种方块物品）和 8 种 TileEntity 迁移；GT 自己注册的机器元数据保持原编号。原有资源目录与持久化字段不机械改名。

- `NamespaceIds` 是精确映射表，不改写任意 NBT 文本。
- `NamespaceMigration.missing` 使用 `event.getAll()`，覆盖旧域的 item/block missing mapping。缺少新目标时失败，不静默清空。
- TileEntity 使用 `registerTileEntityWithAlternatives`，旧 ID 可加载，新保存使用新 ID。
- 不在世界映射前注册物品别名：否则 Forge 可能把旧别名当成新的规范注册名。由 MissingMappings 保留旧数字 ID 并保存别名。
- 已在旧版移除的 `aestoragevault:casing` 继续沿用忽略规则，不复活或替换成其他外壳。

## 外部库存

`ResourceCodec` 的注册名参与资源身份计算。因此新增 `NamespaceIds.storage/current` 双向映射：编码保持原存储身份，解码映射新物品。已有快照、WAL、UUID 和 BigInteger 数量无需重写；新旧身份不会各占一条库存。非 HN 物品不受影响。

这不是跨世界物品数字 ID 转换器，也不升级旧版不支持的库存格式。请整体备份世界和外部库存，不单独替换主机 NBT。

## 复现

1. 保留真正发布的旧 RC1 玩家 JAR。
2. 使用 `-PnamespaceMigrationTests=true` 构建，提取 JAR 中 `dev/namespace/packtest/*.class` 到独立 `namespace-checks.jar`。该检查类可分别运行在旧版和新版上。
3. 不带测试属性重新构建玩家 JAR；`verifyDistribution` 应拒绝玩家包中的测试类。
4. 执行：

```sh
python3 tools/run_namespace_upgrade.py \
  --pack /path/to/GTNH-2.9.1-server \
  --java /path/to/java25/bin/java \
  --old-jar /path/to/published-rc1.jar \
  --new-jar /path/to/new-player.jar \
  --checks /path/to/namespace-checks.jar \
  --run-dir /path/to/new-disposable-directory
```

运行器串行启动三个后台进程：旧版生成并保存、新版升级读取、新版再次重启。限制两个处理器并使用后台低优先级，不启动客户端、不修改原服务器。结果写入 `summary.json` 和各阶段 JSON；失败不会继续。

覆盖：箱子内全部注册物品及其自定义 NBT、已放置方块和 TileEntity、无线频道/端点身份、传送门/负载/优化器设置、真实 AE 元件库存、集成样板内配方、线缆上二合一存储总线、GT 锻炉功率设置、旧配置文件与新 GUI 路由。聚合器保存 19 种库存，含超过 long 的物品/流体数量及容量，检查升级后查找、取出、重新存入和第二次重启。

## 升级边界

客户端和服务端需要一起更新。升级后保存的世界不承诺可直接交给旧版读取；回退请恢复完整升级前备份。手写注册 ID 的脚本/指令应改用 `gtnh-hn`；兼容目标是旧世界，不保证在新世界初始化前就存在旧脚本别名。后台检查不验证客户端界面渲染。

## 本次结果（2026-12-01）

[原始汇总](../../verification/namespace-migration/summary.json)：GTNH 2.9.1、Java 25，三个后台进程均正常退出。真实已发布 RC1 建档、统一命名空间升级、最终构建再次重启全部通过。18 种物品、8 种 TileEntity、19 种外部库存、AE 元件、嵌套样板、线缆部件、功率配置及 GUI 路由均通过。容量样本为 2^100，物品和流体数量分别包含 2^70 与 2^72。

213 项单元测试通过，完整构建与发行检查通过；全部原有后台夹具也已适配统一 ID 并编译通过，但本次未重跑所有功能套件。升级与最终构建仅 ClientProxy 调试行号不同，指令字节码一致；每阶段 JAR 哈希见汇总。未启动客户端，因此不声明已验证实际 UI 外观。
