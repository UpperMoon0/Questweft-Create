# Questweft Create for Forge 1.16.5

Install the matching Questweft core, its FTB dependencies and Create 0.3.2g and Flywheel 1.16-0.2.4. This adapter is experimental. Use a separate test world. Publish the core locally first and run `../gradlew build -PquestweftMaven="file://$HOME/.m2/repository"` from this directory.

The native tasks support team links and the core detection scopes. This target registers the following measurements.

- `questweft_create:rpm`
- `questweft_create:positive_rpm`
- `questweft_create:negative_rpm`
- `questweft_create:turning`
- `questweft_create:generator_rpm`
- `questweft_create:overstressed`
- `questweft_create:capacity`
- `questweft_create:stress`
- `questweft_create:spare_capacity`
- `questweft_create:utilization`
- `questweft_create:members`

For five minutes of capacity choose capacity, threshold 16384 SU, duration 6000 ticks and minimum comparison. Link multiple shafts on the same network and the network still counts once. Only the shaft measurements are local. Enter a block ID to restrict eligible endpoints. A capacity reading alone can qualify while overstressed. Add a turning task when operation is required.

The read-only 0.3.2g adapter uses the cached currentCapacity and currentStress fields in KineticNetwork and the existing TorquePropagator networks map. Create includes retained unloaded contributions in this snapshot. Incompatible fields disable the network tasks. No recalculation or new network creation is requested.
