# Create objectives on Forge 1.20.1

## #2 · Configuration and limits

The examples use the `questweft_create:` namespace. Install the matching 0.0.1 core with item-unit and fluid quantity support. Choose Linked scope and link each machine to one team. Use the same recipe ID on an operation task and its item objective to compare a batch with the items made.

| Task | Example | What advances it |
|---|---|---|
| `cutting` | Recipe `create:cutting/andesite_alloy`, count 1 | One completed saw batch |
| `cutting_output` | Same recipe, output `create:shaft`, count 6 | Items stored in the first result slot. Inputs with a container remainder are excluded because that slot can hold the remainder. |
| `milling` | Recipe `create:milling/wheat`, count 16 | Wheat consumed for completed batches |
| `milling_output` | Same recipe, output `create:wheat_flour`, count 16 | First distinct item actually accepted per batch, including additional rolls of that item |
| `milling_extra` | Same recipe, output `minecraft:wheat_seeds`, count 1 | Second distinct item accepted in roll order. Later types and container returns are excluded. |
| `assembly_output` | Set recipe to the parent sequenced assembly ID | Units of a final rolled result recognized by stack identity on the existing supported commit paths |
| `pumped_fluid` | Output `minecraft:water`, count 500 | Executed fill in mB with a linked mechanical pump directly between two different Create tank controllers |
| `sources`, `consumers` | Minimum 1, bind any network member | Count positive source or stress coefficients in the loaded network. An overloaded network can retain both counts. |

The direct pump layout excludes runs through arbitrary pipes, shared controllers and simulation. Moving fluid back later with another setup is another transfer. A throughput goal cannot establish unique production. For millstone recipes that can miss the first result roll, the first accepted product can vary. Use exact output filters.

The [upstream review](../../upstreams.md) links Create 6.0.8. The measurements use the pinned binary's `FluidNetwork.tick`, `MillstoneBlockEntity.process`, `SawBlockEntity.applyRecipe` and `KineticNetwork`. Train delivery requires the existing destination postbox and matching address. The graph, schedule and ports in the [fixture](../../../forge-1.20.1/src/gameTest/java/dev/nstut/questweft/create/RailGameTest.java) are constructed in code.

## #3 · Reproduction

Base revision 7e01f8b plus the Forge changes in this evidence commit. Forge 47.4.21 on Minecraft 1.20.1, Java 17, Create 6.0.8-289 slim, Ponder 1.0.91, Flywheel 1.0.5, Registrate MC1.20-1.3.3, MixinExtras 0.4.1, Architectury 9.2.14, FTB Library 2001.2.13, Teams 2001.3.2 and Quests 2001.4.22. Use a disposable flat GameTest directory with the EULA accepted and a local Maven repository containing the matching Questweft build. Run from the repository root.

### Import the workshop

Copy [create_sawmill.snbt](examples/chapters/create_sawmill.snbt) into `config/ftbquests/quests/chapters/` before starting the server. Back up the quests and check that IDs starting with `5C200100000000` are free. Link a powered mechanical saw to your team and set its output filter to shafts. Feed two andesite alloys in separate batches. The first batch completes the six-shaft order. A second cut advances the newly unlocked batch task.

### Run the checks

```sh
wd=forge-1.20.1/build/run-gameTestServer
if test -e "$wd"; then mv "$wd" "$wd-$(date +%s)"; fi
mkdir -p "$wd/config/ftbquests/quests/chapters"
cp docs/evidence/1.20.1/examples/chapters/create_sawmill.snbt "$wd/config/ftbquests/quests/chapters/"
# Only after accepting the Minecraft EULA
echo eula=true > "$wd/eula.txt"
./gradlew -p forge-1.20.1 -PquestweftMaven="$REPO" --max-workers=2 \
  -PcreateGameTests test runGameTestServer -x downloadAssets
```

The [initial production run](production.log.txt) passed both required tests. The crank stalled with the press and saw sharing its shaft, then recovered after replacing the press with a shaft. The motor-driven saw paused across disconnection and produced six shafts from one alloy. A separate pump moved 500 mB of water. Wrong-resource filters and the rival team stayed at zero. After the invalid ingredient and blocked buffer checks, 16 wheat yielded 27 flour and four seeds. The wheat recipe rolls two bonus flour and one seed independently. Verify the quest against actual stored quantities on each run, since the totals can differ.

