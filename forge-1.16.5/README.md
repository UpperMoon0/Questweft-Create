# Questweft Create for Forge 1.16.5

Install the matching Questweft core, its FTB dependencies and Create 0.3.2g and Flywheel 1.16-0.2.4.52. This adapter is experimental. Use a separate test world. With a staged core, run `../gradlew build -PquestweftMaven=file:///absolute/path/to/new-stage -Pcore_version=0.0.1` from this directory.

The native tasks support team links and the core detection scopes. This target registers the following measurements.

- `questweft_create:loaded_members`
- `questweft_create:loaded_sources`
- `questweft_create:flywheel`
- `questweft_create:rpm`
- `questweft_create:positive_rpm`
- `questweft_create:negative_rpm`
- `questweft_create:turning`
- `questweft_create:generator_rpm`
- `questweft_create:generated_su`
- `questweft_create:consumed_su`
- `questweft_create:water_wheel`
- `questweft_create:bearing`
- `questweft_create:windmill`
- `questweft_create:overstressed`
- `questweft_create:capacity`
- `questweft_create:stress`
- `questweft_create:spare_capacity`
- `questweft_create:utilization`
- `questweft_create:members`

For five minutes of capacity choose capacity, threshold 16384 SU, duration 6000 ticks and minimum comparison. Link multiple shafts on the same network and the network still counts once. The shaft, generator, water wheel and bearing checks are local. Choose `generated_su` for source capacity or `consumed_su` for the load at theoretical speed. Choose `water_wheel` for a turning source wheel, `bearing` for a moving assembly or `windmill` for a generating windmill with an unstalled moving assembly. Enter a block ID to restrict eligible endpoints. A capacity reading alone can qualify while overstressed. Add a turning task when operation is required.

The read-only 0.3.2g adapter uses the cached currentCapacity and currentStress fields in KineticNetwork and the existing TorquePropagator networks map. Create includes retained unloaded contributions in this snapshot. Incompatible fields disable the network tasks. No recalculation or new network creation is requested.

## Processing and bearings

Choose a completed operation in the editor, link the operating machine and set the count. The optional recipe field accepts the exact ID from the recipe used by Create. For example choose `milling`, input `minecraft:wheat`, count 100. A stack processed in one callback counts once. A sequenced step is one operation. It cannot establish that the complete assembly succeeded.

| Task | Link | Item filters |
| --- | --- | --- |
| `milling` | Millstone | Input and first retained output |
| `cutting` | Upward-facing mechanical saw | Input and first retained output. Each consumed batch counts once. A failed roll may count as work with no output filter. |
| `mixing` | Mechanical mixer | Leave both blank |
| `compacting` | Mechanical press over basin | Leave both blank |
| `crushing` | Crushing controller | Input and first retained output |
| `world_pressing` | Mechanical press over loose items | Input. Output is available only when the original entity holds the new item |
| `belt_pressing` | Mechanical press over belt or depot | Input and first output |
| `deploying` | Deployer above belt or depot | Transported input and first result |
| `draining` | Item drain | Input and returned container. Leave recipe blank |
| `filling` | Spout | Input and first filled item. Leave recipe blank |
| `mechanical_crafting` | Terminal crafter | Output only |
| `sequenced_assembly` | Final spout, belt press or deployer | Last input, final result and parent recipe |
| `washing`, `smoking`, `blasting` | Encased fan | Input and first output, no recipe ID |
| `moving_blocks` | Mechanical or windmill bearing | State task. Counts contraption blocks during unstalled rotation |

Version 0.3.2g predates packages, trains, steam boilers and factory gauges. Keep those tasks in newer pack versions. The Mixins target this exact Create build. Recheck the callback tests before changing the dependency.

See the [powered saw check](../docs/acceptance.md) and [task matrix and examples](../docs/tasks.md) for input filters and rolling goals.

## Workshop and throughput

The [importable three-quest workshop](../docs/evidence/1.16.5/README.md) uses the core item production task for retained outputs from mills and saws. Crusher outputs and completed sequenced products also publish retained units. Each operation task counts one batch, including rolls without retained output when no output filter is set.

Choose `fluid_throughput` for gross mB accepted by a Create fluid network. Link the first pipe or pump touching the source and optionally filter by a fluid ID. Simulation and blocked fills earn nothing. Loops can count the fluid again. Choose `loaded_members` and `loaded_sources` to inspect the current kinetic maps without retained unloaded totals. Choose `flywheel` on a turning, generating flywheel.
