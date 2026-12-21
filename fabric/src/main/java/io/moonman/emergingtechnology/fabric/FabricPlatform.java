package io.moonman.emergingtechnology.fabric;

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

import java.util.Set;

import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.loot.providers.number.floats.ResolvableFloat;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;

import org.jspecify.annotations.Nullable;

import team.reborn.energy.api.EnergyStorage;

// Fabric platform registration. Fabric uses direct vanilla registry calls
// during onInitialize (the registries are open at that point), no deferred
// registers. The block entity type instance is created here and published
// back to the common content holder like on the other loaders.
public final class FabricPlatform {
    public static final Block ADAPTER_PROBE_BLOCK = AdapterProbeContent.ADAPTER_PROBE_BLOCK;
    public static final Item ADAPTER_PROBE_ITEM = AdapterProbeContent.ADAPTER_PROBE_ITEM;
    // The nutrient fluid objects behind the common tank identifier. The
    // slice never places them in the world; plain source fluids cover the
    // storage/Transfer API contracts.
    public static final Fluid NUTRIENT_SOURCE = new StillFluid();
    public static final Fluid NUTRIENT_FLOWING = new StillFluid();
    // Batch 4b: CO2 gas (the algae bioreactor / diffuser tank identifier).
    public static final Fluid CARBON_DIOXIDE_SOURCE = new StillFluid();
    public static final Fluid CARBON_DIOXIDE_FLOWING = new StillFluid();
    public static @Nullable BlockEntityType<AdapterProbeBlockEntity> ADAPTER_PROBE_BLOCK_ENTITY_TYPE;
    private static MenuType<?> adapterProbeMenuTypeInstance;
    private static MenuType<MachineMenu> biomassMenuTypeInstance;
    private static MenuType<MachineMenu> injectorMenuTypeInstance;

