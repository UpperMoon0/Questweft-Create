# Committed output on NeoForge 1.21.1

[Example FTB task fragments](../examples/committed-output.snbt) use LINKED scope. Link the source-side pump or pipe for a transfer, the millstone or saw for processing, and the controller between the wheels for crushing. Use an area containing the controller if it cannot be targeted directly. Open all tasks before starting the machines if the same work should count toward each goal.

* `questweft_create:fluid_transfer` counts mB a destination accepted during an executing Create fill. A partial fill contributes only its accepted amount. Direct returns to the same source position, simulation and rejected fills contribute zero. This measures gross flow. Recirculating through multiple tanks can earn repeated transfer credit.
* `milling`, `cutting` and `crushing` count completed operations. The output filter tests the first positive result slot. `questweft:item_production` counts all matching units stored by those operations, including rolled secondary outputs. The mill subtracts prior contents. Saw and crushing recipes clear the workspace before adding results. Input items with crafting remainders are conservatively excluded from these yield calculations. A completed operation with no stored product can still advance an unfiltered operation task.
* A deployer can return the original container when every output fails its roll. A result matching the input's crafting remainder cannot satisfy a deployment product filter. Splashing and haunting use the same guard. A discarded ground entity is never a fan result. Ambiguous recipes that deliberately produce the same container are excluded.
* A final assembly, its machine operation and its product evidence share a token. An already open task can progress. A dependent task unlocked by the operation waits for subsequent work.

## Reproduce

Use Java 21, NeoForge 21.1.240, [Create 6.0.10-280](https://maven.createmod.net/com/simibubi/create/create-1.21.1/6.0.10-280/create-1.21.1-6.0.10-280-sources.jar) (ac0c444), FTB Quests 2101.1.42, Library 2101.1.41 and Teams 2101.1.12. Set REPO to the file URI of a local Maven repository containing Questweft 0.0.1 with Processing.registerOutput and ResourceEvents.producedBatch. From the repository root with cached dependencies and a disposable GameTest world, run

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
