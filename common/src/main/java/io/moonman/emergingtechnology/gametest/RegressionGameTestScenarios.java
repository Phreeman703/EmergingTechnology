package io.moonman.emergingtechnology.gametest;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;
import io.moonman.emergingtechnology.content.ContentBlocks;
import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.machines.DiffuserHelper;
import io.moonman.emergingtechnology.helpers.machines.HydroponicHelper;
import io.moonman.emergingtechnology.helpers.machines.LightHelper;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponicport.AquaponicPortBlockEntity;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.machines.collector.CollectorBlockEntity;
import io.moonman.emergingtechnology.machines.diffuser.DiffuserBlockEntity;
import io.moonman.emergingtechnology.machines.filler.FillerBlockEntity;
import io.moonman.emergingtechnology.machines.generators.GeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.generators.PiezoelectricBlockEntity;
import io.moonman.emergingtechnology.machines.harvester.HarvesterBlockEntity;
import io.moonman.emergingtechnology.machines.hydroponic.HydroponicBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.machines.light.LightBlockEntity;
import io.moonman.emergingtechnology.machines.scrubber.ScrubberBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;
import io.moonman.emergingtechnology.recipes.AlgaeBioreactorRecipes;
import io.moonman.emergingtechnology.recipes.AquaponicRecipes;
import io.moonman.emergingtechnology.recipes.BiomassRecipes;
import io.moonman.emergingtechnology.recipes.BioreactorRecipes;
import io.moonman.emergingtechnology.recipes.CollectorRecipes;
import io.moonman.emergingtechnology.recipes.CookerRecipes;
import io.moonman.emergingtechnology.recipes.FabricatorRecipes;
import io.moonman.emergingtechnology.recipes.InjectorRecipes;
import io.moonman.emergingtechnology.recipes.MachineRecipe;
import io.moonman.emergingtechnology.recipes.OptimiserRecipes;
import io.moonman.emergingtechnology.recipes.ProcessorRecipes;
import io.moonman.emergingtechnology.recipes.ScaffolderRecipes;
import io.moonman.emergingtechnology.recipes.ScrubberRecipes;
import io.moonman.emergingtechnology.recipes.ShredderRecipes;
import io.moonman.emergingtechnology.recipes.view.FluidDisplayIngredient;
import io.moonman.emergingtechnology.recipes.view.MachineDisplayRecipe;
import io.moonman.emergingtechnology.recipes.view.MachineDisplayRecipeFactory;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.BooleanSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.TagValueInput;

import com.google.gson.JsonParser;

public final class RegressionGameTestScenarios {

    private static final String ADAPTER_GROUP_KEY = "itemGroup.emergingtechnology.adapter";
    private static final String LANG_ROOT = "/assets/emergingtechnology/lang/";

    private record RecipeGate(String name, BooleanSupplier disabledResult, BooleanSupplier enabledResult) {
    }

    private record MachineCase(String name, Block block, BlockEntityType<?> type) {
    }

