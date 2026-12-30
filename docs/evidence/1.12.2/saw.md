# Saw and stress checks on Forge 1.12.2

The [fixture](../../../tools/forge-1.12.2/saw/SawTrial.java) targets Create Legacy 0.2.0a (FLd6AfVl) on Questweft Create 0.0.1 based on `a5fd26b`. Follow the [dedicated server setup](README.md) with the latest matching core. Run `bash tools/forge-1.12.2/run.sh saw` from the adapter checkout. The runner takes only the required dependencies from the server and launches a fresh marked world on loopback port 25592. It uses a deterministic offline Forge FakePlayer. No TCP client participates.

## Upstream checks

After a module build, inspect the dependency with JDK 8 from the repo root.

```bash
jar=$(sed -n 's/^Classpath: //p' forge-1.12.2/build/reobfJar/log.txt | grep 'KPid9MeX-FLd6AfVl_mapped' | head -1)
base=com.melonstudios.createlegacy
javap -p -c -classpath "$jar" "$base.block.kinetic.BlockSaw" "$base.tileentity.TileEntitySaw" \
  "$base.tileentity.TileEntityCreativeMotor" "$base.tileentity.TileEntityHandCrank" \
  "$base.tileentity.TileEntityGearbox" "$base.tileentity.TileEntityPress" com.melonstudios.createapi.network.NetworkContext
```

- `TileEntitySaw.tick` returns immediately. `BlockSaw.onBlockActivated` checks the held input with `SawingRecipes.hasResult` at bytecode offset 111 and gates the server operation on speed of at least 64 at 188–194. It calls `World.spawnEntity` at 298, discards the boolean return at 301, shrinks the stack at 305 and advances the index at 310. A cancelled spawn can still consume one input upstream. The adapter checks acceptance before crediting the operation.
- The creative motor defaults to 64 RPM. A saw accepts a shaft from below. The hand crank provides 16 RPM with a 16 SU/RPM multiplier, while a press consumes 16 SU/RPM. `NetworkContext.overstressed` compares consumed SU strictly above available SU for a finite network. The test reads registered probes, without overriding kinetic values or calling the adapter to manufacture production events.

## Results

The first run in the [log extracts](saw.txt) used three gearboxes with saws above them as a load. The target stayed at zero RPM and the network probes returned -1 at tick 40. In the pinned `TileEntityGearbox.passNetwork`, the tile lookups at offsets 34, 104 and 182 read the gearbox's own position without applying the rotated direction. This layout did not demonstrate overload. The repeated test uses an independent horizontal shaft with direct connections between a crank and presses.

The fixture selects a registered recipe input, which resolved to framed glass with metadata 0. A main-hand activation at zero RPM kept all three items and credited no task. The fixture then placed a creative motor directly below the saw, facing up. At 64 RPM an `EntityJoinWorldEvent` handler cancelled the first output. The held stack shrank to two and all counters stayed at zero. Two subsequent accepted spawns used the rest of the stack. On the first success the prerequisite completed and a parallel task reached one. The dependent task stayed at zero. The second success moved it to one and the parallel task to two. The rival team's three counters stayed zero. This exercises the real server activation handler and FTB task data, without a GUI or TCP player.

For the independent shaft load, the first press drew 256 SU against 256 available. At tick 40 the network reported two members, 16 RPM and overload zero. Adding a second inline press increased demand to 512 SU. At tick 80 the network reported three members, zero RPM and overload one. Removing it restored two members, 256 SU, 16 RPM and overload zero at tick 120. No kinetic production code changed for this check.
