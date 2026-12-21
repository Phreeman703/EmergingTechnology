package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.AdapterProbeBlockEntity;
import io.moonman.emergingtechnology.content.AdapterProbeContent;
import io.moonman.emergingtechnology.content.AdapterProbeHooks;
import io.moonman.emergingtechnology.content.ContentBlocks;
import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.content.MachineHooks;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.fluid.ForeignFluidPusher;
import io.moonman.emergingtechnology.helpers.PlantAdapterHooks;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.EnergyNetwork;
import io.moonman.emergingtechnology.machines.filler.FillerBlockEntity;
import io.moonman.emergingtechnology.machines.speaker.SpeakerBlockEntity;
import io.moonman.emergingtechnology.menu.AdapterProbeMenu;
import io.moonman.emergingtechnology.menu.MachineMenu;
import io.moonman.emergingtechnology.worldgen.PollutedWorldgen;

import java.util.Set;

import com.mojang.serialization.MapCodec;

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
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;

import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ForgePlatform {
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
    private static final DeferredRegister<MapCodec<? extends Feature>> WORLDGEN_FEATURES =
        DeferredRegister.create(Registries.FEATURE_TYPE, MachineContent.MOD_ID);

    private static final RegistryObject<Block> ADAPTER_PROBE_BLOCK =
        BLOCKS.register(AdapterProbeContent.ADAPTER_PROBE_PATH, () -> AdapterProbeContent.ADAPTER_PROBE_BLOCK);
    private static final RegistryObject<Item> ADAPTER_PROBE_ITEM =
        ITEMS.register(AdapterProbeContent.ADAPTER_PROBE_PATH, () -> AdapterProbeContent.ADAPTER_PROBE_ITEM);
    private static final RegistryObject<BlockEntityType<?>> ADAPTER_PROBE_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(AdapterProbeContent.ADAPTER_PROBE_PATH, () -> {
            BlockEntityType<ForgeAdapterProbeBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeAdapterProbeBlockEntity be = new ForgeAdapterProbeBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(AdapterProbeContent.ADAPTER_PROBE_BLOCK));
            AdapterProbeContent.ADAPTER_PROBE_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<?>> ADAPTER_PROBE_MENU =
        MENUS.register(AdapterProbeContent.ADAPTER_PROBE_PATH, () -> (MenuType<?>) IForgeMenuType.create(
            (windowId, inventory, buf) -> {
                BlockPos pos = buf.readBlockPos();
                if (inventory.player.level().getBlockEntity(pos) instanceof AdapterProbeBlockEntity blockEntity) {
                    return new AdapterProbeMenu(
                        ForgePlatform.ADAPTER_PROBE_MENU.get(), windowId, inventory, blockEntity);
                }
                return new AdapterProbeMenu(
                    ForgePlatform.ADAPTER_PROBE_MENU.get(), windowId, inventory,
                    new MachineItemStackHandler(2),
                    new MachineEnergyStorage(1_000_000, 100_000, 100_000));
            }));
    // Machine content: blocks, items, block entity types and menu types are
    // created per machine; BET/menu holder fields are published back into
    // MachineContent during registration.
    private static final RegistryObject<Block> BIOMASS_GENERATOR_BLOCK =
        BLOCKS.register(MachineContent.BIOMASS_GENERATOR_PATH, () -> MachineContent.BIOMASS_GENERATOR_BLOCK);
    private static final RegistryObject<Item> BIOMASS_GENERATOR_ITEM =
        ITEMS.register(MachineContent.BIOMASS_GENERATOR_PATH, () -> MachineContent.BIOMASS_GENERATOR_ITEM);
    private static final RegistryObject<BlockEntityType<?>> BIOMASS_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.BIOMASS_TILE_PATH, () -> {
            BlockEntityType<ForgeBiomassGeneratorBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeBiomassGeneratorBlockEntity be = new ForgeBiomassGeneratorBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.BIOMASS_GENERATOR_BLOCK));
            MachineContent.BIOMASS_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> BIOMASS_MENU =
        MENUS.register(MachineContent.BIOMASS_TILE_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.BIOMASS_MENU_TYPE, windowId, inventory));
            MachineContent.BIOMASS_MENU_TYPE = type;
            return type;
        });

    private static final RegistryObject<Block> INJECTOR_BLOCK =
        BLOCKS.register(MachineContent.INJECTOR_PATH, () -> MachineContent.INJECTOR_BLOCK);
    private static final RegistryObject<Item> INJECTOR_ITEM =
        ITEMS.register(MachineContent.INJECTOR_PATH, () -> MachineContent.INJECTOR_ITEM);
    private static final RegistryObject<BlockEntityType<?>> INJECTOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.INJECTOR_PATH, () -> {
            BlockEntityType<ForgeInjectorBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeInjectorBlockEntity be = new ForgeInjectorBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.INJECTOR_BLOCK));
            MachineContent.INJECTOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> INJECTOR_MENU =
        MENUS.register(MachineContent.INJECTOR_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.INJECTOR_MENU_TYPE, windowId, inventory));
            MachineContent.INJECTOR_MENU_TYPE = type;
            return type;
        });

    // Batch 2 generators + battery: BET names keep the stable registry names.
    // The generators open no GUI (like 1.12); only the battery gets a menu.
    private static final RegistryObject<BlockEntityType<?>> SOLAR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SOLAR_PATH, () -> {
            BlockEntityType<ForgeSolarBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeSolarBlockEntity be = new ForgeSolarBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(MachineContent.SOLAR_BLOCK));
            MachineContent.SOLAR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<BlockEntityType<?>> SOLAR_GLASS_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SOLAR_GLASS_MACHINE_PATH, () -> {
            BlockEntityType<ForgeSolarGlassBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeSolarGlassBlockEntity be = new ForgeSolarGlassBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(MachineContent.SOLAR_GLASS_MACHINE_BLOCK));
            MachineContent.SOLAR_GLASS_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<BlockEntityType<?>> WIND_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.WIND_PATH, () -> {
            BlockEntityType<ForgeWindBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeWindBlockEntity be = new ForgeWindBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(MachineContent.WIND_BLOCK));
            MachineContent.WIND_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<BlockEntityType<?>> TIDAL_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.TIDAL_GENERATOR_PATH, () -> {
            BlockEntityType<ForgeTidalGeneratorBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeTidalGeneratorBlockEntity be = new ForgeTidalGeneratorBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(MachineContent.TIDAL_GENERATOR_BLOCK));
            MachineContent.TIDAL_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<BlockEntityType<?>> PIEZOELECTRIC_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.PIEZOELECTRIC_PATH, () -> {
            BlockEntityType<ForgePiezoelectricBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgePiezoelectricBlockEntity be = new ForgePiezoelectricBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(MachineContent.PIEZOELECTRIC_BLOCK));
            MachineContent.PIEZOELECTRIC_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<BlockEntityType<?>> BATTERY_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.BATTERY_PATH, () -> {
            BlockEntityType<ForgeBatteryBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeBatteryBlockEntity be = new ForgeBatteryBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(MachineContent.BATTERY_BLOCK));
            MachineContent.BATTERY_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> BATTERY_MENU =
        MENUS.register(MachineContent.BATTERY_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.BATTERY_MENU_TYPE, windowId, inventory));
            MachineContent.BATTERY_MENU_TYPE = type;
            return type;
        });
    // Batch 2 machine blocks + block items (suppliers run during the block and
    // item registration phases, creating the MachineContent instances in time).
    // Batch 3 processor machines: blocks, items, block entity types (Forge
    // capability subclasses) and menu types, one BLOCK+ITEM pair each.
    private static final RegistryObject<Block> SHREDDER_BLOCK_RO =
        BLOCKS.register(MachineContent.SHREDDER_PATH, () -> MachineContent.SHREDDER_BLOCK);
    private static final RegistryObject<Item> SHREDDER_ITEM_RO =
        ITEMS.register(MachineContent.SHREDDER_PATH, () -> MachineContent.SHREDDER_ITEM);
    private static final RegistryObject<BlockEntityType<?>> SHREDDER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SHREDDER_PATH, () -> {
            BlockEntityType<ForgeShredderBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeShredderBlockEntity be = new ForgeShredderBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.SHREDDER_BLOCK));
            MachineContent.SHREDDER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> SHREDDER_MENU =
        MENUS.register(MachineContent.SHREDDER_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.SHREDDER_MENU_TYPE, windowId, inventory));
            MachineContent.SHREDDER_MENU_TYPE = type;
            return type;
        });

    private static final RegistryObject<Block> PROCESSOR_BLOCK_RO =
        BLOCKS.register(MachineContent.PROCESSOR_PATH, () -> MachineContent.PROCESSOR_BLOCK);
    private static final RegistryObject<Item> PROCESSOR_ITEM_RO =
        ITEMS.register(MachineContent.PROCESSOR_PATH, () -> MachineContent.PROCESSOR_ITEM);
    private static final RegistryObject<BlockEntityType<?>> PROCESSOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.PROCESSOR_PATH, () -> {
            BlockEntityType<ForgeProcessorBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeProcessorBlockEntity be = new ForgeProcessorBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.PROCESSOR_BLOCK));
            MachineContent.PROCESSOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> PROCESSOR_MENU =
        MENUS.register(MachineContent.PROCESSOR_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.PROCESSOR_MENU_TYPE, windowId, inventory));
            MachineContent.PROCESSOR_MENU_TYPE = type;
            return type;
        });

    private static final RegistryObject<Block> COOKER_BLOCK_RO =
        BLOCKS.register(MachineContent.COOKER_PATH, () -> MachineContent.COOKER_BLOCK);
    private static final RegistryObject<Item> COOKER_ITEM_RO =
        ITEMS.register(MachineContent.COOKER_PATH, () -> MachineContent.COOKER_ITEM);
    private static final RegistryObject<BlockEntityType<?>> COOKER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.COOKER_PATH, () -> {
            BlockEntityType<ForgeCookerBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeCookerBlockEntity be = new ForgeCookerBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.COOKER_BLOCK));
            MachineContent.COOKER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> COOKER_MENU =
        MENUS.register(MachineContent.COOKER_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.COOKER_MENU_TYPE, windowId, inventory));
            MachineContent.COOKER_MENU_TYPE = type;
            return type;
        });

    private static final RegistryObject<Block> COLLECTOR_BLOCK_RO =
        BLOCKS.register(MachineContent.COLLECTOR_PATH, () -> MachineContent.COLLECTOR_BLOCK);
    private static final RegistryObject<Item> COLLECTOR_ITEM_RO =
        ITEMS.register(MachineContent.COLLECTOR_PATH, () -> MachineContent.COLLECTOR_ITEM);
    private static final RegistryObject<BlockEntityType<?>> COLLECTOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.COLLECTOR_PATH, () -> {
            BlockEntityType<ForgeCollectorBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeCollectorBlockEntity be = new ForgeCollectorBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.COLLECTOR_BLOCK));
            MachineContent.COLLECTOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> COLLECTOR_MENU =
        MENUS.register(MachineContent.COLLECTOR_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.COLLECTOR_MENU_TYPE, windowId, inventory));
            MachineContent.COLLECTOR_MENU_TYPE = type;
            return type;
        });

    private static final RegistryObject<Block> OPTIMISER_BLOCK_RO =
        BLOCKS.register(MachineContent.OPTIMISER_PATH, () -> MachineContent.OPTIMISER_BLOCK);
    private static final RegistryObject<Item> OPTIMISER_ITEM_RO =
        ITEMS.register(MachineContent.OPTIMISER_PATH, () -> MachineContent.OPTIMISER_ITEM);
    private static final RegistryObject<BlockEntityType<?>> OPTIMISER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.OPTIMISER_PATH, () -> {
            BlockEntityType<ForgeOptimiserBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeOptimiserBlockEntity be = new ForgeOptimiserBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.OPTIMISER_BLOCK));
            MachineContent.OPTIMISER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> OPTIMISER_MENU =
        MENUS.register(MachineContent.OPTIMISER_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.OPTIMISER_MENU_TYPE, windowId, inventory));
            MachineContent.OPTIMISER_MENU_TYPE = type;
            return type;
        });

    // Batch 4 (reactors/polymer): fabricator + bioreactor, one BLOCK+ITEM pair
    // each, with the Forge capability subclasses.
    private static final RegistryObject<Block> FABRICATOR_BLOCK_RO =
        BLOCKS.register(MachineContent.FABRICATOR_PATH, () -> MachineContent.FABRICATOR_BLOCK);
    private static final RegistryObject<Item> FABRICATOR_ITEM_RO =
        ITEMS.register(MachineContent.FABRICATOR_PATH, () -> MachineContent.FABRICATOR_ITEM);
    private static final RegistryObject<BlockEntityType<?>> FABRICATOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.FABRICATOR_PATH, () -> {
            BlockEntityType<ForgeFabricatorBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeFabricatorBlockEntity be = new ForgeFabricatorBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.FABRICATOR_BLOCK));
            MachineContent.FABRICATOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> FABRICATOR_MENU =
        MENUS.register(MachineContent.FABRICATOR_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.FABRICATOR_MENU_TYPE, windowId, inventory));
            MachineContent.FABRICATOR_MENU_TYPE = type;
            return type;
        });

    private static final RegistryObject<Block> BIOREACTOR_BLOCK_RO =
        BLOCKS.register(MachineContent.BIOREACTOR_PATH, () -> MachineContent.BIOREACTOR_BLOCK);
    private static final RegistryObject<Item> BIOREACTOR_ITEM_RO =
        ITEMS.register(MachineContent.BIOREACTOR_PATH, () -> MachineContent.BIOREACTOR_ITEM);
    private static final RegistryObject<BlockEntityType<?>> BIOREACTOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.BIOREACTOR_PATH, () -> {
            BlockEntityType<ForgeBioreactorBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeBioreactorBlockEntity be = new ForgeBioreactorBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.BIOREACTOR_BLOCK));
            MachineContent.BIOREACTOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> BIOREACTOR_MENU =
        MENUS.register(MachineContent.BIOREACTOR_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.BIOREACTOR_MENU_TYPE, windowId, inventory));
            MachineContent.BIOREACTOR_MENU_TYPE = type;
            return type;
        });

    // Batch 4b (hydroponics/carbon): algae bioreactor, CO2 diffuser, grow light.
    private static final RegistryObject<Block> ALGAEBIOREACTOR_BLOCK_RO =
        BLOCKS.register(MachineContent.ALGAEBIOREACTOR_PATH, () -> MachineContent.ALGAEBIOREACTOR_BLOCK);
    private static final RegistryObject<Item> ALGAEBIOREACTOR_ITEM_RO =
        ITEMS.register(MachineContent.ALGAEBIOREACTOR_PATH, () -> MachineContent.ALGAEBIOREACTOR_ITEM);
    private static final RegistryObject<BlockEntityType<?>> ALGAEBIOREACTOR_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.ALGAEBIOREACTOR_PATH, () -> {
            BlockEntityType<ForgeAlgaeBioreactorBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeAlgaeBioreactorBlockEntity be = new ForgeAlgaeBioreactorBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.ALGAEBIOREACTOR_BLOCK));
            MachineContent.ALGAEBIOREACTOR_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> ALGAEBIOREACTOR_MENU =
        MENUS.register(MachineContent.ALGAEBIOREACTOR_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.ALGAEBIOREACTOR_MENU_TYPE, windowId, inventory));
            MachineContent.ALGAEBIOREACTOR_MENU_TYPE = type;
            return type;
        });

    private static final RegistryObject<Block> DIFFUSER_BLOCK_RO =
        BLOCKS.register(MachineContent.DIFFUSER_PATH, () -> MachineContent.DIFFUSER_BLOCK);
    private static final RegistryObject<Item> DIFFUSER_ITEM_RO =
        ITEMS.register(MachineContent.DIFFUSER_PATH, () -> MachineContent.DIFFUSER_ITEM);
    private static final RegistryObject<BlockEntityType<?>> DIFFUSER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.DIFFUSER_PATH, () -> {
            BlockEntityType<ForgeDiffuserBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeDiffuserBlockEntity be = new ForgeDiffuserBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.DIFFUSER_BLOCK));
            MachineContent.DIFFUSER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> DIFFUSER_MENU =
        MENUS.register(MachineContent.DIFFUSER_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.DIFFUSER_MENU_TYPE, windowId, inventory));
            MachineContent.DIFFUSER_MENU_TYPE = type;
            return type;
        });

    private static final RegistryObject<Block> LIGHT_BLOCK_RO =
        BLOCKS.register(MachineContent.LIGHT_PATH, () -> MachineContent.LIGHT_BLOCK);
    private static final RegistryObject<Item> LIGHT_ITEM_RO =
        ITEMS.register(MachineContent.LIGHT_PATH, () -> MachineContent.LIGHT_ITEM);
    private static final RegistryObject<BlockEntityType<?>> LIGHT_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.LIGHT_PATH, () -> {
            BlockEntityType<ForgeLightBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeLightBlockEntity be = new ForgeLightBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.LIGHT_BLOCK));
            MachineContent.LIGHT_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> LIGHT_MENU =
        MENUS.register(MachineContent.LIGHT_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.LIGHT_MENU_TYPE, windowId, inventory));
            MachineContent.LIGHT_MENU_TYPE = type;
            return type;
        });

    // beta.108 (batch 5 pull-forward): Water Filler (no menu — no GUI).
    private static final RegistryObject<Block> FILLER_BLOCK_RO =
        BLOCKS.register(MachineContent.FILLER_PATH, () -> MachineContent.FILLER_BLOCK);
    private static final RegistryObject<Item> FILLER_ITEM_RO =
        ITEMS.register(MachineContent.FILLER_PATH, () -> MachineContent.FILLER_ITEM);
    private static final RegistryObject<BlockEntityType<?>> FILLER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.FILLER_PATH, () -> {
            BlockEntityType<ForgeFillerBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeFillerBlockEntity be = new ForgeFillerBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.FILLER_BLOCK));
            MachineContent.FILLER_BLOCK_ENTITY_TYPE = type;
            return type;
        });

    // beta.109 (batch 5): Hydroponic Grow Bed (GUI — water/energy/medium).
    private static final RegistryObject<Block> HYDROPONIC_BLOCK_RO =
        BLOCKS.register(MachineContent.HYDROPONIC_PATH, () -> MachineContent.HYDROPONIC_BLOCK);
    private static final RegistryObject<Item> HYDROPONIC_ITEM_RO =
        ITEMS.register(MachineContent.HYDROPONIC_PATH, () -> MachineContent.HYDROPONIC_ITEM);
    private static final RegistryObject<BlockEntityType<?>> HYDROPONIC_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.HYDROPONIC_PATH, () -> {
            BlockEntityType<ForgeHydroponicBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeHydroponicBlockEntity be = new ForgeHydroponicBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.HYDROPONIC_BLOCK));
            MachineContent.HYDROPONIC_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> HYDROPONIC_MENU =
        MENUS.register(MachineContent.HYDROPONIC_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.HYDROPONIC_MENU_TYPE, windowId, inventory));
            MachineContent.HYDROPONIC_MENU_TYPE = type;
            return type;
        });

    // beta.110 (batch 5): Smart Speaker (no GUI — no menu) + Tissue Scaffolder.
    private static final RegistryObject<Block> SPEAKER_BLOCK_RO =
        BLOCKS.register(MachineContent.SPEAKER_PATH, () -> MachineContent.SPEAKER_BLOCK);
    private static final RegistryObject<Item> SPEAKER_ITEM_RO =
        ITEMS.register(MachineContent.SPEAKER_PATH, () -> MachineContent.SPEAKER_ITEM);
    private static final RegistryObject<BlockEntityType<?>> SPEAKER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SPEAKER_PATH, () -> {
            BlockEntityType<SpeakerBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { SpeakerBlockEntity be = new SpeakerBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.SPEAKER_BLOCK));
            MachineContent.SPEAKER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<Block> SCAFFOLDER_BLOCK_RO =
        BLOCKS.register(MachineContent.SCAFFOLDER_PATH, () -> MachineContent.SCAFFOLDER_BLOCK);
    private static final RegistryObject<Item> SCAFFOLDER_ITEM_RO =
        ITEMS.register(MachineContent.SCAFFOLDER_PATH, () -> MachineContent.SCAFFOLDER_ITEM);
    private static final RegistryObject<BlockEntityType<?>> SCAFFOLDER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SCAFFOLDER_PATH, () -> {
            BlockEntityType<ForgeScaffolderBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeScaffolderBlockEntity be = new ForgeScaffolderBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.SCAFFOLDER_BLOCK));
            MachineContent.SCAFFOLDER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> SCAFFOLDER_MENU =
        MENUS.register(MachineContent.SCAFFOLDER_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.SCAFFOLDER_MENU_TYPE, windowId, inventory));
            MachineContent.SCAFFOLDER_MENU_TYPE = type;
            return type;
        });

    // beta.111 (batch 5): CO2 Scrubber (GUI: water/gas/energy/progress).
    private static final RegistryObject<Block> SCRUBBER_BLOCK_RO =
        BLOCKS.register(MachineContent.SCRUBBER_PATH, () -> MachineContent.SCRUBBER_BLOCK);
    private static final RegistryObject<Item> SCRUBBER_ITEM_RO =
        ITEMS.register(MachineContent.SCRUBBER_PATH, () -> MachineContent.SCRUBBER_ITEM);
    private static final RegistryObject<BlockEntityType<?>> SCRUBBER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.SCRUBBER_PATH, () -> {
            BlockEntityType<ForgeScrubberBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeScrubberBlockEntity be = new ForgeScrubberBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.SCRUBBER_BLOCK));
            MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> SCRUBBER_MENU =
        MENUS.register(MachineContent.SCRUBBER_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.SCRUBBER_MENU_TYPE, windowId, inventory));
            MachineContent.SCRUBBER_MENU_TYPE = type;
            return type;
        });

    // beta.112 (batch 5): Harvester (GUI: seed store + 3 outputs + energy).
    private static final RegistryObject<Block> HARVESTER_BLOCK_RO =
        BLOCKS.register(MachineContent.HARVESTER_PATH, () -> MachineContent.HARVESTER_BLOCK);
    private static final RegistryObject<Item> HARVESTER_ITEM_RO =
        ITEMS.register(MachineContent.HARVESTER_PATH, () -> MachineContent.HARVESTER_ITEM);
    private static final RegistryObject<BlockEntityType<?>> HARVESTER_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.HARVESTER_PATH, () -> {
            BlockEntityType<ForgeHarvesterBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeHarvesterBlockEntity be = new ForgeHarvesterBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.HARVESTER_BLOCK));
            MachineContent.HARVESTER_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> HARVESTER_MENU =
        MENUS.register(MachineContent.HARVESTER_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.HARVESTER_MENU_TYPE, windowId, inventory));
            MachineContent.HARVESTER_MENU_TYPE = type;
            return type;
        });

    // beta.113 (batch 5): Aquaponic multiblock — controller (GUI: water/
    // nutrient/energy + fish-out toggle) + passive port (no menu, 1:1 with
    // the stable port).
    private static final RegistryObject<Block> AQUAPONIC_BLOCK_RO =
        BLOCKS.register(MachineContent.AQUAPONIC_PATH, () -> MachineContent.AQUAPONIC_MACHINE_BLOCK);
    private static final RegistryObject<Item> AQUAPONIC_ITEM_RO =
        ITEMS.register(MachineContent.AQUAPONIC_PATH, () -> MachineContent.AQUAPONIC_ITEM);
    private static final RegistryObject<BlockEntityType<?>> AQUAPONIC_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.AQUAPONIC_PATH, () -> {
            BlockEntityType<ForgeAquaponicBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeAquaponicBlockEntity be = new ForgeAquaponicBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.AQUAPONIC_MACHINE_BLOCK));
            MachineContent.AQUAPONIC_BLOCK_ENTITY_TYPE = type;
            return type;
        });
    private static final RegistryObject<MenuType<MachineMenu>> AQUAPONIC_MENU =
        MENUS.register(MachineContent.AQUAPONIC_PATH, () -> {
            MenuType<MachineMenu> type =
                IForgeMenuType.create((windowId, inventory, buf) ->
                    new MachineMenu(
                        MachineContent.AQUAPONIC_MENU_TYPE, windowId, inventory));
            MachineContent.AQUAPONIC_MENU_TYPE = type;
            return type;
        });
    private static final RegistryObject<Block> AQUAPONIC_PORT_BLOCK_RO =
        BLOCKS.register(MachineContent.AQUAPONIC_PORT_PATH, () -> MachineContent.AQUAPONIC_PORT_BLOCK);
    private static final RegistryObject<Item> AQUAPONIC_PORT_ITEM_RO =
        ITEMS.register(MachineContent.AQUAPONIC_PORT_PATH, () -> MachineContent.AQUAPONIC_PORT_ITEM);
    private static final RegistryObject<BlockEntityType<?>> AQUAPONIC_PORT_BLOCK_ENTITY =
        BLOCK_ENTITIES.register(MachineContent.AQUAPONIC_PORT_PATH, () -> {
            BlockEntityType<ForgeAquaponicPortBlockEntity> type =
                new BlockEntityType<>((pos, state) -> { ForgeAquaponicPortBlockEntity be = new ForgeAquaponicPortBlockEntity(pos, state); be.postConstruct(); return be; },
                    Set.of(MachineContent.AQUAPONIC_PORT_BLOCK));
            MachineContent.AQUAPONIC_PORT_BLOCK_ENTITY_TYPE = type;
            return type;
        });

    private static final RegistryObject<Block> SOLAR_BLOCK_RO =
        BLOCKS.register(MachineContent.SOLAR_PATH, () -> MachineContent.SOLAR_BLOCK);
    private static final RegistryObject<Item> SOLAR_ITEM_RO =
        ITEMS.register(MachineContent.SOLAR_PATH, () -> MachineContent.SOLAR_ITEM);
    private static final RegistryObject<Block> SOLAR_GLASS_BLOCK_RO =
        BLOCKS.register(MachineContent.SOLAR_GLASS_MACHINE_PATH, () -> MachineContent.SOLAR_GLASS_MACHINE_BLOCK);
    private static final RegistryObject<Item> SOLAR_GLASS_ITEM_RO =
        ITEMS.register(MachineContent.SOLAR_GLASS_MACHINE_PATH, () -> MachineContent.SOLAR_GLASS_MACHINE_ITEM);
    private static final RegistryObject<Block> WIND_BLOCK_RO =
        BLOCKS.register(MachineContent.WIND_PATH, () -> MachineContent.WIND_BLOCK);
    private static final RegistryObject<Item> WIND_ITEM_RO =
        ITEMS.register(MachineContent.WIND_PATH, () -> MachineContent.WIND_ITEM);
    private static final RegistryObject<Block> TIDAL_BLOCK_RO =
        BLOCKS.register(MachineContent.TIDAL_GENERATOR_PATH, () -> MachineContent.TIDAL_GENERATOR_BLOCK);
    private static final RegistryObject<Item> TIDAL_ITEM_RO =
        ITEMS.register(MachineContent.TIDAL_GENERATOR_PATH, () -> MachineContent.TIDAL_GENERATOR_ITEM);
    private static final RegistryObject<Block> PIEZOELECTRIC_BLOCK_RO =
        BLOCKS.register(MachineContent.PIEZOELECTRIC_PATH, () -> MachineContent.PIEZOELECTRIC_BLOCK);
    private static final RegistryObject<Item> PIEZOELECTRIC_ITEM_RO =
        ITEMS.register(MachineContent.PIEZOELECTRIC_PATH, () -> MachineContent.PIEZOELECTRIC_ITEM);
    private static final RegistryObject<Block> BATTERY_BLOCK_RO =
        BLOCKS.register(MachineContent.BATTERY_PATH, () -> MachineContent.BATTERY_BLOCK);
    private static final RegistryObject<Item> BATTERY_ITEM_RO =
        ITEMS.register(MachineContent.BATTERY_PATH, () -> MachineContent.BATTERY_ITEM);

    // beta.108 review: registry-compat fluid blocks (the stable port had
    // `nutrientblock`/`carbondioxideblock` — worlds saved with those ids keep
    // resolving). The Forge fluids are ForgeFlowingFluid, so these are the
    // real vanilla LiquidBlocks (1:1 with the stable ModFluids.makeFluidBlock).
    private static final RegistryObject<Block> NUTRIENT_BLOCK_RO =
        BLOCKS.register("nutrientblock", () -> new LiquidBlock(
            () -> ForgeFluids.NUTRIENT_SOURCE.get(),
            BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK,
                    Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "nutrientblock")))
                .noCollision().strength(100.0F).noLootTable()
                .pushReaction(PushReaction.POPPED)));
    private static final RegistryObject<Block> CARBON_DIOXIDE_BLOCK_RO =
        BLOCKS.register("carbondioxideblock", () -> new LiquidBlock(
            () -> ForgeFluids.CARBON_DIOXIDE_SOURCE.get(),
            BlockBehaviour.Properties.of()
                .setId(ResourceKey.create(Registries.BLOCK,
                    Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "carbondioxideblock")))
                .noCollision().strength(100.0F).noLootTable()
                .pushReaction(PushReaction.POPPED)));


    // biomass/biochar/fertilizer items now live in ContentItems.itemPaths()
    // (batch 1 base content loop above) - no separate registrations here.

    // Batch 1 base content: ordered registration loops over the common
    // entries (instances already exist; only the registry wiring is per loader).
    static {
        for (String path : ContentBlocks.blockPaths()) {
            BLOCKS.register(path, () -> ContentBlocks.instanceByPath(path));
        }
        for (String path : ContentItems.itemPaths()) {
            ITEMS.register(path, () -> ContentItems.instanceByPath(path));
        }
    }

    private static final RegistryObject<MapCodec<? extends Feature>> POLLUTED_VEIN_FEATURE =
        WORLDGEN_FEATURES.register(PollutedWorldgen.FEATURE_PATH, () -> PollutedWorldgen.POLLUTED_VEIN);

    private static final RegistryObject<CreativeModeTab> ADAPTER_TAB =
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

    public static void init(FMLJavaModLoadingContext context) {
        AdapterProbeHooks.BLOCK_ENTITY_FACTORY = ForgeAdapterProbeBlockEntity::new;
        MachineHooks.BIOMASS_BLOCK_ENTITY_FACTORY = ForgeBiomassGeneratorBlockEntity::new;
        MachineHooks.INJECTOR_BLOCK_ENTITY_FACTORY = ForgeInjectorBlockEntity::new;
        MachineHooks.SOLAR_BLOCK_ENTITY_FACTORY = ForgeSolarBlockEntity::new;
        MachineHooks.SOLAR_GLASS_BLOCK_ENTITY_FACTORY = ForgeSolarGlassBlockEntity::new;
        MachineHooks.WIND_BLOCK_ENTITY_FACTORY = ForgeWindBlockEntity::new;
        MachineHooks.TIDAL_BLOCK_ENTITY_FACTORY = ForgeTidalGeneratorBlockEntity::new;
        MachineHooks.PIEZOELECTRIC_BLOCK_ENTITY_FACTORY = ForgePiezoelectricBlockEntity::new;
        MachineHooks.BATTERY_BLOCK_ENTITY_FACTORY = ForgeBatteryBlockEntity::new;
        MachineHooks.SHREDDER_BLOCK_ENTITY_FACTORY = ForgeShredderBlockEntity::new;
        MachineHooks.PROCESSOR_BLOCK_ENTITY_FACTORY = ForgeProcessorBlockEntity::new;
        MachineHooks.COOKER_BLOCK_ENTITY_FACTORY = ForgeCookerBlockEntity::new;
        MachineHooks.COLLECTOR_BLOCK_ENTITY_FACTORY = ForgeCollectorBlockEntity::new;
        MachineHooks.OPTIMISER_BLOCK_ENTITY_FACTORY = ForgeOptimiserBlockEntity::new;
        MachineHooks.FABRICATOR_BLOCK_ENTITY_FACTORY = ForgeFabricatorBlockEntity::new;
        MachineHooks.BIOREACTOR_BLOCK_ENTITY_FACTORY = ForgeBioreactorBlockEntity::new;
        MachineHooks.ALGAE_BIOREACTOR_BLOCK_ENTITY_FACTORY = ForgeAlgaeBioreactorBlockEntity::new;
        MachineHooks.DIFFUSER_BLOCK_ENTITY_FACTORY = ForgeDiffuserBlockEntity::new;
        MachineHooks.LIGHT_BLOCK_ENTITY_FACTORY = ForgeLightBlockEntity::new;
        MachineHooks.FILLER_BLOCK_ENTITY_FACTORY = ForgeFillerBlockEntity::new;
        MachineHooks.HYDROPONIC_BLOCK_ENTITY_FACTORY = ForgeHydroponicBlockEntity::new;
        MachineHooks.SCAFFOLDER_BLOCK_ENTITY_FACTORY = ForgeScaffolderBlockEntity::new;
        MachineHooks.SCRUBBER_BLOCK_ENTITY_FACTORY = ForgeScrubberBlockEntity::new;
        MachineHooks.HARVESTER_BLOCK_ENTITY_FACTORY = ForgeHarvesterBlockEntity::new;
        MachineHooks.AQUAPONIC_BLOCK_ENTITY_FACTORY = ForgeAquaponicBlockEntity::new;
        MachineHooks.AQUAPONIC_PORT_BLOCK_ENTITY_FACTORY = ForgeAquaponicPortBlockEntity::new;
        // Plant adapter: the mixin survival hook asks for the grow bed block.
        PlantAdapterHooks.installBed(
            () -> MachineContent.HYDROPONIC_BLOCK);
        // Furnace fuel (stable getBurnTime values): the shared common items
        // become Forge subclasses with the burn-time override.
        MachineHooks.BIOMASS_ITEM_FACTORY = ForgeFuelItems::biomass;
        MachineHooks.SHREDDED_PLANT_ITEM_FACTORY = ForgeFuelItems::shreddedPlant;
        var modEventBus = context.getModBusGroup();
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);
        TABS.register(modEventBus);
        WORLDGEN_FEATURES.register(modEventBus);
        ForgeFluids.FLUID_TYPES.register(modEventBus);
        ForgeFluids.FLUIDS.register(modEventBus);
        context.registerConfig(ModConfig.Type.COMMON, ForgeConfigAdapter.SPEC, "emergingtechnology-adapter.toml");

        // Machine config comes through the same adapter schema; machines read
        // values through the common access set up here.
        MachineConfig.setAccess(() -> ForgeConfigAdapter.currentValues());

        // Energy push through the network: foreign tiles behind the common
        // walk are filled via the Forge energy capability.
        EnergyNetwork.setPlatform((level, pos, side, amount) -> {
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity == null) {
                return 0;
            }
            return blockEntity.getCapability(ForgeCapabilities.ENERGY, side)
                .map(storage -> storage.receiveEnergy(amount, false))
                .orElse(0);
        });

        // Nutrient push into foreign fluid consumers (injector, aquaponic
        // controller/port): the neighbor's fluid capability, filled with the
        // registered nutrient fluid.
        ForeignFluidPusher.bind((level, pos, side, amountMb) -> {
            var blockEntity = level.getBlockEntity(pos);
            if (blockEntity == null) {
                return 0;
            }
            return blockEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, side)
                .map(handler -> handler.fill(
                    new FluidStack(ForgeFluids.NUTRIENT_SOURCE.get(), amountMb), IFluidHandler.FluidAction.EXECUTE))
                .orElse(0);
        });

        // Water push into foreign fluid consumers (Filler): the neighbor's
        // fluid capability, filled with vanilla water.
        FillerBlockEntity.setForeignWaterPusher(
            (level, pos, side, amountMb) -> {
                var blockEntity = level.getBlockEntity(pos);
                if (blockEntity == null) {
                    return 0;
                }
                return blockEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, side)
                    .map(handler -> handler.fill(
                        new FluidStack(Fluids.WATER, amountMb),
                        IFluidHandler.FluidAction.EXECUTE))
                    .orElse(0);
            });
    }

    public static MenuType<?> adapterProbeMenuType() {
        return ADAPTER_PROBE_MENU.get();
    }

    public static MenuType<MachineMenu> biomassMenuType() {
        return BIOMASS_MENU.get();
    }

    public static MenuType<MachineMenu> injectorMenuType() {
        return INJECTOR_MENU.get();
    }

    public static MenuType<MachineMenu> batteryMenuType() {
        return BATTERY_MENU.get();
    }

    public static MenuType<MachineMenu> shredderMenuType() {
        return SHREDDER_MENU.get();
    }

    public static MenuType<MachineMenu> processorMenuType() {
        return PROCESSOR_MENU.get();
    }

    public static MenuType<MachineMenu> cookerMenuType() {
        return COOKER_MENU.get();
    }

    public static MenuType<MachineMenu> collectorMenuType() {
        return COLLECTOR_MENU.get();
    }

    public static MenuType<MachineMenu> optimiserMenuType() {
        return OPTIMISER_MENU.get();
    }

    public static MenuType<MachineMenu> fabricatorMenuType() {
        return FABRICATOR_MENU.get();
    }

    public static MenuType<MachineMenu> bioreactorMenuType() {
        return BIOREACTOR_MENU.get();
    }

    public static MenuType<MachineMenu> algaebioreactorMenuType() {
        return ALGAEBIOREACTOR_MENU.get();
    }

    public static MenuType<MachineMenu> diffuserMenuType() {
        return DIFFUSER_MENU.get();
    }

    public static MenuType<MachineMenu> lightMenuType() {
        return LIGHT_MENU.get();
    }

    public static MenuType<MachineMenu> hydroponicMenuType() {
        return HYDROPONIC_MENU.get();
    }

    public static MenuType<MachineMenu> scaffolderMenuType() {
        return SCAFFOLDER_MENU.get();
    }

    public static MenuType<MachineMenu> scrubberMenuType() {
        return SCRUBBER_MENU.get();
    }

    public static MenuType<MachineMenu> harvesterMenuType() {
        return HARVESTER_MENU.get();
    }

    public static MenuType<MachineMenu> aquaponicMenuType() {
        return AQUAPONIC_MENU.get();
    }

    private ForgePlatform() {
    }
}