    public static void verifyDisabledRecipeMatrix(GameTestHelper helper) {
        CookerRecipes.ensureBuilt(helper.getLevel());
        FabricatorRecipes.build();
        List<RecipeGate> gates = List.of(
            new RecipeGate("Algae Bioreactor",
                () -> !AlgaeBioreactorRecipes.isValidInput(new ItemStack(ContentItems.ALGAE)),
                () -> AlgaeBioreactorRecipes.isValidInput(new ItemStack(ContentItems.ALGAE))),
            new RecipeGate("Aquaponic",
                () -> !AquaponicRecipes.isValidInput(new ItemStack(Items.COD)),
                () -> AquaponicRecipes.isValidInput(new ItemStack(Items.COD))),
            new RecipeGate("Biomass",
                () -> !BiomassRecipes.isValidInput(new ItemStack(MachineContent.BIOMASS_ITEM)),
                () -> BiomassRecipes.isValidInput(new ItemStack(MachineContent.BIOMASS_ITEM))),
            new RecipeGate("Bioreactor",
                () -> !BioreactorRecipes.isValidInput(new ItemStack(ContentItems.SYRINGE_COW)),
                () -> BioreactorRecipes.isValidInput(new ItemStack(ContentItems.SYRINGE_COW))),
            new RecipeGate("Collector",
                () -> CollectorRecipes.getRandomRecoveredItemStack().isEmpty(),
                () -> !CollectorRecipes.getRandomRecoveredItemStack().isEmpty()),
            new RecipeGate("Cooker",
                () -> !CookerRecipes.canCookItemStack(new ItemStack(Items.BEEF)),
                () -> CookerRecipes.canCookItemStack(new ItemStack(Items.BEEF))),
            new RecipeGate("Diffuser",
                () -> !DiffuserHelper.isItemStackValid(new ItemStack(ContentItems.NOZZLE_PRECISE)),
                () -> DiffuserHelper.isItemStackValid(new ItemStack(ContentItems.NOZZLE_PRECISE))),
            new RecipeGate("Fabricator",
                () -> FabricatorRecipes.getRecipeByIndex(0) == null && FabricatorRecipes.getRecipeCount() == 0,
                () -> FabricatorRecipes.getRecipeByIndex(0) != null && FabricatorRecipes.getRecipeCount() > 0),
            new RecipeGate("Grow Bed",
                () -> !HydroponicHelper.isItemStackValid(new ItemStack(Items.CLAY_BALL)),
                () -> HydroponicHelper.isItemStackValid(new ItemStack(Items.CLAY_BALL))),
            new RecipeGate("Injector",
                () -> !InjectorRecipes.isValidInput(new ItemStack(MachineContent.FERTILIZER_ITEM)),
                () -> InjectorRecipes.isValidInput(new ItemStack(MachineContent.FERTILIZER_ITEM))),
            new RecipeGate("Grow Light",
                () -> !LightHelper.isItemStackValidBulb(new ItemStack(ContentItems.PURPLE_BULB)),
                () -> LightHelper.isItemStackValidBulb(new ItemStack(ContentItems.PURPLE_BULB))),
            new RecipeGate("Optimiser",
                () -> !OptimiserRecipes.isValidInput(new ItemStack(ContentItems.CIRCUIT_BASIC)),
                () -> OptimiserRecipes.isValidInput(new ItemStack(ContentItems.CIRCUIT_BASIC))),
            new RecipeGate("Processor",
                () -> !ProcessorRecipes.isValidInput(new ItemStack(ContentItems.SHREDDED_PLANT)),
                () -> ProcessorRecipes.isValidInput(new ItemStack(ContentItems.SHREDDED_PLANT))),
            new RecipeGate("Scaffolder",
                () -> !ScaffolderRecipes.isValidInput(new ItemStack(ContentItems.SAMPLE_COW))
                    && !ScaffolderRecipes.isItemStackValidScaffold(new ItemStack(ContentItems.PLASTIC_TISSUE_SCAFFOLD)),
                () -> ScaffolderRecipes.isValidInput(new ItemStack(ContentItems.SAMPLE_COW))
                    && ScaffolderRecipes.isItemStackValidScaffold(new ItemStack(ContentItems.PLASTIC_TISSUE_SCAFFOLD))),
            new RecipeGate("Scrubber",
                () -> !ScrubberRecipes.isBoostInput(new ItemStack(MachineContent.BIOCHAR_ITEM)),
                () -> ScrubberRecipes.isBoostInput(new ItemStack(MachineContent.BIOCHAR_ITEM))),
            new RecipeGate("Shredder",
                () -> !ShredderRecipes.isValidInput(new ItemStack(Items.SUGAR_CANE)),
                () -> ShredderRecipes.isValidInput(new ItemStack(Items.SUGAR_CANE))));

        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        setRecipeFlags(snapshot, true);
        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        try {
            for (RecipeGate gate : gates) {
                if (!gate.disabledResult().getAsBoolean()) {
                    helper.fail("Disabled recipe gate failed for " + gate.name());
                    return;
                }
            }
            if (!ProcessorRecipes.getRecipes().isEmpty() || !ShredderRecipes.getRecipes().isEmpty()
                || !CookerRecipes.getSyntheticRecipes().isEmpty() || !FabricatorRecipes.getRecipes().isEmpty()
                || !BioreactorRecipes.getRecipes().isEmpty() || !ScaffolderRecipes.recipes().isEmpty()
                || !CollectorRecipes.getRecipes().isEmpty() || !BiomassRecipes.getRecipes().isEmpty()
                || !AlgaeBioreactorRecipes.getRecipes().isEmpty() || !InjectorRecipes.getRecipes().isEmpty()
                || !OptimiserRecipes.getRecipes().isEmpty()) {
                helper.fail("Disabled read-only recipe views must all be empty");
                return;
            }
            if (!displayViewsEmpty()) {
                helper.fail("Disabled shared recipe displays must all be empty");
                return;
            }
            setRecipeFlags(snapshot, false);
            for (RecipeGate gate : gates) {
                if (!gate.enabledResult().getAsBoolean()) {
                    helper.fail("Re-enabled recipe gate failed for " + gate.name());
                    return;
                }
            }
            if (CookerRecipes.getSyntheticRecipes().size() != 4 || FabricatorRecipes.getRecipes().size() != 12
                || ProcessorRecipes.getRecipes().isEmpty() || ScaffolderRecipes.recipes().isEmpty()
                || CollectorRecipes.getRecipes().size() != 3 || OptimiserRecipes.getRecipes().size() != 3) {
                helper.fail("Enabled read-only recipe views have unexpected recipe counts");
                return;
            }
            List<MachineRecipe> copiedRecipes = ProcessorRecipes.getRecipes();
            copiedRecipes.getFirst().getInput().setCount(99);
            copiedRecipes.getFirst().getOutput().setCount(99);
            List<MachineRecipe> freshRecipes = ProcessorRecipes.getRecipes();
            if (freshRecipes.getFirst().getInput().getCount() == 99
                || freshRecipes.getFirst().getOutput().getCount() == 99) {
                helper.fail("Read-only machine recipe views must not expose working ItemStacks");
                return;
            }
            var fabricatorView = FabricatorRecipes.getRecipes();
            fabricatorView.getFirst().getInput().setCount(99);
            if (FabricatorRecipes.getRecipes().getFirst().getInput().getCount() == 99) {
                helper.fail("Fabricator read-only views must return independent stacks");
                return;
            }
            var optimiserView = OptimiserRecipes.getRecipes();
            optimiserView.getFirst().getInput().setCount(99);
            if (OptimiserRecipes.getRecipes().getFirst().getInput().getCount() == 99) {
                helper.fail("Optimiser read-only views must return independent stacks");
                return;
            }
            MachineDisplayRecipe display = MachineDisplayRecipeFactory.processor().getFirst();
            display.inputs().getFirst().setCount(99);
            display.outputs().getFirst().setCount(99);
            MachineDisplayRecipe freshDisplay = MachineDisplayRecipeFactory.processor().getFirst();
            if (freshDisplay.inputs().getFirst().getCount() == 99 || freshDisplay.outputs().getFirst().getCount() == 99) {
                helper.fail("Shared recipe displays must return independent stacks");
                return;
            }
            if (!MachineDisplayRecipeFactory.isSmeltingDisplay(furnaceDisplay(Items.FURNACE))
                || MachineDisplayRecipeFactory.isSmeltingDisplay(furnaceDisplay(Items.SMOKER))
                || MachineDisplayRecipeFactory.isSmeltingDisplay(furnaceDisplay(Items.BLAST_FURNACE))
                || MachineDisplayRecipeFactory.isSmeltingDisplay(furnaceDisplay(Items.CAMPFIRE))) {
                helper.fail("Shared cooker displays must accept only the furnace crafting station");
                return;
            }
            FluidDisplayIngredient fluid = FluidDisplayIngredient.of(ModFluidIds.WATER, 60);
            if (fluid.toPlatformAmount(1000) != 60 || fluid.toPlatformAmount(81000) != 4860) {
                helper.fail("Shared fluid displays must preserve mB for both platform fluid units");
                return;
            }
            if (AdapterConfigSchema.SCHEMA.bools().containsKey("speaker.disabled")
                || AdapterConfigSchema.SCHEMA.bools().containsKey("harvester.disableAnimations")
                || !AdapterConfigSchema.SCHEMA.ints().containsKey("speaker.listenRadius")
                || MachineConfig.speakerListenRadius() != 15) {
                helper.fail("The disabled-related config schema does not match the agreed policy");
                return;
            }
        } finally {
            MachineConfig.setAccess(previous);
        }
        helper.succeed();
    }

