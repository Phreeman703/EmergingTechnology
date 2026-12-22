package io.moonman.emergingtechnology.content;

import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.machines.algaebioreactor.AlgaeBioreactorBlock;
import io.moonman.emergingtechnology.machines.algaebioreactor.AlgaeBioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlock;
import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponicport.AquaponicPortBlock;
import io.moonman.emergingtechnology.machines.battery.BatteryBlock;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.machines.biomass.BiomassGeneratorBlock;
import io.moonman.emergingtechnology.machines.biomass.BiomassGeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.bioreactor.BioreactorBlock;
import io.moonman.emergingtechnology.machines.bioreactor.BioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.collector.CollectorBlock;
import io.moonman.emergingtechnology.machines.collector.CollectorBlockEntity;
import io.moonman.emergingtechnology.machines.cooker.CookerBlock;
import io.moonman.emergingtechnology.machines.cooker.CookerBlockEntity;
import io.moonman.emergingtechnology.machines.diffuser.DiffuserBlock;
import io.moonman.emergingtechnology.machines.diffuser.DiffuserBlockEntity;
import io.moonman.emergingtechnology.machines.fabricator.FabricatorBlock;
import io.moonman.emergingtechnology.machines.fabricator.FabricatorBlockEntity;
import io.moonman.emergingtechnology.machines.filler.FillerBlock;
import io.moonman.emergingtechnology.machines.generators.blocks.PiezoelectricBlock;
import io.moonman.emergingtechnology.machines.generators.blocks.SolarBlock;
import io.moonman.emergingtechnology.machines.generators.blocks.SolarGlassBlock;
import io.moonman.emergingtechnology.machines.generators.blocks.TidalGeneratorBlock;
import io.moonman.emergingtechnology.machines.generators.blocks.WindBlock;
import io.moonman.emergingtechnology.machines.harvester.HarvesterBlock;
import io.moonman.emergingtechnology.machines.harvester.HarvesterBlockEntity;
import io.moonman.emergingtechnology.machines.hydroponic.HydroponicBlock;
import io.moonman.emergingtechnology.machines.hydroponic.HydroponicBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlock;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.machines.light.LightBlock;
import io.moonman.emergingtechnology.machines.light.LightBlockEntity;
import io.moonman.emergingtechnology.machines.optimiser.OptimiserBlock;
import io.moonman.emergingtechnology.machines.optimiser.OptimiserBlockEntity;
import io.moonman.emergingtechnology.machines.processor.ProcessorBlock;
import io.moonman.emergingtechnology.machines.processor.ProcessorBlockEntity;
import io.moonman.emergingtechnology.machines.scaffolder.ScaffolderBlock;
import io.moonman.emergingtechnology.machines.scaffolder.ScaffolderBlockEntity;
import io.moonman.emergingtechnology.machines.scrubber.ScrubberBlock;
import io.moonman.emergingtechnology.machines.scrubber.ScrubberBlockEntity;
import io.moonman.emergingtechnology.machines.shredder.ShredderBlock;
import io.moonman.emergingtechnology.machines.shredder.ShredderBlockEntity;
import io.moonman.emergingtechnology.machines.speaker.SpeakerBlock;
import io.moonman.emergingtechnology.menu.MachineMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

import org.jspecify.annotations.Nullable;

// Machine content (vertical slice): Biomass Generator + Injector
// plus their materials. Blocks and items are created eagerly here (vanilla
// classes only); the block entity types and
// menu types are created by the platform modules during registration and
// published back into the holder fields below.
public final class MachineContent {

    // The one mod-id constant for the production modules; a compile-time
    // constant string, so reading it never initializes this class.
    public static final String MOD_ID = "emergingtechnology";
    public static final String BIOMASS_GENERATOR_PATH = "biomassgenerator";
    // The generator's block entity type and menu keep the stable registry
    // names ("biomass"), so saves from the stable port keep resolving.
    public static final String BIOMASS_TILE_PATH = "biomass";
    public static final String INJECTOR_PATH = "injector";
    public static final String BIOMASS_ITEM_PATH = "biomass";
    public static final String BIOCHAR_ITEM_PATH = "biochar";
    public static final String FERTILIZER_ITEM_PATH = "fertilizer";

