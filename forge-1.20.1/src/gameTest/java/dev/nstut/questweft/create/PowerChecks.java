package dev.nstut.questweft.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import dev.ftb.mods.ftbquests.quest.Quest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

final class PowerChecks {
    private final GameTestHelper test;
    private final ServerLevel level;
    private final Quest quest;
    private final java.util.List<String> failures = new java.util.ArrayList<>();

    void verify(boolean valid, String message) {
        if (!valid) failures.add(message);
    }

    void finish() {
        test.assertTrue(failures.isEmpty(), String.join(", ", failures));
    }


    PowerChecks(GameTestHelper test, Quest quest) {
        this.test = test;
        this.level = test.getLevel();
        this.quest = quest;
        remoteShaft(test.absolutePos(new BlockPos(1, 61, 1)).east(512));
        lathe(test.absolutePos(new BlockPos(1, 32, 1)));
        boiler(test.absolutePos(new BlockPos(0, 37, 1)));
        stock(test.absolutePos(new BlockPos(1, 45, 1)));
    }

    private long probe(String task, BlockEntity entity) {
        return OptionalChecks.probe(quest, ResourceLocation.parse("questweft_create:" + task)).read(entity, "");
    }

    private void remoteShaft(BlockPos motor) {
        int x = motor.getX() >> 4, z = motor.getZ() >> 4;
        var shaft = motor.above();
        level.setChunkForced(x, z, true);
        // Loading a distant generated chunk and promoting it to ticking are asynchronous.
        // Build once the server has had time to register its tickers.
        var previous = new BlockEntity[1];
        test.runAtTickTime(100, () -> {
            level.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.UP), 3);
            level.setBlock(shaft, AllBlocks.SHAFT.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
            previous[0] = level.getBlockEntity(shaft);
        });
        test.runAtTickTime(200, () -> {
            long initial = probe("rpm", previous[0]);
            System.out.println("Questweft remote shaft before ticket removal=" + initial);
            verify(initial == 16, "Remote shaft did not spin");
            level.setChunkForced(x, z, false);
        });
        test.runAtTickTime(410, () -> {
            var chunks = level.getChunkSource();
            boolean absent = chunks.getChunkNow(x, z) == null;
            long unloaded = probe("rpm", previous[0]);
            verify(absent && unloaded < 0 && chunks.getChunkNow(x, z) == null, "Probe retained or loaded an absent chunk");
            System.out.println("Questweft remote chunk absent=" + absent + " reading=" + unloaded);
            level.setChunkForced(x, z, true);
        });
        test.runAtTickTime(520, () -> {
            var current = level.getBlockEntity(shaft);
            long loaded = probe("rpm", current);
            // A ticket can return while a chunk is pending disk eviction. In that case
            // Forge reuses the live tile. Require stale rejection for every replaced tile.
            verify(loaded == 16 && (current == previous[0] || probe("rpm", previous[0]) < 0),
                    "Remote chunk reload failed");
            System.out.println("Questweft remote chunk reloaded=" + loaded + " reusedTile=" + (current == previous[0]));
            level.removeBlock(shaft, false);
            verify(probe("rpm", current) < 0 && probe("rpm", previous[0]) < 0, "Removed shaft credited");
            level.setBlock(shaft, AllBlocks.SHAFT.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
        });
        test.runAtTickTime(555, () -> {
            long fresh = probe("rpm", level.getBlockEntity(shaft)), stale = probe("rpm", previous[0]);
            verify(fresh == 16 && stale < 0, "Replacement shaft invalid");
            System.out.println("Questweft remote shaft replacement=" + fresh + " stale=" + stale);
            level.setChunkForced(x, z, false);
        });
    }

