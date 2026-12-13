package io.moonman.emergingtechnology.machines.generators;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.machines.EnergyNetwork;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Base for generator machines (solar, solar glass, wind, tidal, piezoelectric):
// a main energy storage exposed as the generator (extract-only) view plus the
// network push after every generation tick. Ported from the stable
// GeneratorTileBase; the save format stays 1:1 (GuiEnergy + EnergyHandler).
public abstract class GeneratorBlockEntity extends MachineBlockEntity {

    protected final MachineEnergyStorage energy;

    protected GeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
        super(type, pos, state);
        this.energy = new MachineEnergyStorage(capacity, capacity, capacity);
    }

    @Override
    public void postConstruct() {
        this.energy.setOnChange(stored -> setChanged());
    }

    @Override
    public MachineEnergyStorage energyStorage() {
        return this.energy;
    }

    @Override
    public EnergyView energyCapabilityView() {
        return this.energy.generatorView();
    }

    @Override
    public boolean isEnergyGenerator() {
        return true;
    }

    @Override
    public int receiveNetworkedEnergy(int amount) {
        return this.energy.receive(amount, false);
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> this.energy.getStored();
            case FIELD_MAX_ENERGY -> this.energy.getCapacity();
            default -> super.getField(field);
        };
    }

    @Override
    public void cycle() {
        this.generate();
        EnergyNetwork.pushEnergy(level, getBlockPos(), this.energy);
    }

    // Production logic per generator (called every server tick).
    public void generate() {
    }

    // Stable save format, 1:1 with GeneratorTileBase: GuiEnergy plus the
    // EnergyHandler compound {Energy, Capacity, MaxReceive, MaxExtract} —
    // worlds from the stable port keep loading.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(NbtKeys.KEY_GUI_ENERGY, this.energy.getStored());
        CompoundTag energyTag = new CompoundTag();
        energyTag.putInt(NbtKeys.KEY_ENERGY, this.energy.getStored());
        energyTag.putInt(NbtKeys.KEY_CAPACITY, this.energy.getCapacity());
        energyTag.putInt(NbtKeys.KEY_MAX_RECEIVE, this.energy.getMaxReceive());
        energyTag.putInt(NbtKeys.KEY_MAX_EXTRACT, this.energy.getMaxExtract());
        output.store(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC, energyTag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        var energyTag = input.read(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC);
        if (energyTag.isPresent()) {
            this.energy.setStored(energyTag.get().getIntOr(NbtKeys.KEY_ENERGY, 0));
        } else {
            this.energy.setStored(input.getIntOr(NbtKeys.KEY_GUI_ENERGY, 0));
        }
    }
}