    // Batch 2 (generators): BET names keep the stable registry names.
    public static final String SOLAR_PATH = "solar";
    public static final String SOLAR_GLASS_MACHINE_PATH = "solarglass";
    public static final String WIND_PATH = "wind";
    public static final String TIDAL_GENERATOR_PATH = "tidalgenerator";
    public static final String PIEZOELECTRIC_PATH = "piezoelectric";
    public static final String BATTERY_PATH = "battery";

    // Batch 3 (processors): BET names keep the stable registry names
    // (shredder/processor/cooker/collector/optimiser).
    public static final String SHREDDER_PATH = "shredder";
    public static final String PROCESSOR_PATH = "processor";
    public static final String COOKER_PATH = "cooker";
    public static final String COLLECTOR_PATH = "collector";
    public static final String OPTIMISER_PATH = "optimiser";
    public static final String FABRICATOR_PATH = "fabricator";
    public static final String BIOREACTOR_PATH = "bioreactor";
    public static final String ALGAEBIOREACTOR_PATH = "algaebioreactor";
    public static final String DIFFUSER_PATH = "diffuser";
    public static final String LIGHT_PATH = "light";

    // beta.108 (batch 5 pull-forward): the Water Filler — the in-game test
    // tool for water machines.
    public static final String FILLER_PATH = "filler";

    // beta.109 (batch 5): the Hydroponic Grow Bed.
    public static final String HYDROPONIC_PATH = "hydroponic";

    // beta.110 (batch 5): Smart Speaker + Tissue Scaffolder.
    public static final String SPEAKER_PATH = "speaker";
    public static final String SCAFFOLDER_PATH = "scaffolder";

    // beta.111 (batch 5): CO2 Scrubber.
    public static final String SCRUBBER_PATH = "scrubber";

    // beta.112 (batch 5): Harvester.
    public static final String HARVESTER_PATH = "harvester";

    // beta.113 (batch 5): Aquaponic multiblock (controller + passive port).
    public static final String AQUAPONIC_PATH = "aquaponic";
    public static final String AQUAPONIC_PORT_PATH = "aquaponicport";

    public static final int BIOMASS_ENERGY_CAPACITY = 100_000;
    public static final int INJECTOR_FLUID_CAPACITY = 10_000;
    public static final int INJECTOR_ENERGY_CAPACITY = 10_000;
    // Batch 2 generator capacities (stable Reference 1:1).
    public static final int SOLAR_ENERGY_CAPACITY = 5_000;
    public static final int SOLARGLASS_ENERGY_CAPACITY = 2_500;
    public static final int WIND_ENERGY_CAPACITY = 10_000;
    public static final int TIDAL_ENERGY_CAPACITY = 10_000;
    public static final int PIEZOELECTRIC_ENERGY_CAPACITY = 1_000;
    public static final int BATTERY_ENERGY_CAPACITY = 100_000;
    // Batch 3 capacities (stable Reference 1:1).
    public static final int SHREDDER_ENERGY_CAPACITY = 10_000;
    public static final int PROCESSOR_ENERGY_CAPACITY = 10_000;
    public static final int PROCESSOR_FLUID_CAPACITY = 10_000;
    public static final int COOKER_HEAT_CAPACITY = 675;
    public static final int OPTIMISER_ENERGY_CAPACITY = 10_000;
    public static final int OPTIMISER_FLUID_CAPACITY = 10_000;
    public static final int FABRICATOR_ENERGY_CAPACITY = 10_000;
    public static final int BIOREACTOR_FLUID_CAPACITY = 10_000;
    public static final int BIOREACTOR_ENERGY_CAPACITY = 10_000;
    public static final int ALGAEBIOREACTOR_FLUID_CAPACITY = 5_000;
    public static final int ALGAEBIOREACTOR_GAS_CAPACITY = 5_000;
    public static final int ALGAEBIOREACTOR_ENERGY_CAPACITY = 5_000;
    public static final int DIFFUSER_GAS_CAPACITY = 10_000;
    public static final int DIFFUSER_ENERGY_CAPACITY = 5_000;
    public static final int LIGHT_ENERGY_CAPACITY = 10_000;
    // Stable Reference.FILLER_FLUID_CAPACITY 1:1.
    public static final int FILLER_FLUID_CAPACITY = 5_000;
    // Stable Reference.HYDROPONIC_* 1:1.
    public static final int HYDROPONIC_FLUID_CAPACITY = 5_000;
    public static final int HYDROPONIC_ENERGY_CAPACITY = 5_000;
    // Stable Reference.SCAFFOLDER_ENERGY_CAPACITY 1:1.
    public static final int SCAFFOLDER_ENERGY_CAPACITY = 10_000;
    // Stable Reference.SCRUBBER_* 1:1.
    public static final int SCRUBBER_FLUID_CAPACITY = 5_000;
    public static final int SCRUBBER_GAS_CAPACITY = 5_000;
    public static final int SCRUBBER_ENERGY_CAPACITY = 5_000;
    // Stable Reference.HARVESTER_ENERGY_CAPACITY 1:1.
    public static final int HARVESTER_ENERGY_CAPACITY = 5_000;
    // Stable Reference.AQUAPONIC_* 1:1.
    public static final int AQUAPONIC_FLUID_CAPACITY = 100_000;
    public static final int AQUAPONIC_ENERGY_CAPACITY = 100_000;


