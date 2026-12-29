# Installation and upgrading

[Wiki contents](../README.en.md) · [Project home](../../../README.en.md) · [简体中文](../zh/installation.md)

> [User guide](../README.en.md) / [Installation and updates](../README.en.md#installation-and-updates)

## Download and version

This development build is **0.4.5-alpha.4**, for **GTNH 2.9.3**. [Releases](https://github.com/arturia-Xayah/gtnh-hn/releases) · [Changelog](../../../CHANGELOG.md).

[Pre-release 0.4.5-alpha.3](https://github.com/arturia-Xayah/gtnh-hn/releases/tag/v0.4.5-alpha.3-GTNH-2.9.3) · [Stable 0.4.4](https://github.com/arturia-Xayah/gtnh-hn/releases/tag/v0.4.4-GTNH-2.9.3) · [Portal settings and rollback](portal-projector.md)

Back up your world and settings before updating. Replace local builds manually even if the filename matches. The chapter can persist in a saved world after a downgrade. Restore your backup for a full rollback.

## Installation and upgrades

The former GTNH Modernization Upgrade is now GTNH-HN. Install a renamed build manually once to move an old updater to the new repository. Historical Releases retain their original filenames.

When moving from GTNH 2.9.1 to 2.9.3, replace HN manually. The in-game updater only selects releases for the detected pack version.

1. Put the matching HN JAR in `mods`. Use `gtnh-hn-0.4.5-alpha.4-GTNH-2.9.3.jar` to test the illustrated chapter. Multiplayer clients and servers need the same version. For single-player, install it on the client.
2. Remove older GTNH Modernization Upgrade / Structure Terminal JARs and standalone **AE Order Optimizer, Plasma Forge Power and AE Storage Vault** JARs. Their features are included; installing both creates duplicate modules.
3. Back up the complete world first. RC2 remaps legacy registrations to `gtnh-hn` automatically; no manual world editing is required. Power settings and external vault locations remain unchanged. **0.3.0 changes the vault inventory format and cannot directly open 0.2.x vault files**. Export existing stock using the old version, then create a new vault and supply capacity sources after upgrading. Do not delete old files to clear a lock.

Dependencies are supplied by the target pack: GregTech, StructureLib, GTNHLib, AE2, ModularUI2 and UniMixins. The former standalone mods are not required.

## Quest book

In **0.4.5-alpha.4**, look for the Chinese chapter **GTNH-HN · 自动化与建造** just below AE. In the published **alpha.3** build, look for **GTNH-HN · 少点几下** at the end of the quest book.

Use the assembly line diagram to follow each subnet from the distribution network to its input bus. The storage guide shows the layers from above. Scroll over the text pane to see the rest of a page.

Arrows show prerequisites. Item checks leave items in your inventory. Tick the box on reading pages when you finish. Upgrades from alpha.3 retain quest progress and reward claims.

There is no need to import quests or reload defaults. If a custom book lacks a required GTNH quest, HN skips the chapter and logs the missing prerequisite. Check the client and server versions and the server log before changing your book.

---

Related guides: [Client updates](updates.md) · [Compatibility and configuration](compatibility.md)
