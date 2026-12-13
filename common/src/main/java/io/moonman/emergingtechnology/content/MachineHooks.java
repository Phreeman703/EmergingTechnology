package io.moonman.emergingtechnology.content;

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

import java.util.function.BiFunction;
import java.util.function.Function;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.state.BlockState;

// Platform override points for the machine block entities. Forge needs block
// entity subclasses that expose the classic capability overrides, so the forge
// module replaces the factories during mod construction; the defaults create
// the common block entities. Keeping the hooks in a separate class avoids
// triggering the content class init outside the registration phase.
public final class MachineHooks {

    // Single construction gate for block entities: factories build the object,
    // create() runs its postConstruct() (change callbacks that capture `this`
    // must bind outside the constructor) before the entity reaches the world.
    public static <T extends MachineBlockEntity> T create(
        BiFunction<BlockPos, BlockState, T> factory, BlockPos pos, BlockState state) {
        T blockEntity = factory.apply(pos, state);
        blockEntity.postConstruct();
        return blockEntity;
    }

    public static BiFunction<BlockPos, BlockState, BiomassGeneratorBlockEntity> BIOMASS_BLOCK_ENTITY_FACTORY =
        BiomassGeneratorBlockEntity::new;
    public static BiFunction<BlockPos, BlockState, InjectorBlockEntity> INJECTOR_BLOCK_ENTITY_FACTORY =
        InjectorBlockEntity::new;
    public static BiFunction<BlockPos, BlockState, SolarBlockEntity> SOLAR_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new SolarBlockEntity(MachineContent.SOLAR_BLOCK_ENTITY_TYPE, pos, state,
            MachineContent.SOLAR_ENERGY_CAPACITY);
    public static BiFunction<BlockPos, BlockState, SolarGlassBlockEntity> SOLAR_GLASS_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new SolarGlassBlockEntity(MachineContent.SOLAR_GLASS_BLOCK_ENTITY_TYPE, pos, state,
            MachineContent.SOLARGLASS_ENERGY_CAPACITY);
    public static BiFunction<BlockPos, BlockState, WindBlockEntity> WIND_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new WindBlockEntity(MachineContent.WIND_BLOCK_ENTITY_TYPE, pos, state,
            MachineContent.WIND_ENERGY_CAPACITY);
    public static BiFunction<BlockPos, BlockState, TidalGeneratorBlockEntity> TIDAL_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new TidalGeneratorBlockEntity(MachineContent.TIDAL_BLOCK_ENTITY_TYPE, pos, state,
            MachineContent.TIDAL_ENERGY_CAPACITY);
    public static BiFunction<BlockPos, BlockState, PiezoelectricBlockEntity> PIEZOELECTRIC_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new PiezoelectricBlockEntity(MachineContent.PIEZOELECTRIC_BLOCK_ENTITY_TYPE, pos, state,
            MachineContent.PIEZOELECTRIC_ENERGY_CAPACITY);
    public static BiFunction<BlockPos, BlockState, BatteryBlockEntity> BATTERY_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new BatteryBlockEntity(MachineContent.BATTERY_BLOCK_ENTITY_TYPE, pos, state);
    // Batch 3 (processors): the forge module replaces these with capability
    // subclasses; the defaults create the common block entities.
    public static BiFunction<BlockPos, BlockState, ShredderBlockEntity> SHREDDER_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new ShredderBlockEntity(pos, state);
    public static BiFunction<BlockPos, BlockState, ProcessorBlockEntity> PROCESSOR_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new ProcessorBlockEntity(pos, state);
    public static BiFunction<BlockPos, BlockState, CookerBlockEntity> COOKER_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new CookerBlockEntity(pos, state);
    public static BiFunction<BlockPos, BlockState, CollectorBlockEntity> COLLECTOR_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new CollectorBlockEntity(pos, state);
    public static BiFunction<BlockPos, BlockState, OptimiserBlockEntity> OPTIMISER_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new OptimiserBlockEntity(pos, state);