    private void lathe(BlockPos bearing) {
        var motor = bearing.below();
        level.setBlock(motor, AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP), 3);
        level.setBlock(bearing, AllBlocks.MECHANICAL_BEARING.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP), 3);
        level.setBlock(bearing.above(), AllBlocks.MECHANICAL_DRILL.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP), 3);
        var spindle = (MechanicalBearingBlockEntity) level.getBlockEntity(bearing);
        test.runAtTickTime(15, spindle::assemble);
        test.runAtTickTime(70, () -> {
            verify(probe("moving_blocks", spindle) == 1 && probe("moving_actors", spindle) == 1
                    && probe("bearing", spindle) == 1 && probe("loaded_members", spindle) >= 2,
                    "Bearing blocks " + probe("moving_blocks", spindle) + " actors " + probe("moving_actors", spindle)
                    + " members " + probe("loaded_members", spindle));
            spindle.disassemble();
        });
        test.runAtTickTime(85, () -> {
            verify(probe("moving_blocks", spindle) == 0 && probe("moving_actors", spindle) == 0,
                    "Stopped bearing still credited");
            level.removeBlock(bearing, false);
            level.setBlock(bearing, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y), 3);
        });
        test.runAtTickTime(110, () -> {
            verify(probe("rpm", spindle) < 0 && probe("rpm", level.getBlockEntity(bearing)) == 16,
                    "Replaced bearing reported stale RPM");
            System.out.println("Questweft bearing 1 moving drill actor, disassembled 0, old RPM unavailable, replacement 16");
        });
    }

    private void boiler(BlockPos base) {
        var burner = AllBlocks.BLAZE_BURNER.getDefaultState()
                .setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING);
        level.setBlock(base.below(), burner, 3);
        BlazeBurnerBlock.tryInsert(burner, level, base.below(), new ItemStack(Items.COAL), false, false, false);
        for (int i = 0; i < 4; i++) level.setBlock(base.above(i), AllBlocks.FLUID_TANK.getDefaultState(), 3);
        var tank = (FluidTankBlockEntity) level.getBlockEntity(base);
        var enginePos = base.east();
        var engine = AllBlocks.STEAM_ENGINE.getDefaultState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
        var shaft = SteamEngineBlock.getShaftPos(engine, enginePos);
        test.runAtTickTime(15, () -> {
            level.setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z), 3);
            level.setBlock(enginePos, engine, 3);
        });
        for (int tick = 25; tick < 320; tick++) test.runAtTickTime(tick, () ->
            tank.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.WEST).ifPresent(handler ->
                    handler.fill(new FluidStack(Fluids.WATER, 20), IFluidHandler.FluidAction.EXECUTE)));
        test.runAtTickTime(300, () -> {
            var rpm = probe("steam_rpm", level.getBlockEntity(shaft));
            long engines = probe("attached_engines", tank), water = probe("boiler_water", tank), heat = probe("boiler_level", tank);
            System.out.println("Questweft steam engines=" + engines + " water=" + water + " level=" + heat
                    + " shaftRPM=" + rpm + " tankSize=" + tank.getTotalTankSize() + " activeHeat=" + tank.boiler.activeHeat);
            verify(engines == 1 && water >= 10 && heat == 1 && rpm > 0, "No powered steam output");
            level.removeBlock(enginePos, false);
        });
        test.runAtTickTime(400, () -> verify(probe("attached_engines", tank) == 0
                && probe("steam_rpm", level.getBlockEntity(shaft)) <= 0, "Disconnected engine kept power"));
    }

    private void stock(BlockPos packager) {
        level.setBlock(packager.below(), Blocks.BARREL.defaultBlockState(), 3);
        var inventory = (BarrelBlockEntity) level.getBlockEntity(packager.below());
        inventory.setItem(0, new ItemStack(Items.IRON_INGOT, 16));
        level.setBlock(packager, AllBlocks.PACKAGER.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP), 3);
        level.setBlock(packager.east(), AllBlocks.STOCK_LINK.getDefaultState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.WALL)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST), 3);
        var link = (PackagerLinkBlockEntity) level.getBlockEntity(packager.east());
        var face = packager.west();
        level.setBlock(face.below(), Blocks.STONE.defaultBlockState(), 3);
        level.setBlock(face, AllBlocks.FACTORY_GAUGE.getDefaultState()
                .setValue(BlockStateProperties.ATTACH_FACE, AttachFace.FLOOR), 3);
        var gauge = (FactoryPanelBlockEntity) level.getBlockEntity(face);
        // A gauge without a panel removes itself on its first tick.
        var slot = FactoryPanelBlock.PanelSlot.TOP_LEFT;
        verify(gauge.addPanel(slot, link.behaviour.freqId), "No panel added");
        test.runAtTickTime(20, () -> {
            var panel = gauge.panels.get(slot);
            panel.setFilter(new ItemStack(Items.IRON_INGOT));
            panel.setValueSettings(null, new ValueSettings(0, 8), false);
        });
        test.runAtTickTime(150, () -> {
            long links = probe("stock_link", link), panels = probe("active_panels", gauge), satisfied = probe("satisfied_panels", gauge);
            var panel = gauge.panels.get(FactoryPanelBlock.PanelSlot.TOP_LEFT);
            System.out.println("Questweft stock links=" + links + " panels=" + panels + " satisfied=" + satisfied
                    + " filter=" + panel.getFilter() + " amount=" + panel.getAmount() + " waiting=" + panel.waitingForNetwork);
            verify(links == 1 && panels == 1 && satisfied == 1, "Stock gauge did not detect supply");
            inventory.clearContent();
            inventory.setChanged();
        });
        test.runAtTickTime(370, () -> verify(probe("satisfied_panels", gauge) == 0,
                "Empty inventory left satisfied panel"));
    }
}
