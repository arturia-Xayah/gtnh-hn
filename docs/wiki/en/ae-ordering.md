# AE order optimization

[Wiki contents](../README.en.md) · [Project home](../../../README.en.md) · [简体中文](../zh/ae-ordering.md)

> [User guide](../README.en.md) / [AE networks and automation](../README.en.md#ae-networks-and-automation)

**On this page**

- [Component and setup](#component-and-setup)
- [ME output overflow](#me-output-overflow)
- [Route checks and reports](#route-checks-and-reports)
- [Batch dispatch](#batch-dispatch)
- [Craftable input badges](#craftable-input-badges)
- [Assembly-line auto-renaming](#assembly-line-auto-renaming)
- [Batch Dispatch Limit Card](#batch-dispatch-limit-card)

## Component and setup

Craft the optimizer with gold/quartz/gold, redstone/crafting table/redstone, gold/quartz/gold. Connect one to the submitting grid; right-click for detail mode. It uses 1 AE/t and no channel. Merged-grid duplicates disconnect until the conflict is resolved.

## ME output overflow

The optimizer also has an independent **ME output overflow** switch, defaulting to ON for new and existing worlds. It covers native ME Output Buses, ME Output Hatches and Dual ME Output Buses on the output device’s own grid. ON accepts completion overflow while leaving new recipe checks at native capacity. OFF restores native acceptance without truncating existing excess or stopping its normal flush. The setting persists; isolated subnets are independent. It does not disable planning, batch dispatch, the limit card or renaming.

## Route checks and reports

An active optimizer selects the modified Lite planner and supported bulk dispatch. Without it, native planning and dispatch remain. The submitting grid governs cross-grid pattern borrowing. Selected-route cycles or multi-output patterns stop the order and report the issue. Detail mode reports main outputs and recipe counts without changing native route selection. Cycles display their main-output chain. Colored, underlined outputs link to provider coordinates and a 30-second outline in the current dimension; other dimensions report name and coordinates. Links expire after ten minutes; recalculate after moving patterns. Missing stock or patterns can still prevent crafting.

## High-core crafting coprocessors

AE2 crafting CPUs can mix native and HN coprocessors. Their core counts add together. Each tier takes one Crafting Unit and two circuits in an Assembler for 5 seconds. An Unpackager at the same recipe voltage returns the Crafting Unit and two standard circuits of that tier in one tick.

| Cores | Circuit tier | Assembler / Unpackager tier |
|---:|---|---|
| 16,384 | UIV | UEV |
| 65,536 | UMV | UIV |
| 262,144 | UXV | UMV |
| 1,048,576 | MAX | UXV |

![High-core crafting coprocessors](../../assets/coprocessor-tiers.png)

## Batch dispatch

Keep unit patterns. The executing CPU’s coprocessor count sets its maximum crafts per batch, with one craft per batch on a CPU without coprocessors. Remaining crafts, stock, energy, receiver limits and any Batch Dispatch Limit Card can reduce the batch. Native ME interfaces support batching; unsupported receivers and workbench recipes retain unit dispatch. Strict Blocking retains unit dispatch unless the interface has a Batch Dispatch Limit Card. Batching does not add processing parallelism.

The current validator expands the selected pattern graph before stock consumption, so it may inspect upstream patterns even for stocked intermediates.

## Craftable input badges

The input **+** badge needs no optimizer. It indicates a pattern in the current grid, not enough stock for every dependency. Item identity preserves metadata/NBT; fluids follow this AE version's native matching.

## Assembly-line auto-renaming

**Assembly-line auto-renaming:** enable the optional switch in the optimizer (off by default). NEI assembly-line imports retain the first occurrence of each exact item and name later occurrences `重命名1`, `重命名2`, etc. Different items number independently; counts/positions, fluids and existing custom names are preserved. Occupied names are skipped. Names are fixed across client languages and match a Forming Press using a Name Mold with that exact name. The second, default-off switch creates missing 1:1 renaming processing patterns immediately on import and delivers them to your inventory. The main pattern is still encoded normally. Blanks are consumed from the terminal slot, your inventory, then the powered ME network. Install the auxiliary patterns at Forming Presses with matching Name Molds; molds are not consumed recipe inputs. Exact unit processing patterns already installed in the current crafting grid, carried in your inventory or in the terminal output slot are skipped. Loose patterns in other containers/ME storage are not scanned. Insufficient space or blanks cancels the import without replacing the old matrix; a partial network extraction is retained as blank patterns in the terminal slot. The terminal's own active grid controls this feature; existing patterns, manual edits and other recipe maps are unaffected.


## Receiving Subnet Quantity Limit Card

Shapeless recipe: **Advanced Card + Redstone Comparator + Redstone Dust**. Install on the receiving subnet's normal or dual ME Interface together with an Advanced Blocking Card. Block and cable-part interfaces are supported; no optimizer is required. This changes native crafting blocking checks, not ordinary storage-bus insertion, and is separate from the sender's Batch Dispatch Limit Card.

Leave the receiving interface's stocking configuration empty to expose the entire subnet; configured interfaces expose their native local inventory view. The sender must use blocking mode for this check.

Open the quantity button on the receiving interface's left. Items and fluids each have an independent enable switch, a **total / each type** mode and a threshold. All enabled checks must pass (AND). Both disabled restores native behavior. Defaults: both enabled, totals, threshold 1. Minimum 1, maximum `2^63-1`; expressions supported. Items use units and fluids use mB. Each-type mode requires every stored identity to remain below the threshold, with identical ingredients combined across storage providers. Ignore rules follow the Advanced Blocking Card's mode and registry.

Checks compare stock **before** a batch. Stock 90 with threshold 100 may accept a batch of 64, reaching 154; a later inventory check blocks. This is not a hard capacity cap and does not ensure different recipes cannot mix.

**Native smart blocking is preserved: continuing the same pattern may skip the inventory check and this threshold.** Switching patterns checks again. Existing queues, crafting locks, permissions, power and storage capacity remain effective. Removing either required card restores native behavior without erasing settings.

Statistics are shared by target network. Initial reads and topology changes rebuild the snapshot; up to eight changed identities use targeted refreshes, while larger bursts share one snapshot. Repeated notifications are not added as quantity deltas. There is no periodic full-network scan, and same-tick later checks reconcile changed stock before accepting another batch.

**Recommended only for small input subnets.** The tooltip’s 64 types and 0.1 ms are guidelines. Initial reads, grid rebuilds and writes across nested networks can take longer. Native cross-network point queries may still enumerate inventories. Many types, frequent changes or topology rebuilds can be expensive; a red warning appears at the bottom of the card tooltip. See [measurements and limits](../../development/QUANTITY_LIMIT_CARD.md).

## ME Interface P2P batch distribution

Install the pattern in the **input tunnel’s own pattern slot**. For items and fluids, use P2P Tunnel – ME Dual Interface. Point each linked output face at the receiving interface of its independent subnet. A pattern installed in a separate interface next to the input stays with that interface. A standard ME channel tunnel only extends the network connection.

Batch limit examples: `(2+3)*64`, `2^20` and `1M/4`. The maximum is `2^63-1`. Enter `0` for unlimited.

Open the **input** ME Interface and click the mode button on the left. Standard and Dual ME Interface tunnels store this setting per input. The submitting network needs an optimizer and the processing pattern must support batch dispatch.

| Mode | Output behavior |
| --- | --- |
| Default | Keeps the existing dispatch order. |
| Even split | Divides whole crafts among linked outputs and rotates the remainder. Ten crafts across four ports give two ports three crafts and two ports two. A blocked port waits independently. |
| Batch round robin (resume) | Sorts all outputs by descending priority, with stable address order for ties. Starts at the highest priority, then resumes at the next output including lower priorities. Skips busy ports; after all outputs, waits 10 ticks before restarting at the highest priority. |
| Batch round robin (first available) | Starts each funded CPU batch at the highest priority. If a limit card splits the batch, its remainder continues to later outputs instead of immediately restarting at the first. A new independent batch starts at the highest priority again. Native smart-blocking continuation is unchanged. |

Each output retains its own limit card and blocking rules. Ingredients remain in the CPU until accepted. Changing mode or adding or removing ports redistributes outstanding crafts.

With first available, a funded batch of 20 crafts splits 5/15 when the priority-1 output has a five-craft cap, the priority-0 output is unlimited and both can receive. If the CPU can fund only five crafts per batch, each new batch starts at priority 1. The cap does not limit accumulated stock.

## Batch Dispatch Limit Card

Craft an Advanced Card with a redstone comparator (shapeless). Install one card in the **sending** block or part ME interface, including AE2FC dual interfaces. Use the left quantity icon button to set caps for each item type, each fluid type and the number of crafts per batch. One craft runs the encoded pattern once. Fluids use mB; `0` is unlimited; K/M/G/T are decimal suffixes. Limits apply only when the **ordering** network has an optimizer. They persist on the interface after card removal but remain inactive without a card.

Repeated ingredients are added before division; item NBT variants remain distinct. A recipe larger than a cap pauses this interface without withdrawing inputs. The 1M-fluid / 2M-item example (100k, 50k, 20k mB and 250k items per recipe) allows eight crafts by item quantity and ten by fluid quantity. A craft cap of six limits each batch to six. Setting it to zero allows eight. The smallest enabled limit wins. One batch consumes one CPU operation.

Strict Blocking may now send a whole batch, then uses native waiting rules. Smart Blocking retains consecutive dispatch and may send several batches in a tick. The previous forced-empty guard is removed. Limits do not reserve tank space or change native partial-acceptance queues; size them for the receiving inventory. Editing limits does not recall materials already queued for delivery.

The card also supports ME Interface P2P and Dual Interface P2P outputs. Install and configure the card at each sending output. Limits are local to that endpoint and survive rebinding. For strict blocking on a receiving subnet, install an Advanced Blocking Card in its receiving interface. Partial acceptance can leave the rest of a batch queued at the sending output.

The card uses AE upgrade-slot validation/counting and per-interface limits, but keeps its own mod item ID. Hover over the card for installation, batch limits and blocking rules. Too-small caps show a warning on the interface button/settings and in rate-limited server logs; AE's crafting status currently uses its generic blocking reason.

---

Related guides: [Dual ME Output Bus](dual-output-bus.md) · [ME Advanced Level Emitter](level-emitter.md)