    private static final ResourceKey<Block> BIOMASS_BLOCK_KEY =
        ResourceKey.create(Registries.BLOCK, id(BIOMASS_GENERATOR_PATH));
    private static final ResourceKey<Block> INJECTOR_BLOCK_KEY =
        ResourceKey.create(Registries.BLOCK, id(INJECTOR_PATH));
    private static final ResourceKey<Block> SOLAR_BLOCK_KEY = blockKey(SOLAR_PATH);
    private static final ResourceKey<Block> SOLAR_GLASS_BLOCK_KEY = blockKey(SOLAR_GLASS_MACHINE_PATH);
    private static final ResourceKey<Block> WIND_BLOCK_KEY = blockKey(WIND_PATH);
    private static final ResourceKey<Block> TIDAL_BLOCK_KEY = blockKey(TIDAL_GENERATOR_PATH);
    private static final ResourceKey<Block> PIEZOELECTRIC_BLOCK_KEY = blockKey(PIEZOELECTRIC_PATH);
    private static final ResourceKey<Block> BATTERY_BLOCK_KEY = blockKey(BATTERY_PATH);
    private static final ResourceKey<Block> SHREDDER_BLOCK_KEY = blockKey(SHREDDER_PATH);
    private static final ResourceKey<Block> PROCESSOR_BLOCK_KEY = blockKey(PROCESSOR_PATH);
    private static final ResourceKey<Block> COOKER_BLOCK_KEY = blockKey(COOKER_PATH);
    private static final ResourceKey<Block> COLLECTOR_BLOCK_KEY = blockKey(COLLECTOR_PATH);
    private static final ResourceKey<Block> OPTIMISER_BLOCK_KEY = blockKey(OPTIMISER_PATH);
    private static final ResourceKey<Item> SHREDDER_ITEM_KEY = itemKey(SHREDDER_PATH);
    private static final ResourceKey<Item> PROCESSOR_ITEM_KEY = itemKey(PROCESSOR_PATH);
    private static final ResourceKey<Item> COOKER_ITEM_KEY = itemKey(COOKER_PATH);
    private static final ResourceKey<Item> COLLECTOR_ITEM_KEY = itemKey(COLLECTOR_PATH);
    private static final ResourceKey<Item> OPTIMISER_ITEM_KEY = itemKey(OPTIMISER_PATH);
    private static final ResourceKey<Block> FABRICATOR_BLOCK_KEY = blockKey(FABRICATOR_PATH);
    private static final ResourceKey<Block> BIOREACTOR_BLOCK_KEY = blockKey(BIOREACTOR_PATH);
    private static final ResourceKey<Item> FABRICATOR_ITEM_KEY = itemKey(FABRICATOR_PATH);
    private static final ResourceKey<Item> BIOREACTOR_ITEM_KEY = itemKey(BIOREACTOR_PATH);
    private static final ResourceKey<Block> ALGAEBIOREACTOR_BLOCK_KEY = blockKey(ALGAEBIOREACTOR_PATH);
    private static final ResourceKey<Item> ALGAEBIOREACTOR_ITEM_KEY = itemKey(ALGAEBIOREACTOR_PATH);
    private static final ResourceKey<Block> DIFFUSER_BLOCK_KEY = blockKey(DIFFUSER_PATH);
    private static final ResourceKey<Item> DIFFUSER_ITEM_KEY = itemKey(DIFFUSER_PATH);
    private static final ResourceKey<Block> LIGHT_BLOCK_KEY = blockKey(LIGHT_PATH);
    private static final ResourceKey<Item> LIGHT_ITEM_KEY = itemKey(LIGHT_PATH);
    private static final ResourceKey<Block> FILLER_BLOCK_KEY = blockKey(FILLER_PATH);
    private static final ResourceKey<Item> FILLER_ITEM_KEY = itemKey(FILLER_PATH);
    private static final ResourceKey<Block> HYDROPONIC_BLOCK_KEY = blockKey(HYDROPONIC_PATH);
    private static final ResourceKey<Item> HYDROPONIC_ITEM_KEY = itemKey(HYDROPONIC_PATH);
    private static final ResourceKey<Block> SPEAKER_BLOCK_KEY = blockKey(SPEAKER_PATH);
    private static final ResourceKey<Item> SPEAKER_ITEM_KEY = itemKey(SPEAKER_PATH);
    private static final ResourceKey<Block> SCAFFOLDER_BLOCK_KEY = blockKey(SCAFFOLDER_PATH);
    private static final ResourceKey<Item> SCAFFOLDER_ITEM_KEY = itemKey(SCAFFOLDER_PATH);
    private static final ResourceKey<Block> SCRUBBER_BLOCK_KEY = blockKey(SCRUBBER_PATH);
    private static final ResourceKey<Item> SCRUBBER_ITEM_KEY = itemKey(SCRUBBER_PATH);
    private static final ResourceKey<Block> HARVESTER_BLOCK_KEY = blockKey(HARVESTER_PATH);
    private static final ResourceKey<Item> HARVESTER_ITEM_KEY = itemKey(HARVESTER_PATH);
    private static final ResourceKey<Block> AQUAPONIC_BLOCK_KEY = blockKey(AQUAPONIC_PATH);
    private static final ResourceKey<Item> AQUAPONIC_ITEM_KEY = itemKey(AQUAPONIC_PATH);
    private static final ResourceKey<Block> AQUAPONIC_PORT_BLOCK_KEY = blockKey(AQUAPONIC_PORT_PATH);
    private static final ResourceKey<Item> AQUAPONIC_PORT_ITEM_KEY = itemKey(AQUAPONIC_PORT_PATH);
    private static final ResourceKey<Item> BIOMASS_GENERATOR_ITEM_KEY =
        ResourceKey.create(Registries.ITEM, id(BIOMASS_GENERATOR_PATH));
    private static final ResourceKey<Item> BIOMASS_ITEM_KEY =
        ResourceKey.create(Registries.ITEM, id(BIOMASS_ITEM_PATH));
    private static final ResourceKey<Item> BIOCHAR_ITEM_KEY =
        ResourceKey.create(Registries.ITEM, id(BIOCHAR_ITEM_PATH));
    private static final ResourceKey<Item> INJECTOR_BLOCK_ITEM_KEY =
        ResourceKey.create(Registries.ITEM, id(INJECTOR_PATH));
    private static final ResourceKey<Item> FERTILIZER_ITEM_KEY =
        ResourceKey.create(Registries.ITEM, id(FERTILIZER_ITEM_PATH));
    private static final ResourceKey<Item> SOLAR_ITEM_KEY = itemKey(SOLAR_PATH);
    private static final ResourceKey<Item> SOLAR_GLASS_ITEM_KEY = itemKey(SOLAR_GLASS_MACHINE_PATH);
    private static final ResourceKey<Item> WIND_ITEM_KEY = itemKey(WIND_PATH);
    private static final ResourceKey<Item> TIDAL_ITEM_KEY = itemKey(TIDAL_GENERATOR_PATH);
    private static final ResourceKey<Item> PIEZOELECTRIC_ITEM_KEY = itemKey(PIEZOELECTRIC_PATH);
    private static final ResourceKey<Item> BATTERY_ITEM_KEY = itemKey(BATTERY_PATH);

