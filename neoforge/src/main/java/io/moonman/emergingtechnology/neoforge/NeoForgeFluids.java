package io.moonman.emergingtechnology.neoforge;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.fluid.StillFluid;

import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;

import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NeoForgeFluids {
    private static final String CARBON_DIOXIDE_MODEL = "block/carbondioxide";

    public static final DeferredRegister<Fluid> FLUIDS =
        DeferredRegister.create(Registries.FLUID, MachineContent.MOD_ID);

    public static final DeferredHolder<Fluid, Fluid> NUTRIENT_SOURCE = FLUIDS.register(ModFluidIds.NUTRIENT_PATH,
        () -> namedFluid(ModFluidIds.NUTRIENT_PATH));
    public static final DeferredHolder<Fluid, Fluid> NUTRIENT_FLOWING = FLUIDS.register(
        ModFluidIds.NUTRIENT_PATH + "_flowing", () -> namedFluid(ModFluidIds.NUTRIENT_PATH));
    public static final DeferredHolder<Fluid, Fluid> CARBON_DIOXIDE_SOURCE = FLUIDS.register(ModFluidIds.CARBON_DIOXIDE_PATH,
        () -> namedFluid(ModFluidIds.CARBON_DIOXIDE_PATH));
    public static final DeferredHolder<Fluid, Fluid> CARBON_DIOXIDE_FLOWING = FLUIDS.register(
        ModFluidIds.CARBON_DIOXIDE_PATH + "_flowing", () -> namedFluid(ModFluidIds.CARBON_DIOXIDE_PATH));

    public static void onRegisterFluidModels(RegisterFluidModelsEvent event) {
        event.register(NUTRIENT_SOURCE, model("block/nutrient_still", "block/nutrient_flow"));
        event.register(NUTRIENT_FLOWING, model("block/nutrient_still", "block/nutrient_flow"));
        event.register(CARBON_DIOXIDE_SOURCE, model(CARBON_DIOXIDE_MODEL, CARBON_DIOXIDE_MODEL));
        event.register(CARBON_DIOXIDE_FLOWING, model(CARBON_DIOXIDE_MODEL, CARBON_DIOXIDE_MODEL));
    }

    private static FluidModel.Unbaked model(String still, String flowing) {
        Material stillMaterial = new Material(Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, still));
        Material flowingMaterial = new Material(Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, flowing));
        return new FluidModel.Unbaked(stillMaterial, flowingMaterial, stillMaterial, null);
    }

    private static StillFluid namedFluid(String name) {
        return new NamedStillFluid("fluid." + MachineContent.MOD_ID + "." + name);
    }

    private static final class NamedStillFluid extends StillFluid {
        private final String descriptionId;

        private NamedStillFluid(String descriptionId) {
            this.descriptionId = descriptionId;
        }

        @Override
        public String getDescriptionId(FluidStack stack) {
            return descriptionId;
        }
    }

    private NeoForgeFluids() {
    }
}
