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

## Unit accounting follow-up

On top of 2c043e6 the adapter reports both the operation and its committed item units. For the [new server trials](drive-units.txt), run the updated drive and saw fixtures using the command above, substituting saw for drive on the second run. Each run uses a new world. The adapter and core hashes are identical between trials. All 13 Gradle tests passed. The first build caught an obsolete bytecode assertion looking for spawn acceptance at the last argument. The updated test checks both the acceptance argument and the new growth flag at all three press sites.

The pinned press tick calls grow(1) at offset 160 for a matching existing stack, setOutput at 186 for an empty destination and spawnEntity at 279 for ground processing. Only the growth site reports a one-item increment regardless of the resulting stack size. The other branches report the new stack. The fan requires both output slots to be empty before a recipe, then installs one or two results before clearing its input. Reporting a single batch captures the observed items without rerolling or charging the secondary slot as a second operation.

| At tick 240 | Operation credit | Unit credit |
| --- | ---: | ---: |
| Press into empty depot followed by growth | 2 | 2 |
| Ground press | 1 | 1 |
| Cook three iron ore | 1 | 3 |
| Wash two stained glass | 1 | 2 |
| Total | 5 | 8 |

The wildcard production counter reached eight. Input and output mismatches and rival progress stayed at zero. The separate saw test observed zero units on a canceled spawn, then one unit on each accepted spawn. The first committed operation finished its production prerequisite while the dependent cutting task stayed at zero. The second advanced that task to one. An already open parallel cutting task counted both. All six rival tasks stayed at zero.

At tick 240 the fixture also loaded 32 red sand into the washing depot. The first unattended attempt still had all 32 inputs at tick 480. Vanilla pauses entity updates in an empty world after 300 ticks. The repeat called WorldServer.resetUpdateEntityTick each tick, without changing the machine's own timer or RNG. At tick 480 the input was gone. Actual output slots held 24 gold nuggets and one dead bush, matched by the two filtered production counters. Total production increased from 8 to 33, with one additional washing operation and no progress on any of 21 rival tasks. The randomized quantities will vary. The repeat asserts equality to the physical outputs, including zero if a roll misses. For operations the legacy output filter still uses the first nonempty product. Use item production for a secondary-only resource objective.