    public static final Block BIOMASS_GENERATOR_BLOCK = new BiomassGeneratorBlock(
        machineProps(BIOMASS_BLOCK_KEY));
    public static final Block INJECTOR_BLOCK = new InjectorBlock(
        machineProps(INJECTOR_BLOCK_KEY).noOcclusion());
    // Batch 2 generator blocks (created eagerly in MachineContent — the class
    // init stays deferred to the registration phase like the 15.2 machines).
    public static final SolarBlock SOLAR_BLOCK =
        new SolarBlock(
            machineProps(SOLAR_BLOCK_KEY));
    public static final SolarGlassBlock
        SOLAR_GLASS_MACHINE_BLOCK =
        new SolarGlassBlock(
            machineProps(SOLAR_GLASS_BLOCK_KEY, MapColor.COLOR_LIGHT_GRAY, BlockSoundSets.METAL));
    public static final WindBlock WIND_BLOCK =
        new WindBlock(
            machineProps(WIND_BLOCK_KEY));
    public static final TidalGeneratorBlock
        TIDAL_GENERATOR_BLOCK =
        new TidalGeneratorBlock(
            machineProps(TIDAL_BLOCK_KEY));
    public static final PiezoelectricBlock
        PIEZOELECTRIC_BLOCK =
        new PiezoelectricBlock(
            machineProps(PIEZOELECTRIC_BLOCK_KEY));
    public static final BatteryBlock BATTERY_BLOCK =
        new BatteryBlock(
            machineProps(BATTERY_BLOCK_KEY));
    // Batch 3 processor blocks (created eagerly like the batch 2 ones).
    public static final ShredderBlock SHREDDER_BLOCK =
        new ShredderBlock(
            machineProps(SHREDDER_BLOCK_KEY));
    public static final ProcessorBlock PROCESSOR_BLOCK =
        new ProcessorBlock(
            machineProps(PROCESSOR_BLOCK_KEY));
    public static final CookerBlock COOKER_BLOCK =
        new CookerBlock(
            machineProps(COOKER_BLOCK_KEY));
    public static final CollectorBlock COLLECTOR_BLOCK =
        new CollectorBlock(
            machineProps(COLLECTOR_BLOCK_KEY));
    public static final OptimiserBlock OPTIMISER_BLOCK =
        new OptimiserBlock(
            machineProps(OPTIMISER_BLOCK_KEY));
    public static final Item BIOMASS_GENERATOR_ITEM = new BlockItem(BIOMASS_GENERATOR_BLOCK,
        new Item.Properties().setId(BIOMASS_GENERATOR_ITEM_KEY));
    public static final Item INJECTOR_ITEM = new BlockItem(INJECTOR_BLOCK,
        new Item.Properties().setId(INJECTOR_BLOCK_ITEM_KEY));
    public static final Item SOLAR_ITEM = new BlockItem(SOLAR_BLOCK, new Item.Properties().setId(SOLAR_ITEM_KEY));
    public static final Item SOLAR_GLASS_MACHINE_ITEM = new BlockItem(SOLAR_GLASS_MACHINE_BLOCK,
        new Item.Properties().setId(SOLAR_GLASS_ITEM_KEY));
    public static final Item WIND_ITEM = new BlockItem(WIND_BLOCK, new Item.Properties().setId(WIND_ITEM_KEY));
    public static final Item TIDAL_GENERATOR_ITEM = new BlockItem(TIDAL_GENERATOR_BLOCK,
        new Item.Properties().setId(TIDAL_ITEM_KEY));
    public static final Item PIEZOELECTRIC_ITEM = new BlockItem(PIEZOELECTRIC_BLOCK,
        new Item.Properties().setId(PIEZOELECTRIC_ITEM_KEY));
    public static final Item BATTERY_ITEM = new BlockItem(BATTERY_BLOCK, new Item.Properties().setId(BATTERY_ITEM_KEY));
    public static final Item SHREDDER_ITEM = new BlockItem(SHREDDER_BLOCK, new Item.Properties().setId(SHREDDER_ITEM_KEY));
    public static final Item PROCESSOR_ITEM = new BlockItem(PROCESSOR_BLOCK, new Item.Properties().setId(PROCESSOR_ITEM_KEY));
    public static final Item COOKER_ITEM = new BlockItem(COOKER_BLOCK, new Item.Properties().setId(COOKER_ITEM_KEY));
    public static final Item COLLECTOR_ITEM = new BlockItem(COLLECTOR_BLOCK, new Item.Properties().setId(COLLECTOR_ITEM_KEY));
    public static final Item OPTIMISER_ITEM = new BlockItem(OPTIMISER_BLOCK, new Item.Properties().setId(OPTIMISER_ITEM_KEY));
    public static final FabricatorBlock FABRICATOR_BLOCK =
        new FabricatorBlock(
            machineProps(FABRICATOR_BLOCK_KEY));
    public static final BioreactorBlock BIOREACTOR_BLOCK =
        new BioreactorBlock(
            machineProps(BIOREACTOR_BLOCK_KEY));
    public static final Item FABRICATOR_ITEM = new BlockItem(FABRICATOR_BLOCK, new Item.Properties().setId(FABRICATOR_ITEM_KEY));
    public static final Item BIOREACTOR_ITEM = new BlockItem(BIOREACTOR_BLOCK, new Item.Properties().setId(BIOREACTOR_ITEM_KEY));
    // Batch 4b blocks (created eagerly like the batch 2/3 ones).
    public static final AlgaeBioreactorBlock ALGAEBIOREACTOR_BLOCK =
        new AlgaeBioreactorBlock(
            machineProps(ALGAEBIOREACTOR_BLOCK_KEY));
    public static final Item ALGAEBIOREACTOR_ITEM = new BlockItem(ALGAEBIOREACTOR_BLOCK,
        new Item.Properties().setId(ALGAEBIOREACTOR_ITEM_KEY));
    public static final DiffuserBlock DIFFUSER_BLOCK =
        new DiffuserBlock(
            machineProps(DIFFUSER_BLOCK_KEY));
    public static final Item DIFFUSER_ITEM = new BlockItem(DIFFUSER_BLOCK,
        new Item.Properties().setId(DIFFUSER_ITEM_KEY));
    // The grow light block itself drives lightLevel through POWERED.
    public static final LightBlock LIGHT_BLOCK =
        new LightBlock(
            machineProps(LIGHT_BLOCK_KEY, MapColor.COLOR_LIGHT_GRAY, BlockSoundSets.GLASS).noOcclusion());
    public static final Item LIGHT_ITEM = new BlockItem(LIGHT_BLOCK,
        new Item.Properties().setId(LIGHT_ITEM_KEY));
    // beta.108 (batch 5 pull-forward): Water Filler.
    public static final FillerBlock FILLER_BLOCK =
        new FillerBlock(
            machineProps(FILLER_BLOCK_KEY).noOcclusion());
    public static final Item FILLER_ITEM = new BlockItem(FILLER_BLOCK,
        new Item.Properties().setId(FILLER_ITEM_KEY));
    // beta.109 (batch 5): Hydroponic Grow Bed.
    public static final HydroponicBlock HYDROPONIC_BLOCK =
        new HydroponicBlock(
            machineProps(HYDROPONIC_BLOCK_KEY).noOcclusion());
    public static final Item HYDROPONIC_ITEM = new BlockItem(HYDROPONIC_BLOCK,
        new Item.Properties().setId(HYDROPONIC_ITEM_KEY));
    // beta.110 (batch 5): Smart Speaker (no GUI — no menu) and Tissue
    // Scaffolder (GUI: scaffold/sample/output + energy/progress).
    public static final SpeakerBlock SPEAKER_BLOCK =
        new SpeakerBlock(
            machineProps(SPEAKER_BLOCK_KEY).noOcclusion());
    public static final Item SPEAKER_ITEM = new BlockItem(SPEAKER_BLOCK,
        new Item.Properties().setId(SPEAKER_ITEM_KEY));
    public static final ScaffolderBlock SCAFFOLDER_BLOCK =
        new ScaffolderBlock(
            machineProps(SCAFFOLDER_BLOCK_KEY).noOcclusion());
    public static final Item SCAFFOLDER_ITEM = new BlockItem(SCAFFOLDER_BLOCK,
        new Item.Properties().setId(SCAFFOLDER_ITEM_KEY));
    // beta.111 (batch 5): CO2 Scrubber (GUI: water/gas/energy/progress).
    public static final ScrubberBlock SCRUBBER_BLOCK =
        new ScrubberBlock(
            machineProps(SCRUBBER_BLOCK_KEY).noOcclusion());
    public static final Item SCRUBBER_ITEM = new BlockItem(SCRUBBER_BLOCK,
        new Item.Properties().setId(SCRUBBER_ITEM_KEY));
    // beta.112 (batch 5): Harvester (GUI: seed store + 3 outputs + energy).
    public static final HarvesterBlock HARVESTER_BLOCK =
        new HarvesterBlock(
            machineProps(HARVESTER_BLOCK_KEY).noOcclusion());
    public static final Item HARVESTER_ITEM = new BlockItem(HARVESTER_BLOCK,
        new Item.Properties().setId(HARVESTER_ITEM_KEY));
    // beta.113 (batch 5): Aquaponic multiblock (controller + passive port).
    public static final AquaponicBlock AQUAPONIC_MACHINE_BLOCK =
        new AquaponicBlock(
            machineProps(AQUAPONIC_BLOCK_KEY).noOcclusion());
    public static final Item AQUAPONIC_ITEM = new BlockItem(AQUAPONIC_MACHINE_BLOCK,
        new Item.Properties().setId(AQUAPONIC_ITEM_KEY));
    public static final AquaponicPortBlock AQUAPONIC_PORT_BLOCK =
        new AquaponicPortBlock(
            machineProps(AQUAPONIC_PORT_BLOCK_KEY).noOcclusion());
    public static final Item AQUAPONIC_PORT_ITEM = new BlockItem(AQUAPONIC_PORT_BLOCK,
        new Item.Properties().setId(AQUAPONIC_PORT_ITEM_KEY));
    public static final Item BIOMASS_ITEM = MachineHooks.BIOMASS_ITEM_FACTORY.apply(
        new Item.Properties().setId(BIOMASS_ITEM_KEY));
    public static final Item BIOCHAR_ITEM = new Item(new Item.Properties().setId(BIOCHAR_ITEM_KEY));
    public static final Item FERTILIZER_ITEM = new Item(new Item.Properties().setId(FERTILIZER_ITEM_KEY));

