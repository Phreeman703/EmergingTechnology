package io.moonman.emergingtechnology.neoforge;

import io.moonman.emergingtechnology.client.AlgaeBioreactorScreen;
import io.moonman.emergingtechnology.client.AquaponicScreen;
import io.moonman.emergingtechnology.client.BatteryScreen;
import io.moonman.emergingtechnology.client.BiomassGeneratorScreen;
import io.moonman.emergingtechnology.client.BioreactorScreen;
import io.moonman.emergingtechnology.client.CollectorScreen;
import io.moonman.emergingtechnology.client.CookerScreen;
import io.moonman.emergingtechnology.client.DiffuserScreen;
import io.moonman.emergingtechnology.client.FabricatorScreen;
import io.moonman.emergingtechnology.client.HarvesterArmRenderer;
import io.moonman.emergingtechnology.client.HarvesterScreen;
import io.moonman.emergingtechnology.client.HydroponicContentRenderer;
import io.moonman.emergingtechnology.client.HydroponicScreen;
import io.moonman.emergingtechnology.client.InjectorScreen;
import io.moonman.emergingtechnology.client.LightScreen;
import io.moonman.emergingtechnology.client.OptimiserScreen;
import io.moonman.emergingtechnology.client.ProcessorScreen;
import io.moonman.emergingtechnology.client.ScaffolderScreen;
import io.moonman.emergingtechnology.client.ScrubberScreen;
import io.moonman.emergingtechnology.client.ScrubberTurbineRenderer;
import io.moonman.emergingtechnology.client.ShredderScreen;
import io.moonman.emergingtechnology.client.TidalTurbineRenderer;
import io.moonman.emergingtechnology.client.WindTurbineRenderer;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.AdapterProbeBlockEntity;
import io.moonman.emergingtechnology.content.AdapterProbeContent;
import io.moonman.emergingtechnology.content.ContentBlocks;
import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.content.blocks.FluidSourceBlock;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.ForeignFluidPusher;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.fluid.StillFluid;
import io.moonman.emergingtechnology.helpers.PlantAdapterHooks;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.EnergyNetwork;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.machines.algaebioreactor.AlgaeBioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponicport.AquaponicPortBlockEntity;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.machines.biomass.BiomassGeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.bioreactor.BioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.collector.CollectorBlockEntity;
import io.moonman.emergingtechnology.machines.cooker.CookerBlockEntity;
import io.moonman.emergingtechnology.machines.diffuser.DiffuserBlockEntity;
import io.moonman.emergingtechnology.machines.fabricator.FabricatorBlockEntity;
import io.moonman.emergingtechnology.machines.filler.FillerBlockEntity;
import io.moonman.emergingtechnology.machines.generators.GeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.generators.PiezoelectricBlockEntity;
import io.moonman.emergingtechnology.machines.generators.SolarBlockEntity;
import io.moonman.emergingtechnology.machines.generators.SolarGlassBlockEntity;
import io.moonman.emergingtechnology.machines.generators.TidalGeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.generators.WindBlockEntity;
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
import io.moonman.emergingtechnology.menu.AdapterProbeMenu;
import io.moonman.emergingtechnology.menu.MachineMenu;
import io.moonman.emergingtechnology.worldgen.PollutedWorldgen;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