    private static FurnaceRecipeDisplay furnaceDisplay(Item station) {
        SlotDisplay input = new SlotDisplay.ItemStackSlotDisplay(new ItemStackTemplate(Items.BEEF));
        SlotDisplay output = new SlotDisplay.ItemStackSlotDisplay(new ItemStackTemplate(Items.COOKED_BEEF));
        SlotDisplay craftingStation = new SlotDisplay.ItemStackSlotDisplay(new ItemStackTemplate(station));
        return new FurnaceRecipeDisplay(input, SlotDisplay.AnyFuel.INSTANCE, output, craftingStation, 200, 0.0F);
    }

    private static boolean displayViewsEmpty() {
        return MachineDisplayRecipeFactory.processor().isEmpty() && MachineDisplayRecipeFactory.shredder().isEmpty()
            && MachineDisplayRecipeFactory.cooker().isEmpty() && MachineDisplayRecipeFactory.fabricator().isEmpty()
            && MachineDisplayRecipeFactory.bioreactor().isEmpty() && MachineDisplayRecipeFactory.scaffolder().isEmpty()
            && MachineDisplayRecipeFactory.collector().isEmpty() && MachineDisplayRecipeFactory.biomass().isEmpty()
            && MachineDisplayRecipeFactory.scrubber().isEmpty() && MachineDisplayRecipeFactory.algaeBioreactor().isEmpty()
            && MachineDisplayRecipeFactory.injector().isEmpty() && MachineDisplayRecipeFactory.hydroponic().isEmpty()
            && MachineDisplayRecipeFactory.light().isEmpty() && MachineDisplayRecipeFactory.diffuser().isEmpty()
            && MachineDisplayRecipeFactory.optimiser().isEmpty();
    }

    private static void setRecipeFlags(MultiloaderConfigSchema.Snapshot snapshot, boolean disabled) {
        List<String> sections = List.of(
            AdapterConfigSchema.SECTION_ALGAE_BIOREACTOR,
            AdapterConfigSchema.SECTION_AQUAPONIC,
            AdapterConfigSchema.SECTION_BIOMASS,
            AdapterConfigSchema.SECTION_BIOREACTOR,
            AdapterConfigSchema.SECTION_COLLECTOR,
            AdapterConfigSchema.SECTION_COOKER,
            AdapterConfigSchema.SECTION_DIFFUSER,
            AdapterConfigSchema.SECTION_FABRICATOR,
            AdapterConfigSchema.SECTION_GROWBED,
            AdapterConfigSchema.SECTION_INJECTOR,
            AdapterConfigSchema.SECTION_GROWLIGHT,
            AdapterConfigSchema.SECTION_PROCESSOR,
            AdapterConfigSchema.SECTION_SCAFFOLDER,
            AdapterConfigSchema.SECTION_SCRUBBER,
            AdapterConfigSchema.SECTION_SHREDDER);
        for (String section : sections) {
            snapshot.setBool(section, AdapterConfigSchema.PARAM_DISABLED, disabled);
        }
        snapshot.setBool(AdapterConfigSchema.SECTION_ELECTRICS, "optimiserDisabled", disabled);
    }

    public static void verifyDisabledPlacedComponents(GameTestHelper helper) {
        GameTestBounds.require(helper, new BlockPos(20, 3, 1));
        AquaponicBlockEntity aquaponic = placeMachine(helper, new BlockPos(1, 1, 1),
            MachineContent.AQUAPONIC_MACHINE_BLOCK, AquaponicBlockEntity.class);
        DiffuserBlockEntity diffuser = placeMachine(helper, new BlockPos(4, 1, 1),
            MachineContent.DIFFUSER_BLOCK, DiffuserBlockEntity.class);
        LightBlockEntity light = placeMachine(helper, new BlockPos(7, 3, 1),
            MachineContent.LIGHT_BLOCK, LightBlockEntity.class);
        HydroponicBlockEntity bed = placeMachine(helper, new BlockPos(10, 1, 1),
            MachineContent.HYDROPONIC_BLOCK, HydroponicBlockEntity.class);
        ScrubberBlockEntity scrubber = placeMachine(helper, new BlockPos(20, 1, 1),
            MachineContent.SCRUBBER_BLOCK, ScrubberBlockEntity.class);
        if (aquaponic == null || diffuser == null || light == null || bed == null || scrubber == null) {
            return;
        }
        BlockPos diffuserCrop = new BlockPos(5, 1, 1);
        BlockPos lightCrop = new BlockPos(7, 1, 1);
        BlockPos bedCrop = new BlockPos(10, 2, 1);
        helper.setBlock(diffuserCrop, Blocks.WHEAT);
        helper.setBlock(lightCrop, Blocks.WHEAT);
        helper.setBlock(bedCrop, Blocks.WHEAT);

        aquaponic.getWaterFluidHandler().fill(ModFluidIds.WATER, 1000, false);
        aquaponic.energyCapabilityView().receive(1000, false);
        aquaponic.getItemHandler().setItem(0, new ItemStack(Items.COD));
        aquaponic.getItemHandler().setItem(1, new ItemStack(Items.SALMON));
        aquaponic.getItemHandler().setItem(2, new ItemStack(Items.TROPICAL_FISH));
        diffuser.inventory().insertInternal(0, new ItemStack(ContentItems.NOZZLE_PRECISE), false);
        diffuser.energyCapabilityView().receive(5000, false);
        diffuser.fluidTanks()[0].fill(ModFluidIds.CARBON_DIOXIDE, 10000, false);
        light.inventory().insertInternal(0, new ItemStack(ContentItems.PURPLE_BULB), false);
        light.energyCapabilityView().receive(6000, false);
        bed.inventory().insertInternal(0, new ItemStack(Items.CLAY_BALL), false);
        bed.fluidTanks()[0].fill(ModFluidIds.WATER, 1000, false);
        scrubber.inventory().insertInternal(0, new ItemStack(MachineContent.BIOCHAR_ITEM), false);
        scrubber.fluidTanks()[0].fill(ModFluidIds.WATER, 10000, false);
        scrubber.energyCapabilityView().receive(10000, false);

        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        setRecipeFlags(snapshot, true);
        snapshot.setInt(AdapterConfigSchema.SECTION_DIFFUSER,
            AdapterConfigSchema.PARAM_DIFFUSER_BASE_BOOST_PROBABILITY, 101);
        snapshot.setInt(AdapterConfigSchema.SECTION_GROWLIGHT, "growthPurpleBulbModifier", 101);
        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        int generatedGas = 0;
        try {
            if (diffuser.inventory().isItemValid(0, new ItemStack(ContentItems.NOZZLE_LONG))
                || light.inventory().isItemValid(0, new ItemStack(ContentItems.RED_BULB))
                || bed.inventory().isItemValid(0, new ItemStack(Items.DIRT))) {
                helper.fail("Disabled machines must reject new nozzle/bulb/medium components");
                return;
            }
            aquaponic.cycle();
            diffuser.cycle(RandomSource.create(50));
            light.cycle(RandomSource.create(51));
            RandomSource bedRandom = RandomSource.create(52);
            for (int i = 0; i < 32
                && helper.getLevel().getBlockState(helper.absolutePos(bedCrop)).getValue(CropBlock.AGE) == 0; i++) {
                bed.cycle(bedRandom);
            }
            for (int i = 0; i < 200 && generatedGas == 0; i++) {
                if (scrubber.getWater() < MachineConfig.scrubberWaterBaseUsage()) {
                    scrubber.fluidTanks()[0].fill(ModFluidIds.WATER,
                        MachineContent.SCRUBBER_FLUID_CAPACITY, false);
                }
                if (scrubber.getEnergy() < MachineConfig.scrubberEnergyBaseUsage()) {
                    scrubber.energyCapabilityView().receive(MachineContent.SCRUBBER_ENERGY_CAPACITY, false);
                }
                scrubber.cycle();
                generatedGas = scrubber.getGas();
            }
        } finally {
            MachineConfig.setAccess(previous);
        }
        if (aquaponic.getNutrientFluid() != 3) {
            helper.fail("Installed fish must keep producing nutrient while disabled");
            return;
        }
        if (helper.getLevel().getBlockState(helper.absolutePos(diffuserCrop)).getValue(CropBlock.AGE) <= 0
            || helper.getLevel().getBlockState(helper.absolutePos(lightCrop)).getValue(CropBlock.AGE) <= 0
            || helper.getLevel().getBlockState(helper.absolutePos(bedCrop)).getValue(CropBlock.AGE) <= 0) {
            helper.fail("Installed nozzle/bulb/medium must keep boosting while disabled");
            return;
        }
        if (generatedGas <= 0 || scrubber.getInputStack().getCount() != 1) {
            helper.fail("Disabled Scrubber must generate CO2 without consuming biochar (gas="
                + generatedGas + ", water=" + scrubber.getWater() + ", energy=" + scrubber.getEnergy()
                + ", progress=" + scrubber.getProgress() + ", input=" + scrubber.getInputStack() + ")");
            return;
        }
        helper.succeed();
    }

