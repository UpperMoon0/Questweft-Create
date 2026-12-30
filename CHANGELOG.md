# Changelog

## 0.0.1 · Unreleased

- Added seven [Forge 1.20.1 workshop tasks](docs/tasks.md#workshop-on-forge-1201) for mill, saw and assembly yields, direct pumping and kinetic network counts. Returned containers no longer earn product credit. Related counters share one operation so a newly unlocked goal waits for another batch.

- Added [fluid transfers and stored product counts](neoforge-1.21.1/docs/committed-output.md) on NeoForge 1.21.1. Returned containers no longer earn deployer or fan product credit.

- Added [Forge 1.16.5 workshop quests](docs/evidence/1.16.5/README.md), gross fluid throughput, loaded kinetic counts and generating flywheel checks.

- Counted actual secondary mill outputs on Forge 1.12.2 and added a [wool chapter](forge-1.12.2/README.md#import-the-wool-chapter).

- Included the quest book logo and MIT license in each runtime JAR. Builds resolve the matching Core 0.0.1 from the NsTut Maven repository by default.

- Added a [workshop chapter](examples/README.md) for each supported quest book format, with migration steps and team checks.

- Added opt-in integrated worlds for Create Legacy milling and 0.3.2g cutting. Modern GameTests now exercise full saw timing and assemble a working train with a mounted blaze and a live carriage entity.

- Added mechanical saw operations on all four versions. Added local supply and stress, active water wheels and bearings, and generating windmills from 1.16.5 onward.

- Added cumulative rail delivery contracts with explicit address consent on both Create 6 versions and scheduled train tests on Forge 1.20.1 and NeoForge 1.21.1.
- Added shared kinetic network measurements and depot fan washing and cooking on Create Legacy.

- Added twenty Create state measurements for kinetics, bearings, steam, trains and factory gauges.
- Added server completion hooks for milling, mixing, compacting, crushing and pressing loose items.
- Added optional tier RPM and crank worker tasks.
- Documented measurement units, team binding and upstream version evidence.
- Added team linking, detection scopes and shared measurement identity for NeoForge 1.21.1.
- Added experimental ports for Forge 1.12.2, 1.16.5 and 1.20.1. See the version guides for task differences.
- Added Create Legacy ground and depot press credit, six processing tasks and moving bearings on Forge 1.16.5, plus belt pressing, filling and accepted package operations on both Create 6 targets.
- Added Legacy milling, Forge 1.16.5 filling, deployer and item drain tasks on 1.16.5 through 1.21.1, plus the task matrix and processing examples.
- Added assembly finish verification, terminal crafter and fan processing for Create 0.3.2g and 6.x, plus 6.x package pickup.
- Added retained rail package and item measurements at loaded destination postboxes on both Create 6 targets.
- Fixed assembly completions advancing a machine task that the same operation had just unlocked. The final step and the assembly now share one operation identity on 1.16.5, 1.20.1 and 1.21.1.