The train was assembled from placed blocks with a blaze conductor and a spawned carriage. Three bread reached the matching postbox. A repeat attempt did not credit the consumed parcel. A manually constructed track route, interrupted train travel, production boilers and engines, stock links and gauges still need separate gameplay checks. The kinetic fixture disconnects a shaft while loaded. It does not establish chunk reload behavior.


## Review regressions

The [two-batch run](two-batches.log.txt) loaded both workshop quests. The linked saw produced six shafts and advanced an already open cutting task to one, leaving the dependent task at zero. On the next batch the two tasks reached two and one respectively. The rival team stayed at zero.

The test-only `failed_milk_roll` recipe consumes a milk bucket with a zero-chance diamond roll. One empty bucket appeared in the mill inventory. Both an unrestricted output task filtered to this recipe and a bucket-specific task stayed at zero. `MillstoneBlockEntity.process` calls `List.forEach` for rolled products before returning the container. The hook counts inventory gains during that loop only. Saw, crusher and both pressing paths conservatively exclude ambiguous products for container-bearing inputs.

The [remainder fixture](../../../forge-1.20.1/src/gameTest/java/dev/nstut/questweft/create/RemainderChecks.java) invokes `BeltDeployerCallbacks.activate` on a placed deployer and `AirCurrent.tickAffectedHandlers` on a placed fan. It supplies test transport handlers and sets the fan input to the final processing tick. The Forge Create 6.0.8 implementation of `RecipeApplier.applyRecipeOn(Level, ItemStack, Recipe, boolean)` appends `getCraftingRemainingItem()` when the boolean argument is true. Both the deployer and `AllFanProcessingTypes.SplashingType.process` pass true. The hooks compare against the original ingredient before publishing. A zero-chance milk recipe must produce only a bucket and advance neither a bucket-specific nor an unrestricted objective. A guaranteed diamond from a water bucket must still advance the unrestricted task while leaving the bucket task at zero. The fan's ground and belt paths share the same container check.

The core `questweft:item_production` counter receives the mill's whole accepted batch, including secondary products. Saw and crushing-wheel events use the retained outputs in slots 1 onward and omit inputs that can leave containers. Each batch uses its original operation token for all counters, including assembly. The pump accepts only a direct source and destination with distinct inventory handlers.

The mill uses `lastRecipe` and the basin uses `currentRecipe`. Either object can remain in use after a datapack reload replaces the recipe manager's list. The server retains a weak identity mapping for each registered recipe while the old object remains reachable, then clears all mappings on shutdown. Mixing and compacting share the mapping. The combined server soak used a pre-batch-reporting build with the weak recipe map (SHA-256 `f13e7c390a01c6394474727fabd360c75acad9e9c71076af2b117df5d02cc411`). After five saves and datapack reloads, the lead measured 23 gravel and 60 iron against 23 and 60 operation credits at tick 6049, with zero rival progress.

### Optional development profile

Use the released Forge JARs below for the second launch. Verify the originals before remapping. Do this only in a fresh GameTest directory with the example installed. In a normal installed pack use the original JARs.

| File | SHA-256 |
|---|---|
| create-tiers-forge-1.20.1-0.4.0.jar | `406fd11750aaa9dff7582f5bd1198e3ef6e3aa0a40ad7e0cf72a5c6b9c3c369b` |
| createhorsepower-forge-1.20.1-1.3.2.jar | `664d13ac4d3494411a0d223358004f8ec7b2a890069b6008bec75c3e6fba6ade` |

After the first launch, set `FART` to ForgeAutoRenamingTool 1.0.2-all, `SRG` to the Forge 1.20.1-47.4.21-srg JAR in ForgeGradle's cache, `CREATE` to the original Create 6.0.8-289 slim JAR and `INPUT` to the original mods directory. Prepare a new working directory as above and insert this step before Gradle runs.

The [development helper](../../../tools/forge-1.20.1/optional.sh) applies ForgeGradle's mappings, including the `level` and `player` field names on Horse Power's `GinBreakPacketMixin`. That mixin targets `ServerPlayerGameMode` without inheriting its class. The unaugmented remapper leaves `f_9244_` and `f_9245_` unresolved at launch. The helper writes only to the development build directory.

```sh
export INPUT FART SRG CREATE
bash tools/forge-1.20.1/optional.sh
```

The [full regression run](remainders.log.txt) passed both GameTests. Each deployer and fan returned one bucket on a failed roll and credited zero wildcard and zero bucket objectives. Each guaranteed roll returned a bucket and a diamond, with one wildcard credit and zero bucket credit. The mill reloaded datapacks at seven wheat and completed all 16, producing 21 flour and three seeds. The test also required 24 items for unrestricted core production and three for seed-only production. The first and second saw batches credited the dependent core production task zero and six respectively.