// NeoForge platform registration for the adapter layer. The block entity type
// instance is created inside the DeferredRegister supplier (registration
// phase), stored for the capability registration and published back to the
// common content holder, exactly like on Forge.
public final class NeoForgePlatform {
    private static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(Registries.BLOCK, MachineContent.MOD_ID);
    private static final DeferredRegister<Item> ITEMS =
        DeferredRegister.create(Registries.ITEM, MachineContent.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MachineContent.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(Registries.MENU, MachineContent.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MachineContent.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(Registries.FLUID, MachineContent.MOD_ID);
    private static final DeferredRegister<Feature<?>> WORLDGEN_FEATURES =
        DeferredRegister.create(Registries.FEATURE, MachineContent.MOD_ID);

    // The nutrient fluid objects behind the common tank identifier. The
    // slice never places them in the world; plain source fluids cover the
    // storage/capability contracts.
    public static final DeferredHolder<Fluid, Fluid> NUTRIENT_SOURCE = FLUIDS.register(ModFluidIds.NUTRIENT_PATH, StillFluid::new);
    public static final DeferredHolder<Fluid, Fluid> NUTRIENT_FLOWING = FLUIDS.register(ModFluidIds.NUTRIENT_PATH + "_flowing", StillFluid::new);
    // Batch 4b: CO2 gas (the algae bioreactor / diffuser tank identifier).
    public static final DeferredHolder<Fluid, Fluid> CARBON_DIOXIDE_SOURCE = FLUIDS.register(ModFluidIds.CARBON_DIOXIDE_PATH, StillFluid::new);
    public static final DeferredHolder<Fluid, Fluid> CARBON_DIOXIDE_FLOWING = FLUIDS.register(ModFluidIds.CARBON_DIOXIDE_PATH + "_flowing", StillFluid::new);

    // beta.108 review: the stable port registered `nutrientblock` /
    // `carbondioxideblock` — worlds saved with those ids must keep resolving.
    private static final DeferredHolder<Block, Block> NUTRIENT_BLOCK =
        BLOCKS.register("nutrientblock", () -> new FluidSourceBlock(
            NUTRIENT_SOURCE.get(), BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK,
                    Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "nutrientblock")))
                .noCollision().strength(100.0F).noLootTable()
                .pushReaction(PushReaction.DESTROY)));
    private static final DeferredHolder<Block, Block> CARBON_DIOXIDE_BLOCK =
        BLOCKS.register("carbondioxideblock", () -> new FluidSourceBlock(
            CARBON_DIOXIDE_SOURCE.get(), BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK,
                    Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "carbondioxideblock")))
                .noCollision().strength(100.0F).noLootTable()
                .pushReaction(PushReaction.DESTROY)));

    private static final DeferredHolder<Block, Block> ADAPTER_PROBE_BLOCK =
        BLOCKS.register(AdapterProbeContent.ADAPTER_PROBE_PATH, () -> AdapterProbeContent.ADAPTER_PROBE_BLOCK);
    private static final DeferredHolder<Item, Item> ADAPTER_PROBE_ITEM =
        ITEMS.register(AdapterProbeContent.ADAPTER_PROBE_PATH, () -> AdapterProbeContent.ADAPTER_PROBE_ITEM);

    private static BlockEntityType<AdapterProbeBlockEntity> adapterProbeBlockEntityType;

    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> ADAPTER_PROBE_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(AdapterProbeContent.ADAPTER_PROBE_PATH, () -> {
            BlockEntityType<AdapterProbeBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { AdapterProbeBlockEntity be = new AdapterProbeBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(AdapterProbeContent.ADAPTER_PROBE_BLOCK));
            adapterProbeBlockEntityType = type;
            AdapterProbeContent.ADAPTER_PROBE_BLOCK_ENTITY_TYPE = type;
            return type;
        });

    private static final DeferredHolder<MenuType<?>, MenuType<?>> ADAPTER_PROBE_MENU =
        MENUS.register(AdapterProbeContent.ADAPTER_PROBE_PATH, () -> (MenuType<?>) IMenuTypeExtension.create(
            (windowId, inventory, buffer) -> {
                BlockPos pos = buffer.readBlockPos();
                if (inventory.player.level().getBlockEntity(pos) instanceof AdapterProbeBlockEntity blockEntity) {
                    return new AdapterProbeMenu(
                        NeoForgePlatform.ADAPTER_PROBE_MENU.get(), windowId, inventory, blockEntity);
                }
                return new AdapterProbeMenu(
                    NeoForgePlatform.ADAPTER_PROBE_MENU.get(), windowId, inventory,
                    new MachineItemStackHandler(2),
                    new MachineEnergyStorage(1_000_000, 100_000, 100_000));
            }));

    // Machine content: the common block entities are used directly (NeoForge
    // registers capabilities on the BET instead of a loader-specific BE
    // subclass); BET/menu holder fields are published back into MachineContent.
    private static final DeferredHolder<Block, Block> BIOMASS_GENERATOR_BLOCK =
        BLOCKS.register(MachineContent.BIOMASS_GENERATOR_PATH, () -> MachineContent.BIOMASS_GENERATOR_BLOCK);
    private static final DeferredHolder<Item, Item> BIOMASS_GENERATOR_ITEM =
        ITEMS.register(MachineContent.BIOMASS_GENERATOR_PATH, () -> MachineContent.BIOMASS_GENERATOR_ITEM);
    private static BlockEntityType<BiomassGeneratorBlockEntity> biomassBlockEntityType;
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> BIOMASS_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.BIOMASS_TILE_PATH, () -> {
            BlockEntityType<BiomassGeneratorBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { BiomassGeneratorBlockEntity be = new BiomassGeneratorBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(MachineContent.BIOMASS_GENERATOR_BLOCK));
            biomassBlockEntityType = type;
            MachineContent.BIOMASS_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> BIOMASS_MENU =
        MENUS.register(MachineContent.BIOMASS_TILE_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.BIOMASS_MENU_TYPE, windowId, inventory));
            MachineContent.BIOMASS_MENU_TYPE = type;
            return type;
        });

    private static final DeferredHolder<Block, Block> INJECTOR_BLOCK =
        BLOCKS.register(MachineContent.INJECTOR_PATH, () -> MachineContent.INJECTOR_BLOCK);
    private static final DeferredHolder<Item, Item> INJECTOR_ITEM =
        ITEMS.register(MachineContent.INJECTOR_PATH, () -> MachineContent.INJECTOR_ITEM);
    private static BlockEntityType<InjectorBlockEntity> injectorBlockEntityType;
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> INJECTOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.INJECTOR_PATH, () -> {
            BlockEntityType<InjectorBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { InjectorBlockEntity be = new InjectorBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(MachineContent.INJECTOR_BLOCK));
            injectorBlockEntityType = type;
            MachineContent.INJECTOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> INJECTOR_MENU =
        MENUS.register(MachineContent.INJECTOR_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.INJECTOR_MENU_TYPE, windowId, inventory));
            MachineContent.INJECTOR_MENU_TYPE = type;
            return type;
        });

    // biomass/biochar/fertilizer items now live in ContentItems.itemPaths()
    // (batch 1 base content loop above) - no separate registrations here.

    // Batch 1 base content: ordered registration loops over the common
    // entries (instances already exist; only the registry wiring is per loader).
    static {
        for (String path :
            ContentBlocks.blockPaths()) {
            BLOCKS.register(path, () ->
                ContentBlocks.instanceByPath(path));
        }
        for (String path :
            ContentItems.itemPaths()) {
            ITEMS.register(path, () ->
                ContentItems.instanceByPath(path));
        }
    }

    // Batch 2 generators + battery: BETs publish into MachineContent; local
    // fields back the capability event registrations. The generators open no
    // GUI (like 1.12); only the battery gets a menu.
    private static BlockEntityType<SolarBlockEntity> solarBlockEntityType;
    private static BlockEntityType<SolarGlassBlockEntity> solarGlassBlockEntityType;
    private static BlockEntityType<WindBlockEntity> windBlockEntityType;
    private static BlockEntityType<TidalGeneratorBlockEntity> tidalBlockEntityType;
    private static BlockEntityType<PiezoelectricBlockEntity> piezoelectricBlockEntityType;
    private static BlockEntityType<BatteryBlockEntity> batteryBlockEntityType;

    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> SOLAR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SOLAR_PATH, () -> {
            BlockEntityType<SolarBlockEntity> type = new BlockEntityType<>(
                (pos, state) -> {
                    SolarBlockEntity be = new SolarBlockEntity(
                        MachineContent.SOLAR_BLOCK_ENTITY_TYPE, pos, state, MachineContent.SOLAR_ENERGY_CAPACITY);
                    be.postConstruct();
                    return be;
                },
                Set.of(MachineContent.SOLAR_BLOCK));
            solarBlockEntityType = type;
            MachineContent.SOLAR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> SOLAR_GLASS_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SOLAR_GLASS_MACHINE_PATH, () -> {
            BlockEntityType<SolarGlassBlockEntity> type = new BlockEntityType<>(
                (pos, state) -> {
                    SolarGlassBlockEntity be = new SolarGlassBlockEntity(
                        MachineContent.SOLAR_GLASS_BLOCK_ENTITY_TYPE, pos, state, MachineContent.SOLARGLASS_ENERGY_CAPACITY);
                    be.postConstruct();
                    return be;
                },
                Set.of(MachineContent.SOLAR_GLASS_MACHINE_BLOCK));
            solarGlassBlockEntityType = type;
            MachineContent.SOLAR_GLASS_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> WIND_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.WIND_PATH, () -> {
            BlockEntityType<WindBlockEntity> type = new BlockEntityType<>(
                (pos, state) -> {
                    WindBlockEntity be = new WindBlockEntity(
                        MachineContent.WIND_BLOCK_ENTITY_TYPE, pos, state, MachineContent.WIND_ENERGY_CAPACITY);
                    be.postConstruct();
                    return be;
                },
                Set.of(MachineContent.WIND_BLOCK));
            windBlockEntityType = type;
            MachineContent.WIND_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> TIDAL_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.TIDAL_GENERATOR_PATH, () -> {
            BlockEntityType<TidalGeneratorBlockEntity> type = new BlockEntityType<>(
                (pos, state) -> {
                    TidalGeneratorBlockEntity be = new TidalGeneratorBlockEntity(
                        MachineContent.TIDAL_BLOCK_ENTITY_TYPE, pos, state, MachineContent.TIDAL_ENERGY_CAPACITY);
                    be.postConstruct();
                    return be;
                },
                Set.of(MachineContent.TIDAL_GENERATOR_BLOCK));
            tidalBlockEntityType = type;
            MachineContent.TIDAL_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> PIEZOELECTRIC_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.PIEZOELECTRIC_PATH, () -> {
            BlockEntityType<PiezoelectricBlockEntity> type = new BlockEntityType<>(
                (pos, state) -> {
                    PiezoelectricBlockEntity be = new PiezoelectricBlockEntity(
                        MachineContent.PIEZOELECTRIC_BLOCK_ENTITY_TYPE, pos, state, MachineContent.PIEZOELECTRIC_ENERGY_CAPACITY);
                    be.postConstruct();
                    return be;
                },
                Set.of(MachineContent.PIEZOELECTRIC_BLOCK));
            piezoelectricBlockEntityType = type;
            MachineContent.PIEZOELECTRIC_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> BATTERY_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.BATTERY_PATH, () -> {
            BlockEntityType<BatteryBlockEntity> type = new BlockEntityType<>(
                (pos, state) -> {
                    BatteryBlockEntity be = new BatteryBlockEntity(
                        MachineContent.BATTERY_BLOCK_ENTITY_TYPE, pos, state);
                    be.postConstruct();
                    return be;
                },
                Set.of(MachineContent.BATTERY_BLOCK));
            batteryBlockEntityType = type;
            MachineContent.BATTERY_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> BATTERY_MENU =
        MENUS.register(MachineContent.BATTERY_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.BATTERY_MENU_TYPE, windowId, inventory));
            MachineContent.BATTERY_MENU_TYPE = type;
            return type;
        });
    // Batch 3 processor machines: blocks/items/BEs/menus, one BLOCK+ITEM pair
    // each. NeoForge needs no BE subclasses — the common instances serve
    // directly; capabilities are registered per BE type below.
    private static BlockEntityType<?> shredderBlockEntityType;
    private static BlockEntityType<?> processorBlockEntityType;
    private static BlockEntityType<?> cookerBlockEntityType;
    private static BlockEntityType<?> collectorBlockEntityType;
    private static BlockEntityType<?> optimiserBlockEntityType;

    private static final DeferredHolder<Block, Block> SHREDDER_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.SHREDDER_PATH, () -> MachineContent.SHREDDER_BLOCK);
    private static final DeferredHolder<Item, Item> SHREDDER_ITEM_HOLDER =
        ITEMS.register(MachineContent.SHREDDER_PATH, () -> MachineContent.SHREDDER_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> SHREDDER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SHREDDER_PATH, () -> {
            BlockEntityType<ShredderBlockEntity> type = new BlockEntityType<>((pos, state) -> { ShredderBlockEntity be = new ShredderBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.SHREDDER_BLOCK));
            shredderBlockEntityType = type;
            MachineContent.SHREDDER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> SHREDDER_MENU =
        MENUS.register(MachineContent.SHREDDER_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.SHREDDER_MENU_TYPE, windowId, inventory));
            MachineContent.SHREDDER_MENU_TYPE = type;
            return type;
        });

    private static final DeferredHolder<Block, Block> PROCESSOR_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.PROCESSOR_PATH, () -> MachineContent.PROCESSOR_BLOCK);
    private static final DeferredHolder<Item, Item> PROCESSOR_ITEM_HOLDER =
        ITEMS.register(MachineContent.PROCESSOR_PATH, () -> MachineContent.PROCESSOR_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> PROCESSOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.PROCESSOR_PATH, () -> {
            BlockEntityType<ProcessorBlockEntity> type = new BlockEntityType<>((pos, state) -> { ProcessorBlockEntity be = new ProcessorBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.PROCESSOR_BLOCK));
            processorBlockEntityType = type;
            MachineContent.PROCESSOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> PROCESSOR_MENU =
        MENUS.register(MachineContent.PROCESSOR_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.PROCESSOR_MENU_TYPE, windowId, inventory));
            MachineContent.PROCESSOR_MENU_TYPE = type;
            return type;
        });

    private static final DeferredHolder<Block, Block> COOKER_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.COOKER_PATH, () -> MachineContent.COOKER_BLOCK);
    private static final DeferredHolder<Item, Item> COOKER_ITEM_HOLDER =
        ITEMS.register(MachineContent.COOKER_PATH, () -> MachineContent.COOKER_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> COOKER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.COOKER_PATH, () -> {
            BlockEntityType<CookerBlockEntity> type = new BlockEntityType<>((pos, state) -> { CookerBlockEntity be = new CookerBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.COOKER_BLOCK));
            cookerBlockEntityType = type;
            MachineContent.COOKER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> COOKER_MENU =
        MENUS.register(MachineContent.COOKER_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.COOKER_MENU_TYPE, windowId, inventory));
            MachineContent.COOKER_MENU_TYPE = type;
            return type;
        });

    private static final DeferredHolder<Block, Block> COLLECTOR_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.COLLECTOR_PATH, () -> MachineContent.COLLECTOR_BLOCK);
    private static final DeferredHolder<Item, Item> COLLECTOR_ITEM_HOLDER =
        ITEMS.register(MachineContent.COLLECTOR_PATH, () -> MachineContent.COLLECTOR_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> COLLECTOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.COLLECTOR_PATH, () -> {
            BlockEntityType<CollectorBlockEntity> type = new BlockEntityType<>((pos, state) -> { CollectorBlockEntity be = new CollectorBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.COLLECTOR_BLOCK));
            collectorBlockEntityType = type;
            MachineContent.COLLECTOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> COLLECTOR_MENU =
        MENUS.register(MachineContent.COLLECTOR_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.COLLECTOR_MENU_TYPE, windowId, inventory));
            MachineContent.COLLECTOR_MENU_TYPE = type;
            return type;
        });

    private static final DeferredHolder<Block, Block> OPTIMISER_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.OPTIMISER_PATH, () -> MachineContent.OPTIMISER_BLOCK);
    private static final DeferredHolder<Item, Item> OPTIMISER_ITEM_HOLDER =
        ITEMS.register(MachineContent.OPTIMISER_PATH, () -> MachineContent.OPTIMISER_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> OPTIMISER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.OPTIMISER_PATH, () -> {
            BlockEntityType<OptimiserBlockEntity> type = new BlockEntityType<>((pos, state) -> { OptimiserBlockEntity be = new OptimiserBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.OPTIMISER_BLOCK));
            optimiserBlockEntityType = type;
            MachineContent.OPTIMISER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> OPTIMISER_MENU =
        MENUS.register(MachineContent.OPTIMISER_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.OPTIMISER_MENU_TYPE, windowId, inventory));
            MachineContent.OPTIMISER_MENU_TYPE = type;
            return type;
        });

    // Batch 4 (reactors/polymer): fabricator + bioreactor, one BLOCK+ITEM pair
    // each. NeoForge needs no BE subclasses — the common instances serve
    // directly; capabilities are registered per BE type below.
    private static BlockEntityType<?> fabricatorBlockEntityType;
    private static BlockEntityType<?> bioreactorBlockEntityType;

    private static final DeferredHolder<Block, Block> FABRICATOR_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.FABRICATOR_PATH, () -> MachineContent.FABRICATOR_BLOCK);
    private static final DeferredHolder<Item, Item> FABRICATOR_ITEM_HOLDER =
        ITEMS.register(MachineContent.FABRICATOR_PATH, () -> MachineContent.FABRICATOR_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> FABRICATOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.FABRICATOR_PATH, () -> {
            BlockEntityType<FabricatorBlockEntity> type = new BlockEntityType<>((pos, state) -> { FabricatorBlockEntity be = new FabricatorBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.FABRICATOR_BLOCK));
            fabricatorBlockEntityType = type;
            MachineContent.FABRICATOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> FABRICATOR_MENU =
        MENUS.register(MachineContent.FABRICATOR_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.FABRICATOR_MENU_TYPE, windowId, inventory));
            MachineContent.FABRICATOR_MENU_TYPE = type;
            return type;
        });

    private static final DeferredHolder<Block, Block> BIOREACTOR_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.BIOREACTOR_PATH, () -> MachineContent.BIOREACTOR_BLOCK);
    private static final DeferredHolder<Item, Item> BIOREACTOR_ITEM_HOLDER =
        ITEMS.register(MachineContent.BIOREACTOR_PATH, () -> MachineContent.BIOREACTOR_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> BIOREACTOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.BIOREACTOR_PATH, () -> {
            BlockEntityType<BioreactorBlockEntity> type = new BlockEntityType<>((pos, state) -> { BioreactorBlockEntity be = new BioreactorBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.BIOREACTOR_BLOCK));
            bioreactorBlockEntityType = type;
            MachineContent.BIOREACTOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> BIOREACTOR_MENU =
        MENUS.register(MachineContent.BIOREACTOR_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.BIOREACTOR_MENU_TYPE, windowId, inventory));
            MachineContent.BIOREACTOR_MENU_TYPE = type;
            return type;
        });

    // Batch 4b (hydroponics/carbon): algae bioreactor, CO2 diffuser, grow light.
    private static BlockEntityType<?> algaebioreactorBlockEntityType;
    private static BlockEntityType<?> diffuserBlockEntityType;
    private static BlockEntityType<?> lightBlockEntityType;

    private static final DeferredHolder<Block, Block> ALGAEBIOREACTOR_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.ALGAEBIOREACTOR_PATH, () -> MachineContent.ALGAEBIOREACTOR_BLOCK);
    private static final DeferredHolder<Item, Item> ALGAEBIOREACTOR_ITEM_HOLDER =
        ITEMS.register(MachineContent.ALGAEBIOREACTOR_PATH, () -> MachineContent.ALGAEBIOREACTOR_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> ALGAEBIOREACTOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.ALGAEBIOREACTOR_PATH, () -> {
            BlockEntityType<AlgaeBioreactorBlockEntity> type = new BlockEntityType<>((pos, state) -> { AlgaeBioreactorBlockEntity be = new AlgaeBioreactorBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.ALGAEBIOREACTOR_BLOCK));
            algaebioreactorBlockEntityType = type;
            MachineContent.ALGAEBIOREACTOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> ALGAEBIOREACTOR_MENU =
        MENUS.register(MachineContent.ALGAEBIOREACTOR_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.ALGAEBIOREACTOR_MENU_TYPE, windowId, inventory));
            MachineContent.ALGAEBIOREACTOR_MENU_TYPE = type;
            return type;
        });

    // beta.108 (batch 5 pull-forward): Water Filler (no menu — no GUI).
    private static BlockEntityType<FillerBlockEntity> fillerBlockEntityType;
    private static final DeferredHolder<Block, Block> FILLER_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.FILLER_PATH, () -> MachineContent.FILLER_BLOCK);
    private static final DeferredHolder<Item, Item> FILLER_ITEM_HOLDER =
        ITEMS.register(MachineContent.FILLER_PATH, () -> MachineContent.FILLER_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> FILLER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.FILLER_PATH, () -> {
            BlockEntityType<FillerBlockEntity> type =
                new BlockEntityType<>(
                    (pos, state) -> {
                        FillerBlockEntity be = new FillerBlockEntity(
                            MachineContent.FILLER_BLOCK_ENTITY_TYPE, pos, state);
                        be.postConstruct();
                        return be;
                    },
                    Set.of(MachineContent.FILLER_BLOCK));
            fillerBlockEntityType = type;
            MachineContent.FILLER_BLOCK_ENTITY_TYPE = type;
            return type;
        });

    // beta.109 (batch 5): Hydroponic Grow Bed (GUI — water/energy/medium).
    private static BlockEntityType<HydroponicBlockEntity> hydroponicBlockEntityType;
    private static final DeferredHolder<Block, Block> HYDROPONIC_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.HYDROPONIC_PATH, () -> MachineContent.HYDROPONIC_BLOCK);
    private static final DeferredHolder<Item, Item> HYDROPONIC_ITEM_HOLDER =
        ITEMS.register(MachineContent.HYDROPONIC_PATH, () -> MachineContent.HYDROPONIC_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> HYDROPONIC_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.HYDROPONIC_PATH, () -> {
            BlockEntityType<HydroponicBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { HydroponicBlockEntity be = new HydroponicBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.HYDROPONIC_BLOCK));
            hydroponicBlockEntityType = type;
            MachineContent.HYDROPONIC_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> HYDROPONIC_MENU =
        MENUS.register(MachineContent.HYDROPONIC_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.HYDROPONIC_MENU_TYPE, windowId, inventory));
            MachineContent.HYDROPONIC_MENU_TYPE = type;
            return type;
        });

    // beta.110 (batch 5): Smart Speaker (no GUI — no menu, no caps) + Tissue
    // Scaffolder (GUI: scaffold/sample/output + energy/progress).
    private static BlockEntityType<ScaffolderBlockEntity> scaffolderBlockEntityType;
    private static final DeferredHolder<Block, Block> SPEAKER_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.SPEAKER_PATH, () -> MachineContent.SPEAKER_BLOCK);
    private static final DeferredHolder<Item, Item> SPEAKER_ITEM_HOLDER =
        ITEMS.register(MachineContent.SPEAKER_PATH, () -> MachineContent.SPEAKER_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> SPEAKER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SPEAKER_PATH, () -> {
            BlockEntityType<SpeakerBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { SpeakerBlockEntity be = new SpeakerBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.SPEAKER_BLOCK));
            MachineContent.SPEAKER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<Block, Block> SCAFFOLDER_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.SCAFFOLDER_PATH, () -> MachineContent.SCAFFOLDER_BLOCK);
    private static final DeferredHolder<Item, Item> SCAFFOLDER_ITEM_HOLDER =
        ITEMS.register(MachineContent.SCAFFOLDER_PATH, () -> MachineContent.SCAFFOLDER_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> SCAFFOLDER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SCAFFOLDER_PATH, () -> {
            BlockEntityType<ScaffolderBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ScaffolderBlockEntity be = new ScaffolderBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.SCAFFOLDER_BLOCK));
            scaffolderBlockEntityType = type;
            MachineContent.SCAFFOLDER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> SCAFFOLDER_MENU =
        MENUS.register(MachineContent.SCAFFOLDER_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.SCAFFOLDER_MENU_TYPE, windowId, inventory));
            MachineContent.SCAFFOLDER_MENU_TYPE = type;
            return type;
        });

    // beta.111 (batch 5): CO2 Scrubber (GUI: water/gas/energy/progress).
    private static BlockEntityType<ScrubberBlockEntity> scrubberBlockEntityType;
    private static final DeferredHolder<Block, Block> SCRUBBER_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.SCRUBBER_PATH, () -> MachineContent.SCRUBBER_BLOCK);
    private static final DeferredHolder<Item, Item> SCRUBBER_ITEM_HOLDER =
        ITEMS.register(MachineContent.SCRUBBER_PATH, () -> MachineContent.SCRUBBER_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> SCRUBBER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SCRUBBER_PATH, () -> {
            BlockEntityType<ScrubberBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ScrubberBlockEntity be = new ScrubberBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.SCRUBBER_BLOCK));
            scrubberBlockEntityType = type;
            MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> SCRUBBER_MENU =
        MENUS.register(MachineContent.SCRUBBER_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.SCRUBBER_MENU_TYPE, windowId, inventory));
            MachineContent.SCRUBBER_MENU_TYPE = type;
            return type;
        });

    // beta.112 (batch 5): Harvester (GUI: seed store + 3 outputs + energy).
    private static BlockEntityType<HarvesterBlockEntity> harvesterBlockEntityType;
    private static final DeferredHolder<Block, Block> HARVESTER_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.HARVESTER_PATH, () -> MachineContent.HARVESTER_BLOCK);
    private static final DeferredHolder<Item, Item> HARVESTER_ITEM_HOLDER =
        ITEMS.register(MachineContent.HARVESTER_PATH, () -> MachineContent.HARVESTER_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> HARVESTER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.HARVESTER_PATH, () -> {
            BlockEntityType<HarvesterBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { HarvesterBlockEntity be = new HarvesterBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.HARVESTER_BLOCK));
            harvesterBlockEntityType = type;
            MachineContent.HARVESTER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> HARVESTER_MENU =
        MENUS.register(MachineContent.HARVESTER_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.HARVESTER_MENU_TYPE, windowId, inventory));
            MachineContent.HARVESTER_MENU_TYPE = type;
            return type;
        });

    // beta.113 (batch 5): Aquaponic multiblock — controller (GUI: water/
    // nutrient/energy + fish-out toggle) + passive port (no menu, 1:1 with
    // the stable port). No BE subclasses — the common instances serve directly.
    private static BlockEntityType<AquaponicBlockEntity> aquaponicBlockEntityType;
    private static BlockEntityType<AquaponicPortBlockEntity> aquaponicPortBlockEntityType;
    private static final DeferredHolder<Block, Block> AQUAPONIC_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.AQUAPONIC_PATH, () -> MachineContent.AQUAPONIC_MACHINE_BLOCK);
    private static final DeferredHolder<Item, Item> AQUAPONIC_ITEM_HOLDER =
        ITEMS.register(MachineContent.AQUAPONIC_PATH, () -> MachineContent.AQUAPONIC_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> AQUAPONIC_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.AQUAPONIC_PATH, () -> {
            BlockEntityType<AquaponicBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { AquaponicBlockEntity be = new AquaponicBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.AQUAPONIC_MACHINE_BLOCK));
            aquaponicBlockEntityType = type;
            MachineContent.AQUAPONIC_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> AQUAPONIC_MENU =
        MENUS.register(MachineContent.AQUAPONIC_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.AQUAPONIC_MENU_TYPE, windowId, inventory));
            MachineContent.AQUAPONIC_MENU_TYPE = type;
            return type;
        });
    private static final DeferredHolder<Block, Block> AQUAPONIC_PORT_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.AQUAPONIC_PORT_PATH, () -> MachineContent.AQUAPONIC_PORT_BLOCK);
    private static final DeferredHolder<Item, Item> AQUAPONIC_PORT_ITEM_HOLDER =
        ITEMS.register(MachineContent.AQUAPONIC_PORT_PATH, () -> MachineContent.AQUAPONIC_PORT_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> AQUAPONIC_PORT_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.AQUAPONIC_PORT_PATH, () -> {
            BlockEntityType<AquaponicPortBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { AquaponicPortBlockEntity be = new AquaponicPortBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.AQUAPONIC_PORT_BLOCK));
            aquaponicPortBlockEntityType = type;
            MachineContent.AQUAPONIC_PORT_BLOCK_ENTITY_TYPE = type;
            return type;
        });

    private static final DeferredHolder<Block, Block> DIFFUSER_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.DIFFUSER_PATH, () -> MachineContent.DIFFUSER_BLOCK);
    private static final DeferredHolder<Item, Item> DIFFUSER_ITEM_HOLDER =
        ITEMS.register(MachineContent.DIFFUSER_PATH, () -> MachineContent.DIFFUSER_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> DIFFUSER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.DIFFUSER_PATH, () -> {
            BlockEntityType<DiffuserBlockEntity> type = new BlockEntityType<>((pos, state) -> { DiffuserBlockEntity be = new DiffuserBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.DIFFUSER_BLOCK));
            diffuserBlockEntityType = type;
            MachineContent.DIFFUSER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> DIFFUSER_MENU =
        MENUS.register(MachineContent.DIFFUSER_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.DIFFUSER_MENU_TYPE, windowId, inventory));
            MachineContent.DIFFUSER_MENU_TYPE = type;
            return type;
        });

    private static final DeferredHolder<Block, Block> LIGHT_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.LIGHT_PATH, () -> MachineContent.LIGHT_BLOCK);
    private static final DeferredHolder<Item, Item> LIGHT_ITEM_HOLDER =
        ITEMS.register(MachineContent.LIGHT_PATH, () -> MachineContent.LIGHT_ITEM);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<?>> LIGHT_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.LIGHT_PATH, () -> {
            BlockEntityType<LightBlockEntity> type = new BlockEntityType<>((pos, state) -> { LightBlockEntity be = new LightBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.LIGHT_BLOCK));
            lightBlockEntityType = type;
            MachineContent.LIGHT_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> LIGHT_MENU =
        MENUS.register(MachineContent.LIGHT_PATH, () -> {
            MenuType<MachineMenu> type = IMenuTypeExtension.create(
                (windowId, inventory, buffer) -> new MachineMenu(
                    MachineContent.LIGHT_MENU_TYPE, windowId, inventory));
            MachineContent.LIGHT_MENU_TYPE = type;
            return type;
        });
    // Batch 2 machine blocks + block items (suppliers run during the block and
    // item registration phases, creating the MachineContent instances in time).
    private static final DeferredHolder<Block, Block> SOLAR_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.SOLAR_PATH, () -> MachineContent.SOLAR_BLOCK);
    private static final DeferredHolder<Item, Item> SOLAR_ITEM_HOLDER =
        ITEMS.register(MachineContent.SOLAR_PATH, () -> MachineContent.SOLAR_ITEM);
    private static final DeferredHolder<Block, Block> SOLAR_GLASS_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.SOLAR_GLASS_MACHINE_PATH, () -> MachineContent.SOLAR_GLASS_MACHINE_BLOCK);
    private static final DeferredHolder<Item, Item> SOLAR_GLASS_ITEM_HOLDER =
        ITEMS.register(MachineContent.SOLAR_GLASS_MACHINE_PATH, () -> MachineContent.SOLAR_GLASS_MACHINE_ITEM);
    private static final DeferredHolder<Block, Block> WIND_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.WIND_PATH, () -> MachineContent.WIND_BLOCK);
    private static final DeferredHolder<Item, Item> WIND_ITEM_HOLDER =
        ITEMS.register(MachineContent.WIND_PATH, () -> MachineContent.WIND_ITEM);
    private static final DeferredHolder<Block, Block> TIDAL_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.TIDAL_GENERATOR_PATH, () -> MachineContent.TIDAL_GENERATOR_BLOCK);
    private static final DeferredHolder<Item, Item> TIDAL_ITEM_HOLDER =
        ITEMS.register(MachineContent.TIDAL_GENERATOR_PATH, () -> MachineContent.TIDAL_GENERATOR_ITEM);
    private static final DeferredHolder<Block, Block> PIEZOELECTRIC_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.PIEZOELECTRIC_PATH, () -> MachineContent.PIEZOELECTRIC_BLOCK);
    private static final DeferredHolder<Item, Item> PIEZOELECTRIC_ITEM_HOLDER =
        ITEMS.register(MachineContent.PIEZOELECTRIC_PATH, () -> MachineContent.PIEZOELECTRIC_ITEM);
    private static final DeferredHolder<Block, Block> BATTERY_BLOCK_HOLDER =
        BLOCKS.register(MachineContent.BATTERY_PATH, () -> MachineContent.BATTERY_BLOCK);
    private static final DeferredHolder<Item, Item> BATTERY_ITEM_HOLDER =
        ITEMS.register(MachineContent.BATTERY_PATH, () -> MachineContent.BATTERY_ITEM);

    private static final DeferredHolder<Feature<?>, Feature<?>> POLLUTED_VEIN_FEATURE =
        WORLDGEN_FEATURES.register(PollutedWorldgen.FEATURE_PATH, () -> PollutedWorldgen.POLLUTED_VEIN);

    private static final DeferredHolder<CreativeModeTab, CreativeModeTab> ADAPTER_TAB =
        TABS.register("adapter", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.emergingtechnology.adapter"))
            .icon(() -> new ItemStack(AdapterProbeContent.ADAPTER_PROBE_ITEM))
            .displayItems((parameters, output) -> {
                output.accept(AdapterProbeContent.ADAPTER_PROBE_ITEM);
                for (Item item : ContentItems.creativeOrder()) {
                    output.accept(item);
                }
            })
            .build());

    public static void init(IEventBus modEventBus, ModContainer modContainer) {
        MachineHooks.BIOMASS_BLOCK_ENTITY_FACTORY = BiomassGeneratorBlockEntity::new;
        MachineHooks.INJECTOR_BLOCK_ENTITY_FACTORY = InjectorBlockEntity::new;
        // Plant adapter: the mixin survival hook asks for the grow bed block.
        PlantAdapterHooks.installBed(
            () -> MachineContent.HYDROPONIC_BLOCK);
        // Furnace fuel (stable getBurnTime values): NeoForge item subclasses.
        MachineHooks.BIOMASS_ITEM_FACTORY = NeoForgeFuelItems::biomass;
        MachineHooks.SHREDDED_PLANT_ITEM_FACTORY = NeoForgeFuelItems::shreddedPlant;
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        TABS.register(modEventBus);
        WORLDGEN_FEATURES.register(modEventBus);
        FLUIDS.register(modEventBus);
        modEventBus.addListener(NeoForgePlatform::onRegisterCapabilities);
        modContainer.registerConfig(ModConfig.Type.COMMON, NeoForgeConfigAdapter.SPEC,
            "emergingtechnology-adapter.toml");

        // Machine config comes through the same adapter schema; machines read
        // values through the common access set up here.
        MachineConfig.setAccess(() -> NeoForgeConfigAdapter.currentValues());

        // Energy push through the network: foreign tiles behind the common
        // walk are filled via the NeoForge block energy capability.
        EnergyNetwork.setPlatform((level, pos, side, amount) -> {
            var state = level.getBlockState(pos);
            var blockEntity = level.getBlockEntity(pos);
            var handler = Capabilities.Energy.BLOCK.getCapability(level, pos, state, blockEntity, side);
            return handler != null ? handler.insert(amount, null) : 0;
        });

        // Nutrient push into foreign fluid consumers (injector, aquaponic
        // controller/port): the neighbor's fluid capability, filled with the
        // registered nutrient fluid.
        ForeignFluidPusher.bind((level, pos, side, amountMb) -> {
            var state = level.getBlockState(pos);
            var blockEntity = level.getBlockEntity(pos);
            var handler = Capabilities.Fluid.BLOCK.getCapability(level, pos, state, blockEntity, side);
            if (handler == null) {
                return 0;
            }
            return handler.insert(FluidResource.of(NUTRIENT_SOURCE.get()), amountMb, null);
        });

        // Water push into foreign fluid consumers (Filler, beta.108): the
        // neighbor's fluid capability, filled with vanilla water.
        FillerBlockEntity.setForeignWaterPusher(
            (level, pos, side, amountMb) -> {
                var state = level.getBlockState(pos);
                var blockEntity = level.getBlockEntity(pos);
                var handler = Capabilities.Fluid.BLOCK.getCapability(level, pos, state, blockEntity, side);
                if (handler == null) {
                    return 0;
                }
                return handler.insert(FluidResource.of(Fluids.WATER), amountMb, null);
            });

        // Machine GUI screens (client only): NeoForge closed the vanilla
        // MenuScreens.register — screens go through this mod-bus event.
        modEventBus.addListener((RegisterMenuScreensEvent event) -> {
            event.register(BIOMASS_MENU.get(),
                BiomassGeneratorScreen::new);
            event.register(INJECTOR_MENU.get(),
                InjectorScreen::new);
            event.register(BATTERY_MENU.get(),
                BatteryScreen::new);
            event.register(SHREDDER_MENU.get(),
                ShredderScreen::new);
            event.register(PROCESSOR_MENU.get(),
                ProcessorScreen::new);
            event.register(COOKER_MENU.get(),
                CookerScreen::new);
            event.register(COLLECTOR_MENU.get(),
                CollectorScreen::new);
            event.register(OPTIMISER_MENU.get(),
                OptimiserScreen::new);
            event.register(FABRICATOR_MENU.get(),
                FabricatorScreen::new);
            event.register(BIOREACTOR_MENU.get(),
                BioreactorScreen::new);
            event.register(ALGAEBIOREACTOR_MENU.get(),
                AlgaeBioreactorScreen::new);
            event.register(DIFFUSER_MENU.get(),
                DiffuserScreen::new);
            event.register(LIGHT_MENU.get(),
                LightScreen::new);
            event.register(HYDROPONIC_MENU.get(),
                HydroponicScreen::new);
            event.register(SCAFFOLDER_MENU.get(),
                ScaffolderScreen::new);
            event.register(SCRUBBER_MENU.get(),
                ScrubberScreen::new);
            event.register(HARVESTER_MENU.get(),
                HarvesterScreen::new);
            event.register(AQUAPONIC_MENU.get(),
                AquaponicScreen::new);
        });

        registerClientRenderers(modEventBus);
    }

    // Machine content holders stay BlockEntityType<?> in common, so every
    // platform registration narrows them to the exact type it just published —
    // the cast is safe by construction (same instance, assigned a few lines up).
    @SuppressWarnings("unchecked")
    private static void registerClientRenderers(IEventBus modEventBus) {
        // beta.108: wind/tidal rotor renderers (batch 6 pull-forward).
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerBlockEntityRenderer(
                (BlockEntityType<WindBlockEntity>)
                    MachineContent.WIND_BLOCK_ENTITY_TYPE,
                WindTurbineRenderer::new);
            event.registerBlockEntityRenderer(
                (BlockEntityType<TidalGeneratorBlockEntity>)
                    MachineContent.TIDAL_BLOCK_ENTITY_TYPE,
                TidalTurbineRenderer::new);
            // beta.116 (batch 6): the harvester swinging arm + the grow bed
            // medium/water content.
            event.registerBlockEntityRenderer(
                (BlockEntityType<HarvesterBlockEntity>)
                    MachineContent.HARVESTER_BLOCK_ENTITY_TYPE,
                HarvesterArmRenderer::new);
            event.registerBlockEntityRenderer(
                (BlockEntityType<HydroponicBlockEntity>)
                    MachineContent.HYDROPONIC_BLOCK_ENTITY_TYPE,
                HydroponicContentRenderer::new);
            // beta.121: the scrubber fan BER (the stable ScrubberTurbineRenderer).
            event.registerBlockEntityRenderer(
                (BlockEntityType<ScrubberBlockEntity>)
                    MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE,
                ScrubberTurbineRenderer::new);
        });
    }

    private static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, adapterProbeBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.itemHandler(blockEntity.getItems()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, adapterProbeBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(blockEntity.getEnergy(), blockEntity.getEnergy()));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, adapterProbeBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.fluidHandler(blockEntity.getTank()));

        event.registerBlockEntity(Capabilities.Item.BLOCK, biomassBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(blockEntity.inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, biomassBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView()));

        event.registerBlockEntity(Capabilities.Item.BLOCK, injectorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(blockEntity.inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, injectorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, injectorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.tanksHandler(
                blockEntity.fluidTanks(), blockEntity.externalFillTankIndex(), blockEntity.externalDrainTankIndex()));

        // Batch 2: generator energy (extract-only generator view). NeoForge
        // needs no BE subclasses — the common instances serve directly.
        event.registerBlockEntity(Capabilities.Energy.BLOCK, solarBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((GeneratorBlockEntity) blockEntity).energyStorage(),
                blockEntity.energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, solarGlassBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((GeneratorBlockEntity) blockEntity).energyStorage(),
                blockEntity.energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, windBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((GeneratorBlockEntity) blockEntity).energyStorage(),
                blockEntity.energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, tidalBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((GeneratorBlockEntity) blockEntity).energyStorage(),
                blockEntity.energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, piezoelectricBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((GeneratorBlockEntity) blockEntity).energyStorage(),
                blockEntity.energyCapabilityView()));
        // beta.108 (batch 5 pull-forward): Water Filler — the water tank is
        // drain-only externally (fill index -1), like the stable FillerTile.
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, fillerBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.tanksHandler(
                blockEntity.fluidTanks(), blockEntity.externalFillTankIndex(), blockEntity.externalDrainTankIndex()));

        // beta.109 (batch 5): Hydroponic Grow Bed — medium slot + consumer
        // energy + the water/lava/nutrient tank (fill and drain allowed).
        event.registerBlockEntity(Capabilities.Item.BLOCK, hydroponicBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, hydroponicBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, hydroponicBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.tanksHandler(
                ((MachineBlockEntity) blockEntity).fluidTanks(),
                ((MachineBlockEntity) blockEntity).externalFillTankIndex(),
                ((MachineBlockEntity) blockEntity).externalDrainTankIndex()));

        // beta.110 (batch 5): Tissue Scaffolder — medium slots through the
        // automation view (output extract-only), energy through the consumer
        // view; the Smart Speaker carries no capabilities.
        event.registerBlockEntity(Capabilities.Item.BLOCK, scaffolderBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, scaffolderBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));

        // beta.111 (batch 5): CO2 Scrubber — biochar slot through the
        // automation view, consumer energy, water fills tank 0 and the
        // produced CO2 drains from tank 1.
        event.registerBlockEntity(Capabilities.Item.BLOCK, scrubberBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, scrubberBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, scrubberBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.tanksHandler(
                ((MachineBlockEntity) blockEntity).fluidTanks(),
                ((MachineBlockEntity) blockEntity).externalFillTankIndex(),
                ((MachineBlockEntity) blockEntity).externalDrainTankIndex()));

        // beta.112 (batch 5): Harvester — seed slot insert-only / outputs
        // extract-only through the automation view, consumer energy.
        event.registerBlockEntity(Capabilities.Item.BLOCK, harvesterBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, harvesterBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));

        // beta.113 (batch 5): Aquaponic multiblock — fish slots through the
        // automation view, consumer energy, water fills tank 0 and the
        // produced nutrient drains from tank 1. The port forwards the
        // CONTROLLER's views while the multiblock is valid (1:1 with the
        // stable AquaponicPortTile.getCapability forwarding).
        event.registerBlockEntity(Capabilities.Item.BLOCK, aquaponicBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, aquaponicBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, aquaponicBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.tanksHandler(
                ((MachineBlockEntity) blockEntity).fluidTanks(),
                ((MachineBlockEntity) blockEntity).externalFillTankIndex(),
                ((MachineBlockEntity) blockEntity).externalDrainTankIndex()));

        event.registerBlockEntity(Capabilities.Item.BLOCK, aquaponicPortBlockEntityType,
            (blockEntity, side) -> {
                AquaponicBlockEntity controller = blockEntity.controllerForCaps();
                return controller != null && controller.getIsMultiblock()
                    ? NeoForgeAdapters.automationItemHandler(controller.inventory())
                    : null;
            });
        event.registerBlockEntity(Capabilities.Energy.BLOCK, aquaponicPortBlockEntityType,
            (blockEntity, side) -> {
                AquaponicBlockEntity controller = blockEntity.controllerForCaps();
                return controller != null && controller.getIsMultiblock()
                    ? NeoForgeAdapters.energyStorage(controller.energyStorage(), controller.energyCapabilityView())
                    : null;
            });
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, aquaponicPortBlockEntityType,
            (blockEntity, side) -> {
                AquaponicBlockEntity controller = blockEntity.controllerForCaps();
                return controller != null && controller.getIsMultiblock()
                    ? NeoForgeAdapters.tanksHandler(controller.fluidTanks(),
                        controller.externalFillTankIndex(), controller.externalDrainTankIndex())
                    : null;
            });

        // Battery: the view is side-aware (input sides accept, output sides provide).
        event.registerBlockEntity(Capabilities.Energy.BLOCK, batteryBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                blockEntity.energyStorage(),
                blockEntity.energyCapabilityView(side)));

        // Batch 3 processors: items through the automation view; energy through
        // the consumer view (shredder/processor/optimiser); fluids through the
        // fill/drain tank policy (processor water in, optimiser water in);
        // cooker/collector have no energy (the collector has no fluid either).
        event.registerBlockEntity(Capabilities.Item.BLOCK, shredderBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, shredderBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));

        event.registerBlockEntity(Capabilities.Item.BLOCK, processorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, processorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, processorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.tanksHandler(
                ((MachineBlockEntity) blockEntity).fluidTanks(),
                ((MachineBlockEntity) blockEntity).externalFillTankIndex(),
                ((MachineBlockEntity) blockEntity).externalDrainTankIndex()));

        event.registerBlockEntity(Capabilities.Item.BLOCK, cookerBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));

        event.registerBlockEntity(Capabilities.Item.BLOCK, collectorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));

        event.registerBlockEntity(Capabilities.Item.BLOCK, optimiserBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, optimiserBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, optimiserBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.tanksHandler(
                ((MachineBlockEntity) blockEntity).fluidTanks(),
                ((MachineBlockEntity) blockEntity).externalFillTankIndex(),
                ((MachineBlockEntity) blockEntity).externalDrainTankIndex()));

        // Batch 4: fabricator (items + energy, no fluid); bioreactor
        // (items + energy + the water tank).
        event.registerBlockEntity(Capabilities.Item.BLOCK, fabricatorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, fabricatorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));

        event.registerBlockEntity(Capabilities.Item.BLOCK, bioreactorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, bioreactorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, bioreactorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.tanksHandler(
                ((MachineBlockEntity) blockEntity).fluidTanks(),
                ((MachineBlockEntity) blockEntity).externalFillTankIndex(),
                ((MachineBlockEntity) blockEntity).externalDrainTankIndex()));

        // Batch 4b: algae bioreactor (items + energy + the SMART_FILL
        // water/CO2 two-tank policy); diffuser (items + energy + CO2 tank);
        // grow light (items + energy, no fluids).
        event.registerBlockEntity(Capabilities.Item.BLOCK, algaebioreactorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, algaebioreactorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, algaebioreactorBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.tanksHandler(
                ((MachineBlockEntity) blockEntity).fluidTanks(),
                ((MachineBlockEntity) blockEntity).externalFillTankIndex(),
                ((MachineBlockEntity) blockEntity).externalDrainTankIndex()));

        event.registerBlockEntity(Capabilities.Item.BLOCK, diffuserBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, diffuserBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));
        event.registerBlockEntity(Capabilities.Fluid.BLOCK, diffuserBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.tanksHandler(
                ((MachineBlockEntity) blockEntity).fluidTanks(),
                ((MachineBlockEntity) blockEntity).externalFillTankIndex(),
                ((MachineBlockEntity) blockEntity).externalDrainTankIndex()));

        event.registerBlockEntity(Capabilities.Item.BLOCK, lightBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.automationItemHandler(
                ((MachineBlockEntity) blockEntity).inventory()));
        event.registerBlockEntity(Capabilities.Energy.BLOCK, lightBlockEntityType,
            (blockEntity, side) -> NeoForgeAdapters.energyStorage(
                ((MachineBlockEntity) blockEntity).energyStorage(),
                ((MachineBlockEntity) blockEntity).energyCapabilityView()));
    }

    public static MenuType<?> adapterProbeMenuType() {
        return ADAPTER_PROBE_MENU.get();
    }

    public static MenuType<MachineMenu> batteryMenuType() {
        return BATTERY_MENU.get();
    }

    private NeoForgePlatform() {
    }
}
