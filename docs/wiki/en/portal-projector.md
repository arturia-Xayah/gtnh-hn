# Portal Projector

[Wiki contents](../README.en.md) · [Project home](../../../README.en.md) · [简体中文](../zh/portal-projector.md)

> [User guide](../README.en.md) / [Portals and scenes](../README.en.md#portals-and-scenes)

**On this page**

- [Getting and pairing projectors](#getting-and-pairing-projectors)
- [Live and snapshot views](#live-and-snapshot-views)
- [Arrival direction and closing](#arrival-direction-and-closing)
- [Effects and image quality](#effects-and-image-quality)
- [Background terrain preparation](#background-terrain-preparation) · [Rollback](#rollback)

## Getting and pairing projectors

Craft one projector with an **ME Quantum Link Chamber** in the centre, four **ME Quantum Rings** on the edges and any IV-tier circuit in each corner.

Left-click the source projector with a GT **Data Stick** to copy its settings and right-click the destination projector to paste. The preset includes geometry, colours, station name, exit direction, destination label, scene options, FPS, resolution, mute and transparency. The target keeps its frequency. A closed target stays closed. If opening or resizing would overlap another gate, the new settings are saved and this projector closes. Open it again after clearing the overlap.

Take two projectors from the Redstone creative tab. Right-click each to edit its shape, dimensions and colours. Open **Connection**, enter the same frequency at both ends, and select **Apply & open** on each. The pair transports players in both directions, including between dimensions. Opening a gate with an empty frequency shows a projection-only notice. In **Connection**, name the local station and choose whether to display the destination name above this gate. The label updates when the other station is renamed.

## Live and snapshot views

New projectors start with **Scene** on and **Live** selected. Move sideways to see nearby blocks shift against the background. Existing gates keep their previous mode and on/off state. Inside 16 blocks of the entrance centre, all eligible gates in view show their own loaded scenery up to 16 blocks ahead of the exit.

Under **Connection**, click **FPS** or **Resolution** to cycle through presets. Shift-click to cycle backwards. Choose **Apply & open** or **Save and close gate** to save. Each gate stores independent settings shared by its viewers.

| Setting | Auto (default) | Manual presets |
|---|---|---|
| FPS | Refresh every game frame | 10, 15, 20, 30, 45, 60, 90, 120, 144 |
| Resolution | Fit the live image to its screen coverage | Long edge of 256, 512, 768, 1024, 1536 or 2048 pixels |

FPS sets the target refresh rate of the view. It leaves game FPS and server sampling unchanged. Try 30 FPS and 1024 pixels for multiple gates. **Snapshot** faces the configured exit direction and refreshes every 200 game ticks. It disables FPS but still lets you choose resolution. Auto for snapshots uses the local `portalSceneResolution`, defaulting to 1024 pixels.

## Arrival direction and closing

Set the arrival direction on the destination projector. It follows the projector by default and can be set to any cardinal direction. Keep the space above the projector clear for landing. Open apertures cannot intersect. Select **Save and close gate** to release its frequency slot.

## Effects and image quality

Touching an open gate sends ripples across the surface, including unpaired display gates. A successful crossing also creates ripples at the exit and a brief arrival effect for the traveler.

Turn off **Travel sound** under **Connection** to mute both sounds on trips starting here and the local arrival sound on incoming trips. The arrival pulse and particles still play.

Under **Colors**, adjust **Portal transparency** in 10% steps. At 0% the gate keeps its original appearance. At 100% the surface, rim and destination image are invisible. Travel and the separately configured destination label still work.

The new renderer is enabled by default. In the `client` section of `config/structureterminal.cfg`, `experimentalPortalMaxEdge` limits the live view and manual presets on this client. It defaults to 2048 and supports 256–4096, subject to the GPU limit. If the previous experiment saved `B:experimentalPortal=false`, change it to `true` and restart to enable the new renderer.

## Background terrain preparation

Live portals prepare terrain in the background by default. The current complete terrain stays visible during updates. A new gate briefly shows its surface while its first terrain is prepared. A short cache helps when you glance away and back. Gates share a worker and a submission budget. Snapshots are unchanged.

If blocks look wrong, first set `B:asyncPortalMeshes=false` under `client` in `config/structureterminal.cfg` and restart. This restores synchronous terrain preparation while keeping the new camera, FPS and resolution controls. A caught runtime exception during preparation or upload triggers a synchronous retry for that view.

## Rollback

- Back up your world and settings first. For legacy rendering, set `B:experimentalPortal=false` and restart the client. Legacy mode uses the local `portalSceneResolution` and `portalSceneFps`. A caught runtime exception disables experimental rendering for the session. Disable it manually for blank images, flicker or poor performance.
- For full rollback, stop both sides and replace the experimental JAR with `gtnh-hn-0.4.4-GTNH-2.9.3.jar`. Keep only one HN JAR per installation. The old version ignores the two new quality settings and may discard them when saving. The quest chapter may persist in the world. Restore your backups for a full rollback.

---

Related guides: [Compatibility and configuration](compatibility.md)
