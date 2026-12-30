# Forge 1.12.2 motion, pressing and cooking

The [drive fixture](../../../tools/forge-1.12.2/saw/DriveTrial.java) extends the [saw test setup](saw.md) on Forge 14.23.5.2864 and Create Legacy 0.2.0a, file FLd6AfVl. The initial run used adapter 3ebfd40, Questweft 0.0.1 with SHA-256 prefix 0c19e84d, Zulu 8u514, deterministic offline FakePlayer WeftDrive and a fresh flat world. No TCP client participated. Set SERVER_ROOT to the disposable server and CORE_JAR to the tested 1.12.2 core jar, then run the following from the adapter checkout after building it.

```bash
TRIAL_TIMEOUT=500 bash tools/forge-1.12.2/run.sh drive
```

## What moved

A creative motor drove three encased shafts. The far shaft reported four network members and 64 positive RPM. Eight sneaking back-face motor clicks each decreased its requested speed by 16. At tick 80 the far end reported four members, zero positive and 64 negative RPM. Removing the middle shaft produced zero RPM and unavailable network data at tick 120. Replacing it restored four members and 64 negative RPM by tick 160. All observations came through the registered probes.

A second motor turned a bearing facing stone. Empty-hand activation succeeded but the bearing stayed unassembled, without a contraption, even while spinning at 64 RPM. The initial positive assertion failed. The [rerun](drive.txt) checks that spinning alone cannot satisfy the bearing goal. Successful native assembly remains unavailable in this backport.

To reproduce the upstream check, use the same mapped dependency and base package as [the saw inspection](saw.md#upstream-checks).

```bash
javap -p -c -classpath "$jar" "$base.block.kinetic.AbstractBlockBearing" \
  "$base.tileentity.abstractions.AbstractTileEntityBearing" "$base.contraption.ContraptionBearing" \
  "$base.tileentity.TileEntityBearing" "$base.tileentity.TileEntityCreativeMotor" \
  "$base.tileentity.TileEntityPress" "$base.tileentity.TileEntityFan\$AirCurrent"
```

AbstractBlockBearing.onBlockActivated calls assemble at offset 104. AbstractTileEntityBearing.assemble toggles ACTIVE and calls the contraption only if already attached. Its isAssembled checks for a non-null structure. Both ContraptionBearing.assemble and disassemble consist solely of return at offset zero. TileEntityBearing.getDisplayName includes tooltip.wip. The trial did not inject structure NBT or override a tile.

## FTB accounting

The fixture holds the press and cooking depots full with bedrock for 80 ticks. Inputs remain and no task earns credit. It clears both output slots and drops one blank below a separate rotating press. Both presses process one real Create ingredient each, converting metadata 29 to 18. The east-facing fan blows through lava across a depot and converts three iron ore into three ingots. Each of the three operation objectives earns one credit with matching item IDs. Wildcards agree. Mismatched input or output IDs and every unlinked rival counter stay at zero. These item filters compare registry IDs, without metadata discrimination.
