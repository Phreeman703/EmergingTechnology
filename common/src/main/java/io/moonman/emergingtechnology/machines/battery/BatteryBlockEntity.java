package io.moonman.emergingtechnology.machines.battery;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.energy.EnergyView;
import io.moonman.emergingtechnology.energy.MachineEnergyStorage;
import io.moonman.emergingtechnology.machines.EnergyNetwork;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// The energy buffer: collects energy from generators on input sides and
// distributes it to adjacent machines on output sides, tracking the total
// input/output for the GUI. The side configuration also mirrors into the
// INPUT_* blockstate so the port textures match the sides.
// Ported from the stable BatteryTile/BatteryConfiguration.
public class BatteryBlockEntity extends MachineBlockEntity {

    /** GUI button order 1:1 with the 1.12 battery GUI: UP, DOWN, NORTH, SOUTH, EAST, WEST. */
    public static final Direction[] SIDE_ORDER = {
        Direction.UP, Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST};

    private final BatteryConfiguration configuration = new BatteryConfiguration();
    private final CountingStorage energy = new CountingStorage(100_000);

    private int totalInput = 0;
    private int totalOutput = 0;
    private int monitorCount = 0;

    public BatteryBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void postConstruct() {
        this.energy.setOnChange(stored -> markDirtyClient());
    }

    // The stable storage counted every external receive/extract; the same
    // counters drive the GUI's Input/Output readouts.
    private class CountingStorage extends MachineEnergyStorage {
        private CountingStorage(int capacity) {
            super(capacity, capacity, capacity);
        }

        @Override
        public int receive(int amount, boolean simulate) {
            int received = super.receive(amount, simulate);
            if (!simulate && received > 0) {
                totalInput += received;
            }
            return received;
        }

        @Override
        public int extract(int amount, boolean simulate) {
            int extracted = super.extract(amount, simulate);
            if (!simulate && extracted > 0) {
                totalOutput += extracted;
            }
            return extracted;
        }
    }

    public MachineEnergyStorage energyStorage() {
        return this.energy;
    }

    // Side-aware capability view: input sides accept energy, output sides
    // only provide it (external mods cache the view, so the decision must
    // not depend on the stored amount). Unknown side (null): output, like
    // the stable BatteryTile.getCapability.
    @Override
    public EnergyView energyCapabilityView(Direction side) {
        if (side != null && this.configuration.getSideInput(side)) {
            return this.energy.consumerView();
        }
        return this.energy.generatorView();
    }

    @Override
    public EnergyView energyCapabilityView() {
        return this.energy.generatorView();
    }

    // beta.108 fix: the battery is a buffer, NOT a network generator — the
    // stable BatteryTile never overrode isEnergyGeneratorTile(), so the
    // generator walk never relayed through it. Returning true here made
    // EnergyNetwork.pushEnergy treat the battery as a chain member and push
    // into it via receiveNetworkedEnergy, bypassing the side configuration
    // (the battery charged from any side). All battery energy exchange goes
    // through the side-aware capability views: input sides accept, output
    // sides provide.
    @Override
    public boolean isEnergyGenerator() {
        return false;
    }

    // beta.108 fix: network pushes must not bypass the side configuration.
    // Returning 0 sends every pusher (EnergyNetwork fast path) to the
    // platform capability lookup, which resolves the side-aware view —
    // exactly how the stable port delivered energy to the battery.
    @Override
    public int receiveNetworkedEnergy(int amount) {
        return 0;
    }

    @Override
    public int getField(int field) {
        return switch (field) {
            case FIELD_ENERGY -> this.energy.getStored();
            case FIELD_MAX_ENERGY -> this.energy.getCapacity();
            case FIELD_TOTAL_INPUT -> this.totalInput;
            case FIELD_TOTAL_OUTPUT -> this.totalOutput;
            case FIELD_SIDES -> sidesBitmask();
            default -> 0;
        };
    }

    public boolean clickMenuButton(int buttonId) {
        // 1.12 GuiBatteryHandler.updateValue: even ids set their side to
        // OUTPUT (false), odd ids set it to INPUT (true); sides pair in the
        // SIDE_ORDER (UP, DOWN, NORTH, SOUTH, EAST, WEST).
        int side = buttonId / 2;
        if (side < 0 || side >= SIDE_ORDER.length) {
            return false;
        }
        this.configuration.setSideInput(SIDE_ORDER[side], (buttonId % 2 == 1));
        syncInputBlockstate();
        if (level != null) {
            EnergyNetwork.invalidate(level, getBlockPos());
        }
        setChanged();
        return true;
    }

