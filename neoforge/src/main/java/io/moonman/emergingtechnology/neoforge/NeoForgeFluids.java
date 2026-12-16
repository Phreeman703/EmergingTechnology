package io.moonman.emergingtechnology.neoforge;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.fluid.StillFluid;

import java.util.function.Supplier;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class NeoForgeFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
        DeferredRegister.create(NeoForgeRegistries.FLUID_TYPES, MachineContent.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(Registries.FLUID, MachineContent.MOD_ID);

    public static final DeferredHolder<FluidType, FluidType> NUTRIENT_TYPE = FLUID_TYPES.register(
        ModFluidIds.NUTRIENT_PATH, () -> new FluidType(properties(ModFluidIds.NUTRIENT_PATH, 1000, 1000)));
    public static final DeferredHolder<FluidType, FluidType> CARBON_DIOXIDE_TYPE = FLUID_TYPES.register(
        ModFluidIds.CARBON_DIOXIDE_PATH, () -> new FluidType(properties(ModFluidIds.CARBON_DIOXIDE_PATH, -10, 40)));

    public static final DeferredHolder<Fluid, Fluid> NUTRIENT_SOURCE = FLUIDS.register(ModFluidIds.NUTRIENT_PATH,
        () -> new TypedStillFluid(NUTRIENT_TYPE));
    public static final DeferredHolder<Fluid, Fluid> NUTRIENT_FLOWING = FLUIDS.register(
        ModFluidIds.NUTRIENT_PATH + "_flowing", () -> new TypedStillFluid(NUTRIENT_TYPE));
    public static final DeferredHolder<Fluid, Fluid> CARBON_DIOXIDE_SOURCE = FLUIDS.register(
        ModFluidIds.CARBON_DIOXIDE_PATH, () -> new TypedStillFluid(CARBON_DIOXIDE_TYPE));
    public static final DeferredHolder<Fluid, Fluid> CARBON_DIOXIDE_FLOWING = FLUIDS.register(
        ModFluidIds.CARBON_DIOXIDE_PATH + "_flowing", () -> new TypedStillFluid(CARBON_DIOXIDE_TYPE));

    public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        event.register(model("block/nutrient_still", "block/nutrient_flow"), NUTRIENT_SOURCE, NUTRIENT_FLOWING);
        event.register(model("block/carbondioxide", "block/carbondioxide"), CARBON_DIOXIDE_SOURCE,
            CARBON_DIOXIDE_FLOWING);
    }

    private static FluidModel.Unbaked model(String still, String flowing) {
        Material stillMaterial = new Material(Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, still));
        Material flowingMaterial = new Material(Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, flowing));
        return new FluidModel.Unbaked(stillMaterial, flowingMaterial, stillMaterial, null);
    }

    private static FluidType.Properties properties(String name, int density, int viscosity) {
        return FluidType.Properties.create()
            .descriptionId("fluid." + MachineContent.MOD_ID + "." + name)
            .density(density)
            .viscosity(viscosity)
            .temperature(300)
            .canPushEntity(false)
            .canSwim(false)
            .canDrown(false)
            .supportsBoating(false);
    }

    private static final class TypedStillFluid extends StillFluid {
        private final Supplier<FluidType> type;

        private TypedStillFluid(Supplier<FluidType> type) {
            this.type = type;
        }

        @Override
        public FluidType getFluidType() {
            return type.get();
        }
    }

    private NeoForgeFluids() {
    }
}
