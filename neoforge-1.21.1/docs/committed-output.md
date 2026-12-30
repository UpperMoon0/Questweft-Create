# Committed output on NeoForge 1.21.1

[Example FTB task fragments](../examples/committed-output.snbt) use LINKED scope. Link the source-side pump or pipe for a transfer, the millstone or saw for processing, and the controller between the wheels for crushing. Use an area containing the controller if it cannot be targeted directly. Open all tasks before starting the machines if the same work should count toward each goal.

* `questweft_create:fluid_transfer` counts mB a destination accepted during an executing Create fill. A partial fill contributes only its accepted amount. Direct returns to the same source position or handler, simulation and rejected fills contribute zero. This measures gross flow. Recirculating through multiple tanks can earn repeated transfer credit.
* `milling`, `cutting` and `crushing` count completed operations. The output filter tests any positive result slot. `questweft:item_production` counts all matching units stored by those operations, including rolled secondary outputs. The mill subtracts prior contents. Saw and crushing recipes clear the workspace before adding results. Input items with crafting remainders are conservatively excluded from these yield calculations. A completed operation with no stored product can still advance an unfiltered operation task.
* A deployer can return the original container when every output fails its roll. A result matching the input's crafting remainder cannot satisfy a deployment product filter. Splashing and haunting use the same guard. A discarded ground entity is never a fan result. Ambiguous recipes that deliberately produce the same container are excluded.
* A final assembly, its machine operation and its product evidence share a token. An already open task can progress. A dependent task unlocked by the operation waits for subsequent work.

## Reproduce

