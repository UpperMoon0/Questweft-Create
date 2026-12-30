# Questweft Create

<img src="project-icon.png" alt="Questweft Create" width="96" align="right">

Add Create engineering goals to the FTB Quests editor. Challenge a team to sustain a 128 RPM mixer, keep a level-nine boiler supplied or dock a train with six carriages.

[Task matrix and examples](docs/tasks.md) · [Source review and version matrix](docs/upstreams.md) · [In-world checks](docs/acceptance.md) · [Changelog](CHANGELOG.md) · [Issues](https://github.com/UpperMoon0/Questweft-Create/issues) · [NsTut Discord](https://discord.gg/4vD9WuT2As)


**0.0.1 development preview** · [Import a workshop chapter](examples/README.md) · [Core dependencies](https://github.com/UpperMoon0/Questweft/blob/feat/initial-implementation/docs/compatibility.md) · [MIT license](LICENSE)

## Minecraft targets

The main guide describes NeoForge 1.21.1. Use the matching loader build on both sides. These experimental ports have separate dependency pins and task lists. Test on a copy of your world.

- [Forge 1.12.2](forge-1.12.2/README.md)
- [Forge 1.16.5](forge-1.16.5/README.md)
- [Forge 1.20.1](forge-1.20.1/README.md) · [Two-cut sawmill workshop and direct pumping](docs/tasks.md#workshop-on-forge-1201)

On 1.12.2 and 1.16.5 craft the linker with iron, a compass and redstone. On newer targets use copper in place of iron. A team can use a primary link, several links or an area of loaded machines. Claim discovery uses FTB Utilities on 1.12.2 and FTB Chunks on later versions. The core item stock task can also read one online member or combine team inventories.

## Choosing targets on NeoForge 1.21.1

Use a **Quest Linker** on a team machine and check `/questweft links`. Craft it with a compass, copper ingot and redstone dust. Select **Primary link** for one endpoint or **All team links** to include multiple devices. Radius, area, dimension and FTB Chunks scopes support automatic team attribution. See the [scope guide](https://github.com/UpperMoon0/Questweft/blob/feat/initial-implementation/docs/scopes.md) for ownership, aggregation and loaded chunk requirements. The operator command `bind` replaces all team links. Use `add` to preserve existing links.

## Installation

This development build targets Minecraft 1.21.1 and NeoForge 21.1.240 with Java 21. Install the same mods on server and clients. Use the complete Create distribution with its bundled libraries.

| Dependency | Development version |
| --- | --- |
| [Questweft](https://github.com/UpperMoon0/Questweft) | 0.0.1 |
| Create | 6.0.10 |
| FTB Quests | 2101.1.42 |
| FTB Teams | 2101.1.12 |
| FTB Library | 2101.1.41 |
| Architectury API | 13.0.11 |
| Optional Create Tiers / Create Horse Power CE | 0.4.0 / 1.3.2 |

The [in-world checks](docs/acceptance.md) cover powered processing, shaft interruption and scheduled rail deliveries. Multiplayer, editor and broader machine acceptance remain pending. For Forge 1.12.2, see the [Create Legacy adapter](forge-1.12.2/README.md) for its task list, exact dependencies and kinetic semantics. The [matrix](docs/upstreams.md) covers other targets.

## Author a quest

1. In FTB Quests editing mode, add a task with the **Create** prefix. Choose the comparison, threshold and duration in server ticks. Set duration to zero for a single reading.
2. Leave the filter empty for any compatible target or enter an exact block ID such as `create:mechanical_mixer`. Rail freight and the two optional tasks have their own filter rules below.
3. Link the target with your Quest Linker. For an operator override, use `/questweft add Alex 120 64 -40` in the machine’s dimension, replacing the player and coordinates.
4. Keep the team online and the target loaded throughout a sustained goal. An unavailable reading cannot satisfy a comparison, including a maximum or an exact zero.

### Examples

| Task | Bind to | Filter | Comparison | Threshold | Duration |
| --- | --- | --- | --- | ---: | ---: |
| Network capacity | Kinetic member | empty | Minimum | 16384 | 6000 |
| Rotation speed | Mixer | `create:mechanical_mixer` | Exact | 128 | 200 |
| Active boiler level | Tank controller | empty | Minimum | 9 | 1200 |
| Carriages at station | Station | empty | Minimum | 6 | 40 |

## State task reference

Task IDs below use the `questweft_create` namespace. Numeric tasks compare **whole units rounded down**. Exact comparisons apply to the resulting integer. For example, a reading of 128.5 RPM counts as 128.

| Task IDs | Reading |
| --- | --- |
| `rpm`, `positive_rpm`, `negative_rpm` | Actual shaft speed magnitude. Directional tasks use Create's axis sign and read zero in the opposite direction. |
| `turning` | 1 when turning and meeting the minimum rotation requirement, otherwise 0. This says nothing about recipe inputs. |
| `overstressed` | 1 when Create marks the network overloaded, otherwise 0. |
| `generator_rpm` | Absolute generated speed of a turning source. Filter by `create:water_wheel` or `create:windmill_bearing`. |
| `generated_su`, `consumed_su` | This component's contribution to capacity or stress. Create computes load at theoretical speed, even under overload. Non-sources have no supply reading. |
| `water_wheel`, `windmill`, `bearing` | One per operating device. A wheel must generate and turn. A windmill must generate and carry a live turning assembly. A bearing requires a moving, unstalled assembly. |
| `capacity`, `stress`, `spare_capacity` | Network SU capacity, load and nonnegative difference. Capacity can remain positive during overload. |
| `utilization` | Load divided by capacity as a percentage. May exceed 100. Zero capacity makes it unavailable. |
| `members` | Create's network size, including transmission blocks and unloaded members retained in its snapshot. |
| `moving_blocks` | Block count on a turning, assembled, unstalled mechanical or windmill bearing. |
| `steam_rpm` | Generated RPM on a turning steam-powered shaft. Bind the shaft. |
| `boiler_level`, `attached_engines` | Bind the tank controller. Level requires an attached engine and active heat, limited by water and size. Passive heat reads zero. Attachment count alone permits an idle engine. |
| `docked_carriages` | Carriages on a train currently stopped at this station. Derailment or absence reads zero. |
| `rail_packages` | Packages containing a matching item still held at a receiving railway postbox. |
| `rail_items` | Number of matching items inside these packages. |
| `rail_delivery` | Total items irreversibly surrendered to an active rail order. |
| `stock_link` | 1 for a redstone-enabled stock link attached to a loaded packager. |
| `queued_batches` | Pending queue entries in the packager. Excludes the held package. Each entry can contain multiple packages. |
| `pressurized_faces` | Number of fluid connections under pressure at this block. Pressure alone gives no flow rate. |
| `satisfied_panels` | Factory gauge panels with an active filter, positive demand, available network and satisfied stock. Promises alone do not count. |
| `tier_rpm` | Requires Create Tiers. Enter the exact registered tier ID as the filter. Measures actual RPM for a matching tier. |
| `crank_workers` | Requires Create Horse Power CE. Leave filter empty. Counts occupied slots while a crank or gin is generating and turning. |

### Railway freight

Bind the **destination postbox**. Leave the filter empty for all direct contents or enter an item ID such as `minecraft:bread`. Packages inside packages are excluded. Set a minimum threshold. Each parcel needs a successful transfer from a loaded postbox into a mounted carriage inventory, movement of that carriage while undocked and a successful transfer at another station into a different loaded postbox. The same train and unchanged parcel in the same cargo slot must reach the destination. Manual deposits, same-station sorting and portable storage interfaces cannot establish this chain.

`rail_items` and `rail_packages` measure current stock. Hold extraction until the quest samples the postbox, or keep the reserve in place for the configured duration. Moving a parcel back and forth cannot build up a total. When no verified parcels remain, the reading becomes unavailable. The receipt is tied to live inventory objects. Restarting, reloading the receiving block or replacing an item stack can discard evidence. Send a fresh shipment if that happens. Team attribution follows the destination binding. Any supplier can fulfill it.

#### Cumulative railway deliveries

**Accepted deliveries destroy the entire parcel and its contents.** Choose `rail_delivery` for an order to consume goods. Set a count, exact output item ID, and SINGLE or LINKED scope. Leave input, recipe, rate window and sustain unset. Link the receiving postbox. Use the same literal address on the parcel and the destination, for example `questweft:bakery`. The suffix must contain 1–32 lowercase letters, digits, underscores or hyphens. Wildcards never authorize consumption.

The route checks above must succeed. The parcel must contain only matching stacks with identical item data and no nested packages. Exactly one eligible order must accept the entire batch. If the remaining demand is too small, the parcel stays in the postbox. Remove and resend rejected parcels after correcting the shipment. Successful deliveries advance saved team progress by item count. They cannot also satisfy retained stock checks, and resetting the quest never refunds goods. See the [5,000 bread example](docs/tasks.md).

### Shared measurements

Capacity, load, spare capacity, utilization, member count and overload status describe one kinetic network. Their probes identify the live Create network shared by attached machines. Binding two machines on that network cannot multiply these readings when the core combines targets. The block filter still applies to each machine. RPM, direction, minimum speed and generator speed stay local to the bound block.

## Processing tasks

The table describes NeoForge 1.21.1. Check [field differences and failed conditions](docs/tasks.md#choosing-fields-and-diagnosing-zero-progress) before copying a task to Forge. On 1.20.1 leave Output blank for `milling`.

Choose a count and optional recipe ID. The task credits one successful machine operation per callback, even when processing a stack. For example, bind a millstone, select **Millstone operations**, set the input to `minecraft:wheat` and set count to 100. Only wheat consumed in successful milling operations advances that goal.

| Task | Bind to | Item filters |
| --- | --- | --- |
| `milling` | Millstone | Input and first positive result slot |
| `cutting` | Upward-facing mechanical saw | Input and first retained output. Each consumed batch counts once. A failed roll may count as work with no output filter. |
| `mixing` | Mechanical mixer above a basin | Neither |
| `compacting` | Mechanical press above a basin | Neither |
| `crushing` | Controller between crushing wheels | Input and first positive result slot, one batch per operation including milling fallback |
| `world_pressing` | Mechanical press over loose item entities | Input and first output, excluding ambiguous container returns |
| `belt_pressing` | Press operating on a belt or depot | Input and first result, excluding ambiguous container returns |
| `deploying` | Downward deployer over a belt or depot | Transported input and first rolled output |
| `draining` | Item drain | Input and returned container, leave recipe blank |
| `filling` | Spout above transported items | Input and filled item, leave recipe blank |
| `mechanical_crafting` | Terminal crafter that assembles the grid | Output only |
| `sequenced_assembly` | Final deployer, spout or belt press | Last input and final rolled output. Recipe is the parent assembly |
| `washing`, `smoking`, `blasting`, `haunting` | Encased fan producing the conversion | Input and first nonempty result |
| `package_pickup` | Outgoing packager | Package item ID in Input only, leave Recipe blank |
| `unpacking` | Receiving packager | Package item ID only, leave output and recipe blank |

For cutting on Create 6, opening packages earns nothing. An ingredient with a crafting remainder disables output matching because the returned container can occupy the first slot. On 1.21.1, cutting reads the selected recipe holder directly, including generated steps.

Leave unsupported filters empty. A filter with no corresponding item never matches. Mixing, compacting and milling require the active recipe to have a unique object identity in the server recipe manager. Generated or stale recipes with no mapping are excluded. A sequenced press step may report the parent recipe ID. It counts a **step**, never an entire assembly.

For iron sheets on a belt, set `belt_pressing` with input `minecraft:iron_ingot` and output `create:iron_sheet`. A simulated press check gives no credit. A spout fill requires a nonempty result and completed tank update. Spout processing includes generic fluid containers, so no recipe ID is inferred.

Unpacking measures accepted operations on nonempty packages. A simulated, busy, rejected or empty unpack gives no credit. Custom handlers can void contents and a loop can produce repeated operations. This task cannot certify a net delivery, item count, transport route or unique shipment. Use it for operating a packager. Prefer a stock task for a reserve.

Choose **Finished sequenced assemblies** to require a final roll on a linked belt press, deployer or spout. Set output `create:precision_mechanism` to exclude failed rolls. A generic assembly task counts any nonempty final outcome. Fan tasks measure successful conversions of stacks on the ground, a belt or a depot. Link the fan producing the last conversion. Link the terminal crafter for a grid craft. Leave the recipe field blank for fans and mechanical crafters. A package pickup counts a successful extraction through the packager item handler. It cannot confirm delivery.

On NeoForge 1.21.1, [measure a pump transfer or count stored products](docs/tasks.md#transfer-and-yield-on-neoforge-1211). Use `fluid_transfer` for accepted mB and Core’s `item_production` for actual mill, saw and crusher yields. Inputs with crafting remainders are excluded from these yields. A returned container cannot satisfy a deployer, splashing or haunting product filter, even when a recipe intentionally produces that same container.

The 1.21.1 guide also covers explicit freight contracts. On [Forge 1.16.5](docs/tasks.md#pump-water-on-forge-1165), use gross fluid throughput or count retained products from mills, saws and crushers. A circulating line can satisfy a gross flow goal. A transfer cannot count as manufacturing.

## Troubleshooting and development

For idle tasks, confirm the team, dimension, coordinates, filter and controller position. Kinetic readings pause during network recalculation. Check that optional extensions expose the APIs listed in the [source review](docs/upstreams.md). Report issues with the exact mod versions, task settings and reproduction steps.

Run `./gradlew :neoforge-1.21.1:build` with JDK 21. The build resolves the pinned Questweft artifact from the NsTut Maven repository by default. To test with a locally published candidate, pass `-PquestweftMaven=file:///absolute/path/to/new-stage -Pcore_version=0.0.1`. The downstream build consumes the core binary. Output is under `neoforge-1.21.1/build/libs`.

Add read-only probes in `QuestweftCreate`, provide a corresponding translation and test boundary values. Kinetic totals use three read-only Mixin accessors. A fourth accessor reads the active network registry. Avoid calling Create's recalculation methods from a probe. Optional integrations resolve methods once during setup. Before release, exercise the examples in a real pack, interrupt the input, unload the target, split the network and verify that unrelated teams receive no progress.


Run `./gradlew -PcreateGameTests :neoforge-1.21.1:runGameTestServer` for the isolated NeoForge server checks. The [acceptance guide](docs/acceptance.md) includes Forge instructions and explains which parts of each production line are supplied by the test.

### What consecutive ticks measure

A local reading follows the bound device. For a shared measurement the adapter supplies a network identity. A missing reading or changed measured source breaks continuity. A split or merge can retain that identity, so meeting a duration cannot certify unchanged topology. The default grace period is zero. A positive grace period pauses the timer during brief observed threshold misses. Those ticks earn no progress.

## Build against Questweft Core

Normal builds use the matching `dev.nstut.questweft:questweft-<loader>-<minecraft>:0.0.1` binary from `https://nstut.cloud/maven`. Until publication, follow the [staging instructions](https://github.com/UpperMoon0/Questweft/blob/feat/initial-implementation/docs/api.md). Replace the example file URL with the absolute path to your verified Maven stage. Install the runtime JAR for the same loader and game version on both sides.
