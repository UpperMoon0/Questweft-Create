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
