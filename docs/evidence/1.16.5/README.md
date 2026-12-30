# Create workshop · Forge 1.16.5

## Play the chapter

Install Forge 36.2.42, Create 0.3.2g, Flywheel 1.16-0.2.4.52, Questweft and its Create adapter 0.0.1 with FTB Quests 1605.3.7-build.199 and dependencies. Back up the stopped server. Copy [0000000000763100.snbt](chapters/0000000000763100.snbt) into `config/ftbquests/quests/chapters/` without overwriting an existing chapter or reusing its IDs. Start the server. Use the Quest Linker on the working blocks for your team.

| Quest | Setup and outcome |
| --- | --- |
| Moving water | Place the pump directly between two tanks. Link the pump. Move 1,200 mB of water from one tank into the other. A full receiver stalls progress. On longer lines link the first fluid pipe touching the source. |
| From stone to gravel | Link a turning millstone. Supply two cobblestone and leave output space. One milling operation per cobblestone must produce two gravel total. |
| Six shafts | Link an upward-facing mechanical saw with the shaft filter. Feed one andesite alloy. The saw counts one cutting operation and six manufactured items. |

## Dedicated run for #2 and #3

Starting revision `85dc89c`, plus the Forge changes accompanying this evidence. The release module build passed 19 tests. The disposable build adds [FlowCheck.java](../../../tools/forge-1.16.5/acceptance/FlowCheck.java) to a temporary adapter copy. The fixture ran without Tiers or Horse Power CE. [Jar hashes](flow/mods.sha256), [server events](flow/events.txt) and [owner ledger](flow/7bbdb0b1-1967-335b-be5d-3c1a10fe3328.snbt) refer to the test build. Its adapter jar must stay out of packs.

The server loaded the three authored quests before the fixture added uncapped controls. The fixture placed physical blocks, populated tanks and input slots, linked endpoints and let upstream server ticks move and process resources. It used the offline UUIDs of WeftA and WeftB as separate team IDs. No clients connected. It compared quest progress with physical outputs every tick and checked the example completion flags for both teams.

* A 16 RPM creative motor and cog drove a pump at −16 RPM. Two endpoints shared a network identity. A full 8,000 mB receiver held credit at zero for 40 ticks. Removing the cog stopped rotation at 104 mB moved. Replacing it resumed movement. The tank gain and owner credit ended at 1,200 mB each, with zero lava and rival credit.
* A separate +16 RPM motor powered the millstone. It credited two operations and two gravel. The saw used its native 200-tick recipe duration and yielded one operation and six shafts.
* All five example tasks completed for the owner. The extra controls used 10,000-unit targets so excess credits could not hide behind a completed progress cap.

To repeat with a clean, EULA-accepted Forge template and a locally built matching core, use the repository root. The server template needs the dependency filenames in the hash list, excluding Questweft jars. Set `JAVA8` to the Java 8 home. Use a Gradle-compatible JDK for the build. Keep port 25718 free.

~~~sh
bash tools/forge-1.16.5/acceptance/run.sh "$server" "$new_directory" "$core_jar" \
  -Porg.gradle.java.installations.paths="$JAVA8" -PquestweftMaven="$local_maven_url"
~~~

## Source and limits

