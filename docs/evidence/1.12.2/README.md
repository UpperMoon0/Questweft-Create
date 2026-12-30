# Forge 1.12.2 dedicated acceptance

Use a disposable Forge 14.23.5.2864 server with Zulu 8u514, FTBLib 2985811, FTB Quests 3156637, FTB Utilities 3157548, Item Filters 3003364 and the [module dependencies](../../../forge-1.12.2/README.md). Use the matching MIT 0.0.1 Questweft build. The saved hashes identify the exact artifacts. Set a flat world with seed 1122, view distance 3, server IP 127.0.0.1 and online mode false. The launcher checks the loopback properties, copies an accepted EULA, and uses a separate fresh world and configuration in an ignored directory. It runs one test JVM with two active CPUs and a 512–1300 MiB heap.

Set JAVA_HOME to the JDK, SERVER_ROOT to the prepared server directory, CORE_REPO to the absolute local Maven repository path and CORE_JAR to its reobfuscated core JAR. Use absolute paths. Run from the adapter checkout.

```bash
export JAVA_TOOL_OPTIONS=-XX:ActiveProcessorCount=2
(cd forge-1.12.2 && bash gradlew --no-daemon --max-workers=1 -PcoreRepo="file://$CORE_REPO" build)
bash tools/forge-1.12.2/run.sh
```

The [runner](../../../tools/forge-1.12.2/run.sh) compiles the test-only mod and remaps it against the build's own ForgeGradle classpath. The mod verifies the three task IDs imported from the [example chapter](../../../forge-1.12.2/examples/chapters), then installs independent test tasks with higher targets so that progress cannot saturate. Two server teams exercise attribution. No clients or paid accounts participate. The fixture places blocks directly and supplies input or energy. Client UI and survival placement are outside this check.

## Results on 85dc89c plus this change

13 JVM tests passed. The [server extract](mill.txt) uses Create Legacy 0.2.0a FLd6AfVl, MysticalLib 3483816 and MelonLib 6110523, without Horse Power or Create Tiers. The [fixture](../../../tools/forge-1.12.2/MillFixture.java) ran on port 25592. The main output was obstructed through tick 15. The crank drove the mill at 16 RPM, removal stopped rotation and replacement restored it. At tick 200 two wool yielded four main and three secondary string. The unrestricted and string-filtered operation totals both reached two. Item production reached seven. The fixture checked the physical ledger, zero stick credit and zero rival progress every tick.

An initial assertion comparing total units against only the first slot failed. Inspection of the three actual slots showed bonus string. The final assertion includes every slot. Bonus amounts vary between worlds. In the [pinned upstream](../../upstreams.md), `TileEntityMillstone.tick` obtains a result array, independently rolls three entries, writes the slots and shrinks the input. The injected hook snapshots before the draws and reports after consumption. It never rerolls the recipe.

This covers a real crank disconnect and reconnection. Multi-source topology, overload, unpowered replacement identity, unloading, bearings, fan and saw production and other kinetic builds remain unverified here. The pinned backport lacks modern trains, package routing, sequenced assembly and pump networks. See the [per-version table](../../tasks.md) for applicable alternatives.

## Mill prerequisite regression on b937bb3 plus this change

The extended fixture adds a one-unit production prerequisite and a one-operation milling prerequisite. The production prerequisite unlocks both a milling task and an item production task. The milling prerequisite unlocks another item production task. All three dependent tasks must wait until the next input is consumed. Existing eligible milling and production tasks must still receive their full credit.

[Before](gates-before.txt) and [after](gates-after.txt) use separate fresh saves and identical server, core, provider and test JARs. Only the Create adapter changed. To reproduce the negative control, run the updated fixture with the b937bb3 adapter and the same core supplying `producedBatch`. The old adapter failed the first consumption check by immediately crediting one gated operation and two gated bonus units. The negative control is an expected assertion failure. The packaged server can still return exit status zero, so check for the explicit pass marker.

The fixed adapter shares one token between the batch of rolled outputs and the milling count. On tick 60 the first operation had produced four string, with zero progress on all three dependent tasks. At tick 80 the second operation brought open totals to two operations and seven units. The dependent tasks had one operation and three units each for the two production tasks. No further credit accrued through tick 200. Every tick also checked the nonmatching item filter and ten rival counters. All 13 JVM tests passed.

The other Forge 1.12.2 Create hooks were checked in source. Saw cutting, depot fan washing or cooking and both press destinations each publish only one operation per committed callback. None emits a separate unit event for the same input. This audit did not exercise those machines in the world.

## Millstone unload and replacement

[Replacement run](replacement.txt) uses the same runner with core 169c856. After two physical operations and seven actual output units, the RPM probe read 16 on the live mill. The server queued the chunk for unloading. Ten ticks later the probe on the retired mill returned -1, the chunk remained absent and the persistent chunk count was zero. Explicitly loading the chunk created a new tile. The old object still returned -1. Removing the crank and replacing the mill at the same location gave -1 on the retired object and zero on the new stopped mill. After 30 ticks the owner's operation count was still two and rival progress was zero.

Kinetic readings and cached topology requests now check chunk residency and exact tile identity before accessing the block or network. A stopped current mill is a valid zero. An unloaded or stale mill cannot satisfy an exact-zero goal. This test extends the earlier scope to unloaded and replaced millstones. It does not induce a stress overload.

## Saw and shaft load

The [separate saw trial](saw.md) covers output cancellation, a newly unlocked cutting task, team isolation, overload and recovery on a separate shaft. It includes the earlier gearbox failure.