    public static void init() {
        Identifier blockId = id(AdapterProbeContent.ADAPTER_PROBE_PATH);
        Registry.register(BuiltInRegistries.BLOCK, blockId, ADAPTER_PROBE_BLOCK);
        Registry.register(BuiltInRegistries.ITEM, blockId, ADAPTER_PROBE_ITEM);

        Registry.register(BuiltInRegistries.FLUID, id("nutrient"), NUTRIENT_SOURCE);
        Registry.register(BuiltInRegistries.FLUID, id("nutrient_flowing"), NUTRIENT_FLOWING);
        Registry.register(BuiltInRegistries.FLUID, id("carbondioxide"), CARBON_DIOXIDE_SOURCE);
        Registry.register(BuiltInRegistries.FLUID, id("carbondioxide_flowing"), CARBON_DIOXIDE_FLOWING);

        // beta.108 review: registry-compat fluid blocks (the stable port had
        // `nutrientblock`/`carbondioxideblock` — saved worlds keep resolving
        // against the same registry keys).
        Registry.register(BuiltInRegistries.BLOCK, id("nutrientblock"),
            new FluidSourceBlock(NUTRIENT_SOURCE,
                BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, id("nutrientblock")))
                    .noCollision().strength(100.0F).noLootTable()
                    .pushReaction(PushReaction.POPPED)));
        Registry.register(BuiltInRegistries.BLOCK, id("carbondioxideblock"),
            new FluidSourceBlock(CARBON_DIOXIDE_SOURCE,
                BlockBehaviour.Properties.of()
                    .setId(ResourceKey.create(Registries.BLOCK, id("carbondioxideblock")))
                    .noCollision().strength(100.0F).noLootTable()
                    .pushReaction(PushReaction.POPPED)));

        // Batch 1 base content: ordered registration loop over the common
        // entries (blocks first, then their items). Instances are created on
        // first access (ContentBlocks.create/ContentItems.create), which is
        // safe here: Fabric registers during onInitialize with open registries.
        for (String blockPath :
            ContentBlocks.blockPaths()) {
            Registry.register(BuiltInRegistries.BLOCK, id(blockPath),
                ContentBlocks.instanceByPath(blockPath));
        }
        for (String itemPath :
            ContentItems.itemPaths()) {
            Registry.register(BuiltInRegistries.ITEM, id(itemPath),
                ContentItems.instanceByPath(itemPath));
        }

        MachineHooks.BIOMASS_BLOCK_ENTITY_FACTORY = BiomassGeneratorBlockEntity::new;
        MachineHooks.INJECTOR_BLOCK_ENTITY_FACTORY = InjectorBlockEntity::new;
        // Plant adapter: the mixin survival hook asks for the grow bed block.
        PlantAdapterHooks.installBed(
            () -> MachineContent.HYDROPONIC_BLOCK);

        BlockEntityType<AdapterProbeBlockEntity> blockEntityType =
            new BlockEntityType<>((pos, state) -> { AdapterProbeBlockEntity be = new AdapterProbeBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(ADAPTER_PROBE_BLOCK));
        ADAPTER_PROBE_BLOCK_ENTITY_TYPE = blockEntityType;
        AdapterProbeContent.ADAPTER_PROBE_BLOCK_ENTITY_TYPE = blockEntityType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, blockId, blockEntityType);

        MenuType<AdapterProbeMenu> menuType = new MenuType<>(
            (windowId, inventory) -> new AdapterProbeMenu(adapterProbeMenuTypeInstance, windowId, inventory,
                new MachineItemStackHandler(2),
                new MachineEnergyStorage(1_000_000, 100_000, 100_000)),
            FeatureFlags.VANILLA_SET);
        adapterProbeMenuTypeInstance = menuType;
        Registry.register(BuiltInRegistries.MENU, blockId, menuType);

        CreativeModeTab tab = FabricCreativeModeTab.builder()
            .title(Component.translatable("itemGroup.emergingtechnology.adapter"))
            .icon(() -> new ItemStack(ADAPTER_PROBE_ITEM))
            .displayItems((parameters, output) -> {
                output.accept(ADAPTER_PROBE_ITEM);
                for (Item item : ContentItems.creativeOrder()) {
                    output.accept(item);
                }
            })
            .build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("adapter"), tab);

        registerGenerators();

        EnergyStorage.SIDED.registerForBlockEntity(
            (blockEntity, side) -> FabricAdapters.energyStorage(blockEntity.getEnergy(), blockEntity.getEnergy()), blockEntityType);
        FluidStorage.SIDED.registerForBlockEntity(
            (blockEntity, side) -> FabricAdapters.fluidHandler(blockEntity.getTank()), blockEntityType);
        ItemStorage.SIDED.registerForBlockEntity(
            (blockEntity, side) -> ContainerStorage.of(blockEntity.getItems(), side), blockEntityType);

        registerMachines();

        // Menu opening from a block: the vanilla MenuType supplier carries no
        // buffer, so the server side must build the menu directly from the
        // captured block entity when the block is used, and the client uses
        // the ContainerData-synced dummy. Wiring that block interaction is
        // deferred to the first GUI machine slice; the gametests construct
        // both menu sides explicitly.

        // The config is loaded by the entry point BEFORE this registration
        // call, so reading it never races the content registration.

        // Machine config comes through the same adapter schema; machines read
        // values through the common access set up here.
        MachineConfig.setAccess(() -> FabricConfigAdapter.currentValues());

        // Energy push through the network: foreign tiles behind the common
        // walk are filled via the TR block energy lookup.
        EnergyNetwork.setPlatform((level, pos, side, amount) -> {
            EnergyStorage receiver = EnergyStorage.SIDED.find(level, pos, side);
            return receiver == null ? 0 : (int) receiver.insert(amount, null);
        });

        // Nutrient push into foreign fluid consumers (injector, aquaponic
        // controller/port): the neighbor's Transfer API storage, filled with
        // the registered nutrient fluid. Sub-mB partial acceptances are
        // aborted inside pushDroplets — committing one would create nutrient
        // without draining the source machine.
        ForeignFluidPusher.bind((level, pos, side, amountMb) ->
            FabricAdapters.pushDroplets(FluidStorage.SIDED.find(level, pos, side), NUTRIENT_SOURCE,
                (long) amountMb * FabricAdapters.DROPLETS_PER_MB));

        // Water push into foreign fluid consumers (Filler, beta.108): filled
        // with vanilla water through the TR block lookup.
        FillerBlockEntity.setForeignWaterPusher(
            (level, pos, side, amountMb) -> FabricAdapters.pushDroplets(FluidStorage.SIDED.find(level, pos, side),
                Fluids.WATER,
                (long) amountMb * FabricAdapters.DROPLETS_PER_MB));
    }

    // Machine content: direct vanilla registry calls;
    // the block entities use the common classes, capabilities are registered
    // as SIDED lookups on those types below.
    // Machine content holders stay BlockEntityType<?> in common, so the SIDED
    // registrations narrow them to the exact type just published — the casts
    // are safe by construction.
    @SuppressWarnings("unchecked")
    private static void registerMachines() {
        Identifier biomassBlockId = id(MachineContent.BIOMASS_GENERATOR_PATH);
        Registry.register(BuiltInRegistries.BLOCK, biomassBlockId, MachineContent.BIOMASS_GENERATOR_BLOCK);
        Registry.register(BuiltInRegistries.ITEM, biomassBlockId, MachineContent.BIOMASS_GENERATOR_ITEM);
        BlockEntityType<BiomassGeneratorBlockEntity> biomassType =
            new BlockEntityType<>((pos, state) -> { BiomassGeneratorBlockEntity be = new BiomassGeneratorBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(MachineContent.BIOMASS_GENERATOR_BLOCK));
        MachineContent.BIOMASS_BLOCK_ENTITY_TYPE = biomassType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.BIOMASS_TILE_PATH), biomassType);
        MenuType<MachineMenu> biomassMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                biomassMenuTypeInstance, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        biomassMenuTypeInstance = biomassMenu;
        Registry.register(BuiltInRegistries.MENU, id(MachineContent.BIOMASS_TILE_PATH), biomassMenu);

        Identifier injectorBlockId = id(MachineContent.INJECTOR_PATH);
        Registry.register(BuiltInRegistries.BLOCK, injectorBlockId, MachineContent.INJECTOR_BLOCK);
        Registry.register(BuiltInRegistries.ITEM, injectorBlockId, MachineContent.INJECTOR_ITEM);
        BlockEntityType<InjectorBlockEntity> injectorType =
            new BlockEntityType<>((pos, state) -> { InjectorBlockEntity be = new InjectorBlockEntity(pos, state); be.postConstruct(); return be; }, Set.of(MachineContent.INJECTOR_BLOCK));
        MachineContent.INJECTOR_BLOCK_ENTITY_TYPE = injectorType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, injectorBlockId, injectorType);
        MenuType<MachineMenu> injectorMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                injectorMenuTypeInstance, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        injectorMenuTypeInstance = injectorMenu;
        Registry.register(BuiltInRegistries.MENU, injectorBlockId, injectorMenu);

        // biomass/biochar/fertilizer items now live in ContentItems.itemPaths()
        // (batch 1 base content loop in init()) - no separate registrations here.

        // Batch 3 processor machines: blocks/items/BEs/menus + SIDED lookups,
        // one BLOCK+ITEM pair each.
        EnergyStorage.SIDED.registerForBlockEntity(
            (blockEntity, side) -> FabricAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView()), biomassType);
        ItemStorage.SIDED.registerForBlockEntity(
            (blockEntity, side) -> FabricAdapters.automationStorage(blockEntity.inventory()), biomassType);

        EnergyStorage.SIDED.registerForBlockEntity(
            (blockEntity, side) -> FabricAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView()), injectorType);
        ItemStorage.SIDED.registerForBlockEntity(
            (blockEntity, side) -> FabricAdapters.automationStorage(blockEntity.inventory()), injectorType);
        FluidStorage.SIDED.registerForBlockEntity(
            (blockEntity, side) -> FabricAdapters.tankStorage(
                blockEntity.fluidTanks(), blockEntity.externalFillTankIndex(), blockEntity.externalDrainTankIndex()),
            injectorType);

        // Shredder
        BlockEntityType<ShredderBlockEntity> shredderType =
            new BlockEntityType<>((pos, state) -> { ShredderBlockEntity be = new ShredderBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.SHREDDER_BLOCK));
        MachineContent.SHREDDER_BLOCK_ENTITY_TYPE = shredderType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.SHREDDER_PATH), shredderType);
        MenuType<MachineMenu> shredderMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.SHREDDER_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.SHREDDER_MENU_TYPE = shredderMenu;
        shredderMenuTypeInstance = shredderMenu;
        registerProcessorMachine(MachineContent.SHREDDER_PATH, MachineContent.SHREDDER_BLOCK, MachineContent.SHREDDER_ITEM, shredderType, shredderMenu, true, false);

        // Processor
        BlockEntityType<ProcessorBlockEntity> processorType =
            new BlockEntityType<>((pos, state) -> { ProcessorBlockEntity be = new ProcessorBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.PROCESSOR_BLOCK));
        MachineContent.PROCESSOR_BLOCK_ENTITY_TYPE = processorType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.PROCESSOR_PATH), processorType);
        MenuType<MachineMenu> processorMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.PROCESSOR_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.PROCESSOR_MENU_TYPE = processorMenu;
        processorMenuTypeInstance = processorMenu;
        registerProcessorMachine(MachineContent.PROCESSOR_PATH, MachineContent.PROCESSOR_BLOCK, MachineContent.PROCESSOR_ITEM, processorType, processorMenu, true, true);

        // Cooker (no energy, no fluid)
        BlockEntityType<CookerBlockEntity> cookerType =
            new BlockEntityType<>((pos, state) -> { CookerBlockEntity be = new CookerBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.COOKER_BLOCK));
        MachineContent.COOKER_BLOCK_ENTITY_TYPE = cookerType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.COOKER_PATH), cookerType);
        MenuType<MachineMenu> cookerMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.COOKER_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.COOKER_MENU_TYPE = cookerMenu;
        cookerMenuTypeInstance = cookerMenu;
        registerProcessorMachine(MachineContent.COOKER_PATH, MachineContent.COOKER_BLOCK, MachineContent.COOKER_ITEM, cookerType, cookerMenu, false, false);
        // Collector (items only)
        BlockEntityType<CollectorBlockEntity> collectorType =
            new BlockEntityType<>((pos, state) -> { CollectorBlockEntity be = new CollectorBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.COLLECTOR_BLOCK));
        MachineContent.COLLECTOR_BLOCK_ENTITY_TYPE = collectorType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.COLLECTOR_PATH), collectorType);
        MenuType<MachineMenu> collectorMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.COLLECTOR_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.COLLECTOR_MENU_TYPE = collectorMenu;
        collectorMenuTypeInstance = collectorMenu;
        registerProcessorMachine(MachineContent.COLLECTOR_PATH, MachineContent.COLLECTOR_BLOCK, MachineContent.COLLECTOR_ITEM, collectorType, collectorMenu, false, false);

        // Optimiser (energy + water)
        BlockEntityType<OptimiserBlockEntity> optimiserType =
            new BlockEntityType<>((pos, state) -> { OptimiserBlockEntity be = new OptimiserBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.OPTIMISER_BLOCK));
        MachineContent.OPTIMISER_BLOCK_ENTITY_TYPE = optimiserType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.OPTIMISER_PATH), optimiserType);
        MenuType<MachineMenu> optimiserMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.OPTIMISER_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.OPTIMISER_MENU_TYPE = optimiserMenu;
        optimiserMenuTypeInstance = optimiserMenu;
        registerProcessorMachine(MachineContent.OPTIMISER_PATH, MachineContent.OPTIMISER_BLOCK, MachineContent.OPTIMISER_ITEM, optimiserType, optimiserMenu, true, true);

        // Fabricator (batch 4): energy only (the print cell is items+FE), the
        // program buttons go through the vanilla clickMenuButton packet.
        BlockEntityType<FabricatorBlockEntity> fabricatorType =
            new BlockEntityType<>((pos, state) -> { FabricatorBlockEntity be = new FabricatorBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.FABRICATOR_BLOCK));
        MachineContent.FABRICATOR_BLOCK_ENTITY_TYPE = fabricatorType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.FABRICATOR_PATH), fabricatorType);
        MenuType<MachineMenu> fabricatorMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.FABRICATOR_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.FABRICATOR_MENU_TYPE = fabricatorMenu;
        fabricatorMenuTypeInstance = fabricatorMenu;
        registerProcessorMachine(MachineContent.FABRICATOR_PATH, MachineContent.FABRICATOR_BLOCK, MachineContent.FABRICATOR_ITEM, fabricatorType, fabricatorMenu, true, false);

        // Bioreactor (batch 4): energy + the water tank (syringe→sample).
        BlockEntityType<BioreactorBlockEntity> bioreactorType =
            new BlockEntityType<>((pos, state) -> { BioreactorBlockEntity be = new BioreactorBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.BIOREACTOR_BLOCK));
        MachineContent.BIOREACTOR_BLOCK_ENTITY_TYPE = bioreactorType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.BIOREACTOR_PATH), bioreactorType);
        MenuType<MachineMenu> bioreactorMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.BIOREACTOR_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.BIOREACTOR_MENU_TYPE = bioreactorMenu;
        bioreactorMenuTypeInstance = bioreactorMenu;
        registerProcessorMachine(MachineContent.BIOREACTOR_PATH, MachineContent.BIOREACTOR_BLOCK, MachineContent.BIOREACTOR_ITEM, bioreactorType, bioreactorMenu, true, true);

        // Algae Bioreactor (batch 4b): energy + the SMART_FILL two-tank
        // policy (water/nutrient tank + CO2 gas tank).
        BlockEntityType<AlgaeBioreactorBlockEntity> algaebioreactorType =
            new BlockEntityType<>((pos, state) -> { AlgaeBioreactorBlockEntity be = new AlgaeBioreactorBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.ALGAEBIOREACTOR_BLOCK));
        MachineContent.ALGAEBIOREACTOR_BLOCK_ENTITY_TYPE = algaebioreactorType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.ALGAEBIOREACTOR_PATH), algaebioreactorType);
        MenuType<MachineMenu> algaebioreactorMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.ALGAEBIOREACTOR_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.ALGAEBIOREACTOR_MENU_TYPE = algaebioreactorMenu;
        algaebioreactorMenuTypeInstance = algaebioreactorMenu;
        registerProcessorMachine(MachineContent.ALGAEBIOREACTOR_PATH, MachineContent.ALGAEBIOREACTOR_BLOCK, MachineContent.ALGAEBIOREACTOR_ITEM, algaebioreactorType, algaebioreactorMenu, true, true);

        // CO2 Diffuser (batch 4b): energy + the CO2 gas tank; no progress bar.
        BlockEntityType<DiffuserBlockEntity> diffuserType =
            new BlockEntityType<>((pos, state) -> { DiffuserBlockEntity be = new DiffuserBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.DIFFUSER_BLOCK));
        MachineContent.DIFFUSER_BLOCK_ENTITY_TYPE = diffuserType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.DIFFUSER_PATH), diffuserType);
        MenuType<MachineMenu> diffuserMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.DIFFUSER_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.DIFFUSER_MENU_TYPE = diffuserMenu;
        diffuserMenuTypeInstance = diffuserMenu;
        registerProcessorMachine(MachineContent.DIFFUSER_PATH, MachineContent.DIFFUSER_BLOCK, MachineContent.DIFFUSER_ITEM, diffuserType, diffuserMenu, true, true);

        // beta.108 (batch 5 pull-forward): Water Filler (no menu — no GUI).
        // The water tank is drain-only externally (fill index -1), like the
        // stable FillerTile.canFillFluidType(false).
        registerMachineBlock(MachineContent.FILLER_PATH, MachineContent.FILLER_BLOCK, MachineContent.FILLER_ITEM);
        BlockEntityType<FillerBlockEntity> fillerType =
            new BlockEntityType<>(
                (pos, state) -> {
                    FillerBlockEntity be = new FillerBlockEntity(
                        MachineContent.FILLER_BLOCK_ENTITY_TYPE, pos, state);
                    be.postConstruct();
                    return be;
                },
                Set.of(MachineContent.FILLER_BLOCK));
        MachineContent.FILLER_BLOCK_ENTITY_TYPE = fillerType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.FILLER_PATH), fillerType);
        FluidStorage.SIDED.registerForBlockEntity(
            (blockEntity, side) -> FabricAdapters.tankStorage(
                blockEntity.fluidTanks(), blockEntity.externalFillTankIndex(), blockEntity.externalDrainTankIndex()),
            fillerType);

        // Hydroponic Grow Light (batch 4b): energy only; POWERED/BULBTYPE are
        // blockstate-driven, the SIDED lookups cover the energy/automation.
        BlockEntityType<LightBlockEntity> lightType =
            new BlockEntityType<>((pos, state) -> { LightBlockEntity be = new LightBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.LIGHT_BLOCK));
        MachineContent.LIGHT_BLOCK_ENTITY_TYPE = lightType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.LIGHT_PATH), lightType);
        MenuType<MachineMenu> lightMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.LIGHT_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.LIGHT_MENU_TYPE = lightMenu;
        lightMenuTypeInstance = lightMenu;
        registerProcessorMachine(MachineContent.LIGHT_PATH, MachineContent.LIGHT_BLOCK, MachineContent.LIGHT_ITEM, lightType, lightMenu, true, false);

        // beta.109 (batch 5): Hydroponic Grow Bed — GUI (water/energy/medium),
        // medium slot + consumer energy + the water/lava/nutrient tank.
        BlockEntityType<HydroponicBlockEntity> hydroponicType =
            new BlockEntityType<>((pos, state) -> { HydroponicBlockEntity be = new HydroponicBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.HYDROPONIC_BLOCK));
        MachineContent.HYDROPONIC_BLOCK_ENTITY_TYPE = hydroponicType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.HYDROPONIC_PATH), hydroponicType);
        MenuType<MachineMenu> hydroponicMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.HYDROPONIC_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.HYDROPONIC_MENU_TYPE = hydroponicMenu;
        hydroponicMenuTypeInstance = hydroponicMenu;
        registerProcessorMachine(MachineContent.HYDROPONIC_PATH, MachineContent.HYDROPONIC_BLOCK, MachineContent.HYDROPONIC_ITEM, hydroponicType, hydroponicMenu, true, true);

        // beta.110 (batch 5): Smart Speaker (no GUI — no menu, no caps) and
        // Tissue Scaffolder (GUI: scaffold/sample/output + energy/progress).
        registerMachineBlock(MachineContent.SPEAKER_PATH, MachineContent.SPEAKER_BLOCK, MachineContent.SPEAKER_ITEM);
        BlockEntityType<SpeakerBlockEntity> speakerType =
            new BlockEntityType<>((pos, state) -> { SpeakerBlockEntity be = new SpeakerBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.SPEAKER_BLOCK));
        MachineContent.SPEAKER_BLOCK_ENTITY_TYPE = speakerType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.SPEAKER_PATH), speakerType);
        BlockEntityType<ScaffolderBlockEntity> scaffolderType =
            new BlockEntityType<>((pos, state) -> { ScaffolderBlockEntity be = new ScaffolderBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.SCAFFOLDER_BLOCK));
        MachineContent.SCAFFOLDER_BLOCK_ENTITY_TYPE = scaffolderType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.SCAFFOLDER_PATH), scaffolderType);
        MenuType<MachineMenu> scaffolderMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.SCAFFOLDER_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.SCAFFOLDER_MENU_TYPE = scaffolderMenu;
        scaffolderMenuTypeInstance = scaffolderMenu;
        registerProcessorMachine(MachineContent.SCAFFOLDER_PATH, MachineContent.SCAFFOLDER_BLOCK, MachineContent.SCAFFOLDER_ITEM, scaffolderType, scaffolderMenu, true, false);

        // beta.111 (batch 5): CO2 Scrubber — GUI (water/gas/energy/progress),
        // biochar slot, water fill tank 0 / CO2 drain tank 1.
        BlockEntityType<ScrubberBlockEntity> scrubberType =
            new BlockEntityType<>((pos, state) -> { ScrubberBlockEntity be = new ScrubberBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.SCRUBBER_BLOCK));
        MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE = scrubberType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.SCRUBBER_PATH), scrubberType);
        MenuType<MachineMenu> scrubberMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.SCRUBBER_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.SCRUBBER_MENU_TYPE = scrubberMenu;
        scrubberMenuTypeInstance = scrubberMenu;
        registerProcessorMachine(MachineContent.SCRUBBER_PATH, MachineContent.SCRUBBER_BLOCK, MachineContent.SCRUBBER_ITEM, scrubberType, scrubberMenu, true, true);

        // beta.112 (batch 5): Harvester — GUI (seed store + 3 outputs + energy),
        // seed slot insert-only / outputs extract-only.
        BlockEntityType<HarvesterBlockEntity> harvesterType =
            new BlockEntityType<>((pos, state) -> { HarvesterBlockEntity be = new HarvesterBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.HARVESTER_BLOCK));
        MachineContent.HARVESTER_BLOCK_ENTITY_TYPE = harvesterType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.HARVESTER_PATH), harvesterType);
        MenuType<MachineMenu> harvesterMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.HARVESTER_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.HARVESTER_MENU_TYPE = harvesterMenu;
        harvesterMenuTypeInstance = harvesterMenu;
        registerProcessorMachine(MachineContent.HARVESTER_PATH, MachineContent.HARVESTER_BLOCK, MachineContent.HARVESTER_ITEM, harvesterType, harvesterMenu, true, false);

        // beta.113 (batch 5): Aquaponic multiblock — controller GUI (water/
        // nutrient/energy + fish-out toggle), water fill tank 0 / nutrient
        // drain tank 1. The port block registers block+item only (no menu,
        // no caps of its own in common — the port is a passive access point).
        BlockEntityType<AquaponicBlockEntity> aquaponicType =
            new BlockEntityType<>((pos, state) -> { AquaponicBlockEntity be = new AquaponicBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.AQUAPONIC_MACHINE_BLOCK));
        MachineContent.AQUAPONIC_BLOCK_ENTITY_TYPE = aquaponicType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.AQUAPONIC_PATH), aquaponicType);
        MenuType<MachineMenu> aquaponicMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                MachineContent.AQUAPONIC_MENU_TYPE, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        MachineContent.AQUAPONIC_MENU_TYPE = aquaponicMenu;
        aquaponicMenuTypeInstance = aquaponicMenu;
        registerProcessorMachine(MachineContent.AQUAPONIC_PATH, MachineContent.AQUAPONIC_MACHINE_BLOCK, MachineContent.AQUAPONIC_ITEM, aquaponicType, aquaponicMenu, true, true);

        BlockEntityType<AquaponicPortBlockEntity> aquaponicPortType =
            new BlockEntityType<>((pos, state) -> { AquaponicPortBlockEntity be = new AquaponicPortBlockEntity(pos, state); be.postConstruct(); return be; },
                Set.of(MachineContent.AQUAPONIC_PORT_BLOCK));
        MachineContent.AQUAPONIC_PORT_BLOCK_ENTITY_TYPE = aquaponicPortType;
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(MachineContent.AQUAPONIC_PORT_PATH), aquaponicPortType);
        registerMachineBlock(MachineContent.AQUAPONIC_PORT_PATH, MachineContent.AQUAPONIC_PORT_BLOCK, MachineContent.AQUAPONIC_PORT_ITEM);

        // beta.113 (batch 5): the port is a passive access point — its storage
        // lookups forward the CONTROLLER's item/energy/fluid views while the
        // multiblock is valid (1:1 with the Forge/NeoForge port caps; before
        // the first scan the controller is null and the lookups serve nothing).
        ItemStorage.SIDED.registerForBlockEntity(
            (AquaponicPortBlockEntity blockEntity,
                Direction side) -> {
                AquaponicBlockEntity controller =
                    blockEntity.controllerForCaps();
                return controller != null && controller.getIsMultiblock()
                    ? FabricAdapters.automationStorage(controller.inventory())
                    : null;
            },
            aquaponicPortType);
        EnergyStorage.SIDED.registerForBlockEntity(
            (AquaponicPortBlockEntity blockEntity,
                Direction side) -> {
                AquaponicBlockEntity controller =
                    blockEntity.controllerForCaps();
                return controller != null && controller.getIsMultiblock()
                    ? FabricAdapters.energyStorage(controller.energyStorage(), controller.energyCapabilityView())
                    : null;
            },
            aquaponicPortType);
        FluidStorage.SIDED.registerForBlockEntity(
            (AquaponicPortBlockEntity blockEntity,
                Direction side) -> {
                AquaponicBlockEntity controller =
                    blockEntity.controllerForCaps();
                return controller != null && controller.getIsMultiblock()
                    ? FabricAdapters.tankStorage(controller.fluidTanks(),
                        controller.externalFillTankIndex(), controller.externalDrainTankIndex())
                    : null;
            },
            aquaponicPortType);
    }

    // Batch 3 registration helper: block + block item + menu type + the SIDED
    // item/energy/fluid lookups. The BET itself is registered by the caller
    // (each machine creates its own BlockEntityType before calling) — the
    // duplicated register here would throw "Adding duplicate key".
    // Same BlockEntityType<?> narrowing as registerMachines — safe by construction.
    @SuppressWarnings("unchecked")
    private static void registerProcessorMachine(String path, Block block,
        Item item, BlockEntityType<?> bet,
        MenuType<?> menuType, boolean energy, boolean fluid) {
        registerMachineBlock(path, block, item);
        Registry.register(BuiltInRegistries.MENU, id(path), menuType);
        ItemStorage.SIDED.registerForBlockEntity(
            (MachineBlockEntity blockEntity, Direction side) ->
                FabricAdapters.automationStorage(blockEntity.inventory()),
            (BlockEntityType<MachineBlockEntity>) bet);
        if (energy) {
            EnergyStorage.SIDED.registerForBlockEntity(
                (MachineBlockEntity blockEntity, Direction side) ->
                    FabricAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView()),
                (BlockEntityType<MachineBlockEntity>) bet);
        }
        if (fluid) {
            FluidStorage.SIDED.registerForBlockEntity(
                (MachineBlockEntity blockEntity, Direction side) ->
                    FabricAdapters.tankStorage(
                        blockEntity.fluidTanks(), blockEntity.externalFillTankIndex(), blockEntity.externalDrainTankIndex()),
                (BlockEntityType<MachineBlockEntity>) bet);
        }
    }

    // Batch 2 generators + battery: direct vanilla registry calls (Fabric
    // registers with open registries), then the SIDED energy lookups. The
    // generators open no GUI; the battery menu serves BatteryScreen.
    private static MenuType<MachineMenu> batteryMenuTypeInstance;

    private static void registerGenerators() {
        // Machine blocks + block items (block first: the item phase then
        // publishes the rest of MachineContent when its suppliers run).
        registerMachineBlock(MachineContent.SOLAR_PATH, MachineContent.SOLAR_BLOCK, MachineContent.SOLAR_ITEM);
        registerMachineBlock(MachineContent.SOLAR_GLASS_MACHINE_PATH, MachineContent.SOLAR_GLASS_MACHINE_BLOCK,
            MachineContent.SOLAR_GLASS_MACHINE_ITEM);
        registerMachineBlock(MachineContent.WIND_PATH, MachineContent.WIND_BLOCK, MachineContent.WIND_ITEM);
        registerMachineBlock(MachineContent.TIDAL_GENERATOR_PATH, MachineContent.TIDAL_GENERATOR_BLOCK,
            MachineContent.TIDAL_GENERATOR_ITEM);
        registerMachineBlock(MachineContent.PIEZOELECTRIC_PATH, MachineContent.PIEZOELECTRIC_BLOCK,
            MachineContent.PIEZOELECTRIC_ITEM);
        registerMachineBlock(MachineContent.BATTERY_PATH, MachineContent.BATTERY_BLOCK, MachineContent.BATTERY_ITEM);

        MachineContent.SOLAR_BLOCK_ENTITY_TYPE = registerBe(MachineContent.SOLAR_PATH, MachineContent.SOLAR_BLOCK,
            (pos, state) -> {
                SolarBlockEntity be = new SolarBlockEntity(
                    MachineContent.SOLAR_BLOCK_ENTITY_TYPE, pos, state, MachineContent.SOLAR_ENERGY_CAPACITY);
                be.postConstruct();
                return be;
            });
        MachineContent.SOLAR_GLASS_BLOCK_ENTITY_TYPE = registerBe(MachineContent.SOLAR_GLASS_MACHINE_PATH,
            MachineContent.SOLAR_GLASS_MACHINE_BLOCK,
            (pos, state) -> {
                SolarGlassBlockEntity be = new SolarGlassBlockEntity(
                    MachineContent.SOLAR_GLASS_BLOCK_ENTITY_TYPE, pos, state, MachineContent.SOLARGLASS_ENERGY_CAPACITY);
                be.postConstruct();
                return be;
            });
        MachineContent.WIND_BLOCK_ENTITY_TYPE = registerBe(MachineContent.WIND_PATH, MachineContent.WIND_BLOCK,
            (pos, state) -> {
                WindBlockEntity be = new WindBlockEntity(
                    MachineContent.WIND_BLOCK_ENTITY_TYPE, pos, state, MachineContent.WIND_ENERGY_CAPACITY);
                be.postConstruct();
                return be;
            });
        MachineContent.TIDAL_BLOCK_ENTITY_TYPE = registerBe(MachineContent.TIDAL_GENERATOR_PATH,
            MachineContent.TIDAL_GENERATOR_BLOCK,
            (pos, state) -> {
                TidalGeneratorBlockEntity be = new TidalGeneratorBlockEntity(
                    MachineContent.TIDAL_BLOCK_ENTITY_TYPE, pos, state, MachineContent.TIDAL_ENERGY_CAPACITY);
                be.postConstruct();
                return be;
            });
        MachineContent.PIEZOELECTRIC_BLOCK_ENTITY_TYPE = registerBe(MachineContent.PIEZOELECTRIC_PATH,
            MachineContent.PIEZOELECTRIC_BLOCK,
            (pos, state) -> {
                PiezoelectricBlockEntity be = new PiezoelectricBlockEntity(
                    MachineContent.PIEZOELECTRIC_BLOCK_ENTITY_TYPE, pos, state, MachineContent.PIEZOELECTRIC_ENERGY_CAPACITY);
                be.postConstruct();
                return be;
            });
        MachineContent.BATTERY_BLOCK_ENTITY_TYPE = registerBe(MachineContent.BATTERY_PATH, MachineContent.BATTERY_BLOCK,
            (pos, state) -> {
                BatteryBlockEntity be = new BatteryBlockEntity(
                    MachineContent.BATTERY_BLOCK_ENTITY_TYPE, pos, state);
                be.postConstruct();
                return be;
            });

        MenuType<MachineMenu> batteryMenu = new MenuType<>(
            (windowId, inventory) -> new MachineMenu(
                batteryMenuTypeInstance, windowId, inventory),
            FeatureFlags.VANILLA_SET);
        batteryMenuTypeInstance = batteryMenu;
        MachineContent.BATTERY_MENU_TYPE = batteryMenu;
        Registry.register(BuiltInRegistries.MENU, id(MachineContent.BATTERY_PATH), batteryMenu);

        registerGeneratorEnergyLookups();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void registerGeneratorEnergyLookups() {
        // SIDED energy: generators expose the generator view; the battery's
        // view is side-aware (input sides accept, output sides provide). The
        // published BET fields are wildcards in MachineContent — the adapters
        // only need the machine base type, so the casts are safe.
        EnergyStorage.SIDED.registerForBlockEntity(
            (MachineBlockEntity blockEntity, Direction side) ->
                FabricAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView()),
            (BlockEntityType<MachineBlockEntity>) MachineContent.SOLAR_BLOCK_ENTITY_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
            (MachineBlockEntity blockEntity, Direction side) ->
                FabricAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView()),
            (BlockEntityType<MachineBlockEntity>) MachineContent.SOLAR_GLASS_BLOCK_ENTITY_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
            (MachineBlockEntity blockEntity, Direction side) ->
                FabricAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView()),
            (BlockEntityType<MachineBlockEntity>) MachineContent.WIND_BLOCK_ENTITY_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
            (MachineBlockEntity blockEntity, Direction side) ->
                FabricAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView()),
            (BlockEntityType<MachineBlockEntity>) MachineContent.TIDAL_BLOCK_ENTITY_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
            (MachineBlockEntity blockEntity, Direction side) ->
                FabricAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView()),
            (BlockEntityType<MachineBlockEntity>) MachineContent.PIEZOELECTRIC_BLOCK_ENTITY_TYPE);
        EnergyStorage.SIDED.registerForBlockEntity(
            (MachineBlockEntity blockEntity, Direction side) ->
                FabricAdapters.energyStorage(blockEntity.energyStorage(), blockEntity.energyCapabilityView(side)),
            (BlockEntityType<MachineBlockEntity>) MachineContent.BATTERY_BLOCK_ENTITY_TYPE);
    }

    private static void registerMachineBlock(String path, Block block, Item item) {
        Registry.register(BuiltInRegistries.BLOCK, id(path), block);
        Registry.register(BuiltInRegistries.ITEM, id(path), item);
    }

    private static BlockEntityType<?> registerBe(String path,
        Block block,
        BlockEntityType.BlockEntitySupplier<?> supplier) {
        BlockEntityType<?> type =
            new BlockEntityType<>(supplier, Set.of(block));
        Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id(path), type);
        return type;
    }

    public static MenuType<?> adapterProbeMenuType() {
        return adapterProbeMenuTypeInstance;
    }

    public static MenuType<MachineMenu> biomassMenuType() {
        return biomassMenuTypeInstance;
    }

    public static MenuType<MachineMenu> injectorMenuType() {
        return injectorMenuTypeInstance;
    }

    public static MenuType<MachineMenu> batteryMenuType() {
        return batteryMenuTypeInstance;
    }

    // Batch 3 menus: typed instances assigned during registration (the
    // MachineContent holders keep the untyped view for menuTypeFor).
    private static MenuType<MachineMenu> shredderMenuTypeInstance;
    private static MenuType<MachineMenu> processorMenuTypeInstance;
    private static MenuType<MachineMenu> cookerMenuTypeInstance;
    private static MenuType<MachineMenu> collectorMenuTypeInstance;
    private static MenuType<MachineMenu> optimiserMenuTypeInstance;
    // Batch 4 (reactors/polymer).
    private static MenuType<MachineMenu> fabricatorMenuTypeInstance;
    private static MenuType<MachineMenu> bioreactorMenuTypeInstance;
    // Batch 4b (hydroponics/carbon).
    private static MenuType<MachineMenu> algaebioreactorMenuTypeInstance;
    private static MenuType<MachineMenu> diffuserMenuTypeInstance;
    private static MenuType<MachineMenu> lightMenuTypeInstance;
    private static MenuType<MachineMenu> hydroponicMenuTypeInstance;
    private static MenuType<MachineMenu> scaffolderMenuTypeInstance;
    private static MenuType<MachineMenu> scrubberMenuTypeInstance;
    private static MenuType<MachineMenu> harvesterMenuTypeInstance;
    private static MenuType<MachineMenu> aquaponicMenuTypeInstance;

    // Batch 3 menus: the instances live in the MachineContent holders (they
    // are assigned during registration, before any menu can open).
    public static MenuType<MachineMenu> shredderMenuType() {
        return shredderMenuTypeInstance;
    }

    public static MenuType<MachineMenu> processorMenuType() {
        return processorMenuTypeInstance;
    }

    public static MenuType<MachineMenu> cookerMenuType() {
        return cookerMenuTypeInstance;
    }

    public static MenuType<MachineMenu> collectorMenuType() {
        return collectorMenuTypeInstance;
    }

    public static MenuType<MachineMenu> optimiserMenuType() {
        return optimiserMenuTypeInstance;
    }

    // Batch 4 (reactors/polymer): the instances live in the MachineContent
    // holders (they are assigned during registration, before any menu opens).
    public static MenuType<MachineMenu> fabricatorMenuType() {
        return fabricatorMenuTypeInstance;
    }

    public static MenuType<MachineMenu> bioreactorMenuType() {
        return bioreactorMenuTypeInstance;
    }

    // Batch 4b (hydroponics/carbon): the instances live in the MachineContent
    // holders (they are assigned during registration, before any menu opens).
    public static MenuType<MachineMenu> algaebioreactorMenuType() {
        return algaebioreactorMenuTypeInstance;
    }

    public static MenuType<MachineMenu> diffuserMenuType() {
        return diffuserMenuTypeInstance;
    }

    public static MenuType<MachineMenu> lightMenuType() {
        return lightMenuTypeInstance;
    }

    public static MenuType<MachineMenu> hydroponicMenuType() {
        return hydroponicMenuTypeInstance;
    }

    public static MenuType<MachineMenu> scaffolderMenuType() {
        return scaffolderMenuTypeInstance;
    }

    public static MenuType<MachineMenu> harvesterMenuType() {
        return harvesterMenuTypeInstance;
    }

    public static MenuType<MachineMenu> aquaponicMenuType() {
        return aquaponicMenuTypeInstance;
    }

    public static MenuType<MachineMenu> scrubberMenuType() {

        return scrubberMenuTypeInstance;
    }

    public static void registerFuelValues() {
        MachineHooks.BIOMASS_ITEM_FACTORY = FabricPlatform::biomass;
        MachineHooks.SHREDDED_PLANT_ITEM_FACTORY = FabricPlatform::shreddedPlant;
    }

    private static Item biomass(Item.Properties properties) {
        return cookingFuel(properties, 1600);
    }

    private static Item shreddedPlant(Item.Properties properties) {
        return cookingFuel(properties, 800);
    }

    private static Item cookingFuel(Item.Properties properties, int burnTime) {
        return new Item(properties.component(DataComponents.COOKING_FUEL,
            new CookingFuel(new ResolvableInt.Constant(burnTime), new ResolvableFloat.Constant(1.0F))));
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, path);
    }

    private FabricPlatform() {
    }
}
