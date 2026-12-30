# In-world checks

Use the [staged Questweft 0.0.1 binaries](https://github.com/UpperMoon0/Questweft/blob/feat/initial-implementation/docs/api.md). Start each check in a clean development directory with the game assets installed. The test worlds and team data are disposable. Keep these profiles separate from release builds.

## Recorded checks by version

Each result applies to the fixture and revision linked here. The matrix checks editor labels separately. Neither check certifies a player-built pack or a multiplayer session.

| Version | Recorded result | Coverage limit |
| --- | --- | --- |
| [Forge 1.12.2](evidence/1.12.2/README.md#millstone-unload-and-replacement) | The old mill remained unavailable after chunk reload and replacement. The new stopped mill read zero. Two operations stayed at two. | The unload trial used a millstone and did not induce overload. |
| [Forge 1.16.5](evidence/1.16.5/README.md#two-receiving-tanks) | Two full tanks accepted zero. After clearing them, the first drain gave 4 mB to each and zero to the newly unlocked goal. | Unsealed branches can lose water. Guaranteed secondary outputs leave random rolls untested. |
| [Forge 1.20.1](evidence/1.20.1/create.md#review-regressions) | A stalled crank recovered with less load. Mill recipe attribution survived reload. A returned bucket earned zero on a failed fan or deployer roll. | The fan and deployer used test transport handlers. A connected player and an interrupted train journey remain unchecked. |
| [NeoForge 1.21.1](../neoforge-1.21.1/docs/committed-output.md#powered-basin-and-partial-quest-unlocks) | 29 JVM tests and nine GameTests passed. A first mill batch unlocked `all_started` with zero dependent credit. The next batches counted. | The basin fixture moved the andesite and relinked machines programmatically. It did not test automated handoff. |

## Forge 1.12.2

Use Java 8, Forge 14.23.5.2864, [Create Legacy 0.2.0a](../forge-1.12.2/README.md) and FTB Quests 1202.9.0.15. The legacy client needs a display, which can be Xvfb with software OpenGL.

```sh
cd forge-1.12.2
./gradlew -PcreateLegacyTest runClient
```

[LegacyCreateFixture](../forge-1.12.2/src/acceptance/java/dev/nstut/questweft/LegacyCreateFixture.java) binds a placed millstone to the local player's team. Wool waits in the unpowered mill without progress. The fixture activates the installed hand crank through its normal timer. The real server ticks produce two string for a single milling operation. Removing the crank stops the mill without extra progress.

An integrated client run under Xvfb printed the following marker. The development launcher applied the pinned dependency access rules to the mapped client and loaded both core plugins. We stopped the process after the completion marker while the client was shutting down. This run does not verify a clean client exit or the Gradle launch wrapper.

```text
QUESTWEFT_CREATE_LEGACY_OK idle, 16 RPM crank, two string, one operation and stopped mill
```

## Forge 1.16.5

Use Java 8 for Minecraft with Forge 36.2.42, [Create 0.3.2g](../forge-1.16.5/README.md) and FTB Quests 1605.3.7-build.199. Run Gradle with a supported modern JDK and make Java 8 available to its toolchain.

```sh
cd forge-1.16.5
../gradlew -PcreateLegacyTest -PquestweftMaven=file:///absolute/path/to/new-stage -Pcore_version=0.0.1 runClient
```

[LegacySawFixture](../forge-1.16.5/src/acceptance/java/dev/nstut/questweft/LegacySawFixture.java) assembles a motor, shaft and upwards-facing saw and filters for shafts. It breaks and replaces the shaft during cutting, checks no progress while stopped, then checks the result stack, bound team and unrelated team. The integrated client running the mapped Forge development classes under Xvfb saved all dimensions and exited with status 0. The run used Forge’s development launcher directly. The Gradle wrapper invocation remains a separate check.

```text
Questweft placed 16 RPM saw and started native 200 tick recipe
Questweft reconnected idle saw with 180.0 work remaining
QUESTWEFT_CREATE_16_OK saw interrupted, resumed, six shafts and one owner credit
```

## Create 6

| Target | Loader | Create | FTB Quests | Required GameTests passed |
| --- | --- | --- | --- | --- |
| [Forge 1.20.1](../forge-1.20.1/src/gameTest/java/dev/nstut/questweft/create/RailGameTest.java) | 47.4.21 | 6.0.8-289 | 2001.4.22 | 2/2 |
| [NeoForge 1.21.1](../neoforge-1.21.1/src/gameTest/java/dev/nstut/questweft/create/MillstoneGameTest.java) | 21.1.240 | 6.0.10-280 | 2101.1.42 | 9/9 |

Before launching Forge 1.20.1, [install the sawmill chapter in a fresh GameTest world](evidence/1.20.1/create.md#run-the-checks). The [regression runs](evidence/1.20.1/create.md#review-regressions) verified two separate saw batches, a mill recipe across a datapack reload, and no bucket credit on failed deployer and fan rolls. The direct pump moved 500 mB. The kinetic disconnect test kept the shaft area loaded. Chunk reloads and interrupted train travel still need gameplay checks.

Run the following from the repository root. Use JDK 17 for Forge and JDK 21 for NeoForge.

```sh
(cd forge-1.20.1 && ../gradlew -PquestweftMaven=file:///absolute/path/to/new-stage -Pcore_version=0.0.1 -PcreateGameTests runGameTestServer -x downloadAssets)
./gradlew -PquestweftMaven=file:///absolute/path/to/new-stage -Pcore_version=0.0.1 -PcreateGameTests :neoforge-1.21.1:runGameTestServer
```

Both server runs printed these lines.

```text
Questweft assembled and moved a carriage entity with a blaze conductor
Questweft scheduled train delivered three bread and preserved ineligible parcels
Questweft powered saw 200 tick recipe, shaft split, rebuild, reversal, six shafts and one credit passed
```

- **Cutting** uses a 16 RPM motor. The 200-tick andesite alloy recipe starts normally and pauses on shaft removal. Reconnecting the line produces six shafts and one operation for the bound team. Reversing the motor to −32 RPM verifies the signed speed after reconnection. A separate accelerated NeoForge test checks a package bypass and a recipe miss.
- **Scheduled rail delivery** places the bogey, attachments, controls, barrel and blaze burner. Create assembles the contraption, detects the conductor and moves the carriage entity. The fixture supplies the initial station and an isolated track graph, then advances Create's train ticks within a bounded loop. It verifies delivery, the surviving entity, rejected parcels, manual deposits and team isolation. This does not cover player-laid rail, chunk transitions or real-time trip interruptions.
- **Additional NeoForge checks** exercise a powered millstone, an unpacker, a full item drain retry, two pressing stages of a seeded sturdy sheet, a restored crafter grid, accelerated fan smoking and a lower-level postbox test with explicit docking.

The [powered split and return tests at 8cc778c](../neoforge-1.21.1/docs/committed-output.md) credited two receivers accepting 1 mB each in a single drain. A goal unlocked by that drain received zero. Two ports sharing one tank handler circulated water without earning credit. The tank retained 512 mB.

The [NeoForge run at 20704a7](../neoforge-1.21.1/docs/committed-output.md) passed 29 JVM tests and nine GameTests. The pump credited 321 mB including a partial fill. One saw operation credited six shafts, and a dependent task unlocked by that cut received zero. The failed deployer roll returned one bucket with zero product credit. The fixture used a controlled belt handler and programmatic team links.

## Remaining scope

The [source review](upstreams.md) and [matrix](tasks.md) describe which operations exist per release. Additional gameplay checks are needed for overload and reloading beyond the cases above, processing families beyond these fixtures, full assembly lines, working steam systems and fluid lines across chunks, player-built routes, stock links and gauges, optional Create Tiers and Create Horse Power CE, and multiplayer. An unrelated FTB team in these tests is a separate data record. It does not substitute for a second connected client.
