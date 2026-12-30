# Which Create tasks can I use?

All identifiers have the prefix `questweft_create:`. The table lists registered tasks. A check mark describes feature availability in the adapter. It does not certify in-world acceptance. See [upstream versions and validation](upstreams.md).

| Task IDs | 1.12.2 Legacy | 1.16.5 | 1.20.1 | 1.21.1 |
| --- | --- | --- | --- | --- |
| rpm, positive_rpm, negative_rpm, turning, generator_rpm | ✓ | ✓ | ✓ | ✓ |
| generated_su, consumed_su, water_wheel, bearing | ✓ | ✓ | ✓ | ✓ |
| windmill | — | ✓ | ✓ | ✓ |
| flywheel | ✓ | ✓ | — | — |
| press_motion, burner_ticks | ✓ | — | — | — |
| sources, consumers, pumped_fluid | — | — | ✓ | — |
| milling_output, milling_extra, cutting_output, assembly_output | — | — | ✓ | — |
| fluid_transfer | — | — | — | ✓ |
| loaded_members, loaded_sources, fluid_throughput | — | ✓ | — | — |
| capacity, stress, spare_capacity, utilization, members, overstressed | ✓ | ✓ | ✓ | ✓ |
| moving_blocks | — | ✓ | ✓ | ✓ |
| steam_rpm, boiler_level, attached_engines, pressurized_faces | — | — | ✓ | ✓ |
| docked_carriages, stock_link, queued_batches, satisfied_panels | — | — | ✓ | ✓ |
| crank_workers, tier_rpm (optional extensions) | — | — | ✓ | ✓ |
| milling, cutting, world_pressing | ✓ | ✓ | ✓ | ✓ |
| depot_pressing | ✓ | — | — | — |
| belt_pressing (includes depots), mixing, compacting, crushing | — | ✓ | ✓ | ✓ |
| deploying, filling, draining | — | ✓ | ✓ | ✓ |
| mechanical_crafting, sequenced_assembly | — | ✓ | ✓ | ✓ |
| washing | ✓ | ✓ | ✓ | ✓ |
| cooking | ✓ | — | — | — |
| smoking, blasting | — | ✓ | ✓ | ✓ |
| haunting | — | — | ✓ | ✓ |
| rail_packages, rail_items, rail_delivery | — | — | ✓ | ✓ |
| package_pickup, unpacking | — | — | ✓ | ✓ |

The stable 1.12.2 backport exposes both local multipliers and live network totals. Choose `overstressed` for the network flag. The fan supports depot washing and a combined furnace cooking mode. Create 0.3.2g predates steam boilers, train networks and package logistics. Localized labels may differ by version. For supported operating conditions, see the [main reference](../README.md) and the [1.12.2](../forge-1.12.2/README.md) and [1.16.5](../forge-1.16.5/README.md) guides.

## Choosing fields and diagnosing zero progress

