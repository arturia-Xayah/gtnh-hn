# Installation and upgrading

[Wiki contents](../README.en.md) · [Project home](../../../README.en.md) · [简体中文](../zh/installation.md)

> [User guide](../README.en.md) / [Installation and updates](../README.en.md#installation-and-updates)

## Download and version

Source version: **0.4.5-alpha.3**, for **GTNH 2.9.3**. [Releases](https://github.com/arturia-Xayah/gtnh-hn/releases) · [Changelog](../../../CHANGELOG.md).

[Pre-release 0.4.5-alpha.3](https://github.com/arturia-Xayah/gtnh-hn/releases/tag/v0.4.5-alpha.3-GTNH-2.9.3) · [Stable 0.4.4](https://github.com/arturia-Xayah/gtnh-hn/releases/tag/v0.4.4-GTNH-2.9.3) · [Portal settings and rollback](portal-projector.md)

Back up your world and settings before updating. Replace local builds manually even if the filename matches. The chapter can persist in a saved world after a downgrade. Restore your backup for a full rollback.

## Installation and upgrades

The former GTNH Modernization Upgrade is now GTNH-HN. Install a renamed build manually once to move an old updater to the new repository. Historical Releases retain their original filenames.

When moving from GTNH 2.9.1 to 2.9.3, replace HN manually. The in-game updater only selects releases for the detected pack version.

1. Install `gtnh-hn-0.4.5-alpha.3-GTNH-2.9.3.jar` in `mods`. Multiplayer clients and servers need the same version; install on the client for single-player.
2. Remove older GTNH Modernization Upgrade / Structure Terminal JARs and standalone **AE Order Optimizer, Plasma Forge Power and AE Storage Vault** JARs. Their features are included; installing both creates duplicate modules.
3. Back up the complete world first. RC2 remaps legacy registrations to `gtnh-hn` automatically; no manual world editing is required. Power settings and external vault locations remain unchanged. **0.3.0 changes the vault inventory format and cannot directly open 0.2.x vault files**. Export existing stock using the old version, then create a new vault and supply capacity sources after upgrading. Do not delete old files to clear a lock.

Dependencies are supplied by the target pack: GregTech, StructureLib, GTNHLib, AE2, ModularUI2 and UniMixins. The former standalone mods are not required.

## Quest book

Open **GTNH-HN · 少点几下** at the end of the quest book. This chapter is written in Chinese. The arrows show prerequisites. Existing GTNH progress counts automatically. Item checks leave items in your inventory. Tick the box on reading pages when you finish.

There is no need to import quests or reload defaults. If a custom book lacks a required GTNH quest, HN skips the chapter and logs the missing prerequisite. Check the client and server versions and the server log before changing your book.

---

Related guides: [Client updates](updates.md) · [Compatibility and configuration](compatibility.md)
