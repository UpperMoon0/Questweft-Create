# Questweft Create workshop

Use a disposable world with the [matching dependencies](../README.md). See the [shared chapter imports and native editor captures](https://github.com/UpperMoon0/Questweft/blob/feat/initial-implementation/docs/evidence/pantry/README.md) for the tested builds. The import check covers the task definition and editor display. The loose SNBT files beside this guide are task fragments for manual editing.

## Install one chapter

Start once to create the quest book, stop the server and back up the world and configuration. Copy only the entry for your version into the server instance. In single-player use the instance's config folder. Check the existing book for IDs starting with `6120` before copying. Never overwrite quests or reuse IDs already assigned to other tasks.

| Target | Copy | Destination |
|---|---|---|
| Forge 1.12.2 | [Entire 61200000 folder](legacy/61200000) | `config/ftbquests/normal/chapters/` |
| Forge 1.16.5, 1.20.1 and NeoForge 1.21.1 | [6120000000000000.snbt](snbt/6120000000000000.snbt) | `config/ftbquests/quests/chapters/` |

On Forge 1.12.2 also add `"61200000"` exactly once to the `index` list in `config/ftbquests/normal/chapters/index.snbt`. Preserve the other chapter IDs. If your pack uses another quest mode, replace `normal` with its active folder in both paths. In a fresh instance with no existing chapters, copy the [sample index](legacy/index.snbt) alongside the chapter folder or create it with `{ index: ["61200000"] }`. The chapter folder itself contains `chapter.snbt` and one file per quest. Individual quests need no separate index.

Restart and open the chapter in edit mode. Check the task type `questweft_create:rpm`, scope `LINKED`, aggregation `HIGHEST`, minimum 16, duration 100 and zero grace. Give the chapter a display title in the editor if your version uses separate localization. Stop if a task is missing or the server logs a load error. Check dependencies and restore the backup before retrying.

## Play through

Use the Quest Linker on both team placements. Confirm both appear in `/questweft links`. Keep one member online. At 20 TPS, 100 ticks take five seconds.

Link two millstones. Run both at 8 RPM, then bring one to 16 RPM for 100 ticks. Only the faster reading counts.

Keep the shafts turning with no input. This speed check can pass while the mill is empty. For production, use milling and count completed operations on wheat.

Before completion, unload one linked chunk and check that the timed streak breaks. A rival team without links should get no credit. Repeat with a fresh team after a restart to check that the definitions persisted. Record the build hashes, upstream versions, logs and actual results before adopting the chapter.

## Move between versions

The first task uses legacy `uid` **61200011** and modern `id` **6120000000000011**. Recreate the objective in the destination editor and map references to the saved task IDs. See [fields and migration](https://github.com/UpperMoon0/Questweft/blob/feat/initial-implementation/docs/migration.md) for conversion examples and [ownership](https://github.com/UpperMoon0/Questweft/blob/feat/initial-implementation/docs/scopes.md) for link failures.

## More on Forge 1.16.5

The [pump, mill and saw chapter](../docs/evidence/1.16.5/README.md) uses a separate set of IDs. The dedicated fixture verified five tasks across three quests for the owner and zero progress for the rival. No clients connected during that run.