Use Java 21, NeoForge 21.1.240, [Create 6.0.10-280](https://maven.createmod.net/com/simibubi/create/create-1.21.1/6.0.10-280/create-1.21.1-6.0.10-280-sources.jar) (ac0c444), FTB Quests 2101.1.42, Library 2101.1.41 and Teams 2101.1.12. Set REPO to the file URI of a local Maven repository containing Questweft 0.0.1 with Processing.recordRecipeBatch and ResourceEvents.producedRecipeBatch. From the repository root with cached dependencies and a disposable GameTest world, run

```sh
./gradlew --offline --max-workers=1 -PquestweftMaven="$REPO" :neoforge-1.21.1:build
./gradlew --offline --max-workers=1 -PquestweftMaven="$REPO" -PcreateGameTests :neoforge-1.21.1:runGameTestServer
```

To reproduce the failure, in a separate disposable checkout of 20704a7 restore only the three changed main Java sources from its parent. Keep the new GameTest. It supplies a deterministic failed or successful roll to Create's native BeltDeployerCallbacks.activate and captures the handler outputs. Before the fix the failed roll physically returned one bucket, logged `CREATE_DEPLOY success=false returned=1 bucketCredit=1 diamondCredit=0` and failed finalAssemblyAndCrafter. This is a native callback test with an instrumented belt handler. No player built a deployer line during this test.

## Recorded run

The adapter sources in 20704a7 passed 29 JVM tests and 9 dedicated GameTests. The powered saw stopped, reconnected and reversed with one cut. The mill ran at two speeds with a stop, invalid input and blocked output. A full inventory of 64-item stacks can still allow Create to consume wheat without storing flour. The test checks actual yield separately. Random rolls vary. An earlier run produced 15 flour and 5 seeds, with all 20 credited. The run below rolled no seeds. The pump pushed through a partial destination fill. The fixture sets up links programmatically and does not exercise arbitrary loops or chunk crossings.

```text
CREATE_DEPLOY success=false returned=1 bucketCredit=0 diamondCredit=0
CREATE_DEPLOY success=true returned=1 bucketCredit=0 diamondCredit=1
CREATE_PUMP rpm=-16.0 blocked=0 partial=13 total=321 lava=0 rival=0
CREATE_SAW operations=1 shafts=6 locked=0 units=6 rival=0
CREATE_MILL rpm=16/0/-128 no_recipe=0 full_yield=0 flour_ops=12 flour=17 seeds=0 credited=17 rival=0
CREATE_CRUSH input=16 ops=1 sand=16 all=18 rival=0
[03:46:03] [Server thread/INFO] [minecraft/GameTestServer]: All 9 required tests passed :)
BUILD SUCCESSFUL in 52s
5ed9ad52a497004d9aa4355c876d94229af7bb7e20110b58e048e19b8f97ed39  questweft_create-neoforge-1.21.1-0.0.1.jar
74593ad858af75ff17fb29929b22ca03bbed75d73c92368976c12fefef151e06  questweft-neoforge-1.21.1-0.0.1.jar
```

## Branched pumps and same-volume returns

Revision 8cc778c adds two powered layouts to the same test command. Replace the single sink with a tee leading to two full tanks. Add 4 mB at the source and free 1 mB in each receiving tank. Both accept 1 mB from a single drain. A parallel task gains 2 mB, a 1 mB prerequisite completes and the newly unlocked task stays at zero. Free 1 mB at each sink again. The next drain advances the parallel task to 4 mB and the dependent task to 2 mB.

Next, build a vertical pump between two closed elbows on different faces of one three-block-high tank. Link both elbows. Check that the ports expose the same handler, that both have complete nonempty flows and the tank retains all 512 mB. The linked task stays at its earlier 325 mB total. The same loop also earned zero in the pre-guard control on 67c7ce8. That observation alone does not prove a successful same-handler fill. The explicit guard also excludes accepted fills when the destination is the exact source handler. Separate wrappers around a shared inventory and longer loops through multiple handlers may still count.

With the same core and versions as above, 29 JVM tests and all 9 dedicated GameTests passed. Selected results and runtime digest follow.

```text
CREATE_PUMP rpm=-16.0 blocked=0 partial=13 total=321 lava=0 rival=0
CREATE_SPLIT sinks=2 open=2/4 dependent=0/2
CREATE_LOOP ports=2 shared=1 stored=512 extra=0
[03:59:22] [Server thread/INFO] [minecraft/GameTestServer]: All 9 required tests passed :)
BUILD SUCCESSFUL in 1m 12s
35a0b03dd4de66ada8f8cbcfc8e11a4889b8668cff4d2f5f3325c554a98c0a9a  questweft_create-neoforge-1.21.1-0.0.1.jar
```

## Powered basin and partial quest unlocks

Revision 81cf211 uses core Processing.registerWithoutRecipe. Mechanical crafting, washing, smoking, blasting, haunting, draining, filling, package pickup and unpacking have no reliable recipe ID at their commit point. The test checks that all nine declare this limitation and that milling keeps its recipe filter.

For the [basin example](../examples/basin.snbt), link the mechanical press two blocks above a basin. The example selects gravel and andesite for compacting and an iron nugget and andesite alloy for mixing. These filters require the newer basin support described below. For older 81cf211 builds, leave both item filters blank. Supply two flint, one gravel and 99 mB lava. The press turns at 16 RPM without completing. Add 1 mB to reach the required 100 mB. The press consumes the inputs and deposits one andesite. Replace the operator with a linked mixer. Move that andesite back to the input, add an iron nugget and drive the mixer by a cogwheel. At 16 RPM it stays idle. At 128 RPM it makes one andesite alloy. The test uses real recipes and machine timing. It moves the andesite and relinks the operator programmatically. A zinc recipe task and a separate team's tasks stay at zero.

For the mill, a quest with the FTB all_started dependency becomes eligible after the first partial increment toward 100 operations. The old core add56c8c credited the same batch to the dependent task (open=1, dependent=1). With the updated core the already open task counts every product. The dependent task counts only later batches. Random yields differ from the first run. Use the build and GameTest commands above. The updated run passed 29 JVM tests and all 9 GameTests.

```text
CREATE_STARTED operations=1 open=3 dependent=0 unlocked=true
CREATE_BASIN lava=99/100 compact=0/1 mixerRPM=16/128 mix=0/1 alloy=1 wrong=0 rival=0
CREATE_NEXT initial=3 open=23 dependent=20
[04:16:06] [Server thread/INFO] [minecraft/GameTestServer]: All 9 required tests passed :)
BUILD SUCCESSFUL in 1m 5s
73e8d635852f312cefc2e0cf17f74a7e8998d0b4fd56d3ec4f0f28992f1c3232  questweft_create-neoforge-1.21.1-0.0.1.jar
bdcf85076ab6590ad592c31e430f97f1a7a096b4672cbdb445ac7df368f16f77  questweft-neoforge-1.21.1-0.0.1.jar
```

## Recipe identity and batch filters

For current builds, a machine holding a recipe across a data reload retains its recipe ID. The adapter uses weak identity keys so old recipes may be collected when machines and the recipe manager release them. A second holder ID for the same object permanently makes that object's ID ambiguous. Registering the original ID again cannot resolve the ambiguity. The map is cleared at server shutdown. This matters for [Create's millstone](https://maven.createmod.net/com/simibubi/create/create-1.21.1/6.0.10-280/create-1.21.1-6.0.10-280-sources.jar), whose tick method skips a recipe lookup while the cached recipe continues matching.

For mixing and compacting, select any one item actually consumed and any one item actually produced. Blank fields accept any material, including an absent item side on a fluid recipe. Leave an item field blank if only fluids are on that side. An explicit item filter then has no possible match. The generic item picker does not infer compatible items from the recipe ID. Recipe IDs are optional for basin tasks and unavailable for mechanical crafting. Mechanical crafting uses the terminal grid's real consumed items and the result before containers are added.

The [basin hook](../src/main/java/dev/nstut/questweft/create/mixin/BasinRoll.java) captures Create's executing extractions and original roll, including secondary results. Only a successful operator call publishes the batch. Matching a batch earns one operation even when several stacks match. A parallel `questweft:item_production` objective gets the matching item count. Returned containers are excluded. The task and its production event share the same completion token. An unsuccessful roll can still earn an unfiltered operation if Create finishes the recipe.

The [server tests](../src/gameTest/java/dev/nstut/questweft/create/MillstoneGameTest.java) write the configured objectives to NBT and create fresh tasks from that data before any work. These are server serialization checks. They do not drive an editor client. The [basin recipe](../src/gameTest/resources/data/questweft_create/recipe/basin_trial.json) and [crafter recipe](../src/gameTest/resources/data/questweft_create/recipe/crafter_trial.json) exist only in the GameTest profile. Create 6.0.10 produced no empty bucket in the basin. The mechanical crafter test separately checks the physical bucket remaining in a committed grid. Its initial single-cell grid is restored programmatically. The [optional integrations](../../tools/optional-1.21.1/README.md) require two extra mods and a test tier.

The depot test supplies powdered obsidian, waits at 499 mB lava, adds the final mB, checks the first assembly step and replaces the spout with a motor-driven press. Both presses and the final sturdy sheet are counted. An independent water bucket trial is followed by a depot press and a ground press. The fan trial sets speed and ticks Create's real air current against item entities. It covers smoking, washing, haunting and blasting with actual item conversion. This does not exercise a continuously built belt line or player placement.

### Combined dedicated run

The standard build passed 30 JVM tests. The dedicated GameTest profile with both optional mods and one test tier passed all nine tests. The two reloads below ran on the Minecraft server with 9 and 5 wheat still in the mill. Each replaced the registered recipe object without losing the cached one. An ambiguous object with two different holder IDs stayed unresolved after a repeated first ID. Selected output and SHA-256 values follow. Secondary yields and horse RPM may vary.

```text
CREATE_FAN mode=washing output=minecraft:obsidian units=2 ops=1 wrong=0 rival=0
CREATE_FAN mode=haunting output=minecraft:soul_sand units=2 ops=1 wrong=0 rival=0
CREATE_FAN mode=blasting output=minecraft:iron_ingot units=2 ops=1 wrong=0 rival=0
CREATE_CRAFTER log=1 ops=1 planks=4 wrong=0
CREATE_CRAFTER_BATCH sticks=2 buckets=1 ops=1 units=2 returned=0
CREATE_DEPLOY success=false returned=1 bucketCredit=0 diamondCredit=0
CREATE_DEPLOY success=true returned=1 bucketCredit=0 diamondCredit=1
CREATE_DEPOT water=999/1000 filled=0/1 depotPress=1 worldPress=1 rival=0
CREATE_ADDONS tiers=true horses=true
CREATE_ASSEMBLY lava=499/500 fill=1 presses=2 sheet=1 wrong=0 rival=0
CREATE_TIERS id=createtiers:wefttest rpm=16.0 matched=16 wrong=0 rival=0
CREATE_BASIN lava=99/100 compact=0/1 mixerRPM=16/128 mix=0/1 alloy=1 wrong=0 rival=0
CREATE_HORSE arms=1 rpm=10.0 progress=1 rival=0
CREATE_HORSE_DETACH rpm=0 progress=0
CREATE_BASIN_BATCH bricks=2 sticks=3 buckets=0 secondary=1 stickUnits=3 total=12 returned=0 diamonds=7/7 wrong=0
CREATE_MILL_RELOAD tick=835 operations=3 input=9 retained=true
CREATE_MILL_RELOAD tick=916 operations=7 input=5 retained=true
CREATE_MILL rpm=16/0/-128 no_recipe=0 full_yield=0 flour_ops=12 flour=18 seeds=4 credited=22 rival=0
CREATE_CRUSH input=16 ops=1 sand=16 all=17 rival=0
[04:59:51] [Server thread/INFO] [minecraft/GameTestServer]: All 9 required tests passed :)
BUILD SUCCESSFUL in 3m 49s
78c4aec6a52c51efaaa75a5c00c4836ecb70feb24722ed222c5a2f82b2bef9f7  questweft_create-neoforge-1.21.1-0.0.1.jar
daf46a56fe4f570eae8ba302ed486c71a83ff9b32fba90d9ed73f787414c8560  questweft-neoforge-1.21.1-0.0.1.jar
```

### Steam, moving load and twin deliveries

The base Create GameTest profile above ran again with the same production sources.
In `interruptedShaftProduction`, a coal-fed blaze burner heats a four-tank boiler.
A dry control stays still. Supplying water through the tank capability drives
a shaft and a mechanical bearing moving one oak plank. The test samples the
bound and rival teams, disassembles, then checks the restored plank and zero
shaft speed and credit after water cutoff.

`scheduledDelivery` advances a scheduled native train on a programmatically
constructed graph with an assembled carriage. A 40-tick pause leaves position
and credit unchanged. Two identical parcels of three bread each pay once
apiece. A misaddressed parcel remains aboard and a repeat transfer cannot
replay consumed parcels. This does not exercise laying the track by hand,
unloading the route or restarting the server during transit.

```text
CREATE_MAIL paused=40 identical=2 wrongRemaining=1 credited=6 rival=0
CREATE_STEAM tanks=4 heat=1 water=50.0 engines=1 rpm=-64.0
CREATE_BEARING steam=64 level=1 attached=1 moving=1
CREATE_SAW operations=1 shafts=6 locked=0 units=6 rival=0
CREATE_CUTOFF rpm=0 stopped=0 restored=1 rival=0
CREATE_ADDONS tiers=false horses=false
CREATE_MILL_RELOAD tick=835 operations=3 input=9 retained=true
CREATE_MILL_RELOAD tick=916 operations=7 input=5 retained=true
CREATE_MILL rpm=16/0/-128 no_recipe=0 full_yield=0 flour_ops=12 flour=19 seeds=3 credited=22 rival=0
CREATE_CRUSH input=16 ops=1 sand=16 all=18 rival=0
[05:13:38] [Server thread/INFO] [minecraft/GameTestServer]: All 9 required tests passed :)
BUILD SUCCESSFUL in 1m 39s
```
