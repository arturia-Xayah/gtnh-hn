# 安装与旧版升级

[手册目录](../README.md) · [项目首页](../../../README.md) · [English](../en/installation.md)

> [使用手册](../README.md) / [安装与更新](../README.md#安装与更新)

## 下载与版本

当前源码版本为 **0.4.5-alpha.3**，适配 **GTNH 2.9.3**。[Releases](https://github.com/arturia-Xayah/gtnh-hn/releases) · [查看更新日志](../../../CHANGELOG.md)。

[预发布版 0.4.5-alpha.3](https://github.com/arturia-Xayah/gtnh-hn/releases/tag/v0.4.5-alpha.3-GTNH-2.9.3) · [正式版 0.4.4](https://github.com/arturia-Xayah/gtnh-hn/releases/tag/v0.4.4-GTNH-2.9.3) · [传送门设置与回退](portal-projector.md)

升级前请备份存档和配置。用过同名本地测试包时，请手动替换 JAR。任务书章节会随世界保存，换回旧版不保证移除该章。完整回退请还原备份。

从 2.9.1 更换到 2.9.3 时，请手动更换对应版本的 HN。游戏内更新只会查找与当前整合包版本一致的发行包。

## 升级与安装

原“GTNH现代化升级”已更名为 GTNH-HN。首次换到改名版请手动替换 JAR，之后可继续使用游戏内更新；历史 Release 保留原文件名。

1. 获取 `gtnh-hn-0.4.5-alpha.3-GTNH-2.9.3.jar`，放入实例的 `mods`。联机时客户端与服务器安装相同版本；单人游戏只需安装在客户端。
2. 移除旧版 **GTNH现代化升级 / 结构终端**，以及独立的 **AE Order Optimizer、Plasma Forge Power、AE Storage Vault** JAR。以上功能已包含在整合版中，不能重复安装。
3. 升级前备份整个世界。RC2 将注册 ID 统一为 `gtnh-hn` 并自动映射旧 ID，无需手动修改世界。功率设置与聚合器外部数据位置不变。**0.3.0 更改了聚合器库存格式，不能直接读取 0.2.x 的仓库文件**；已有聚合器需先在旧版导出库存，升级后新建仓库并重新投入容量来源。不要删除旧文件来解除锁定。

依赖使用目标整合包自带的 GregTech、StructureLib、GTNHLib、AE2、ModularUI2 和 UniMixins。无需另外安装原来的独立 Mod。

## 任务书

进入世界后，在原版任务书末尾找到 **GTNH-HN · 少点几下**。已有原版前置沿用存档里的完成记录。任务图标之间的箭头表示解锁顺序。实物任务只检查背包，物品仍归你。说明页读完打勾即可。

例如，完成 LuV 机器机壳和 ME 驱动器两项原版任务后，准备 4 个 LuV 机器方块或 1 个 ME 谐振外壳。再做出聚合器主机，六篇说明会一起解锁。主机奖励是 4096k 物品和流体存储元件各 2 枚。

无需导入任务或重载默认任务库。自定义整合包若缺少必要的原版任务，HN 会跳过添加并在服务端日志中注明原因。请先检查客户端和服务端版本及日志，保留原有任务库与玩家进度。

---

相关指南：[客户端更新](updates.md) · [兼容性与配置](compatibility.md)
