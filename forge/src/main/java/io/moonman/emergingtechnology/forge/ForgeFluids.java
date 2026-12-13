package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.ModFluidIds;

import java.util.function.Consumer;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;

import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// Nutrient fluid registration (source + flowing) with its Forge FluidType.
// The registry ids match the common tank identifier, so the adapter fluid
// lookups resolve the real fluid.
public final class ForgeFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
        DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, MachineContent.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(ForgeRegistries.FLUIDS, MachineContent.MOD_ID);

    public static final RegistryObject<FluidType> NUTRIENT_TYPE = FLUID_TYPES.register(ModFluidIds.NUTRIENT_PATH,
        () -> makeType(ModFluidIds.NUTRIENT_PATH, 1000, 1000, 300,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/nutrient_still"),
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/nutrient_flow")));
    public static final RegistryObject<ForgeFlowingFluid.Source> NUTRIENT_SOURCE = FLUIDS.register(ModFluidIds.NUTRIENT_PATH,
        () -> new ForgeFlowingFluid.Source(nutrientProperties()));
    public static final RegistryObject<ForgeFlowingFluid.Flowing> NUTRIENT_FLOWING = FLUIDS.register(ModFluidIds.NUTRIENT_PATH + "_flowing",
        () -> new ForgeFlowingFluid.Flowing(nutrientProperties()));

    // Batch 4b: CO2 gas (a real gas: negative density, no swimming). The
    // registry ids match the common tank identifier, so the adapter fluid
    // lookups resolve the real fluid.
    public static final RegistryObject<FluidType> CARBON_DIOXIDE_TYPE = FLUID_TYPES.register(ModFluidIds.CARBON_DIOXIDE_PATH,
        // 1:1 with the 1.12 original (density -10, viscosity 40) — beta.108
        // review restored the values from the -1000/1000 deviation.
        () -> makeType(ModFluidIds.CARBON_DIOXIDE_PATH, -10, 40, 300,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/carbondioxide"),
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/carbondioxide")));
    public static final RegistryObject<ForgeFlowingFluid.Source> CARBON_DIOXIDE_SOURCE = FLUIDS.register(ModFluidIds.CARBON_DIOXIDE_PATH,
        () -> new ForgeFlowingFluid.Source(carbondioxideProperties()));
    public static final RegistryObject<ForgeFlowingFluid.Flowing> CARBON_DIOXIDE_FLOWING = FLUIDS.register(ModFluidIds.CARBON_DIOXIDE_PATH + "_flowing",
        () -> new ForgeFlowingFluid.Flowing(carbondioxideProperties()));

    private ForgeFluids() {
    }

    private static ForgeFlowingFluid.Properties nutrientProperties() {
        return new ForgeFlowingFluid.Properties(NUTRIENT_TYPE, NUTRIENT_SOURCE, NUTRIENT_FLOWING)
            .slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(20).explosionResistance(1.0F);
    }

    private static ForgeFlowingFluid.Properties carbondioxideProperties() {
        return new ForgeFlowingFluid.Properties(CARBON_DIOXIDE_TYPE, CARBON_DIOXIDE_SOURCE, CARBON_DIOXIDE_FLOWING)
            .slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(20).explosionResistance(1.0F);
    }

    private static FluidType makeType(String name, int density, int viscosity, int temperature,
        Identifier stillTexture, Identifier flowingTexture) {
        FluidType.Properties properties = FluidType.Properties.create()
            .descriptionId("block." + MachineContent.MOD_ID + "." + name)
            .density(density)
            .viscosity(viscosity)
            .temperature(temperature)
            .canPushEntity(false)
            .canSwim(false)
            .canDrown(false)
            .supportsBoating(false);

        return new FluidType(properties) {
            @Override
            public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                consumer.accept(new IClientFluidTypeExtensions() {
                    @Override
                    public Identifier getStillTexture() {
                        return stillTexture;
                    }

                    @Override
                    public Identifier getFlowingTexture() {
                        return flowingTexture;
                    }
                });
            }
        };
    }
}