Choose a task from your version’s column, then check the [binding and item tables](../README.md#processing-tasks). Use exact registry IDs. A block filter on a state check selects the linked block. Input and Output on an operation select resources at completion. Leave unsupported fields blank when moving a quest. Back up your book first and check the saved fields after reopening it.

| Task family | Fields to set | If progress stays at zero |
| --- | --- | --- |
| Kinetic state | Block filter where applicable, comparison, threshold and duration in ticks | Check the linked block is loaded and current. An unloaded target cannot pass exact zero. A valid stopped shaft can. Check overload separately from available SU. |
| Legacy 1.12.2 processing | Item IDs only, leave Recipe empty | Use a depot for fan work. Choose `depot_pressing` for the depot and `world_pressing` for loose items. A rejected spawn earns nothing. |
| Mixing and compacting from 1.16.5 | Recipe, leave both item fields blank | Link the operator above the basin. Check fluid volume and drive speed. A spinning operator alone earns nothing. |
| Forge 1.20.1 milling | Optional Input and Recipe, **leave Output blank** | The [operation callback](../forge-1.20.1/src/main/java/dev/nstut/questweft/create/RecipeCompletions.java) supplies no item output. Move a product goal to `milling_output` or `milling_extra` and change Count to items. |
| Fan, drain, spout, mechanical crafter and package operations | Leave Recipe blank. The crafter uses Output only. Pickup and unpacking use the package in Input only. | Check the fan finished conversion, the drain has room, the spout completed a fill or the terminal crafter finished. Queued and simulated transfers earn nothing. |
| Pump throughput | Fluid ID in Output and mB in Count, leave Recipe and Input blank | Check the version-specific link location below and make room in the receiving tank. Circulation can repeat. |
| Rail delivery on Create 6 | Output item ID and Count. Use SINGLE or LINKED and a dedicated consent address. | Check for overlapping orders, mixed goods or an oversized final shipment. [Review consumption rules](../README.md#cumulative-railway-deliveries) before testing. Accepted parcels are destroyed. |

On NeoForge 1.21.1 [nine operation types](../neoforge-1.21.1/docs/committed-output.md#powered-basin-and-partial-quest-unlocks) declare that they cannot supply a recipe. For a recipe-specific goal try the [basin tasks](../neoforge-1.21.1/examples/basin.snbt). Supply two flint, one gravel and 100 mB lava. Compact into andesite, move it back to the input and mix with an iron nugget at 128 RPM. The tested press waited at 99 mB and the mixer waited at 16 RPM.

## Workshop on Forge 1.20.1

Import the [two-cut sawmill chapter](evidence/1.20.1/create.md#import-the-workshop). Link an upward-facing saw and filter it to shafts. Send two andesite alloys through separately. The first cut puts six shafts in the primary result slot and completes `cutting_output`. The newly unlocked `cutting` task waits for the second batch. Saw inputs with container remainders are excluded from item credit.

For `milling_output` and `milling_extra`, choose the first and second distinct products actually stored. Bonus rolls of the same item add to that item’s total. Missed rolls can change which product comes first. Returned containers earn nothing. Use Core’s `questweft:item_production` for the full accepted mill batch. For `assembly_output`, filter by the parent assembly recipe to count final products on supported completion paths.

When moving a 1.16.5 `fluid_throughput` quest to this port, choose `pumped_fluid` and link a mechanical pump directly between two different Create tank controllers. Set Output to `minecraft:water` and Count to 500 for 500 mB accepted. Intervening pipes, simulated fills and shared inventories are excluded. Moving the same water again can advance the task.

Use `sources` and `consumers` for loaded network entries with positive generation and stress coefficients respectively. An overloaded network can still show both counts. Check `turning` separately for motion.

## Transfer and yield on NeoForge 1.21.1

Link the source-side pump or pipe. Choose `fluid_transfer`, set Output to `minecraft:water` and Count to 321. A destination accepting 13 mB leaves 308 mB to transfer. Simulations, rejected fills and returns to the source position or the same fluid handler add nothing. Circulating through other tanks can count the same water repeatedly.

For `milling`, `cutting` and `crushing`, use an output filter to check the first positive result slot. To require a specific yield, use the Core task `questweft:item_production` for units actually stored, including secondary drops. Open both tasks before starting to count the same work. A task unlocked by the first operation waits for more work. The [task fragments](../neoforge-1.21.1/examples/committed-output.snbt) include wheat seeds, which are random and may require more milling. See [container exclusions and test limits](../neoforge-1.21.1/docs/committed-output.md).

## Pump water on Forge 1.16.5

Import the [three-quest chapter](evidence/1.16.5/README.md) for Create 0.3.2g. Place a pump between two tanks and link the pump. For longer lines link the first pipe touching the source. Set `fluid_throughput` to 1,200 and select water. Only accepted fills count, in mB. A full receiver stalls the task. Recirculation can count the same water again.

Use `loaded_members` and `loaded_sources` for current kinetic network counts. Unloaded entries retained in the network's size are excluded. Use `flywheel` to check a turning, generating flywheel. The pump, mill and saw were exercised on a dedicated server. The [kinetic trial](evidence/1.16.5/README.md#kinetics-and-partial-prerequisites) stopped a network by adding load, disconnected a wheel by removing a shaft and restored four members after replacement. The crank reversed from −32 to +32 RPM. This used a mechanical bearing. Engine operation and kinetic chunk unloading still need live checks.

For [mixing and compacting](evidence/1.16.5/README.md#mixer-press-and-unsupported-filters), filter by recipe and clear item input and output. A basin can have multiple ingredients and results. Mechanical crafting and fluid throughput reject recipe and input filters. Clear recipe filters for washing, smoking, blasting, filling and draining. The installed mixer and press both stayed at zero with incomplete ingredients.

Seal unused pipe faces on branched lines. In the [two-tank trial](evidence/1.16.5/README.md) the first 8 mB drain credited 4 mB per receiver. A quest unlocked by one fill got no credit for the other fill of the same drain. The same rule applies to split results from a millstone, saw or crushing wheels. Open parallel goals before starting the operation.

## Saw a stack

Use `cutting` on a linked mechanical saw. On Create 6 set the saw's filter to shafts. The machine cycles between several valid alloy recipes otherwise. In the quest editor set the recipe to `create:cutting/andesite_alloy` and output to `create:shaft`. One alloy yields six shafts and earns one operation. A bulk batch also earns one operation. An invalid ingredient or a package containing shafts earns nothing. Leave output blank for recipes with crafting remainders. On the backport, feed items by hand and leave recipe blank.

## Write a processing quest

Use the [task fragments](../examples/processing.snbt) as editor examples. They use modern FTB Quests task IDs. Enter the equivalent settings in the legacy editor, and skip unavailable tasks. Give each copied task a fresh ID. The fragments are separate objectives, so link each indicated endpoint before testing its corresponding task.

1. **Bakery shift**. Select **Millstone operations** with all team links, wheat input, count 12, batches 2 and window 1200. Link the bakery millstones. At 20 TPS, 24 operations must fit into one trailing minute. Each successful milling operation counts once even if random rolls produce multiple outputs. Moving flour into the output inventory cannot help.
2. **Bucket return**. Select **Successful item drain operations** on the primary link. Use water bucket input and bucket output. Link an item drain and supply water buckets while pumping fluid out. A full tank causes retries. The task waits for a real fill of the internal tank. Ten callbacks count ten operations. This objective cannot certify net fluid generation.
3. **Mechanical handling**. Link deployers working downwards over belts or depots. Choose **Deployer belt operations** and set count 25. The input filter refers to the transported item. The deployer's held tool is excluded. To require a specific result, set the output filter to the first produced item. A missing result never satisfies that filter. Synthetic steps on 1.21.1 may have no unique registered recipe ID. In that case a recipe filter will not match.
4. **Filling station**. Link a spout and use empty buckets as input and water buckets as output. Ten successful fills meet the example goal. Generic container filling and draining expose no unique recipe identifier to these callbacks. Leave their recipe filters blank.

5. **Precision mechanisms**. Link every final deployer and select `sequenced_assembly`. Filter the output to `create:precision_mechanism`. The operation requires the actual final nonempty roll to survive into a supported machine callback. Intermediate steps cannot count, and the output filter excludes scrap. A final operation can advance both an assembly and a machine task if both were already available. Put the machine task after the assembly in a sequential quest to require a separate operation. An optional recipe ID refers to the parent assembly. The input filter refers to the last transitional item. A bulk press counts one operation using the first result. Supported endings are deployer, belt or depot press, and spout. Loose world pressing and copied or replaced outputs cannot prove identity here.
6. **Smokehouse**. Set `smoking` input `minecraft:beef` and output `minecraft:cooked_beef`. Link the encased fan. A batch of two beef converted together counts as one operation. Ground and transported items qualify. A fan that starts exposure but does not finish conversion earns no credit. Leave recipe blank. The 1.16.5 fan has no haunting type. On 1.12.2 choose `cooking` and place the beef on a depot.
7. **Terminal crafter**. Choose `mechanical_crafting` with an output filter. Link the final crafter where the pattern is assembled. An intermediate crafter that forwards ingredients gives no credit. Regular recipes enabled by Create also qualify. Leave input and recipe blank.
8. **Outbound parcels**. Choose `package_pickup` on a receiving automation system's source packager. The packager must actually release a package through its item handler. Queuing and simulated extraction do not count. Repeated circulation can operate this task. For an inbound unpack, link the destination and choose `unpacking`.
9. **The morning train**. Link the receiving railway postbox. Choose `rail_items`, a minimum of 64 and a filter of `minecraft:bread`. Keep the shipment there for 200 ticks. To require two different packages containing bread, use `rail_packages` with a threshold of 2. See [railway freight](../README.md#railway-freight) for endpoint and restart requirements.

10. **Bakery delivery contract**. Select `rail_delivery`, SINGLE, output `minecraft:bread`, count 5000. Link the receiving postbox. Set its address and the parcel address to `questweft:bakery`. Send bread only. **Each accepted package is permanently consumed.** Use 78 packages of 64 and a final package of 8. Avoid overlapping orders on the same postbox. Excess parcels stay in the postbox and need a new trip to qualify later.

A filling and draining loop can repeatedly operate the same containers. Use these tasks to measure machine operation only. For a stored reserve, use the core stock task. A deployer step never proves final assembly completion. Rail freight verifies an origin and destination with carriage movement between them. Only `rail_delivery` counts cumulative surrendered items. None of the rail tasks certify the exact path or who packed the box.

Run `python3 tools/check_tasks.py` from the repository root to check the matrix against all four English language files and verify unique IDs and known types in the examples.

## Count legacy mill output

Try the [wool chapter](../forge-1.12.2/README.md#import-the-wool-chapter). On Forge 1.12.2 `milling` counts a completed roll once, even if an unfiltered roll yields nothing. Its optional output filter selects the first slot that gained items. For quantity goals use `questweft:item_production` with output `minecraft:string` and link the mill. Only newly made items count, including secondary slots. In the [server trial](evidence/1.12.2/README.md) two wool yielded four main and three bonus string. Budget for four because bonus rolls vary. Use `-PquestweftMaven` for the staged repository when repeating that historical run with current builds.
