# 无线线缆 / Wireless Cable

[使用手册](README.md) · [English below](#english)

普通 GT EU 的独立无线转发方块。它不需要 AE 网络、频道或 ME 控制器，AE 网络重建不会关闭这条线路。两端与相邻电力设备仍须加载；它没有可用于撑过停电的电池缓存。

## 合成与连接

有序工作台配方，一次产出两个方块。

```text
致密能量单元  普通ME P2P  致密能量单元
普通ME P2P   ME控制器   普通ME P2P
致密能量单元  普通ME P2P  致密能量单元
```

1. 将一个方块放在电源旁，另一个放在机器或电缆旁。只有正面有效，用扳手调整朝向。
2. 右键打开界面，分别选择输入、输出模式。正面青蓝箭头向内为输入，浅金箭头向外为输出；沿用传送门主机的蓝灰风格。侧面、顶面和底面共用上下对称面板，横条沿端口前后方向对齐，背面为带斜向连接的圆环；背面始终位于有效面的相反方向。
3. 选择“队伍频道”或“私人频道”。输入名称并新建，在列表选中频道后点击“加入所选频道”。所有输出加入相同域的同一频道。
4. 频道列表可上下滚动，悬停查看输入、输出及已加载输出数量；状态提示可悬停查看全文。

名称允许 1–32 个汉字、ASCII 英文字母（区分大小写）、数字和下划线。每个域最多 256 个频道。`Power` 与 `power` 是两个频道。队伍与私人频道同名也不互通。

接入 GT 导线时，确认导线已连接到无线输出正面且覆盖板允许进电。转动输出端后，GT 导线可能会断开，转回后请检查是否需要用剪线钳重连。电力调试负载默认关闭，接线后请启动并确认输入面。

## 分配与冲突

一个频道仅一个有效输入，可有多个输出。输入按输出加入顺序尝试发电，前面的输出接受后，再把剩余安培交给后面的；不保证平均分配。

后来加入的输入保留频道选择，但不传电，GUI 显示红色 `!` 和原因。原输入卸载时仍保留其资格；原输入退出频道、改成输出或被拆除后，最早等待的输入接替。换模式再切回输入会重新排队。

沿用原版 GT EU P2P 的电压损耗配置，默认 5%。实际接受多少安培，就向电源返回多少；对端满了或没加载时拒收，未接受的电留在上游。不自动变压。第一版对接普通 GT 电缆和能源仓，不直接对接激光仓、IC2 专用或 RF 设备。方块本身不增加额外的固定 64A/4096A 限制，相邻设备仍受原版限制。

## 频道管理与队伍

- 改名只改变显示名称，不断开已有端点。
- 删除需要再次点击确认，会让频道所有端点失效。新建同名频道不会恢复旧端点，需重新加入。
- 队伍使用 ServerUtilities（领地／区块加载界面）的队伍；同队成员可以管理。与任务书队伍及 GT 无线电网组队无关。
- 方块绑定当时选择的队伍。放置者退队／换队不会迁移线路；退队成员不再拥有队伍频道的配置权限。
- 队伍改名、转让队长不影响频道。队伍解散后停用；新同名队伍不会继承频道。
- 拆除方块会退出频道，再放置后重新选择。服务器重启、普通区块卸载会保留配置和输入加入顺序。

高级激光版目前只有[设计文档](../development/WIRELESS_LASER_DESIGN.md)，没有游戏内物品。

## 端点详情与统计

频道页会记住你上次选择的队伍／私人分页。选中频道后点击“查看端点详情”，滚轮翻阅各端点的维度、坐标、输入／输出及状态；悬停可看最近 5 秒、60 秒、60 分钟、24 小时的累计电量与平均电流。同维度点击端点会关闭界面并高亮位置，不会强制加载区块。

统计按实际接受的传输记录，输入端显示扣除隧道损耗后的转发量，输出端显示各自接收量。EU 为累计电量，A 为按 20 tick/s 折算的平均电流包数；混合电压时请同时参考 EU。短窗口使用秒桶，60 分钟使用分钟桶，24 小时使用小时桶，边界桶可能多计不足一分钟／一小时。统计仅保留在服务器内存中，卸载端点后仍可查看记录，重启后从零开始；不会逐 tick 扫描频道或存档。

WAILA 与 OmniOcular-Unofficial 共用 WAILA 数据接口，直接显示模式、频道、状态及最近传输速率，无需额外安装脚本。频道详情需要所属玩家／队伍权限。

## English

The Wireless Cable forwards ordinary GT EU without an AE grid. Only its front connects: cyan inward arrows for input and pale gold outward arrows for output. The blue-gray casing matches the Portal Projector family. Side, top and bottom share a vertically symmetric panel with stripes aligned along the port axis; a circular motif with diagonal tabs marks the back, always opposite the active face. Rotate it with a wrench. Both endpoints and adjacent devices must be loaded; there is no energy buffer that bridges a real outage.

Craft two using one ME Controller, four ordinary ME P2P tunnels and four Dense Energy Cells in the grid above. Right-click, choose Input/Output, select Team or Private, create a named channel, then select it and Join. Scroll the list and hover entries/status for details.

Names accept 1–32 Chinese characters, ASCII letters, digits and underscores, case-sensitive. Domains are isolated; up to 256 channels per domain. A channel has one active input and multiple outputs. Later inputs show a red `!` and cannot transmit. Unloading the first input retains its reservation; removing it promotes the oldest waiting input. Outputs are tried in join order, not evenly balanced.

Native GT EU P2P voltage loss applies (default 5%). Only accepted amperes are charged upstream; no automatic transformation. GT cables/hatches are supported, not laser, direct IC2-only or RF devices. Native voltage/current limits remain in effect.

Team channels use ServerUtilities teams. Renaming a channel/team preserves wiring. Changing teams does not migrate existing blocks. Deleting a channel disconnects all its endpoints; recreating its name does not reconnect them. Breaking a block leaves the channel; ordinary unloads and server restarts retain configuration. Advanced laser support is design-only.

GT cables must connect to the active output face and allow EU through the cover. After rotating the output, check the cable connection and reconnect with wire cutters if necessary. Enable the debug load and check its input face.

### Endpoint details and statistics

The channel browser remembers the Team/Private tab. Select a channel and open **Endpoint details**; scroll to see dimensions, coordinates, roles and status. Hover for transferred EU and average amperage over 5 seconds, 60 seconds, 60 minutes and 24 hours. Click an endpoint in the current dimension to close the menu and highlight it without loading chunks.

Statistics count accepted transfers, with input totals measured after tunnel loss. Averages assume 20 ticks/second; EU also captures mixed voltages. Short windows use second buckets; the 60-minute and 24-hour windows use minute/hour buckets and may include the partial boundary bucket. History remains in memory across chunk unloads but resets on server restart. No per-tick channel scans or history writes are performed. WAILA and OmniOcular-Unofficial share the WAILA provider, so no additional script is required.