The base logs use the original chapter filename `weft_sawmill`. The example and test now use `create_sawmill` to avoid a collision when importing the AE2 workshop in the same pack. The chapter, quest and task IDs are unchanged.

The [optional profile](optional.log.txt) passed both GameTests with both add-ons installed. Create Tiers starts with zero tiers in this installation. In this disposable test the upstream `GameTestSupport.ensureAttachmentTier()` registered its material. The test attached it to a regular shaft via `IAttachedTierBlockEntity.setAttachedTier`. The metric read 16 RPM only for `createtiers:gametest_attachment` and rejected an unrelated material. A placed empty horse crank gave no worker credit. A working animal and its fatigue cycle remain untested. Both task types were absent on the base profile. The renamed workshop progressed from 6/0 to 6/1.

## Unsupported selectors

With the matching core that provides `EditorRules.noRecipe`, ten event types clear an obsolete recipe ID when loading a chapter or syncing a task. These events have no stable recipe identifier. Washing, blasting, smoking, haunting, draining, filling, package pickup and unpacking retain the observable item input. A pump has only a fluid and a mechanical crafter reports the finished grid result, so both also remove stale input items. Deployer operations retain their recipe and input. Output selectors and counts are preserved. Back up older chapters before saving changes.

The [selector regression](filters.log.txt) passed 2/2 GameTests with both add-ons. All ten event types and the deployer control passed NBT and packet round trips. The actual pump moved and credited 500 mB despite obsolete recipe and item selectors. A stale washing recipe no longer blocked the guaranteed diamond. The regular build passed all 29 JUnit checks.

## Forge workshop and power checks

Use the same Forge and Create pins and the GameTest commands above. Install the two remapped development add-ons for the optional horse and tier checks. The [workshop](../../../forge-1.20.1/src/gameTest/java/dev/nstut/questweft/create/WorkshopChecks.java) and [power checks](../../../forge-1.20.1/src/gameTest/java/dev/nstut/questweft/create/PowerChecks.java) run inside `interruptedShaftProduction`. The isolated teams share the same disposable server.

### Item quantities

Mixing and compacting operations retain the recipe selector only. On chapter or wire load, the matching core clears stale input and output values for these two IDs, while retaining the recipe and target. Back up existing chapters before saving. For item-based goals use `mixing_output` or `compacting_output` on a basin retaining products. Use the full operation for fluid-only recipes or a basin with a side chute.

The operation uses the unsuffixed name. Add `_output` to count the items described below instead. Both tasks see the same operation token. Bind the operating machine, not its support block or adjacent inventory.

| Machine | Filter example | Quantity |
| --- | --- | --- |
| `crushing` | `create:crushing/gravel`, output `minecraft:sand` | First stored result. The separate core production objective can total all stored results, including random byproducts. |
| `world_pressing`, `belt_pressing` | Gold ingot to `create:golden_sheet`, iron ingot to `create:iron_sheet` | Primary result of a completed press |
| `deploying` | Select the produced item, such as a diamond in the GameTest recipe | Primary result. A returned container alone is excluded. |
| `filling` | Empty bucket to `minecraft:water_bucket` | Filled items after spout commit |
| `mechanical_crafting` | `minecraft:oak_planks` | Finished grid stack. The recipe ID and individual ingredients are unavailable at this hook. |
| `compacting`, `mixing` | Flint to andesite, then andesite to alloy | First distinct net increase retained in basin output slots. Input matches the first consumed slot. The core production objective can count all retained products. |

For basin operations, items ejected directly to an adjacent inventory have no measurable gain in the basin. Inputs with container remainders also suppress item counts. Use the operation with recipe alone for either case. A failed application credits nothing. Output quantities never come from an extra recipe roll.

The spout and drain checks use placed block entities with a test transport handler and their own processing ticks. The press checks invoke Create’s world and belt handlers, including simulation. The mechanical crafter resumes a saved, assembled one-cell grid and runs recipe resolution and crafting ticks. This exercises the result commit, without a physical multi-crafter feed. The train assembles a carriage and uses an isolated graph with configured stations and postboxes. Building a player route through station UI remains a separate manual check.

### Infrastructure