    public int sidesBitmask() {
        int mask = 0;
        for (int i = 0; i < SIDE_ORDER.length; i++) {
            if (this.configuration.getSideInput(SIDE_ORDER[i])) {
                mask |= (1 << i);
            }
        }
        return mask;
    }

    public BatteryConfiguration getConfiguration() {
        return this.configuration;
    }

    public int getTotalInput() {
        return this.totalInput;
    }

    public int getTotalOutput() {
        return this.totalOutput;
    }

    @Override
    public void cycle() {
        spreadEnergy();
        resetEnergyMonitor();
    }

    private void spreadEnergy() {
        if (level == null) {
            return;
        }

        for (Direction side : Direction.values()) {
            if (this.configuration.getSideInput(side)) {
                continue;
            }
            if (this.energy.getStored() <= 0) {
                return;
            }
            BlockPos neighbourPos = getBlockPos().relative(side);
            // First the ET machine hook (receiveNetworkedEnergy respects each
            // machine's own semantics), then foreign blocks through the
            // platform capability lookup — same split as EnergyNetwork.
            EnergyNetwork.pushToNeighbor(level, neighbourPos, side.getOpposite(), this.energy);
        }
    }

    private void resetEnergyMonitor() {
        // The counters reset every other cycle (stable monitor cadence).
        if (this.monitorCount == 1) {
            this.totalInput = 0;
            this.totalOutput = 0;
            this.monitorCount = 0;
        } else {
            this.monitorCount++;
        }
    }

    /**
     * 1.12 BatteryBlock INPUT_* blockstate: the six side booleans live in the
     * block state so each face texture (batteryportinput/batteryportoutput)
     * matches the side configuration.
     */
    private void syncInputBlockstate() {
        if (level == null) {
            return;
        }
        BlockState state = level.getBlockState(getBlockPos());
        if (!(state.getBlock() instanceof BatteryBlock)) {
            return;
        }
        BlockState target = state
            .setValue(BatteryBlock.INPUT_UP, this.configuration.getSideInput(Direction.UP))
            .setValue(BatteryBlock.INPUT_DOWN, this.configuration.getSideInput(Direction.DOWN))
            .setValue(BatteryBlock.INPUT_NORTH, this.configuration.getSideInput(Direction.NORTH))
            .setValue(BatteryBlock.INPUT_SOUTH, this.configuration.getSideInput(Direction.SOUTH))
            .setValue(BatteryBlock.INPUT_EAST, this.configuration.getSideInput(Direction.EAST))
            .setValue(BatteryBlock.INPUT_WEST, this.configuration.getSideInput(Direction.WEST));
        if (target != state) {
            level.setBlock(getBlockPos(), target, 3);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(NbtKeys.KEY_GUI_ENERGY, this.energy.getStored());
        output.putInt(NbtKeys.KEY_GUI_TOTAL_INPUT, this.totalInput);
        output.putInt(NbtKeys.KEY_GUI_TOTAL_OUTPUT, this.totalOutput);
        CompoundTag energyTag = new CompoundTag();
        energyTag.putInt(NbtKeys.KEY_ENERGY, this.energy.getStored());
        energyTag.putInt(NbtKeys.KEY_CAPACITY, this.energy.getCapacity());
        energyTag.putInt(NbtKeys.KEY_MAX_RECEIVE, this.energy.getMaxReceive());
        energyTag.putInt(NbtKeys.KEY_MAX_EXTRACT, this.energy.getMaxExtract());
        output.store(NbtKeys.KEY_ENERGY_HANDLER, CompoundTag.CODEC, energyTag);
        CompoundTag configTag = new CompoundTag();
        this.configuration.writeToNBT(configTag);
        output.store(NbtKeys.KEY_BATTERY_CONFIG, CompoundTag.CODEC, configTag);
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
        this.totalInput = input.getIntOr(NbtKeys.KEY_GUI_TOTAL_INPUT, 0);
        this.totalOutput = input.getIntOr(NbtKeys.KEY_GUI_TOTAL_OUTPUT, 0);
        input.read(NbtKeys.KEY_BATTERY_CONFIG, CompoundTag.CODEC).ifPresent(tag -> this.configuration.readFromNBT(tag));
    }
}
