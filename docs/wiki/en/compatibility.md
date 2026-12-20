# Compatibility and configuration

[Wiki contents](../README.en.md) · [Project home](../../../README.en.md) · [简体中文](../zh/compatibility.md)

> [User guide](../README.en.md) / [Compatibility and configuration](../README.en.md#compatibility-and-configuration)

## Versions and saves

> RC2 introduces the unified internal `gtnh-hn` namespace with RC1 save migration. Back up the complete world before upgrading; restore that backup when downgrading.

- Target: **GTNH 2.9.3**. Use an adapted build for other pack versions.
- The approved original GTO terminal icon is retained. The display name is **GTNH-HN** and the registry namespace is `gtnh-hn`. Old item, block and tile IDs are remapped when loading an existing world. All features ship in one JAR.
- Terminal settings remain in `config/structureterminal.cfg`; restart after editing. Vault files remain in `<world>/data/aestoragevault/`.
- The vault supports Structure Terminal construction and NEI multiblock previews. Preview size 1/2/3 shows storage link, active export, or physical cell-return bus examples. Actual port positions remain flexible.
- Back up, migrate and restore the complete stopped world. Do not roll back only inventory files or controller NBT. Removing this mod makes its added blocks and inventories unavailable.

## Configuration files

| File | Purpose |
| --- | --- |
| `config/gtnh-hn-recipes.cfg` | Alternative dual ME input bus recipes |
| `config/structureterminal.cfg` | Structure Terminal, packing whitelist and portal-scene options |
| `config/gtnh-modernization.cfg` | Vault read-cache entry limits and byte budgets |
| `config/gtnh-modernization-client.cfg` | Local terminal theme and vault animation preferences |
| `config/gtnh-modernization-updates.cfg` | Update checks, pack detection and download settings |

Legacy filenames are retained so renaming the project preserves existing settings. See each feature’s instructions for when changes take effect.

---

Related guides: [Installation and upgrading](installation.md) · [ME Cell Aggregation Storage](storage.md)