    public static void verifyDisabledUtilityCycles(GameTestHelper helper) {
        GameTestBounds.require(helper, new BlockPos(4, 1, -1), new BlockPos(21, 1, 3));
        GeneratorBlockEntity wind = placeMachine(helper, new BlockPos(1, 1, 1),
            MachineContent.WIND_BLOCK, GeneratorBlockEntity.class);
        GeneratorBlockEntity tidal = placeMachine(helper, new BlockPos(6, 1, 1),
            MachineContent.TIDAL_GENERATOR_BLOCK, GeneratorBlockEntity.class);
        PiezoelectricBlockEntity piezo = placeMachine(helper, new BlockPos(11, 1, 1),
            MachineContent.PIEZOELECTRIC_BLOCK, PiezoelectricBlockEntity.class);
        BatteryBlockEntity battery = placeMachine(helper, new BlockPos(13, 1, 1),
            MachineContent.BATTERY_BLOCK, BatteryBlockEntity.class);
        InjectorBlockEntity batteryTarget = placeMachine(helper, new BlockPos(14, 1, 1),
            MachineContent.INJECTOR_BLOCK, InjectorBlockEntity.class);
        FillerBlockEntity filler = placeMachine(helper, new BlockPos(16, 1, 1),
            MachineContent.FILLER_BLOCK, FillerBlockEntity.class);
        InjectorBlockEntity fillerTarget = placeMachine(helper, new BlockPos(17, 1, 1),
            MachineContent.INJECTOR_BLOCK, InjectorBlockEntity.class);
        HarvesterBlockEntity harvester = placeMachine(helper, new BlockPos(20, 1, 1),
            MachineContent.HARVESTER_BLOCK, HarvesterBlockEntity.class);
        if (wind == null || tidal == null || piezo == null || battery == null || batteryTarget == null
            || filler == null || fillerTarget == null || harvester == null) {
            return;
        }
        BlockPos tidalPos = new BlockPos(6, 1, 1);
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                helper.setBlock(tidalPos.offset(x, 0, z), Blocks.WATER);
            }
        }
        helper.setBlock(tidalPos, MachineContent.TIDAL_GENERATOR_BLOCK);
        tidal = (GeneratorBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(tidalPos));
        BlockPos cropPos = new BlockPos(21, 1, 1);
        helper.setBlock(new BlockPos(21, 0, 1), Blocks.FARMLAND);
        helper.setBlock(cropPos, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7));
        harvester.energyCapabilityView().receive(5000, false);
        battery.energyStorage().setStored(1000);

        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        for (String key : List.of("windDisabled", "tidalDisabled", "piezoelectricDisabled", "batteryDisabled")) {
            snapshot.setBool(AdapterConfigSchema.SECTION_ELECTRICS, key, true);
        }
        snapshot.setBool(AdapterConfigSchema.SECTION_FILLER, AdapterConfigSchema.PARAM_DISABLED, true);
        snapshot.setBool(AdapterConfigSchema.SECTION_HARVESTER, AdapterConfigSchema.PARAM_DISABLED, true);
        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        try {
            wind.generate();
            tidal.generate();
            piezo.walkedOn();
            battery.cycle();
            filler.cycle();
            filler.cycle();
            harvester.cycle();
        } finally {
            MachineConfig.setAccess(previous);
        }
        if (wind.energyStorage().getStored() <= 0 || tidal.energyStorage().getStored() <= 0
            || piezo.energyStorage().getStored() <= 0) {
            helper.fail("Disabled utility generators must keep running");
            return;
        }
        if (batteryTarget.getEnergy() <= 0 || fillerTarget.getWater() <= 0) {
            helper.fail("Disabled Battery and Filler must keep running (batteryTarget="
                + batteryTarget.getEnergy() + ", fillerTarget=" + fillerTarget.getWater() + ")");
            return;
        }
        if (!harvester.inventory().getStackInSlot(1).is(Items.WHEAT)) {
            helper.fail("Disabled Harvester must keep harvesting");
            return;
        }
        helper.succeed();
    }

    public static void verifyDisabledSolarCycles(GameTestHelper helper) {
        GeneratorBlockEntity solar = placeMachine(helper, new BlockPos(1, 1, 1),
            MachineContent.SOLAR_BLOCK, GeneratorBlockEntity.class);
        GeneratorBlockEntity solarGlass = placeMachine(helper, new BlockPos(3, 1, 1),
            MachineContent.SOLAR_GLASS_MACHINE_BLOCK, GeneratorBlockEntity.class);
        if (solar == null || solarGlass == null) {
            return;
        }
        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        snapshot.setBool(AdapterConfigSchema.SECTION_ELECTRICS, "solarDisabled", true);
        snapshot.setBool(AdapterConfigSchema.SECTION_ELECTRICS, "solarglassDisabled", true);
        GeneratorBlockEntity solarTarget = solar;
        GeneratorBlockEntity glassTarget = solarGlass;
        helper.startSequence()
            .thenExecuteAfter(100, () -> {
                MachineConfig.Access previous = MachineConfig.access();
                MachineConfig.setAccess(() -> snapshot);
                try {
                    solarTarget.generate();
                    glassTarget.generate();
                    if (solarTarget.energyStorage().getStored() <= 0
                        || glassTarget.energyStorage().getStored() <= 0) {
                        helper.fail("Disabled Solar and Solar Glass must keep generating (solar="
                            + solarTarget.energyStorage().getStored() + ", glass="
                            + glassTarget.energyStorage().getStored() + ")");
                    }
                } finally {
                    MachineConfig.setAccess(previous);
                }
            })
            .thenSucceed();
    }

    private static <T extends MachineBlockEntity> T placeMachine(GameTestHelper helper, BlockPos pos,
        Block block, Class<T> type) {
        helper.setBlock(pos, block);
        Object blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
        if (!type.isInstance(blockEntity)) {
            helper.fail("Block entity missing for " + block + " at " + pos);
            return null;
        }
        return type.cast(blockEntity);
    }

    public static void verifyMachineStateMatrix(GameTestHelper helper) {
        for (MachineCase machineCase : machineCases()) {
            MachineBlockEntity machine = createMachine(helper, machineCase);
            if (machine == null) {
                return;
            }
            if (!verifyNegativeStorageRules(helper, machineCase, machine)) {
                return;
            }
            MachineItemStackHandler inventory = machine.inventory();
            if (inventory != null && inventory.getSlots() > 0) {
                inventory.insertInternal(0, new ItemStack(Items.DIRT, 3), false);
            }
            MachineEnergyStorage energy = machine.energyStorage();
            if (energy != null) {
                energy.setStored(Math.min(12345, energy.getCapacity()));
            }
            for (MachineFluidTank tank : machine.fluidTanks()) {
                int amount = Math.min(1234, tank.getCapacityMb());
                if (tank.acceptsFluid(ModFluidIds.WATER)) {
                    tank.fill(ModFluidIds.WATER, amount, false);
                } else if (tank.acceptsFluid(ModFluidIds.CARBON_DIOXIDE)) {
                    tank.fill(ModFluidIds.CARBON_DIOXIDE, amount, false);
                } else if (tank.acceptsFluid(ModFluidIds.NUTRIENT)) {
                    tank.fill(ModFluidIds.NUTRIENT, amount, false);
                }
            }
            CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
            MachineBlockEntity restored = createMachine(helper, machineCase);
            if (restored == null) {
                return;
            }
            restored.loadWithComponents(TagValueInput.create(
                ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
            CompoundTag restoredSave = restored.saveWithFullMetadata(helper.getLevel().registryAccess());
            if (!saved.equals(restoredSave)) {
                helper.fail("Exact save/load mismatch for " + machineCase.name()
                    + " (before=" + saved + ", after=" + restoredSave + ")");
                return;
            }
        }
        helper.succeed();
    }

    private static boolean verifyNegativeStorageRules(GameTestHelper helper, MachineCase machineCase,
        MachineBlockEntity machine) {
        MachineItemStackHandler inventory = machine.inventory();
        if (inventory != null) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                if (!machine.isOutputSlot(slot) && !inventory.isExtractOnly(slot)) {
                    continue;
                }
                ItemStack rejected = inventory.insert(slot, new ItemStack(Items.BEDROCK, 2), false);
                if (rejected.getCount() != 2 || !inventory.getStackInSlot(slot).isEmpty()) {
                    helper.fail("Output insertion negative check failed for " + machineCase.name()
                        + " at slot " + slot);
                    return false;
                }
            }
        }
        EnergyView view = machine.energyCapabilityView();
        if (view == null) {
            return true;
        }
        if (machine.isEnergyGenerator()) {
            if (view.receive(100, false) != 0 || view.getStored() != 0) {
                helper.fail("Generator energy-input negative check failed for " + machineCase.name());
                return false;
            }
        } else {
            machine.energyStorage().setStored(100);
            if (view.extract(100, false) != 0 || view.getStored() != 100) {
                helper.fail("Consumer energy-output negative check failed for " + machineCase.name());
                return false;
            }
            machine.energyStorage().setStored(0);
        }
        return true;
    }

    private static MachineBlockEntity createMachine(GameTestHelper helper, MachineCase machineCase) {
        BlockEntity created = machineCase.type().create(
            BlockPos.ZERO, machineCase.block().defaultBlockState());
        if (!(created instanceof MachineBlockEntity machine)) {
            helper.fail("Block entity supplier failed for " + machineCase.name());
            return null;
        }
        return machine;
    }

    private static List<MachineCase> machineCases() {
        return List.of(
            new MachineCase("Solar", MachineContent.SOLAR_BLOCK, MachineContent.SOLAR_BLOCK_ENTITY_TYPE),
            new MachineCase("Solar Glass", MachineContent.SOLAR_GLASS_MACHINE_BLOCK,
                MachineContent.SOLAR_GLASS_BLOCK_ENTITY_TYPE),
            new MachineCase("Wind", MachineContent.WIND_BLOCK, MachineContent.WIND_BLOCK_ENTITY_TYPE),
            new MachineCase("Tidal", MachineContent.TIDAL_GENERATOR_BLOCK, MachineContent.TIDAL_BLOCK_ENTITY_TYPE),
            new MachineCase("Piezoelectric", MachineContent.PIEZOELECTRIC_BLOCK,
                MachineContent.PIEZOELECTRIC_BLOCK_ENTITY_TYPE),
            new MachineCase("Biomass", MachineContent.BIOMASS_GENERATOR_BLOCK,
                MachineContent.BIOMASS_BLOCK_ENTITY_TYPE),
            new MachineCase("Injector", MachineContent.INJECTOR_BLOCK, MachineContent.INJECTOR_BLOCK_ENTITY_TYPE),
            new MachineCase("Shredder", MachineContent.SHREDDER_BLOCK, MachineContent.SHREDDER_BLOCK_ENTITY_TYPE),
            new MachineCase("Processor", MachineContent.PROCESSOR_BLOCK, MachineContent.PROCESSOR_BLOCK_ENTITY_TYPE),
            new MachineCase("Cooker", MachineContent.COOKER_BLOCK, MachineContent.COOKER_BLOCK_ENTITY_TYPE),
            new MachineCase("Collector", MachineContent.COLLECTOR_BLOCK, MachineContent.COLLECTOR_BLOCK_ENTITY_TYPE),
            new MachineCase("Optimiser", MachineContent.OPTIMISER_BLOCK, MachineContent.OPTIMISER_BLOCK_ENTITY_TYPE),
            new MachineCase("Fabricator", MachineContent.FABRICATOR_BLOCK, MachineContent.FABRICATOR_BLOCK_ENTITY_TYPE),
            new MachineCase("Bioreactor", MachineContent.BIOREACTOR_BLOCK, MachineContent.BIOREACTOR_BLOCK_ENTITY_TYPE),
            new MachineCase("Algae Bioreactor", MachineContent.ALGAEBIOREACTOR_BLOCK,
                MachineContent.ALGAEBIOREACTOR_BLOCK_ENTITY_TYPE),
            new MachineCase("Diffuser", MachineContent.DIFFUSER_BLOCK, MachineContent.DIFFUSER_BLOCK_ENTITY_TYPE),
            new MachineCase("Grow Light", MachineContent.LIGHT_BLOCK, MachineContent.LIGHT_BLOCK_ENTITY_TYPE),
            new MachineCase("Grow Bed", MachineContent.HYDROPONIC_BLOCK, MachineContent.HYDROPONIC_BLOCK_ENTITY_TYPE),
            new MachineCase("Scaffolder", MachineContent.SCAFFOLDER_BLOCK, MachineContent.SCAFFOLDER_BLOCK_ENTITY_TYPE),
            new MachineCase("Scrubber", MachineContent.SCRUBBER_BLOCK, MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE),
            new MachineCase("Harvester", MachineContent.HARVESTER_BLOCK, MachineContent.HARVESTER_BLOCK_ENTITY_TYPE),
            new MachineCase("Aquaponic", MachineContent.AQUAPONIC_MACHINE_BLOCK,
                MachineContent.AQUAPONIC_BLOCK_ENTITY_TYPE),
            new MachineCase("Filler", MachineContent.FILLER_BLOCK, MachineContent.FILLER_BLOCK_ENTITY_TYPE),
            new MachineCase("Speaker", MachineContent.SPEAKER_BLOCK, MachineContent.SPEAKER_BLOCK_ENTITY_TYPE));
    }

    public static void verifyCollectorDeterministicCycle(GameTestHelper helper) {
        GameTestBounds.require(helper, new BlockPos(4, 1, 4));
        BlockPos pos = new BlockPos(2, 1, 2);
        for (int x = 0; x <= 4; x++) {
            for (int z = 0; z <= 4; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.WATER);
            }
        }
        helper.setBlock(pos, MachineContent.COLLECTOR_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof CollectorBlockEntity collector)) {
            helper.fail("Collector block entity missing");
            return;
        }
        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        snapshot.setInt(AdapterConfigSchema.SECTION_COLLECTOR, "plasticRecoveryProbability", 1001);
        snapshot.setBool(AdapterConfigSchema.SECTION_COLLECTOR, "biomeRequirementDisabled", true);
        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        ItemStack expected;
        try {
            long seed = 47;
            RandomSource expectedRandom = RandomSource.create(seed);
            expectedRandom.nextInt(1001);
            expected = CollectorRecipes.getRandomRecoveredItemStack(expectedRandom);
            collector.cycle(RandomSource.create(seed));
        } finally {
            MachineConfig.setAccess(previous);
        }
        ItemStack actual = collector.inventory().getStackInSlot(0);
        if (!ItemStack.isSameItemSameComponents(actual, expected) || actual.getCount() != 1) {
            helper.fail("Seeded collector cycle mismatch (expected=" + expected + ", actual=" + actual + ")");
            return;
        }
        for (int slot = 1; slot < 5; slot++) {
            if (!collector.inventory().getStackInSlot(slot).isEmpty()) {
                helper.fail("One collector operation must fill exactly one slot");
                return;
            }
        }
        CompoundTag saved = collector.saveWithFullMetadata(helper.getLevel().registryAccess());
        CollectorBlockEntity restored = new CollectorBlockEntity(collector.getBlockPos(), collector.getBlockState());
        restored.postConstruct();
        restored.loadWithComponents(TagValueInput.create(
            ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        ItemStack restoredStack = restored.inventory().getStackInSlot(0);
        if (!ItemStack.isSameItemSameComponents(restoredStack, expected) || restoredStack.getCount() != 1) {
            helper.fail("Collector result must save/load exactly (expected=" + expected
                + ", restored=" + restoredStack + ")");
            return;
        }
        helper.succeed();
    }

    public static void verifyAquaponicForeignNutrientPush(GameTestHelper helper) {
        GameTestBounds.require(helper, new BlockPos(8, 2, 6));
        AquaponicBlockEntity controller = placeMachine(helper, new BlockPos(1, 1, 1),
            MachineContent.AQUAPONIC_MACHINE_BLOCK, AquaponicBlockEntity.class);
        HydroponicBlockEntity bed = placeMachine(helper, new BlockPos(2, 1, 1),
            MachineContent.HYDROPONIC_BLOCK, HydroponicBlockEntity.class);
        if (controller == null || bed == null) {
            return;
        }
        controller.getNutrientFluidHandler().fill(ModFluidIds.NUTRIENT, 600, false);
        controller.cycle();
        if (bed.getWater() != 600 || controller.getNutrientFluid() != 0
            || !ModFluidIds.NUTRIENT.equals(bed.getFluidId())) {
            helper.fail("Aquaponic controller must push 600 mB of nutrient through the foreign fluid capability (bed="
                + bed.getWater() + ", fluid=" + bed.getFluidId() + ", source=" + controller.getNutrientFluid() + ")");
            return;
        }

        ProcessorGameTestScenarios.buildAquaponicTestStructure(helper);
        BlockPos controllerPos = new BlockPos(4, 0, 4);
        BlockPos portPos = new BlockPos(4, 0, 2);
        BlockPortTargets targets = aquaponicPortTargets(helper, controllerPos, portPos, new BlockPos(4, 0, 1));
        if (targets == null) {
            return;
        }
        targets.controller().cycle();
        targets.controller().getNutrientFluidHandler().fill(ModFluidIds.NUTRIENT, 600, false);
        targets.port().cycle();
        if (targets.bed().getWater() != 600 || targets.controller().getNutrientFluid() != 0
            || !ModFluidIds.NUTRIENT.equals(targets.bed().getFluidId())) {
            helper.fail("Aquaponic port must push 600 mB of nutrient through the foreign fluid capability (bed="
                + targets.bed().getWater() + ", fluid=" + targets.bed().getFluidId()
                + ", source=" + targets.controller().getNutrientFluid() + ")");
            return;
        }
        helper.succeed();
    }

    private record BlockPortTargets(AquaponicBlockEntity controller,
        AquaponicPortBlockEntity port,
        HydroponicBlockEntity bed) {
    }

    private static BlockPortTargets aquaponicPortTargets(GameTestHelper helper, BlockPos controllerPos,
        BlockPos portPos, BlockPos bedPos) {
        Object controller = helper.getLevel().getBlockEntity(helper.absolutePos(controllerPos));
        Object port = helper.getLevel().getBlockEntity(helper.absolutePos(portPos));
        Object bed = helper.getLevel().getBlockEntity(helper.absolutePos(bedPos));
        if (!(controller instanceof AquaponicBlockEntity aquaponic)
            || !(port instanceof AquaponicPortBlockEntity aquaponicPort)
            || !(bed instanceof HydroponicBlockEntity hydroponic)) {
            helper.fail("Aquaponic port test block entities missing");
            return null;
        }
        return new BlockPortTargets(aquaponic, aquaponicPort, hydroponic);
    }

    public static void verifyOptimiserProgressFields(GameTestHelper helper) {
        ScrubberBlockEntity scrubber = new ScrubberBlockEntity(
            new BlockPos(0, 0, 0), MachineContent.SCRUBBER_BLOCK.defaultBlockState());
        InjectorBlockEntity injector = new InjectorBlockEntity(
            new BlockPos(0, 0, 0), MachineContent.INJECTOR_BLOCK.defaultBlockState());
        scrubber.getPacket().progressModifier = 2;
        injector.getPacket().progressModifier = 2;
        int expectedScrubber = MachineConfig.scrubberBaseTimeTaken() / 2;
        int expectedInjector = MachineConfig.injectorBaseTimeTaken() / 2;
        if (scrubber.getField(MachineBlockEntity.FIELD_MAX_PROGRESS) != expectedScrubber
            || injector.getField(MachineBlockEntity.FIELD_MAX_PROGRESS) != expectedInjector) {
            helper.fail("Boosted MAXPROGRESS must reach the GUI (scrubber=" + expectedScrubber
                + ", injector=" + expectedInjector + ")");
            return;
        }
        helper.succeed();
    }

    public static void verifyHydroponicMenuData(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.HYDROPONIC_BLOCK);
        helper.setBlock(pos.above(), Blocks.WHEAT);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof HydroponicBlockEntity bed)) {
            helper.fail("Hydroponic block entity missing");
            return;
        }
        bed.inventory().insertInternal(0, new ItemStack(Items.CLAY_BALL), false);
        bed.fluidTanks()[0].fill(ModFluidIds.WATER, 1000, false);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var type = MachineContent.menuTypeFor(bed);
        if (type == null) {
            helper.fail("Hydroponic menu type missing");
            return;
        }
        MachineMenu server = new MachineMenu(type, 1, player.getInventory(), bed);
        MachineMenu client = new MachineMenu(type, 1, player.getInventory());
        client.initializeContents(1, server.getItems(), ItemStack.EMPTY);
        int[] fields = {
            MachineBlockEntity.FIELD_GROWTH_MEDIUM,
            MachineBlockEntity.FIELD_GROWTH_FLUID,
            MachineBlockEntity.FIELD_BOOST_MEDIUM,
            MachineBlockEntity.FIELD_BOOST_FLUID,
            MachineBlockEntity.FIELD_GROWTH_LIGHT
        };
        int[] data = {
            MachineMenu.DATA_GROWTH_MEDIUM,
            MachineMenu.DATA_GROWTH_FLUID,
            MachineMenu.DATA_BOOST_MEDIUM,
            MachineMenu.DATA_BOOST_FLUID,
            MachineMenu.DATA_GROWTH_LIGHT
        };
        for (int i = 0; i < fields.length; i++) {
            client.setData(data[i], bed.getField(fields[i]));
        }
        int[] actual = {
            client.syncedGrowthMedium(), client.syncedGrowthFluid(), client.syncedBoostMedium(),
            client.syncedBoostFluid(), client.syncedGrowthLight()
        };
        int[] serverValues = {
            server.syncedGrowthMedium(), server.syncedGrowthFluid(), server.syncedBoostMedium(),
            server.syncedBoostFluid(), server.syncedGrowthLight()
        };
        for (int i = 0; i < fields.length; i++) {
            if (actual[i] != bed.getField(fields[i]) || serverValues[i] != bed.getField(fields[i])) {
                helper.fail("Hydroponic growth data did not reach the client at field " + fields[i]
                    + " (expected=" + bed.getField(fields[i]) + ", actual=" + actual[i] + ")");
                return;
            }
        }
        if (!ItemStack.isSameItemSameComponents(client.getSlot(0).getItem(), new ItemStack(Items.CLAY_BALL))) {
            helper.fail("The hydroponic medium name must be available through the client menu slot");
            return;
        }
        helper.succeed();
    }

    public static void verifyBlockProperties(GameTestHelper helper) {
        List<Block> machines = List.of(
            MachineContent.BIOMASS_GENERATOR_BLOCK, MachineContent.INJECTOR_BLOCK,
            MachineContent.SOLAR_BLOCK, MachineContent.WIND_BLOCK, MachineContent.TIDAL_GENERATOR_BLOCK,
            MachineContent.PIEZOELECTRIC_BLOCK, MachineContent.BATTERY_BLOCK, MachineContent.SHREDDER_BLOCK,
            MachineContent.PROCESSOR_BLOCK, MachineContent.COOKER_BLOCK, MachineContent.COLLECTOR_BLOCK,
            MachineContent.OPTIMISER_BLOCK, MachineContent.FABRICATOR_BLOCK, MachineContent.BIOREACTOR_BLOCK,
            MachineContent.ALGAEBIOREACTOR_BLOCK, MachineContent.DIFFUSER_BLOCK, MachineContent.FILLER_BLOCK,
            MachineContent.HYDROPONIC_BLOCK, MachineContent.SPEAKER_BLOCK, MachineContent.SCAFFOLDER_BLOCK,
            MachineContent.SCRUBBER_BLOCK, MachineContent.HARVESTER_BLOCK, MachineContent.AQUAPONIC_MACHINE_BLOCK,
            MachineContent.AQUAPONIC_PORT_BLOCK);
        for (Block block : machines) {
            var state = block.defaultBlockState();
            if (state.getMapColor(helper.getLevel(), BlockPos.ZERO) != MapColor.METAL || !state.getSounds().equals(Optional.of(BlockSoundSets.METAL))) {
                helper.fail("Machine block properties must be metal/metal: " + block);
                return;
            }
        }
        if (MachineContent.SOLAR_GLASS_MACHINE_BLOCK.defaultBlockState().getMapColor(helper.getLevel(), BlockPos.ZERO) != MapColor.COLOR_LIGHT_GRAY
            || !MachineContent.SOLAR_GLASS_MACHINE_BLOCK.defaultBlockState().getSounds().equals(Optional.of(BlockSoundSets.METAL))
            || MachineContent.LIGHT_BLOCK.defaultBlockState().getMapColor(helper.getLevel(), BlockPos.ZERO) != MapColor.COLOR_LIGHT_GRAY
            || !MachineContent.LIGHT_BLOCK.defaultBlockState().getSounds().equals(Optional.of(BlockSoundSets.GLASS))) {
            helper.fail("Solar Glass and Grow Light must retain their specialised block properties");
            return;
        }
        if (ContentBlocks.FRAME.defaultBlockState().canOcclude()
            || ContentBlocks.LADDER.defaultBlockState().canOcclude()) {
            helper.fail("Frame and Ladder must remain non-occluding");
            return;
        }
        for (Block block : List.of(MachineContent.HYDROPONIC_BLOCK, MachineContent.AQUAPONIC_PORT_BLOCK,
            MachineContent.INJECTOR_BLOCK, MachineContent.FILLER_BLOCK, MachineContent.LIGHT_BLOCK)) {
            if (block.defaultBlockState().canOcclude()) {
                helper.fail("Machine block must be non-occluding: " + block);
                return;
            }
        }
        helper.succeed();
    }

    public static void verifyProductionLocales(GameTestHelper helper) {
        List<String> locales = List.of("en_us", "ru_ru", "uk_ua", "de_de", "es_es", "fr_fr", "nl_nl", "tr_tr", "zh_cn");
        Set<String> english = readLocale(helper, "en_us");
        if (english == null) {
            return;
        }
        Set<String> expected = new HashSet<>(english);
        expected.remove(ADAPTER_GROUP_KEY);
        for (String locale : locales) {
            Set<String> keys = readLocale(helper, locale);
            if (keys == null) {
                return;
            }
            Set<String> required = locale.equals("en_us") ? english : expected;
            if (!keys.equals(required)) {
                Set<String> missing = new HashSet<>(required);
                missing.removeAll(keys);
                Set<String> extra = new HashSet<>(keys);
                extra.removeAll(required);
                helper.fail("Production locale mismatch for " + locale + " (missing=" + missing + ", extra=" + extra + ")");
                return;
            }
        }
        verifyItemLoreComponents(helper);
        helper.succeed();
    }

    private static void verifyItemLoreComponents(GameTestHelper helper) {
        List<Item> items = List.of(ContentItems.SYRINGE_COW, ContentItems.SAMPLE_COW,
            ContentItems.SYNTHETIC_COW_RAW);
        List<String> descriptionKeys = List.of("info.emergingtechnology.syringe.description",
            "info.emergingtechnology.sample.description", "info.emergingtechnology.rawmeat.description");
        for (int i = 0; i < items.size(); i++) {
            var lore = new ItemStack(items.get(i)).get(DataComponents.LORE);
            if (lore == null || lore.lines().size() != 1) {
                helper.fail("Item must have one dynamic lore line: " + items.get(i));
                return;
            }
            Component line = lore.lines().getFirst();
            if (!(line.getContents() instanceof TranslatableContents description)
                || !description.getKey().equals(descriptionKeys.get(i))
                || description.getArgs().length != 1
                || !(description.getArgs()[0] instanceof Component entityComponent)
                || !(entityComponent.getContents() instanceof TranslatableContents entity)
                || !entity.getKey().equals("entity.minecraft.cow")) {
                helper.fail("Item lore must retain translatable description and entity keys: " + items.get(i));
                return;
            }
        }
    }

    private static Set<String> readLocale(GameTestHelper helper, String locale) {
        String path = LANG_ROOT + locale + ".json";
        try (InputStream stream = RegressionGameTestScenarios.class.getResourceAsStream(path)) {
            if (stream == null) {
                helper.fail("Production locale resource missing: " + path);
                return null;
            }
            try (InputStreamReader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return new HashSet<>(JsonParser.parseReader(reader).getAsJsonObject().keySet());
            }
        } catch (Exception error) {
            helper.fail("Cannot read production locale " + path + ": " + error);
            return null;
        }
    }

    private RegressionGameTestScenarios() {
    }
}