    // Furnace fuel items: getBurnTime is a Forge/NeoForge item extension, so
    // the loader modules swap in subclasses (biomass 1600, shredded plant
    // 800 — stable values); Fabric registers fuel values through the
    // FuelValueEvents build callback instead.
    public static BiFunction<BlockPos, BlockState, FabricatorBlockEntity> FABRICATOR_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new FabricatorBlockEntity(pos, state);
    public static BiFunction<BlockPos, BlockState, BioreactorBlockEntity> BIOREACTOR_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new BioreactorBlockEntity(pos, state);
    // Batch 4b (hydroponics/carbon): algae bioreactor, CO2 diffuser, grow light.
    public static BiFunction<BlockPos, BlockState, AlgaeBioreactorBlockEntity> ALGAE_BIOREACTOR_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new AlgaeBioreactorBlockEntity(pos, state);
    public static BiFunction<BlockPos, BlockState, DiffuserBlockEntity> DIFFUSER_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new DiffuserBlockEntity(pos, state);
    public static BiFunction<BlockPos, BlockState, LightBlockEntity> LIGHT_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new LightBlockEntity(pos, state);
    // beta.108 (batch 5 pull-forward): the Water Filler — defaults create the
    // common block entity (NeoForge/Fabric); Forge replaces it with the
    // capability subclass.
    public static BiFunction<BlockPos, BlockState, FillerBlockEntity> FILLER_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new FillerBlockEntity(
            MachineContent.FILLER_BLOCK_ENTITY_TYPE, pos, state);

    public static BiFunction<BlockPos, BlockState, HydroponicBlockEntity> HYDROPONIC_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new HydroponicBlockEntity(
            MachineContent.HYDROPONIC_BLOCK_ENTITY_TYPE, pos, state);

    public static BiFunction<BlockPos, BlockState, SpeakerBlockEntity> SPEAKER_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new SpeakerBlockEntity(
            MachineContent.SPEAKER_BLOCK_ENTITY_TYPE, pos, state);

    public static BiFunction<BlockPos, BlockState, ScaffolderBlockEntity> SCAFFOLDER_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new ScaffolderBlockEntity(
            MachineContent.SCAFFOLDER_BLOCK_ENTITY_TYPE, pos, state);

    public static BiFunction<BlockPos, BlockState, ScrubberBlockEntity> SCRUBBER_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new ScrubberBlockEntity(
            MachineContent.SCRUBBER_BLOCK_ENTITY_TYPE, pos, state);

    public static BiFunction<BlockPos, BlockState, HarvesterBlockEntity> HARVESTER_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new HarvesterBlockEntity(
            MachineContent.HARVESTER_BLOCK_ENTITY_TYPE, pos, state);

    public static BiFunction<BlockPos, BlockState, AquaponicBlockEntity> AQUAPONIC_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new AquaponicBlockEntity(
            MachineContent.AQUAPONIC_BLOCK_ENTITY_TYPE, pos, state);

    public static BiFunction<BlockPos, BlockState, AquaponicPortBlockEntity> AQUAPONIC_PORT_BLOCK_ENTITY_FACTORY =
        (pos, state) -> new AquaponicPortBlockEntity(
            MachineContent.AQUAPONIC_PORT_BLOCK_ENTITY_TYPE, pos, state);

    // beta.113 (batch 5): the Forge modules replace these with capability
    // subclasses during mod construction (same pattern as the batch 3/5 ones).
    public static void installForgeAquaponicFactories(
        BiFunction<BlockPos, BlockState, AquaponicBlockEntity> controller,
        BiFunction<BlockPos, BlockState, AquaponicPortBlockEntity> port) {
        AQUAPONIC_BLOCK_ENTITY_FACTORY = controller;
        AQUAPONIC_PORT_BLOCK_ENTITY_FACTORY = port;
    }


    public static Function<Item.Properties, Item> BIOMASS_ITEM_FACTORY =
        Item::new;
    public static Function<Item.Properties, Item> SHREDDED_PLANT_ITEM_FACTORY =
        Item::new;

    private MachineHooks() {
    }
}
