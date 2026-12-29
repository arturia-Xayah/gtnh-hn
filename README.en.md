> Ported, developed and integrated by **GPT-6 (Codex)**.

<div align="center">

<a id="gtnh-handy--nimble"></a>
<img src="docs/assets/branding/hn-hero.png" alt="GTNH-HN artwork featuring multiblock machines, AE automation and a projected portal" width="100%">

**GTNH-HN** · Handy & Nimble

[简体中文](README.md) · **English** · [Releases](https://github.com/arturia-Xayah/gtnh-hn/releases)

[![Download JAR](https://img.shields.io/github/v/release/arturia-Xayah/gtnh-hn?include_prereleases&label=Download)](https://github.com/arturia-Xayah/gtnh-hn/releases)

Minecraft **1.7.10** · GTNH **2.9.3**

</div>

**GTNH-HN** is a lightweight collection of practical additions and quality-of-life improvements for **GT New Horizons**. It makes everyday multiblock building, AE pattern and crafting work, machine power control, storage and travel easier to manage.

**[User guide](docs/wiki/README.en.md)** · [Releases](https://github.com/arturia-Xayah/gtnh-hn/releases) · [Changelog](CHANGELOG.md)

## Contents

| Category | Features and guides |
| --- | --- |
| [Installation and updates](docs/wiki/README.en.md#installation-and-updates) | <a id="installation-and-upgrading"></a>[Installation and upgrading](docs/wiki/en/installation.md) · <a id="client-updates"></a>[Client updates](docs/wiki/en/updates.md) |
| [Building and machine controls](docs/wiki/README.en.md#building-and-machine-controls) | <a id="structure-terminal"></a>[Advanced Structure Terminal](docs/wiki/en/structure-terminal.md) · <a id="buildcraft-work-range"></a>[BuildCraft work range](docs/wiki/en/buildcraft-range.md) · <a id="forge-and-fusion-power-controls"></a>[Forge and fusion power controls](docs/wiki/en/power-controls.md) · [Wireless Cable](docs/wiki/WIRELESS_CABLE.md#english) · [Debug Power Load](docs/wiki/en/power-debug.md) |
| [AE networks and automation](docs/wiki/README.en.md#ae-networks-and-automation) | <a id="craftable-input-badges"></a>[Craftable input badges](docs/wiki/en/craftable-inputs.md) · <a id="integrated-pattern"></a>[Integrated Pattern](docs/wiki/en/integrated-patterns.md) · <a id="me-packing-tape"></a>[ME Packing Tape](docs/wiki/en/packing-tape.md) · <a id="ae-order-optimization"></a>[AE order optimization](docs/wiki/en/ae-ordering.md) · <a id="me-advanced-level-emitter"></a>[ME Advanced Level Emitter](docs/wiki/en/level-emitter.md) · <a id="dual-me-stocking-input-bus"></a>[Dual ME Stocking Input Bus](docs/wiki/en/dual-input-bus.md) · <a id="dual-me-output-bus"></a>[Dual ME Output Bus](docs/wiki/en/dual-output-bus.md) |
| [ME storage](docs/wiki/README.en.md#me-storage) | <a id="me-cell-aggregation-storage"></a>[ME Cell Aggregation Storage](docs/wiki/en/storage.md) · <a id="read-cache-settings"></a>[Read-cache settings](docs/wiki/en/storage-cache.md) |
| [Portals and scenes](docs/wiki/README.en.md#portals-and-scenes) | <a id="portal-projector"></a>[Portal Projector](docs/wiki/en/portal-projector.md) |
| [Compatibility and configuration](docs/wiki/README.en.md#compatibility-and-configuration) | <a id="compatibility-and-saves"></a>[Compatibility and configuration](docs/wiki/en/compatibility.md) |
| [Project resources](docs/wiki/README.en.md#project-resources) | [Changelog](CHANGELOG.md) · <a id="developer-documentation"></a>[Developer docs](docs/development/README.md) · [License](LICENSE) · [Credits](docs/licenses/THIRD_PARTY_NOTICES.md) |

## Quick installation

The development branch targets **GTNH 2.9.3 / Minecraft 1.7.10** with **0.4.5-alpha.4**. Match the pack version in the JAR filename to your installation.

[Pre-release 0.4.5-alpha.3](https://github.com/arturia-Xayah/gtnh-hn/releases/tag/v0.4.5-alpha.3-GTNH-2.9.3) · [Stable 0.4.4](https://github.com/arturia-Xayah/gtnh-hn/releases/tag/v0.4.4-GTNH-2.9.3) · [Portal quality settings and rollback](docs/wiki/en/portal-projector.md)

In **0.4.5-alpha.4**, look for the Chinese chapter **GTNH-HN · 自动化与建造** just below AE. In the published **alpha.3** build, look for **GTNH-HN · 少点几下** at the end of the quest book. Update the server too when playing online.

1. Download the JAR for your GTNH version from [Releases](https://github.com/arturia-Xayah/gtnh-hn/releases) and place it in `mods`. Multiplayer clients and servers need the same version.
2. Replace the previous merged mod JAR and remove duplicate standalone AE Order Optimizer, Plasma Forge Power and AE Storage Vault JARs.
3. Back up the whole world before upgrading. **Export inventory from 0.2.x vaults first**, then follow the [migration instructions](docs/wiki/en/installation.md).

GTNH Modernization Upgrade is now **GTNH-HN**. Install a renamed build manually once. Dependencies come from the target GTNH pack. See [Installation](docs/wiki/en/installation.md) and [In-game updates](docs/wiki/en/updates.md) for the full steps.

## Documentation

Detailed controls, settings and compatibility notes are collected in the [user guide](docs/wiki/README.en.md). Build steps, implementation details, experiments and verification records are kept in [developer documentation](docs/development/README.md).
