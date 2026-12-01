# 接收端数量限制卡 / Receiving Quantity Limit Card

本地开发验证：2026-12-01，GTNH 2.9.1。验证时的本地版本字符串为 0.4.4-gamma，改动已纳入 0.4.4-rc.1 源码。本页说明实现边界和后台测试，玩家操作见[使用指南](../wiki/zh/ae-ordering.md#接收子网数量限制卡)。

## 行为

- 接收接口同时安装高级阻挡卡和数量限制卡；无需优化器。普通、二合一接口均接入原版 DualityInterface，支持方块、片状形式。P2P 隧道本体不作为本卡接收接口。
- 物品、流体默认启用，阈值默认及最小为 1，最大 Long.MAX_VALUE，流体单位 mB。各自选择求和或每类比较，启用项固定 AND；都关闭时返回原版判定。
- 每类模式要求所有单类数量严格小于阈值。同身份库存先合计；物品忽略名单和模式沿用高级阻挡卡。
- 只替换原版空库存判定。90 < 100 时允许整批 64 入网，变为 154；下一次需要判空时才阻挡。原版智能阻挡同配方旁路保留，不额外强制检查阈值。
- 不增加存储容量，不保证配方隔离，不影响普通存储写入。接收接口供货配置应留空；设置供货时统计原版接口暴露的库存，而非强行获取整个子网。
- 配置随接口保存。服务端校验数值、开关位、权限、距离、维度、当前菜单及卡片存在；拔卡保留配置但停用。

## 统计与性能边界

按目标 NetworkMonitor 共享索引，分别维护含忽略物品和不含忽略物品的总量及数量分布。总和用 BigInteger，避免多类 Long 数量相加溢出。重复通知只标记身份变化，重新获取绝对值，不将通知直接累加。

首次读取、拓扑刷新及 9 种以上待更新身份会重建一次快照；1–8 种变化只请求对应身份。没有固定逐 tick 全库扫描。同 tick 后续发配会核对先前写入；模拟写入不失效缓存。读取递归或读取期间收到变化时保守阻挡并等待重新核对。

这里的“定向请求”**不等于 O(1)**。GTNH 2.9.1 的 NetworkInventoryHandler 在存在外部网络时，会调用带过滤条件的 getAvailableItems；NetworkMonitor 也没有独立的常量时间单类查询。因此大型跨子网查询仍可能枚举大量种类。合并多类刷新避免为每种变更重复遍历，但不能消除大型快照的成本。未知第三方监视器采用即时读取，不假定其通知完整。

卡片 tooltip 底部用红字提示仅建议小型投料子网。很多接收端指向同网且库存不变时共享统计；库存不断变化、不同目标网很多、重连频繁时仍会累积服务端开销。

## 测试方法

- 200 项项目单元测试，包括新增的总和／每类、忽略规则、严格边界、移除、重复绝对通知、Long 总和溢出及 10,000 次随机更新与逐项计算对照。
- 本地 GTNH 2.9.1 后台服，Java 25，限制 2 核并使用后台优先级；未启动图形客户端。
- 两套真实 AE2FC 发料／接收接口与高级阻挡卡，分别经过 1、4 层真实二合一存储总线和接口。底层使用确定性的测试存储提供者，不是模拟整座生产工厂。
- 实际编码两种加工样板，验证严格／智能阻挡、90+64 越限、智能同配方续料与换配方、总和／每类、物品／流体开关及 AND、忽略电路、同 tick 写入和提取、两个接收入口、清空恢复、模拟写入、NBT、服务端设置请求校验。
- 性能种类数为 64、4,096、20,000 种物品（不同 NBT），另有 64 种流体身份；各条件取 20 个样本。稳定查询每样本循环 256 次；单种写入加检查每样本 32 次；多类变更每样本 128 次底层写入再检查一次。
- 明确断言少量变更不请求完整快照、多类突发仅重建一次快照。原版内部仍可能枚举，不能用这些调用计数推断实际扫描量。

## 测量结果

下表为本机本轮中位数；写入＋检查包含 AE 原版写入耗时。稳定读取列为每次平均耗时的样本中位数。

| 物品种类 | 子网层数 | 库存不变检查 µs | 单种写入＋检查 ms | 128 次底层变更＋一次检查 ms | 首次统计 ms |
|---:|---:|---:|---:|---:|---:|
| 64 | 1 | 0.428 | 0.058 | 1.083 | 5.003 |
| 64 | 4 | 0.416 | 0.115 | 1.392 | 1.040 |
| 4,096 | 1 | 0.381 | 1.084 | 14.856 | 24.863 |
| 4,096 | 4 | 0.410 | 0.996 | 17.112 | 17.934 |
| 20,000 | 1 | 0.379 | 5.768 | 220.940 | 253.415 |
| 20,000 | 4 | 0.354 | 6.237 | 216.292 | 225.350 |

20,000 种条件下，单种写入＋检查 P95 为约 12.6–12.9 ms；128 次变更＋检查 P95 为约 277–316 ms。中位数不能用于承诺最坏 tick 时间。

上一轮未合并刷新时，20,000 种条件的 128 次变更＋检查中位数约 809–815 ms，本轮约 216–221 ms；4,096 种由约 110–129 ms 降至约 15–17 ms。两次独立启动受预热和后台调度影响；可以确认避免重复遍历的收益，不能将比值视作所有服务器的固定加速倍率。

结果：200 项单元测试通过，后台 4 组检查通过；大型频繁变化子网仍不推荐。原始后台结果见 [JSON](results/quantity-limit-card-2026-12-01.json)。

## 验证限制

这是固定拓扑、受控数据的服务端回归和计时，不代表所有第三方库存或实际服务器 MSPT；后台调度、GC 和启动预热会影响尾延迟。未启动游戏客户端，GUI 仅完成编译及服务端设置流程验证，尚未做游戏内视觉验收。

## English

The card replaces native emptiness checks only. Enabled item/fluid tests use AND, independent total/per-type modes, minimum/default 1, and strict less-than thresholds. A permitted batch may overshoot the threshold; native same-pattern smart blocking can bypass the check. Statistics are shared per target monitor and reconcile absolute quantities rather than notification deltas. Larger change bursts share one snapshot. Native cross-network point lookups may still enumerate inventories, so this is recommended for small input subnets; a red tooltip warning documents that limit. Tests use a two-core GTNH 2.9.1 headless server with real AE transport and deterministic test storage, not a client visual or whole-world MSPT benchmark.
