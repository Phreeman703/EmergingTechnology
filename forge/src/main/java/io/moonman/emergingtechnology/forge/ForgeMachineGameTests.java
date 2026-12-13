package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.content.AdapterProbeBlockEntity;
import io.moonman.emergingtechnology.content.AdapterProbeContent;
import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.gametest.FillerGameTestScenarios;
import io.moonman.emergingtechnology.gametest.GameTestBounds;
import io.moonman.emergingtechnology.gametest.HydroponicGameTestScenarios;
import io.moonman.emergingtechnology.gametest.MachineGameTestScenarios;
import io.moonman.emergingtechnology.gametest.ProcessorGameTestScenarios;
import io.moonman.emergingtechnology.gametest.RegressionGameTestScenarios;
import io.moonman.emergingtechnology.gametest.WorldgenGameTestScenarios;
import io.moonman.emergingtechnology.machines.algaebioreactor.AlgaeBioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.biomass.BiomassGeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.bioreactor.BioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.collector.CollectorBlockEntity;
import io.moonman.emergingtechnology.machines.cooker.CookerBlockEntity;
import io.moonman.emergingtechnology.machines.diffuser.DiffuserBlockEntity;
import io.moonman.emergingtechnology.machines.fabricator.FabricatorBlockEntity;
import io.moonman.emergingtechnology.machines.harvester.HarvesterBlockEntity;
import io.moonman.emergingtechnology.machines.hydroponic.HydroponicBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.machines.light.LightBlockEntity;
import io.moonman.emergingtechnology.machines.optimiser.OptimiserBlockEntity;
import io.moonman.emergingtechnology.machines.processor.ProcessorBlockEntity;
import io.moonman.emergingtechnology.machines.scaffolder.ScaffolderBlockEntity;
import io.moonman.emergingtechnology.machines.scrubber.ScrubberBlockEntity;
import io.moonman.emergingtechnology.machines.shredder.ShredderBlockEntity;
import io.moonman.emergingtechnology.machines.speaker.SpeakerBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;

import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;

import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.ForgeGameTestHooks;
import net.minecraftforge.gametest.GameTest;
import net.minecraftforge.gametest.GameTestNamespace;
import net.minecraftforge.gametest.GameTestPrefix;
import net.minecraftforge.registries.DeferredRegister;

