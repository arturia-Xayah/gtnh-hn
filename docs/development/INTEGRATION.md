# 整合与兼容迁移 / Integration and compatibility

## 当前模块

游戏显示名称为 **GTNH-HN**（Handy & Nimble），一个 JAR 注册一个 FML 模块 `gtnh-hn`。终端、AE 优化、功率控制与聚合器继续保留各自的代码包，由主模块统一调用生命周期和 GUI 分发。旧独立 JAR 必须移除，客户端和服务端应使用同一版本。

旧 `structureterminal`、`aeorderoptimizer`、`aestoragevault` 注册项通过 Forge MissingMappings 迁移；旧 TileEntity ID 保留加载别名。功率控制没有独立物品注册，继续读取 GT 主机中的原 NBT。GT 注册的三种二合一仓室仍使用 `gregtech:gt.blockmachines` 和原有元数据编号。

## 保留的数据与资源

- 配置文件名、NBT 字段、世界数据名和 `<world>/data/aestoragevault/` 路径不变。
- 聚合器 UUID、BigInteger 数量、容量、元件贡献统计和事务格式不变。库存键使用稳定的旧身份表示，解码时解析到新注册物品；不全库改写。
- 贴图、语言键、Mixin 配置和 Java 包名保留原路径，不影响现有资源包。
- GUI 由主模块统一路由；优化器为 50，聚合器为 60–62，其他原有界面编号不变。
- AE、功率控制、聚合器和终端的加载插件与事件处理都保留，只取消多余的 FML 模块入口。

迁移实现和后台验证方法见 [NAMESPACE_MIGRATION.md](NAMESPACE_MIGRATION.md)。历史库存格式兼容边界见 [STORAGE_FORMAT.md](STORAGE_FORMAT.md)；本次命名空间迁移不会额外升级旧库存格式。

## English

One FML mod, `gtnh-hn`, owns the HN registrations and lifecycle. Forge remaps legacy item/block IDs; tile entities accept old IDs and save the current IDs. Persistent keys, configuration files, resource paths and external vault identity remain stable. Both sides require the same build. Remove the previous bundled or standalone JARs. Restore a complete pre-upgrade backup if downgrading after a new save.

## 历史整合记录

以下说明对应当时版本，注册命名空间以本页当前模块说明为准。

## 0.2.3 存储端口

原 access 注册 ID 不变，增加 IPriorityHost 原生优先级界面与持久化；新增 output 方块和 TileOutput。输出不挂载私有库存，通过 AE 原生 poweredInsert 向目标网络批量注入。两种 ME 端口互斥；0.3.0 另允许一个普通 GT 物品输出总线退回空元件。当前容量及退回事务格式详见 [STORAGE_FORMAT.md](STORAGE_FORMAT.md)。细节见 [VAULT_IO.md](VAULT_IO.md)。

## 0.3.0 库存与退回

每种容量来源累计吸收数量与实际入账字节，原生详情页分页同步。可选物品输出总线由 NativeBusOwners 与仓库结构检查共同执行独占约束；退回通过 WAL 意图和原生总线 NBT 凭据分阶段交付，原位重启恢复。详情请求由独立限额队列切回服务端主线程，不在网络线程执行世界保存。

0.3.0 changes the inventory format: AVS6 accepts local-development AVS5, but does not migrate 0.2.x files. Export old stock before upgrading and create a new vault. The optional physical GT output bus is separate from the mutually exclusive ME ports and returns empty capacity sources through recoverable debit/delivery receipts.