`loaded_members` counts currently loaded members of one initialized kinetic network. Reading a stale tile fails after a replacement. `moving_actors` counts actors on a running, unstalled bearing contraption. `boiler_water` reads the boiler’s water supply when an engine is attached. `active_panels` requires an active panel with a filter. `satisfied_panels` additionally requires a positive target and an available network. `flowing_faces` counts interfaces showing both flow and pressure. This indicates a live flow state, while `pumped_fluid` measures accepted transfers in mB.

## Powered basin regression and workshop results

The [base server log](assembly9.log.txt) is from the disposable Forge profile without optional add-ons and uses a matching core with `EditorRules.recipeOnly`. The regular build and all 29 JUnit checks passed. The tested reobfuscated adapter has SHA-256 `69a2729c9feba8314fb66906ecf1f03c4cdd5e8f5cd21dd9e6b0bfc683205459`.

* Set impossible item selectors to diamond and emerald, then load, save and reopen each linked, one-operation basin task. Both item fields clear in NBT and on the wire. The recipe and count survive. The test checks provider metadata for recipe, input and output support. This is a server-side check of the editor rules.
* Supply two flint, one gravel and 99 mB lava. The press stays idle until 100 mB. It consumes the inputs and creates one andesite. Feed the actual result into the basin with one iron nugget, replace the press with a mixer and run at 16 then 128 RPM. Both the completed task flag and progress equal one for each machine. The wrong recipe, wrong ingredient and rival remain at zero.
* Two powered crushing wheels convert 16 gravel in one operation. Compare all stored products with the core item total on each run. Random bonus flint changes the sum. The fixture separates crusher drops from the basin so the press cannot receive extra flint.
* The burner heats a four-block tank stack supplying one engine. Water flows in at 20 mB per tick, the shaft reaches 64 RPM and removing the engine stops credited generation. One stock link supplies a panel with target eight iron and 16 in storage. Emptying the barrel clears satisfaction.
* Removing a shaft splits a three-member network and rebuilding restores it. A separate motor and shaft run in a ticketed chunk 512 blocks away. Removing its ticket unloads the chunk. A stale probe cannot reload it and the reloaded shaft reads 16 RPM. A bearing carries one drill actor and disassembles before shaft replacement.
* A scheduled train waits 40 ticks before departure. Two parcels contribute one and two loaves. A parcel for another destination stays aboard. Repeating the mail transfer after resetting progress cannot replay consumed parcels. The graph and ports are fixtures. This check does not cover player-placed track.

## Multi-outlet fluid transfer

Set `questweft_create:fluid_transfer` to linked scope, output `minecraft:water` and count 1000 for one bucket of throughput. Bind the Create inlet, meaning the pump or pipe touching the source, to the receiving quest team. No recipe or item input selector applies. This complements the narrower `pumped_fluid` task, which still requires a pump directly between two different tank controllers.

Create 6.0.8 calls `IFluidHandler.fill` for each destination in `FluidNetwork.tick`. The [hook](../../../forge-1.20.1/src/main/java/dev/nstut/questweft/create/mixin/PumpDelivery.java) sums positive accepted quantities from executed fills in that source tick. Simulations, rejections, identical handler objects and transfers back to the source position are excluded. Both counters share one token, so different outlets cannot advance a task newly unlocked by the same drain. A later transfer between different handlers is new throughput. This cannot establish unique fluid production or detect arbitrary third-party wrappers that obscure a shared store.

The [powered fixture](../../../forge-1.20.1/src/gameTest/java/dev/nstut/questweft/create/FlowChecks.java) starts with four mB available and two full sinks. Releasing one mB of capacity in each sink twice gives the open objective 0 → 2 → 4 and its dependent 0 → 0 → 2. A second pump circulates through two faces on the same three-block tank. Both pipes report complete flow, the shared store stays at 512 mB and the extra credit remains zero. The wrong fluid and rival team also stay at zero.

The [full profile](flow11.log.txt) uses the same commands with Create Tiers 0.4.0 and Horse Power CE 1.3.2 installed. It checks the attached tier and empty crank. A separate experimental direct attachment of a tamed horse did not keep a worker by tick 125 (`occupied=0`, 0 RPM). This does not verify sustained animal power or diagnose an upstream defect.

The serial regular build passed 29/29 JUnit checks after the 2/2 combined GameTests. The reobfuscated JAR including split delivery has SHA-256 `efa7d70fe0d2bb09eb064f2ecda864b0bd055d27f1b5416b4ccffd0dd995ddc0`. The earlier `a2210f5` build above contains the basin editor corrections and direct tank measurement only.
