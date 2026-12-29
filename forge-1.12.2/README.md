# Questweft Create for Forge 1.12.2

Use the unofficial [Create Legacy 0.2.0a](https://modrinth.com/mod/create-legacy/version/FLd6AfVl) build with MelonLib 1.2, MysticalLib 1.13.0 and client-side CTM 1.0.2.31. Both sides need Questweft 0.0.1, this adapter, Forge 14.23.5.2864, FTB Quests 1202.9.0.15, FTBLib 5.4.7.2 and Item Filters 1.0.4.2. Newer snapshots changed packages and the kinetic implementation. This adapter accepts only the verified stable API version.

## Authoring

Right-click your placed wheel with the Questweft Linker. In FTB Quests choose **Working water wheel**, MINIMUM 1, duration 6000. The wheel must generate rotation and turn continuously for five minutes at 20 TPS. For several linked generators choose LINKED, SUM and **Generator capacity (SU)**. One legacy water wheel with liquid underneath has a rating of 256 SU. A valid furnace flywheel rates 16,384 SU. Capacity alone does not establish rotation under load.

All task IDs start with `questweft_create:`. Leave filter blank or specify an exact block registry ID. Metadata variants share one registry ID.

| Task | Reading |
| --- | --- |
| rpm | Magnitude of local shaft speed in whole RPM |
| positive_rpm, negative_rpm | Magnitude in the specified direction, zero in the other direction |
| turning | 1 when the component has nonzero speed |
| generator_rpm | Absolute generated speed in whole RPM |
| capacity, stress, spare_capacity | Shared finite network supply, demand and unused capacity in whole SU |
| utilization | Demand as a whole percentage of positive finite capacity, including overload above 100% |
| members, overstressed | Shared network member count and actual overload flag |
| generated_su | Absolute generated RPM times the local capacity multiplier |
| consumed_su | Absolute actual RPM times the component's impact multiplier |
| water_wheel, flywheel | 1 when this generator has nonzero generated and actual rotation |
| bearing | 1 for an assembled rotating bearing |
| press_motion | 1 when press stroke progress is positive and the drive is turning |
| burner_ticks | Remaining fuel ticks, excluding locked burners |

Generator measurements support water wheels, hand cranks, fans and furnace flywheels. Flywheels and fans require their three-block neighborhood loaded to avoid loading chunks during checks. Readings round down to whole units. Press motion cannot establish recipe completion. Use `capacity` for network supply and `generated_su` for one generator. A linked network contributes once even with multiple endpoints. A reading requires a recent network update after subscription. Infinite sources disable finite capacity, spare capacity and utilization readings. The backport has no trains or packages.

## Fan operations

Link the fan and use `washing` or `cooking`. Pass the air current through water or a cooking catalyst to a depot with a valid input. The backport uses furnace recipes for cooking. It has no separate smoking, blasting or working haunting modes. One depot conversion counts once regardless of stack size. An output filter selects the first nonempty result. Leave recipe blank. Empty rolls and loose items do not qualify.

## Cutting

Link a mechanical saw, turn it in the positive direction at 64 RPM or faster, then right-click it with a valid ingredient. Choose `cutting`, input and optionally output. Leave the recipe ID empty. The backport processes one input per player interaction and credits the linked team when the result spawns and the saw consumes the input. A cancelled spawn can still cost the input upstream. It earns no credit.

## Milling

Link a millstone and select **Millstone operations** (`milling`). Leave recipe blank. An optional output filter matches the first slot that actually gained items in this operation. Use an unfiltered output to count rolls with no results. For quantities, use `questweft:item_production` on the mill. Each output slot contributes only newly made units, including secondary rolls. Install this adapter with the matching Questweft core providing `ResourceEvents.producedBatch`. One input consumption shares one operation token across all results and the milling operation. If that operation unlocks a dependent quest, the dependent quest must wait for the next operation. The backport rolls up to three results before consuming one input. A completed roll counts once even when no output appears. Item pickup and output transfers never count. See the [task matrix](../docs/tasks.md).

## Network timing

A generator reports its completed network calculation once it runs. The first subscription waits for that calculation. FTB Quests can sample before tile updates, so the reading may be one tick old. Older values expire. Linking two components in the same network counts the network once. Splits, merges and replaced members restart timed network conditions.

## Press operations

Bind the press and select `depot_pressing` for a depot or `world_pressing` for loose ground items. Use exact input and output item registry IDs and leave the recipe field blank. This backport exposes no stable recipe ID. A full depot or rejected ground spawn gives no credit. A successful operation counts once per consumed input. Use `press_motion` only to detect a moving press.

A Forge loading plugin instruments the three input consumption paths of the pinned press implementation. The transformer preserves the original item consumption and checks the actual spawn result for loose items. A structural mismatch skips instrumentation. The unit tests transform the mapped game class, verify its bytecode and exercise missing spawn evidence. Test the packaged plugin with other coremods in your pack.

## Development

Run `./gradlew --max-workers=1 build` here with JDK 8. The standalone build uses Gradle 5.6.4, ForgeGradle 3.0.197, MCP stable 39 and the pinned Questweft Maven artifact from `https://nstut.cloud/maven` or the staging override `-PquestweftMaven=file:///absolute/path/to/new-stage`. Use the reobfuscated jar in `build/libs`.

The [release-era source](https://github.com/Siepert123/create-legacy/tree/3d154348f256dbea7706e30fd27674c19220091c/create-legacy-mod) provides AbstractTileEntityKinetic.speed, capacityGoggleInfo and stressGoggleInfo. TileEntityWaterWheel and TileEntityFlywheel define generator checks, AbstractTileEntityBearing exposes assembly and TileEntityPress exposes the stroke counter. The released mod annotation adds a client CTM requirement absent in the source's development mode. The binary SHA-256 is `315fb3b2109ab44371766de5f37aeaa1d940e2e560cdfece1741387b34afe288`. An [integrated client check](../docs/acceptance.md) verifies crank-powered milling and shutdown. Dedicated multiplayer and editor acceptance remain separate.

For ForgeGradle development launches, the build selects the official Forge 2864 Side enum and collects the dependencies' FMLAT access rules. The normal mod jar includes neither the Forge enum nor dependency access rules.

## Import the wool chapter

For a new FTB Quests v9 book, copy [chapters](examples/chapters) into `config/ftbquests/normal/` while the server is stopped. In an existing book, check IDs 00c11201 through 00c11205 for collisions, copy just the 00c11201 directory and append its quoted ID to the existing chapters index. Link the millstone, keep it spinning at 16 RPM for ten ticks, and mill two wool. Four string are sufficient even when both bonus rolls miss. [Dedicated test and scope](../docs/evidence/1.12.2/README.md).