The [0.3.2g release](https://www.curseforge.com/minecraft/mc-mods/create/files/3536025) is authoritative. The following references point to the [release-era branch](../../upstreams.md). The hook tests also inspect the pinned binary.

* [FluidNetwork.tick](https://github.com/Creators-of-Create/Create/blob/dfe2f41b59d91bd9bbf11fb6bca7b260dc1c47fe/src/main/java/com/simibubi/create/content/contraptions/fluids/FluidNetwork.java#L176-L249) simulates and executes fills through the same call site. Only positive accepted execution amounts count, once per receiving fill. Gross throughput includes recirculation. It does not establish production, permanent delivery or a parcel identity.
* [KineticNetwork](https://github.com/Creators-of-Create/Create/blob/dfe2f41b59d91bd9bbf11fb6bca7b260dc1c47fe/src/main/java/com/simibubi/create/content/contraptions/KineticNetwork.java#L15-L57) tracks unloaded members separately from the live maps. See also [getSize](https://github.com/Creators-of-Create/Create/blob/dfe2f41b59d91bd9bbf11fb6bca7b260dc1c47fe/src/main/java/com/simibubi/create/content/contraptions/KineticNetwork.java#L190-L192).
* [Millstone insertion](https://github.com/Creators-of-Create/Create/blob/dfe2f41b59d91bd9bbf11fb6bca7b260dc1c47fe/src/main/java/com/simibubi/create/content/contraptions/components/millstone/MillstoneTileEntity.java#L121-L138), [saw output slots](https://github.com/Creators-of-Create/Create/blob/dfe2f41b59d91bd9bbf11fb6bca7b260dc1c47fe/src/main/java/com/simibubi/create/content/contraptions/components/saw/SawTileEntity.java#L326-L352) and [crusher output slots](https://github.com/Creators-of-Create/Create/blob/dfe2f41b59d91bd9bbf11fb6bca7b260dc1c47fe/src/main/java/com/simibubi/create/content/contraptions/components/crusher/CrushingWheelControllerTileEntity.java#L291-L314) distinguish retained output from rolls.
* The [block registry](https://github.com/Creators-of-Create/Create/blob/dfe2f41b59d91bd9bbf11fb6bca7b260dc1c47fe/src/main/java/com/simibubi/create/AllBlocks.java#L1089-L1105) includes the furnace engine and flywheel. This release has minecart couplings but lacks scheduled train stations, steam boilers, factory gauges and package logistics. See [version pins for both optional add-ons](../../upstreams.md#measurement-boundaries).

After the initial run, remaining live cases included overload, kinetic unload/replacement, engine and contraption operation, branched fluid lines, secondary output rolls, final sequenced assembly and the other individual processing families. Prior separate tests include [saw reconnection](../../acceptance.md) and [mill restart](https://github.com/UpperMoon0/Questweft/blob/8e92c79/docs/evidence/1.16.5/machines.md).

## Multiple outputs and prerequisites

Revision `bbdcda5` plus the changes here. Use a matching 0.0.1 core with `Processing.part`. The updated release module [passed 20 tests](tests.txt) with the packaging from `7e01f8b`. The [fixture](../../../tools/forge-1.16.5/acceptance/SplitCheck.java) places a millstone, saw and opposing crushing wheels. Its temporary data pack adds one two-output recipe per machine. No recipe files or fixture classes ship in a release. The actual machine handlers execute the recipes and update FTB team progress.

The first operation on each machine produced one gold ingot and two iron ingots. The first notified output completed the prerequisite. The parallel goal received three units and the newly unlocked goal stayed at zero. The second operation took the parallel goal to six and the dependent to three. The operation counter advanced once per recipe. The rival received zero throughout. [Server events](split/events.txt), [owner ledger](split/owner.snbt) and [loaded jars](split/mods.sha256) record the single-receiver run.

Several output slots can represent one completion. Each retained result has its own quantity claim and shares the operation's team and prerequisite snapshot. The fixture uses guaranteed secondary drops. Random secondary chances remain a separate test.

## Two receiving tanks

The current [runner](../../../tools/forge-1.16.5/acceptance/run.sh) repeats all three split-output tests with a branched line. A vertical pump draws from one tank and feeds a pipe with receivers to the north and south. Seal the unused sides. A trial with uncovered sides gave 8 mB of gross acceptance but only 5 mB in the two tanks, so those tank levels alone could not verify the full transfer.

With both receivers full (16,000 mB combined), credit stayed at zero. After clearing them, the first 8 mB drain put 4 mB in each tank. The prerequisite completed and the open goal gained eight. The newly unlocked goal received zero for both fills of that drain. Removing the cog stopped the pump at 104 mB. After restarting, the two tanks gained 1,200 mB in total, the open goal reached 1,200, the dependent reached 1,192 and the rival remained at zero. The fixture compares the source loss, destination gain and open progress every tick. The five playable goals completed again. See the [server events](branched/events.txt), [FTB ledger](branched/owner.snbt) and [jar hashes](branched/mods.sha256).

In the pinned Create binary, `FluidNetwork.tick` drains through either call at bytecode offsets 924 and 950 before distributing through the fill loop at 1171 and 1205–1208. The adapter groups executed fills within that invocation. An accepted fill measures gross flow. It cannot establish retention in a particular downstream tank in an arbitrary open system.

## Kinetics and partial prerequisites

Use `Q16_STARTED=true` with the [runner](../../../tools/forge-1.16.5/acceptance/run.sh) and a core with the partial-progress lock fix. In this mode the gate has a target of 1,000 and FTB checks `ALL_STARTED`. The saw, crusher and mill each advanced an already-open task and an incomplete prerequisite to 3, then 6. The dependent stayed at zero through both outputs of the first operation. It advanced to 3 on the second. Each operation count went from 1 to 2. The rival received zero. The branched pump and five example goals passed again.

The [kinetic fixture](../../../tools/forge-1.16.5/acceptance/KineticsCheck.java) turns a hand crank by code. Two shafts and one crushing wheel rotated at −32 RPM. Adding another wheel overloaded the network and stopped it. Removing that load and breaking the outer shaft left two members and disconnected the wheel. A fresh shaft restored the four members, then reversing the crank produced +32 RPM. A separate bearing moved one plank and returned to zero moving blocks after disassembly. This checks loaded topology. It does not exercise unloading.

See [server events](kinetics/events.txt), [FTB progress](kinetics/owner.snbt), [fixture hashes](kinetics/mods.sha256) and [release tests](kinetics/tests.txt). The release also accepts windmill bearings for bearing and moving-block selectors. This widening was unit tested after the fixture jar was built. The server used a mechanical bearing.

## Mixer, press and unsupported filters

Run with `Q16_BASINS=true` and the core that guards unsupported Create fields. The [basin fixture](../../../tools/forge-1.16.5/acceptance/BasinCheck.java) uses the stock Create 0.3.2g recipes `create:mixing/andesite_alloy` and `create:compacting/andesite_from_flint`. It powers a mixer at −32 RPM and a press at 16 RPM. Neither advanced with incomplete ingredients for 100 ticks. Adding the missing iron nugget and 100 mB of lava yielded one alloy and one andesite. Progress matched physical products every tick. The wrong recipe and second team stayed at zero. See [events](basins/events.txt), [jar hashes](basins/mods.sha256) and [owner save](basins/owner.snbt).

The same server separately gave the core matching synthetic inputs to exercise 13 stale fields across nine task types. Mixing and compacting reject input and output filters. Mechanical crafting and fluid throughput reject recipe and input filters. Washing, smoking, blasting, filling and draining reject recipe filters. Each type resumed tracking after clearing the fields. These checks test saved settings, independently of native machine coverage.

In the pinned Create jar, `BasinOperatingTileEntity.applyBasinRecipe` returns at bytecode offset 45 on failure. The adapter observes `getProcessedRecipeTrigger` at 47 on success. This supplies a recipe ID. It cannot name a single representative input or output. In `BasinRecipe.apply`, container returns at offsets 325 and 371 precede rolled results at 636 and output acceptance at 684. The task measures one completed operation, irrespective of how many stacks enter the basin.

## Four-loop cogwheel assembly

Run with `Q16_ASSEMBLY=true`. The [fixture](../../../tools/forge-1.16.5/acceptance/AssemblyCheck.java) feeds one andesite alloy to a depot beneath a rotating deployer loaded with four oak buttons. It transfers actual stacks between that depot and a powered saw, preserving the recipe NBT. Transfer is scripted. The unchanged Create `data/create/recipes/sequenced_assembly/cogwheel.json` controls the four loops and weighted final roll.

The first three cuts each produced an incomplete cogwheel and zero assembly progress. The fourth rolled 12 cogwheels. The team received four deployments, four cuts and one assembly. A different assembly selector and the rival remained at zero. The final item can vary across runs. See [server events](assembly/events.txt), [owner save](assembly/owner.snbt) and [jar hashes](assembly/mods.sha256).

## Native milling rolls, engine, depots and crafter

Run with `Q16_FACTORY=true`. The [fixture](../../../tools/forge-1.16.5/acceptance/FactoryCheck.java) uses 36 separately powered millstones and the stock `data/create/recipes/milling/wheat.json`. It compares all retained stacks with FTB credits every 50 ticks. This run produced 56 flour and four seeds from 36 wheat. The team received 36 milling operations, 56 flour and four seeds. The optional flour and seed rolls vary on subsequent runs.

A coal-fuelled vanilla furnace powered a furnace engine and flywheel. The flywheel reading was one. Separate powered lines earned one operation each for a depot press (iron ingot to sheet), spout (empty to water bucket), drain (water to empty bucket), fan smoking (potato to baked potato), mechanical crafting (oak log to planks), washing (black concrete powder to concrete) and blasting (iron ore to ingot). The empty spout earned nothing before receiving water. The crafter needs an adjacent cog, which drove this one at −16 RPM. The second team stayed at zero. See [events in that task order](factory/events.txt), [owner save](factory/owner.snbt) and [loaded artifacts](factory/mods.sha256).

## Recirculation

Run with `Q16_RECYCLE=true Q16_STARTED=true`. After the real pump transferred the original 1,200 mB of water, the fixture drained both receivers back into the source via their Forge capabilities. The net delivery returned to zero. The refill awarded no pump credit. A second powered pass of the same water increased gross transfer to 2,400 mB with just 1,200 mB retained. The dependent received 2,392 mB and the rival zero. See [events](circulation/events.txt), [owner ledger](circulation/owner.snbt) and [fixture jars](circulation/mods.sha256).

Use this objective for gross throughput. An executed second pass counts again. The return is scripted and the adapter does not identify individual fluid units. For a net storage requirement, measure receiver stock instead.

## Generator and network boundaries on 0.3.2g

The installed [3536025 jar](factory/mods.sha256) has SHA-256 `0384551c6a508d9a76fba101ca309c62419ee020d3fd57d5981a5b8411f0b6d4`. Source lines below are relative to [content/contraptions at dfe2f41](https://github.com/Creators-of-Create/Create/tree/dfe2f41b59d91bd9bbf11fb6bca7b260dc1c47fe/src/main/java/com/simibubi/create/content/contraptions), a release-era reference. The installed jar decides compatibility.

* Link the flywheel on a furnace engine. Under `components/flywheel/`, `engine/FurnaceEngineTileEntity.java` lines 18–38 derive speed from the furnace's lit state and modifier. `engine/EngineTileEntity.java` lines 93–97 pass speed and capacity to the wheel. `FlywheelTileEntity.java` lines 25–49 start a 40-tick stopping cooldown on zero input. The observed wheel can still turn after the furnace goes out. Its flag establishes rotation with generated speed, without proving current fuel use.
* `components/waterwheel/WaterWheelTileEntity.java` lines 54–73 sum signed face flows and apply the base speed only for nonzero flow. `components/structureMovement/bearing/WindmillBearingTileEntity.java` lines 40–48 derive signed speed from sail count and the configured sails per RPM. The windmill objective also requires a live, moving assembly. These paths were inspected in source. The furnace engine and mechanical bearing have direct server evidence above.
* `base/KineticTileEntity.java` lines 265–281 return zero actual speed on overload. `KineticNetwork.java` lines 178–192 multiply committed coefficients by absolute generated speed for capacity and absolute theoretical speed for load. A stalled network can therefore still show stress. Its size includes remembered unloaded members. Use `loaded_members` and `loaded_sources` to count only the entries in Create's live maps.
* `TorquePropagator.java` lines 14–39 key networks by world and ID and can create a missing network on lookup. [LegacyMetrics](../../../forge-1.16.5/src/main/java/dev/nstut/questweft/create/LegacyMetrics.java) instead reads the existing map for shared measurements. It requires an initialized network containing the clean linked tile and deduplicates by network object. A disconnected or dirty link cannot supply a fresh shared reading. The split and rejoin test above exercised loaded members only.

[Create Tiers 0.4.0](https://github.com/UpperMoon0/Create-Tiers/blob/c9cccacf8f41debfd5ac61775a4c3c43a4fa9ae5/settings.gradle#L15-L16) and [Create Horse Power CE 1.3.2](https://github.com/UpperMoon0/CreateHorsePower-CE/blob/768f0579c1e28a7eb82320cbd88b9e032c00cd6f/settings.gradle#L15-L16) each declare only Forge 1.20.1 and NeoForge 1.21.1. Neither pinned add-on provides a 1.16.5 module. Their specific objectives are unavailable here. The installed Create jar's `components/structureMovement/train` classes cover minecart controllers and coupling physics. There is no scheduled station, steam engine, boiler, package or factory gauge implementation in this pin. Use the generator and loaded network objectives for a 1.16.5 pack.