    // Block entity types and menu types: created by the platform modules.
    public static @Nullable BlockEntityType<?> BIOMASS_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> INJECTOR_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> SOLAR_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> SOLAR_GLASS_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> WIND_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> TIDAL_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> PIEZOELECTRIC_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> BATTERY_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> BIOMASS_MENU_TYPE;
    public static @Nullable MenuType<?> INJECTOR_MENU_TYPE;
    // Only the battery opens a GUI in batch 2 (generators are GUI-less like 1.12).
    public static @Nullable MenuType<?> BATTERY_MENU_TYPE;
    // Batch 3: every processor machine has a GUI (the 1.12 mod had menus for
    // all five, Collector included — its menu shows the 5 extract-only slots).
    public static @Nullable BlockEntityType<?> SHREDDER_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> PROCESSOR_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> COOKER_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> COLLECTOR_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> OPTIMISER_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> SHREDDER_MENU_TYPE;
    public static @Nullable MenuType<?> PROCESSOR_MENU_TYPE;
    public static @Nullable MenuType<?> COOKER_MENU_TYPE;
    public static @Nullable MenuType<?> COLLECTOR_MENU_TYPE;
    public static @Nullable BlockEntityType<?> FABRICATOR_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> BIOREACTOR_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> FABRICATOR_MENU_TYPE;
    public static @Nullable MenuType<?> BIOREACTOR_MENU_TYPE;
    public static @Nullable BlockEntityType<?> ALGAEBIOREACTOR_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> ALGAEBIOREACTOR_MENU_TYPE;
    public static @Nullable BlockEntityType<?> DIFFUSER_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> DIFFUSER_MENU_TYPE;
    public static @Nullable BlockEntityType<?> LIGHT_BLOCK_ENTITY_TYPE;
    // beta.108 (batch 5 pull-forward): Water Filler (no menu — no GUI).
    public static @Nullable BlockEntityType<?> FILLER_BLOCK_ENTITY_TYPE;
    // beta.109 (batch 5): Hydroponic Grow Bed (has a GUI — water/energy/medium).
    public static @Nullable BlockEntityType<?> HYDROPONIC_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> HYDROPONIC_MENU_TYPE;
    // beta.110 (batch 5): Smart Speaker (no GUI — no menu) and Tissue
    // Scaffolder (GUI: scaffold/sample/output + energy/progress).
    public static @Nullable BlockEntityType<?> SPEAKER_BLOCK_ENTITY_TYPE;
    public static @Nullable BlockEntityType<?> SCAFFOLDER_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> SCAFFOLDER_MENU_TYPE;
    // beta.111 (batch 5): CO2 Scrubber (GUI: water/gas/energy/progress).
    public static @Nullable BlockEntityType<?> SCRUBBER_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> SCRUBBER_MENU_TYPE;
    // beta.112 (batch 5): Harvester (GUI: seed store + 3 outputs + energy).
    public static @Nullable BlockEntityType<?> HARVESTER_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> HARVESTER_MENU_TYPE;
    // beta.113 (batch 5): Aquaponic multiblock (controller has a GUI; the
    // port is a passive access point — no menu, 1:1 with the stable port).
    public static @Nullable BlockEntityType<?> AQUAPONIC_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> AQUAPONIC_MENU_TYPE;
    public static @Nullable BlockEntityType<?> AQUAPONIC_PORT_BLOCK_ENTITY_TYPE;
    public static @Nullable MenuType<?> LIGHT_MENU_TYPE;
    public static @Nullable MenuType<?> OPTIMISER_MENU_TYPE;

