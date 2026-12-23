package io.moonman.emergingtechnology.fluid;


import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.content.MachineContent;

import java.util.Set;
import java.util.function.IntConsumer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.FluidTags;

import org.jspecify.annotations.Nullable;

// Common mB-based single-fluid tank for machine block entities; platform
// adapters wrap it into Forge/NeoForge fluid capabilities and the Fabric
// Transfer API (1 mB = 81 droplets on the Fabric boundary).
public final class MachineFluidTank {
    private final int capacityMb;
    private @Nullable Identifier fluidId;
    private int storedMb;
    private long version;
    private @Nullable IntConsumer onChange;
    // Optional whitelist: a null set accepts any fluid (legacy behaviour);
    // machines with dedicated tanks (water vs CO2) lock their tanks down so
    // automation can never put the wrong fluid in the wrong tank.
    private @Nullable Set<Identifier> allowedFluids = null;
    // beta.108 review fix: water tanks must accept ANY water-tagged fluid
    // (modded water included) — the stable FluidStorageHandler gated fills on
    // FluidTags.WATER. An exact-id whitelist cannot express that.
    private boolean waterTagFilter = false;

    // Fill-policy marker: instead of one fixed fill tank, the platform
    // adapters route external fills to the FIRST tank whose acceptsFluid
    // passes (machines with differently-typed tanks use this).
    public static final int SMART_FILL = -2;

    public MachineFluidTank(int capacityMb) {
        this.capacityMb = capacityMb;
    }

    public void setAllowedFluids(Set<Identifier> ids) {
        this.allowedFluids = ids;
    }

    /** Restrict this tank to the vanilla {@link net.minecraft.tags.FluidTags#WATER} tag. */
    public void setWaterTag() {
        this.waterTagFilter = true;
    }

    public void setOnChange(IntConsumer onChange) {
        this.onChange = onChange;
    }

    private void markChanged() {
        version++;
        if (onChange != null) {
            onChange.accept(storedMb);
        }
    }

    public @Nullable Identifier getFluidId() {
        return fluidId;
    }

    public int getStoredMb() {
        return storedMb;
    }

    public int getCapacityMb() {
        return capacityMb;
    }

    public long getVersion() {
        return version;
    }

    public int getSpaceMb() {
        return capacityMb - storedMb;
    }

    public boolean isEmpty() {
        return storedMb <= 0;
    }

    public boolean acceptsFluid(Identifier fluidId) {
        if (this.fluidId != null && !this.fluidId.equals(fluidId)) {
            return false;
        }
        if (waterTagFilter) {
            try {
                var fluid = BuiltInRegistries.FLUID.getValueOrThrow(
                    ResourceKey.create(Registries.FLUID, fluidId));
                // Fluid.is(TagKey) is deprecated — the registry holder is the supported check.
                return BuiltInRegistries.FLUID.wrapAsHolder(fluid).is(FluidTags.WATER);
            } catch (Exception unknownFluid) {
                // Unknown registry id (hostile mod, modpack noise): not water.
                return false;
            }
        }
        return allowedFluids == null || allowedFluids.contains(fluidId);
    }

    // Returns the accepted part in mB; simulate never changes the tank.
    public int fill(Identifier fluidId, int amountMb, boolean simulate) {
        if (amountMb <= 0 || !acceptsFluid(fluidId)) {
            return 0;
        }
        int accepted = Math.min(getSpaceMb(), amountMb);
        if (!simulate && accepted > 0) {
            if (this.fluidId == null) {
                this.fluidId = fluidId;
            }
            storedMb += accepted;
            markChanged();
        }
        return accepted;
    }

    public int drain(int amountMb, boolean simulate) {
        int taken = Math.min(storedMb, Math.max(0, amountMb));
        if (!simulate && taken > 0) {
            storedMb -= taken;
            if (storedMb == 0) {
                fluidId = null;
            }
            markChanged();
        }
        return taken;
    }

    // Stable save shape: the 1.12/stable FluidTank compound {FluidName, Amount}
    // — worlds saved by the stable port must load back with water and CO2
    // intact. Legacy dev keys (Fluid/StoredMb, beta.107-dev only) are still
    // read as a fallback; FluidName accepts both namespaced ids and the bare
    // registry paths the stable forge tanks wrote ("water", "carbondioxide").
    public Tag save() {
        CompoundTag root = new CompoundTag();
        if (fluidId != null) {
            root.putString(NbtKeys.KEY_FLUID_NAME, fluidId.toString());
        }
        root.putInt(NbtKeys.KEY_AMOUNT, storedMb);
        return root;
    }

    public void load(Tag tag) {
        if (tag instanceof CompoundTag compound) {
            if (compound.contains(NbtKeys.KEY_FLUID_NAME)) {
                String name = compound.getStringOr(NbtKeys.KEY_FLUID_NAME, "");
                if (name.indexOf(':') >= 0) {
                    fluidId = Identifier.tryParse(name);
                } else {
                    // Bare stable path: vanilla fluids live under minecraft,
                    // mod fluids under our own namespace.
                    fluidId = Identifier.tryParse(
                        name.equals(ModFluidIds.WATER_PATH) ? ModFluidIds.WATER.toString() : MachineContent.MOD_ID + ":" + name);
                }
            } else if (compound.contains(NbtKeys.KEY_FLUID)) {
                fluidId = Identifier.tryParse(compound.getStringOr(NbtKeys.KEY_FLUID, ""));
            } else {
                fluidId = null;
            }
            int amount = compound.contains(NbtKeys.KEY_AMOUNT)
                ? compound.getIntOr(NbtKeys.KEY_AMOUNT, 0)
                : compound.getIntOr(NbtKeys.KEY_STORED_MB, 0);
            storedMb = Math.max(0, Math.min(capacityMb, amount));
            markChanged();
        }
    }
}
