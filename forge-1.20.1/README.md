# Questweft Create for Forge 1.20.1

This development target uses Java 17, Forge 47.4.21, Create 6.0.8-289, MixinExtras Forge 0.4.1 and Questweft 0.0.1. Install the [matching core and FTB dependencies](https://github.com/UpperMoon0/Questweft/tree/feat/initial-implementation/forge-1.20.1) on both sides.

The full Create 6.0.8 distribution supplies MixinExtras Forge 0.4.1 in a nested JAR. The slim development runtime adds the dependency explicitly. Both client and server require MixinExtras Forge 0.4.1 or later. No separate installation is needed.

Use the full Forge distribution of Create. The build compiles against the slim artifact, Ponder 1.0.91, Flywheel 1.0.5 and Registrate MC1.20-1.3.3. Recipe IDs come from the matched Forge recipe. The kinetic network and local machine scopes follow the main task reference.

Bind the destination postbox for [railway freight](../README.md#railway-freight). Forge uses the same receipt rules as NeoForge. The Forge tests check the upstream bytecode and shipment rules. The scheduled train fixture uses a real track graph, timetable, carriage storage and destination postbox. It supplies the initial station and track graph. Create discovers the mounted blaze and controls, spawns the carriage entity and moves it to the destination. See [in-world checks](../docs/acceptance.md).

Use the [scope guide](https://github.com/UpperMoon0/Questweft/blob/feat/initial-implementation/docs/scopes.md) to select team links, dimension, area, radius or claims. Read the [task reference](../README.md) for units and supported operations.

Try the [sawmill chapter](../docs/evidence/1.20.1/examples/chapters/create_sawmill.snbt) with the [workshop guide](../docs/tasks.md#workshop-on-forge-1201). Count six shafts, then complete a second cutting order on the same linked saw.

For a local build use the staged Forge core binary. Before running GameTests, [prepare the fresh test world and copy the chapter](../docs/evidence/1.20.1/create.md#run-the-checks). Run these commands from this directory.

```sh
../gradlew build -PquestweftMaven=file:///absolute/path/to/new-stage -Pcore_version=0.0.1
../gradlew -PcreateGameTests runGameTestServer -x downloadAssets -PquestweftMaven=file:///absolute/path/to/new-stage -Pcore_version=0.0.1
```

Dedicated server and combined pack acceptance remain necessary before release.

The combined development server verified a creative motor at exactly 16 RPM. Run the core GameTests with `-Pacceptance -PstoragePack -PallIntegrations` after publishing the matching adapters locally. The [production checks](../docs/evidence/1.20.1/create.md#review-regressions) also covered mill recipe attribution across a datapack reload.