    public static @Nullable MenuType<?> menuTypeFor(MachineBlockEntity machine) {
        if (machine instanceof BiomassGeneratorBlockEntity) {
            return BIOMASS_MENU_TYPE;
        }
        if (machine instanceof InjectorBlockEntity) {
            return INJECTOR_MENU_TYPE;
        }
        if (machine instanceof BatteryBlockEntity) {
            return BATTERY_MENU_TYPE;
        }
        if (machine instanceof ShredderBlockEntity) {
            return SHREDDER_MENU_TYPE;
        }
        if (machine instanceof ProcessorBlockEntity) {
            return PROCESSOR_MENU_TYPE;
        }
        if (machine instanceof CookerBlockEntity) {
            return COOKER_MENU_TYPE;
        }
        if (machine instanceof CollectorBlockEntity) {
            return COLLECTOR_MENU_TYPE;
        }
        if (machine instanceof FabricatorBlockEntity) {
            return FABRICATOR_MENU_TYPE;
        }
        if (machine instanceof BioreactorBlockEntity) {
            return BIOREACTOR_MENU_TYPE;
        }
        if (machine instanceof AlgaeBioreactorBlockEntity) {
            return ALGAEBIOREACTOR_MENU_TYPE;
        }
        if (machine instanceof DiffuserBlockEntity) {
            return DIFFUSER_MENU_TYPE;
        }
        if (machine instanceof LightBlockEntity) {
            return LIGHT_MENU_TYPE;
        }
        if (machine instanceof HydroponicBlockEntity) {
            return HYDROPONIC_MENU_TYPE;
        }
        if (machine instanceof ScaffolderBlockEntity) {
            return SCAFFOLDER_MENU_TYPE;
        }
        if (machine instanceof ScrubberBlockEntity) {
            return SCRUBBER_MENU_TYPE;
        }
        if (machine instanceof HarvesterBlockEntity) {
            return HARVESTER_MENU_TYPE;
        }
        if (machine instanceof AquaponicBlockEntity) {
            return AQUAPONIC_MENU_TYPE;
        }
        if (machine instanceof OptimiserBlockEntity) {
            return OPTIMISER_MENU_TYPE;
        }
        return null;
    }

    public static AbstractContainerMenu createMenu(MenuType<?> type,
        int windowId, Inventory inventory,
        MachineBlockEntity machine) {
        return new MachineMenu(type, windowId, inventory, machine);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, path);
    }

    private static ResourceKey<Block> blockKey(String path) {
        return ResourceKey.create(Registries.BLOCK, id(path));
    }

    private static ResourceKey<Item> itemKey(String path) {
        return ResourceKey.create(Registries.ITEM, id(path));
    }

    // Machine block properties: every machine carries the stable metal map
    // color and metal sound (the solar glass machine and the grow light have
    // their stable light-gray variants); strength 1.0 throughout.
    private static BlockBehaviour.Properties machineProps(ResourceKey<Block> key) {
        return machineProps(key, MapColor.METAL, BlockSoundSets.METAL);
    }

    private static BlockBehaviour.Properties machineProps(ResourceKey<Block> key, MapColor color, ResourceKey<BlockSoundSet> sound) {
        return BlockBehaviour.Properties.of().setId(key).mapColor(color).sound(sound).strength(1.0f);
    }

    private MachineContent() {
    }
}
