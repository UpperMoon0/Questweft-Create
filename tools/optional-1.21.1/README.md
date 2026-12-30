# Optional Create trials for NeoForge 1.21.1

Use a disposable checkout and the [versioned dependencies](../../neoforge-1.21.1/docs/committed-output.md#reproduce). The real mod releases were [Create Tiers 0.4.0](https://github.com/UpperMoon0/Create-Tiers/releases/tag/v0.4.0) and [Create Horse Power CE 1.3.2](https://github.com/UpperMoon0/CreateHorsePower-CE/releases/tag/v1.3.2). The [Create Tiers documentation](https://github.com/UpperMoon0/Create-Tiers/blob/c9cccacf8f41debfd5ac61775a4c3c43a4fa9ae5/README.md) describes registration by an additional mod. The release alone registered no tier for this test. TierFixture registers one through TierRegistry. Keep it out of production packs.

Run the base GameTest profile first without extra mods. For the second run set `SERVER` to a local NeoForge 21.1.240 server directory with installed libraries. Set `REPO` to the file URI for the local Questweft Maven repository. Put the following two files in `neoforge-1.21.1/build/game-test/mods`. SHA-256 digests follow.

```text
9a2e59d4d58d530ee831821725558dfdd33c75edcd549d17ea9fdc544e85b74e  create-tiers-neoforge-1.21.1-0.4.0.jar
15b78d9c1d17a7737959a69f8a7414bcf59d9a92596b04a95b3003b32fd472ae  createhorsepower-neoforge-1.21.1-1.3.2.jar
```

From the checkout root with JDK 21, compile the separate fixture and run the same dedicated GameTests.

```sh
BUILD=$(mktemp -d)
MODS=neoforge-1.21.1/build/game-test/mods
mkdir -p "$BUILD/META-INF"
cp tools/optional-1.21.1/neoforge.mods.toml "$BUILD/META-INF/"
javac -proc:none -cp "$(find "$SERVER/libraries" "$MODS" -name '*.jar' | paste -sd:)" -d "$BUILD" tools/optional-1.21.1/TierFixture.java
jar --create --file "$MODS/tierfixture.jar" -C "$BUILD" .
./gradlew --offline --max-workers=1 -PquestweftMaven="$REPO" -PcreateGameTests :neoforge-1.21.1:runGameTestServer
```

The [GameTest](../../neoforge-1.21.1/src/gameTest/java/dev/nstut/questweft/create/MillstoneGameTest.java) checks registration against the installed mods. It links a real tiered shaft to one team and compares its speed with matching and unrelated IDs. For the horse trial the [upstream ring sampler](https://github.com/UpperMoon0/CreateHorsePower-CE/blob/768f0579c1e28a7eb82320cbd88b9e032c00cd6f/common/src/main/java/net/steampn/createhorsepower/content/path/MachineWorkArea.java#L115-L125) places the walking surface one block below the crank. A test pad at the crank height left an occupied arm at zero RPM. The corrected pad uses ice and a vertical shaft. The fixture attaches a physically leashed horse through the upstream worker resolver and engine API. It does not test a human lead click, other worker profiles or a production pack's custom tier progression.