// Machine vertical slice tests: production cycles, the energy network walk
// (consumer machine + foreign tile through the platform receiver), injector
// chaining, config parameters, save/load and the machine menus.
@GameTestNamespace(MachineContent.MOD_ID)
@GameTestPrefix("gametests")
public final class ForgeMachineGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
        DeferredRegister.create(Registries.TEST_FUNCTION, MachineContent.MOD_ID);

    static {
        Map<Identifier, ForgeGameTestHooks.TestReference> tests =
            ForgeGameTestHooks.gatherTests(ForgeMachineGameTests.class, new ForgeMachineGameTests());
        for (Map.Entry<Identifier, ForgeGameTestHooks.TestReference> entry : tests.entrySet()) {
            // gatherTests snake-converts plain method names but passes custom
            // @GameTest(name = ...) values through untouched; the defensive
            // camel->snake conversion keeps every path in the [a-z0-9/._-] set
            // the Identifier format and the test-instance JSONs expect.
            String snake = entry.getKey().getPath().replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
            TEST_FUNCTIONS.register(snake, entry.getValue()::consumer);
        }
    }

    private ForgeMachineGameTests() {
    }

    @GameTest
    public void testMachineBiomassCycle(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.BIOMASS_GENERATOR_BLOCK);
        BiomassGeneratorBlockEntity machine = biomassAt(helper, pos);
        if (machine == null) {
            return;
        }
        machine.inventory().insert(0, new ItemStack(MachineContent.BIOMASS_ITEM, 2), false);
        helper.startSequence()
            .thenExecuteAfter(45, () -> MachineGameTestScenarios.verifyBiomassFullCycle(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testMachineBiomassEnergyPushConsumer(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockPos consumerPos = new BlockPos(2, 1, 1);
        helper.setBlock(pos, MachineContent.BIOMASS_GENERATOR_BLOCK);
        helper.setBlock(consumerPos, MachineContent.INJECTOR_BLOCK);
        BiomassGeneratorBlockEntity generator = biomassAt(helper, pos);
        InjectorBlockEntity injector = injectorAt(helper, consumerPos);
        if (generator == null || injector == null) {
            return;
        }
        generator.inventory().insert(0, new ItemStack(MachineContent.BIOMASS_ITEM, 1), false);
        helper.startSequence()
            .thenExecuteAfter(45, () -> MachineGameTestScenarios.verifyEnergyPushedToConsumerMachine(
                helper, generator, injector))
            .thenSucceed();
    }

    @GameTest
    public void testMachineEnergyPushForeign(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockPos foreignPos = new BlockPos(2, 1, 1);
        helper.setBlock(pos, MachineContent.BIOMASS_GENERATOR_BLOCK);
        helper.setBlock(foreignPos, AdapterProbeContent.ADAPTER_PROBE_BLOCK);
        BiomassGeneratorBlockEntity generator = biomassAt(helper, pos);
        AdapterProbeBlockEntity foreign = adapterAt(helper, foreignPos);
        if (generator == null || foreign == null) {
            return;
        }
        generator.inventory().insert(0, new ItemStack(MachineContent.BIOMASS_ITEM, 2), false);
        helper.startSequence()
            .thenExecuteAfter(45, () -> MachineGameTestScenarios.verifyEnergyPushedToForeignTile(
                helper, generator, foreign.getEnergy().getStored()))
            .thenSucceed();
    }

    @GameTest
    public void testMachineInjectorCycle(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        InjectorBlockEntity machine = injectorAt(helper, pos);
        if (machine == null) {
            return;
        }
        machine.fluidTanks()[machine.externalFillTankIndex()]
            .fill(ModFluidIds.WATER, 2000, false);
        machine.inventory().insert(0, new ItemStack(MachineContent.FERTILIZER_ITEM, 2), false);
        machine.energyCapabilityView().receive(1000, false);
        helper.startSequence()
            .thenExecuteAfter(30, () -> MachineGameTestScenarios.verifyInjectorFullCycle(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testMachineInjectorNutrientPushConsumer(GameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(1, 1, 1);
        BlockPos targetPos = new BlockPos(2, 1, 1);
        helper.setBlock(sourcePos, MachineContent.INJECTOR_BLOCK);
        helper.setBlock(targetPos, AdapterProbeContent.ADAPTER_PROBE_BLOCK);
        InjectorBlockEntity source = injectorAt(helper, sourcePos);
        AdapterProbeBlockEntity target = adapterAt(helper, targetPos);
        if (source == null || target == null) {
            return;
        }
        // Ten full operations fill the source tank to the transfer threshold
        // (600 mB); only then does the nutrient push fire.
        source.fluidTanks()[source.externalFillTankIndex()]
            .fill(ModFluidIds.WATER, 3000, false);
        source.inventory().insert(0, new ItemStack(MachineContent.FERTILIZER_ITEM, 16), false);
        source.energyCapabilityView().receive(8000, false);
        helper.succeedWhen(() -> MachineGameTestScenarios.verifyNutrientPushedToConsumer(helper, target.getTank()));
    }

    @GameTest
    public void testMachineConfig(GameTestHelper helper) {
        MachineGameTestScenarios.verifyMachineConfig(helper);
    }

    @GameTest
    public void testMachineSaveLoad(GameTestHelper helper) {
        BlockPos biomassPos = new BlockPos(1, 1, 1);
        BlockPos injectorPos = new BlockPos(3, 1, 1);
        helper.setBlock(biomassPos, MachineContent.BIOMASS_GENERATOR_BLOCK);
        helper.setBlock(injectorPos, MachineContent.INJECTOR_BLOCK);
        BiomassGeneratorBlockEntity biomass = biomassAt(helper, biomassPos);
        InjectorBlockEntity injector = injectorAt(helper, injectorPos);
        if (biomass == null || injector == null) {
            return;
        }
        biomass.inventory().insert(0, new ItemStack(MachineContent.BIOMASS_ITEM, 2), false);
        injector.fluidTanks()[injector.externalFillTankIndex()]
            .fill(ModFluidIds.WATER, 1000, false);
        injector.inventory().insert(0, new ItemStack(MachineContent.FERTILIZER_ITEM, 3), false);
        injector.energyCapabilityView().receive(500, false);
        helper.startSequence()
            .thenExecuteAfter(6, () -> {
                MachineGameTestScenarios.verifyBiomassSaveLoad(helper, biomass);
                MachineGameTestScenarios.verifyInjectorSaveLoad(helper, injector);
            })
            .thenSucceed();
    }

    @GameTest
    public void testMachineInventoryLegacyNbt(GameTestHelper helper) {
        MachineGameTestScenarios.verifyMachineInventoryLegacyNbt(helper);
    }

    @GameTest
    public void testMachineSupplierPostConstruct(GameTestHelper helper) {
        MachineGameTestScenarios.verifySupplierPostConstruct(helper);
    }

    @GameTest
    public void testMachineMenu(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.BIOMASS_GENERATOR_BLOCK);
        BiomassGeneratorBlockEntity machine = biomassAt(helper, pos);
        if (machine == null) {
            return;
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var type = MachineContent.menuTypeFor(machine);
        MachineMenu serverMenu = new MachineMenu(type, 1, player.getInventory(), machine);
        MachineMenu clientMenu = new MachineMenu(type, 1, player.getInventory());
        MachineGameTestScenarios.verifyMachineMenuData(helper, serverMenu, clientMenu);
    }

    @GameTest
    public void testMachineAutomationExtraction(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.BIOMASS_GENERATOR_BLOCK);
        BiomassGeneratorBlockEntity machine = biomassAt(helper, pos);
        if (machine == null) {
            return;
        }
        var blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        var cap = blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, null).resolve().orElse(null);
        if (cap == null) {
            helper.fail("Item capability missing");
            return;
        }
        MachineGameTestScenarios.verifyAutomationExtraction(helper, machine,
            (slot, amount) -> cap.extractItem(slot, amount, false).getCount());
    }

    @GameTest
    public void testMachineStackMergeInsert(GameTestHelper helper) {
        MachineGameTestScenarios.verifyStackMergeInsert(helper);
    }

    @GameTest
    public void testMachineStackMergeInternal(GameTestHelper helper) {
        MachineGameTestScenarios.verifyStackMergeInsertInternal(helper);
    }

    private static BiomassGeneratorBlockEntity biomassAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BiomassGeneratorBlockEntity machine)) {
            helper.fail("Biomass generator block entity missing");
            return null;
        }
        return machine;
    }

    private static InjectorBlockEntity injectorAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof InjectorBlockEntity machine)) {
            helper.fail("Injector block entity missing");
            return null;
        }
        return machine;
    }

    private static AdapterProbeBlockEntity adapterAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof AdapterProbeBlockEntity blockEntity)) {
            helper.fail("Adapter test block entity missing");
            return null;
        }
        return blockEntity;
    }

    private static ShredderBlockEntity shredderAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ShredderBlockEntity machine)) {
            helper.fail("Shredder block entity missing");
            return null;
        }
        return machine;
    }

    @GameTest
    public void testProcessorShredderCycle(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.SHREDDER_BLOCK);
        ShredderBlockEntity machine = shredderAt(helper, pos);
        if (machine == null) {
            return;
        }
        machine.energyCapabilityView().receive(5000, false);
        machine.inventory().insert(0, new ItemStack(Items.SUGAR_CANE), false);
        helper.startSequence()
            .thenExecuteAfter(30, () -> ProcessorGameTestScenarios.verifyShredderCycle(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testProcessorProcessorCycle(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.PROCESSOR_BLOCK);
        ProcessorBlockEntity machine = processorAt(helper, pos);
        if (machine == null) {
            return;
        }
        machine.fluidTanks()[machine.externalFillTankIndex()].fill(ModFluidIds.WATER, 2000, false);
        machine.energyCapabilityView().receive(2000, false);
        machine.inventory().insert(0, new ItemStack(ContentItems.SHREDDED_PLASTIC, 4), false);
        helper.startSequence()
            .thenExecuteAfter(40, () -> ProcessorGameTestScenarios.verifyProcessorCycle(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testProcessorWaterRoundTrip(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.PROCESSOR_BLOCK);
        ProcessorBlockEntity machine = processorAt(helper, pos);
        if (machine == null) {
            return;
        }
        machine.fluidTanks()[machine.externalFillTankIndex()].fill(ModFluidIds.WATER, 1234, false);
        ProcessorGameTestScenarios.verifyProcessorWaterRoundTrip(helper, machine);
    }

    @GameTest
    public void testProcessorCookerCycle(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.COOKER_BLOCK);
        CookerBlockEntity machine = cookerAt(helper, pos);
        if (machine == null) {
            return;
        }
        // The cooker builds its recipe table on the first cycle; insert after
        // the table exists (the input validator rejects while it is empty).
        helper.startSequence()
            .thenExecuteAfter(5, () -> machine.inventory().insert(0, new ItemStack(Items.BEEF), false))
            .thenExecuteAfter(325, () -> ProcessorGameTestScenarios.verifyCookerCycle(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testProcessorCollectorState(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 1, 1);
        helper.setBlock(pos, MachineContent.COLLECTOR_BLOCK);
        // Floating on water: the 5x5 neighbourhood (24 water blocks).
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx != 0 || dz != 0) {
                    helper.setBlock(pos.offset(dx, 0, dz), Blocks.WATER);
                }
            }
        }
        CollectorBlockEntity machine = collectorAt(helper, pos);
        if (machine == null) {
            return;
        }
        helper.startSequence()
            .thenExecuteAfter(40, () -> ProcessorGameTestScenarios.verifyCollectorGuardAndState(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testProcessorOptimiserBoost(GameTestHelper helper) {
        BlockPos optimiserPos = new BlockPos(1, 1, 1);
        BlockPos shredderPos = new BlockPos(2, 1, 1);
        helper.setBlock(optimiserPos, MachineContent.OPTIMISER_BLOCK);
        helper.setBlock(shredderPos, MachineContent.SHREDDER_BLOCK);
        OptimiserBlockEntity optimiser = optimiserAt(helper, optimiserPos);
        ShredderBlockEntity shredder = shredderAt(helper, shredderPos);
        if (optimiser == null || shredder == null) {
            return;
        }
        optimiser.energyCapabilityView().receive(2000, false);
        optimiser.fluidTanks()[optimiser.externalFillTankIndex()].fill(ModFluidIds.WATER, 2000, false);
        optimiser.inventory().insert(0, new ItemStack(ContentItems.CIRCUIT_BASIC), false);
        // 1.12 button protocol: odd ids assign a progress core (twice).
        optimiser.clickMenuButton(7);
        optimiser.clickMenuButton(7);
        shredder.energyCapabilityView().receive(5000, false);
        // Direct scenario call: the optimiser cycle runs synchronously and
        // the shredder's packet is asserted before its next tick (no race).
        ProcessorGameTestScenarios.verifyOptimiserBoost(helper, optimiser, shredder);
    }

    @GameTest
    public void testProcessorFabricatorCycle(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.FABRICATOR_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof FabricatorBlockEntity machine)) {
            helper.fail("Fabricator block entity missing");
            return;
        }
        machine.energyCapabilityView().receive(5000, false);
        machine.inventory().insert(0, new ItemStack(ContentItems.FILAMENT, 64), false);
        machine.clickMenuButton(102);
        helper.startSequence()
            .thenExecuteAfter(120, () -> ProcessorGameTestScenarios.verifyFabricatorCycle(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testProcessorBioreactorCycle(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.BIOREACTOR_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BioreactorBlockEntity machine)) {
            helper.fail("Bioreactor block entity missing");
            return;
        }
        machine.energyCapabilityView().receive(20000, false);
        machine.fluidTanks()[machine.externalFillTankIndex()].fill(ModFluidIds.WATER, 10000, false);
        machine.inventory().insert(0, new ItemStack(ContentItems.SYRINGE_COW), false);
        helper.startSequence()
            .thenExecuteAfter(260, () -> ProcessorGameTestScenarios.verifyBioreactorCycle(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testProcessorAlgaeBioreactorCycle(GameTestHelper helper) {
        BlockPos machinePos = new BlockPos(1, 1, 1);
        BlockPos lightPos = new BlockPos(1, 2, 1);
        helper.setBlock(machinePos, MachineContent.ALGAEBIOREACTOR_BLOCK);
        helper.setBlock(lightPos, MachineContent.LIGHT_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(machinePos)) instanceof AlgaeBioreactorBlockEntity machine)
            || !(helper.getLevel().getBlockEntity(helper.absolutePos(lightPos)) instanceof LightBlockEntity light)) {
            helper.fail("Algae bioreactor or grow light block entity missing");
            return;
        }
        machine.energyCapabilityView().receive(5000, false);
        machine.fluidTanks()[0].fill(ModFluidIds.WATER, 5000, false);
        machine.fluidTanks()[1].fill(ModFluidIds.CARBON_DIOXIDE, 5000, false);
        machine.inventory().insert(0, new ItemStack(ContentItems.ALGAE, 1), false);
        light.energyCapabilityView().receive(2000, false);
        light.inventory().insert(0, new ItemStack(ContentItems.PURPLE_BULB), false);
        // Usage 250/tick drains the 5000 buffer in 20 ticks; the UV bulb
        // divides the 400-tick base to 25 ticks, so top up mid-cycle.
        helper.startSequence()
            .thenExecuteAfter(10, () -> machine.energyCapabilityView().receive(2000, false))
            .thenExecuteAfter(20, () -> machine.energyCapabilityView().receive(2000, false))
            .thenExecuteAfter(30, () -> ProcessorGameTestScenarios.verifyAlgaeBioreactorCycle(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testProcessorDiffuserGuards(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.DIFFUSER_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof DiffuserBlockEntity machine)) {
            helper.fail("Diffuser block entity missing");
            return;
        }
        machine.energyCapabilityView().receive(5000, false);
        machine.fluidTanks()[machine.externalFillTankIndex()].fill(ModFluidIds.CARBON_DIOXIDE, 10000, false);
        // No nozzle in the slot: the boost must never fire.
        helper.startSequence()
            .thenExecuteAfter(40, () -> ProcessorGameTestScenarios.verifyDiffuserGuards(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testProcessorDiffuserBoost(GameTestHelper helper) {
        BlockPos diffuserPos = new BlockPos(1, 1, 1);
        BlockPos cropPos = new BlockPos(2, 1, 1);
        helper.setBlock(diffuserPos, MachineContent.DIFFUSER_BLOCK);
        helper.setBlock(cropPos, Blocks.WHEAT);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(diffuserPos)) instanceof DiffuserBlockEntity machine)) {
            helper.fail("Diffuser block entity missing");
            return;
        }
        machine.energyCapabilityView().receive(5000, false);
        machine.fluidTanks()[machine.externalFillTankIndex()].fill(ModFluidIds.CARBON_DIOXIDE, 10000, false);
        machine.inventory().insert(0, new ItemStack(ContentItems.NOZZLE_PRECISE), false);
        ProcessorGameTestScenarios.verifyDiffuserBoost(helper, machine, cropPos);
    }

    @GameTest
    public void testLightPowered(GameTestHelper helper) {
        BlockPos lightPos = new BlockPos(1, 3, 1);
        BlockPos cropPos = new BlockPos(1, 1, 1);
        helper.setBlock(new BlockPos(1, 0, 1), Blocks.DIRT);
        helper.setBlock(cropPos, Blocks.WHEAT);
        helper.setBlock(lightPos, MachineContent.LIGHT_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(lightPos)) instanceof LightBlockEntity light)) {
            helper.fail("Grow light block entity missing");
            return;
        }
        light.energyCapabilityView().receive(6000, false);
        light.inventory().insert(0, new ItemStack(ContentItems.PURPLE_BULB), false);
        ProcessorGameTestScenarios.verifyGrowLight(helper, light, lightPos, cropPos);
    }

    @GameTest
    public void testGrowBedCycle(GameTestHelper helper) {
        BlockPos bedPos = new BlockPos(1, 1, 1);
        helper.setBlock(bedPos, MachineContent.HYDROPONIC_BLOCK);
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.WHEAT);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(bedPos)) instanceof HydroponicBlockEntity bed)) {
            helper.fail("Grow bed block entity missing");
            return;
        }
        bed.inventory().insert(0, new ItemStack(Items.CLAY_BALL), false);
        bed.fluidTanks()[0].fill(ModFluidIds.WATER, 1000, false);
        HydroponicGameTestScenarios.verifyGrowBedCycle(helper, bed);
    }

    @GameTest
    public void testGrowBedPlanting(GameTestHelper helper) {
        BlockPos bedPos = new BlockPos(2, 1, 2);
        BlockPos dryPos = new BlockPos(4, 1, 2);
        helper.setBlock(bedPos, MachineContent.HYDROPONIC_BLOCK);
        helper.setBlock(dryPos, MachineContent.HYDROPONIC_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(bedPos)) instanceof HydroponicBlockEntity bed)
            || !(helper.getLevel().getBlockEntity(helper.absolutePos(dryPos)) instanceof HydroponicBlockEntity dryBed)) {
            helper.fail("Grow bed block entities missing");
            return;
        }
        bed.fluidTanks()[0].fill(ModFluidIds.WATER, 1000, false);
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.WHEAT);
        helper.startSequence()
            .thenExecuteAfter(20, () -> HydroponicGameTestScenarios.verifyPlantAdapterSurvival(helper, bed, dryBed))
            .thenSucceed();
    }

    @GameTest
    public void testScaffolderCycle(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        BlockPos generatorPos = new BlockPos(2, 1, 1);
        helper.setBlock(pos, MachineContent.SCAFFOLDER_BLOCK);
        helper.setBlock(generatorPos, MachineContent.BIOMASS_GENERATOR_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ScaffolderBlockEntity machine)) {
            helper.fail("Scaffolder block entity missing");
            return;
        }
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(generatorPos)) instanceof BiomassGeneratorBlockEntity generator)) {
            helper.fail("Biomass generator block entity missing");
            return;
        }
        machine.inventory().insert(0, new ItemStack(ContentItems.PLASTIC_TISSUE_SCAFFOLD), false);
        machine.inventory().insert(2, new ItemStack(ContentItems.SAMPLE_COW), false);
        // 200 progress ticks x 250 energy = 50k per cycle вЂ” exactly the
        // biomass generator's 250/tick for 8 fuel units; 10 units give slack
        // while the machine network feeds the scaffolder every tick.
        generator.inventory().insert(0, new ItemStack(MachineContent.BIOMASS_ITEM, 10), false);
        helper.startSequence()
            .thenExecuteAfter(260, () -> ProcessorGameTestScenarios.verifyScaffolderCycle(helper, machine))
            .thenSucceed();
    }

    @GameTest
    public void testSpeakerCommand(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.SPEAKER_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof SpeakerBlockEntity speaker)) {
            helper.fail("Speaker block entity missing");
            return;
        }
        helper.startSequence()
            .thenExecuteAfter(2, () -> ProcessorGameTestScenarios.verifySpeakerCommand(helper, speaker))
            .thenSucceed();
    }

    @GameTest
    public void testScrubberTurbineState(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.SCRUBBER_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ScrubberBlockEntity scrubber)) {
            helper.fail("Scrubber block entity missing");
            return;
        }
        scrubber.fluidTanks()[0].fill(ModFluidIds.WATER, 10000, false);
        scrubber.energyCapabilityView().receive(10000, false);
        helper.startSequence()
            .thenExecuteAfter(2, () -> ProcessorGameTestScenarios.verifyScrubberTurbineState(helper, scrubber))
            .thenSucceed();
    }

    @GameTest
    public void testScrubberProducesGas(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.SCRUBBER_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ScrubberBlockEntity scrubber)) {
            helper.fail("Scrubber block entity missing");
            return;
        }
        helper.startSequence()
            .thenExecuteAfter(2, () -> ProcessorGameTestScenarios.verifyScrubberProducesGas(helper, scrubber))
            .thenSucceed();
    }

    @GameTest
    public void testHarvesterHarvests(GameTestHelper helper) {
        BlockPos harvesterPos = new BlockPos(1, 1, 1);
        BlockPos cropPos = new BlockPos(2, 1, 1);
        helper.setBlock(harvesterPos, MachineContent.HARVESTER_BLOCK);
        helper.setBlock(new BlockPos(2, 0, 1), Blocks.FARMLAND);
        helper.setBlock(cropPos, Blocks.WHEAT.defaultBlockState()
            .setValue(CropBlock.AGE, 7));
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(harvesterPos)) instanceof HarvesterBlockEntity harvester)) {
            helper.fail("Harvester block entity missing");
            return;
        }
        harvester.energyCapabilityView().receive(5000, false);
        harvester.cycle();
        ProcessorGameTestScenarios.verifyHarvesterHarvests(helper, harvester, cropPos);
    }

    @GameTest
    public void testHarvesterEnergyTransfer(GameTestHelper helper) {
        ProcessorGameTestScenarios.verifyHarvesterEnergyTransfer(helper);
    }

    @GameTest
    public void testAquaponicFishOutToggle(GameTestHelper helper) {
        ProcessorGameTestScenarios.verifyAquaponicFishOutToggle(helper);
    }

    @GameTest
    public void testAquaponicPortClearedOnBreak(GameTestHelper helper) {
        ProcessorGameTestScenarios.verifyAquaponicPortClearedOnBreak(helper);
    }

    // beta.120: the port forwards networked energy and the controller tanks
    // to in-mod machine pushes (the energy walk, the Water Filler).
    @GameTest
    public void testAquaponicPortForwardsResources(GameTestHelper helper) {
        ProcessorGameTestScenarios.verifyAquaponicPortForwardsResources(helper);
    }

    // Batch-5 review: the growth gate must cover sugar cane (the plantable
    // the gate once filtered out — only CropBlock grew).
    @GameTest
    public void testGrowBedSugarcane(GameTestHelper helper) {
        BlockPos bedPos = new BlockPos(1, 1, 1);
        helper.setBlock(bedPos, MachineContent.HYDROPONIC_BLOCK);
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.SUGAR_CANE);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(bedPos)) instanceof HydroponicBlockEntity bed)) {
            helper.fail("Grow bed block entity missing");
            return;
        }
        bed.inventory().insert(0, new ItemStack(Items.SAND), false);
        bed.fluidTanks()[0].fill(ModFluidIds.WATER, 4000, false);
        HydroponicGameTestScenarios.verifyGrowBedGrowsSugarCane(helper, bed);
    }

    // Batch-5 review: nether wart over a lava-watered bed grows too (the
    // lava ideal boost path).
    @GameTest
    public void testGrowBedNetherWart(GameTestHelper helper) {
        BlockPos bedPos = new BlockPos(1, 1, 1);
        helper.setBlock(bedPos, MachineContent.HYDROPONIC_BLOCK);
        helper.setBlock(new BlockPos(1, 2, 1), Blocks.NETHER_WART);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(bedPos)) instanceof HydroponicBlockEntity bed)) {
            helper.fail("Grow bed block entity missing");
            return;
        }
        bed.inventory().insert(0, new ItemStack(Items.DIRT), false);
        bed.fluidTanks()[0].fill(ModFluidIds.LAVA, 4000, false);
        HydroponicGameTestScenarios.verifyGrowBedGrowsNetherWart(helper, bed);
    }

    @GameTest
    public void testGrowBedLavaBucket(GameTestHelper helper) {
        HydroponicGameTestScenarios.verifyGrowBedLavaBucket(helper);
    }

    // Batch-5 review tests: aquaponic generation from fish, the automation
    // views and the menu layouts.
    @GameTest
    public void testAquaponicFluidFromFish(GameTestHelper helper) {
        ProcessorGameTestScenarios.verifyAquaponicFluidFromFish(helper);
    }

    @GameTest
    public void testAquaponicNoFishNoNutrient(GameTestHelper helper) {
        ProcessorGameTestScenarios.verifyAquaponicNoFishNoNutrient(helper);
    }

    @GameTest
    public void testAquaponicSurplusAutomation(GameTestHelper helper) {
        ProcessorGameTestScenarios.verifyAquaponicSurplusAutomation(helper);
    }

    @GameTest
    public void testHarvesterOutputAutomation(GameTestHelper helper) {
        ProcessorGameTestScenarios.verifyHarvesterOutputAutomation(helper);
    }

    @GameTest
    public void testMenuLayoutParity(GameTestHelper helper) {
        ProcessorGameTestScenarios.verifyMenuLayoutParity(helper);
    }

    @GameTest
    public void testFluidHiLoSync(GameTestHelper helper) {
        ProcessorGameTestScenarios.verifyFluidHiLoSync(helper);
    }

    @GameTest
    public void testMachineTankLegacyNbt(GameTestHelper helper) {
        // Review follow-up: the machine tank reads the stable {FluidName, Amount} tag.
        ProcessorGameTestScenarios.verifyMachineTankLegacyNbt(helper);
    }

    // beta.116 (batch 6): the polluted dirt/sand/gravel ores — placed features
    // exist (common datapack JSONs) and a tagged biome carries all three in its
    // underground_ores step (the loader's biome modifiers applied).
    @GameTest
    public void testPollutedOresWired(GameTestHelper helper) {
        WorldgenGameTestScenarios.verifyPollutedOresWired(helper);
    }

    @GameTest
    public void testWorldgenConfigRules(GameTestHelper helper) {
        WorldgenGameTestScenarios.verifyWorldgenConfigRules(helper);
    }

    private static ProcessorBlockEntity processorAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof ProcessorBlockEntity machine)) {
            helper.fail("Processor block entity missing");
            return null;
        }
        return machine;
    }

    private static CookerBlockEntity cookerAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof CookerBlockEntity machine)) {
            helper.fail("Cooker block entity missing");
            return null;
        }
        return machine;
    }

    private static CollectorBlockEntity collectorAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof CollectorBlockEntity machine)) {
            helper.fail("Collector block entity missing");
            return null;
        }
        return machine;
    }

    private static OptimiserBlockEntity optimiserAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof OptimiserBlockEntity machine)) {
            helper.fail("Optimiser block entity missing");
            return null;
        }
        return machine;
    }

    // A grow light uses direct power and leaves all neighbouring lights empty.
    @GameTest
    public void testLightDirectPower(GameTestHelper helper) {
        GameTestBounds.require(helper, new BlockPos(3, 1, 3));
        BlockPos sourcePos = new BlockPos(2, 1, 2);
        BlockPos[] targetPositions = {
            new BlockPos(2, 1, 1), new BlockPos(3, 1, 2), new BlockPos(2, 1, 3), new BlockPos(1, 1, 2)
        };
        helper.setBlock(sourcePos, MachineContent.LIGHT_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(sourcePos)) instanceof LightBlockEntity source)) {
            helper.fail("Source grow light block entity missing");
            return;
        }
        LightBlockEntity[] targets = new LightBlockEntity[targetPositions.length];
        for (int i = 0; i < targetPositions.length; i++) {
            helper.setBlock(targetPositions[i], MachineContent.LIGHT_BLOCK);
            if (!(helper.getLevel().getBlockEntity(helper.absolutePos(targetPositions[i])) instanceof LightBlockEntity target)) {
                helper.fail("Target grow light block entity missing at " + i);
                return;
            }
            targets[i] = target;
        }
        source.energyCapabilityView().receive(6000, false);
        source.inventory().insert(0, new ItemStack(ContentItems.PURPLE_BULB), false);
        source.cycle();
        ProcessorGameTestScenarios.verifyLightDirectPower(helper, source, targets);
    }

    // beta.108: the Water Filler (batch 5 pull-forward) must push water into
    // the adjacent machine tank.
    @GameTest
    public void testFillerFillsMachine(GameTestHelper helper) {
        BlockPos fillerPos = new BlockPos(1, 1, 1);
        BlockPos machinePos = new BlockPos(2, 1, 1);
        helper.setBlock(fillerPos, MachineContent.FILLER_BLOCK);
        helper.setBlock(machinePos, MachineContent.INJECTOR_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(machinePos)) instanceof InjectorBlockEntity injector)) {
            helper.fail("Injector block entity missing");
            return;
        }
        helper.startSequence()
            .thenExecuteAfter(40, () ->
                FillerGameTestScenarios.verifyFillerFillsMachine(helper, injector))
            .thenSucceed();
    }

    // beta.108 review: SMART_FILL must accept water AND CO2 through the
    // platform fluid adapter вЂ” isFluidValid previously rejected both for the
    // algae bioreactor because fillIndex == SMART_FILL.
    @GameTest
    public void testMachineTankSmartFill(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.ALGAEBIOREACTOR_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos))
                instanceof AlgaeBioreactorBlockEntity machine)) {
            helper.fail("Algae bioreactor block entity missing");
            return;
        }
        var handler = ForgeAdapters.tankHandler(machine.fluidTanks(),
            machine.externalFillTankIndex(), machine.externalDrainTankIndex());
        var water = new FluidStack(Fluids.WATER, 500);
        var carbonDioxide = new FluidStack(co2Fluid(), 500);
        if (!handler.isFluidValid(0, water)) {
            helper.fail("isFluidValid must accept water in SMART_FILL mode");
            return;
        }
        if (!handler.isFluidValid(1, carbonDioxide)) {
            helper.fail("isFluidValid must accept CO2 in SMART_FILL mode");
            return;
        }
        if (handler.fill(water, IFluidHandler.FluidAction.EXECUTE) <= 0) {
            helper.fail("The water tank must fill through the adapter");
            return;
        }
        if (handler.fill(carbonDioxide, IFluidHandler.FluidAction.EXECUTE) <= 0) {
            helper.fail("The CO2 tank must fill through the adapter");
            return;
        }
        ProcessorGameTestScenarios.verifyAlgaeBioreactorSmartFill(helper, machine);
    }

    @GameTest
    public void testDisabledRecipePolicy(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.SHREDDER_BLOCK);
        ShredderBlockEntity machine = shredderAt(helper, pos);
        if (machine == null) {
            return;
        }
        MachineGameTestScenarios.verifyDisabledRecipePolicy(helper, machine);
    }

    @GameTest
    public void testDisabledRecipeMatrix(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyDisabledRecipeMatrix(helper);
    }

    @GameTest
    public void testDisabledPlacedComponents(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyDisabledPlacedComponents(helper);
    }

    @GameTest
    public void testDisabledUtilityCycles(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyDisabledUtilityCycles(helper);
    }

    @GameTest
    public void testDisabledSolarCycles(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyDisabledSolarCycles(helper);
    }

    @GameTest
    public void testMachineStateMatrix(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyMachineStateMatrix(helper);
    }

    @GameTest
    public void testCollectorDeterministicCycle(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyCollectorDeterministicCycle(helper);
    }

    @GameTest
    public void testAquaponicForeignNutrientPush(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyAquaponicForeignNutrientPush(helper);
    }

    @GameTest
    public void testOptimiserProgressFields(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyOptimiserProgressFields(helper);
    }

    @GameTest
    public void testHydroponicMenuData(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyHydroponicMenuData(helper);
    }

    @GameTest
    public void testRegressionBlockProperties(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyBlockProperties(helper);
    }

    @GameTest
    public void testProductionLocales(GameTestHelper helper) {
        RegressionGameTestScenarios.verifyProductionLocales(helper);
    }

    private static Fluid co2Fluid() {
        return BuiltInRegistries.FLUID.getValueOrThrow(
            ResourceKey.create(Registries.FLUID,
                ModFluidIds.CARBON_DIOXIDE));
    }
}
