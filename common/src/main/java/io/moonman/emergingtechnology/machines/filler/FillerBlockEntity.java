package io.moonman.emergingtechnology.machines.filler;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Water Filler: an infinite water source that pushes water to all adjacent
// machine tanks (never into another filler). Its own tank refuses external
// fills (externalFillTankIndex = -1) but stays drainable — 1:1 with the
// stable FillerTile (canFillFluidType = false). Ported from the 1.12.2
// original as the in-game test tool for water machines.
public class FillerBlockEntity extends MachineBlockEntity {

    private static final Identifier WATER = ModFluidIds.WATER;

    // Platform hook for pushing water into FOREIGN fluid consumers (tiles
    // that are not ET machines): fills the given amount through the
    // neighbor's fluid capability on the given side and returns the accepted
    // part. Bound by the platform modules during mod construction.
    public interface ForeignWaterPush {
        int push(Level level, BlockPos pos, Direction side, int amountMb);
    }

    private static volatile ForeignWaterPush foreignWaterPusher;

    public static void setForeignWaterPusher(ForeignWaterPush bound) {
        foreignWaterPusher = bound;
    }

    private final MachineFluidTank tank = new MachineFluidTank(MachineContent.FILLER_FLUID_CAPACITY);

    public FillerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void postConstruct() {
        this.tank.setOnChange(storedMb -> setChanged());
    }

    @Override
    public void cycle() {
        if (level == null) {
            return;
        }
        fillAdjacent();
        // The filler makes its own water: top the tank back up every cycle
        // (stable: fillInternal of the full capacity per operation).
        this.tank.fill(WATER, MachineContent.FILLER_FLUID_CAPACITY, false);
    }

    // 1:1 with the stable FillerTile.fillAdjacent: every adjacent machine
    // tank gets up to fillerFluidTransferRate per cycle; other fillers are
    // skipped so filler grids never deadlock each other.
    private void fillAdjacent() {
        int transferRate = MachineConfig.fillerFluidTransferRate();
        for (Direction facing : Direction.values()) {
            if (this.tank.getStoredMb() <= 0) {
                return;
            }

            var neighbour = level.getBlockEntity(getBlockPos().relative(facing));

            // No tile entity or another filler: skip.
            if (neighbour == null || neighbour instanceof FillerBlockEntity) {
                continue;
            }

            int amount = Math.min(transferRate, this.tank.getStoredMb());

            // ET machines: direct machine-to-machine fill, same fill-tank
            // routing policy as the platform adapters (fixed fill index or
            // SMART_FILL first-accepting-tank).
            if (neighbour instanceof MachineBlockEntity machine) {
                MachineFluidTank[] tanks = machine.fluidTanks();
                if (tanks == null || tanks.length == 0) {
                    continue;
                }
                int fillIndex = machine.externalFillTankIndex();
                MachineFluidTank target = null;
                if (fillIndex == MachineFluidTank.SMART_FILL) {
                    for (MachineFluidTank candidate : tanks) {
                        if (!candidate.acceptsFluid(WATER)) {
                            continue;
                        }
                        if (WATER.equals(candidate.getFluidId())) {
                            target = candidate;
                            break;
                        }
                        if (target == null) {
                            target = candidate;
                        }
                    }
                } else if (fillIndex >= 0 && fillIndex < tanks.length) {
                    target = tanks[fillIndex];
                }
                if (target == null) {
                    continue;
                }
                int filled = target.fill(WATER, amount, false);
                this.tank.drain(filled, false);
                continue;
            }

            // Foreign tiles: through the platform capability hook.
            if (foreignWaterPusher != null) {
                int filled = foreignWaterPusher.push(level, getBlockPos().relative(facing), facing.getOpposite(), amount);
                this.tank.drain(filled, false);
            }
        }
    }

    @Override
    public MachineFluidTank[] fluidTanks() {
        return new MachineFluidTank[] {this.tank};
    }

    // Nothing can be filled in — the filler makes its own water; the water
    // stays drainable from tank 0 (stable InputOutputFluidStorageHandler
    // behaviour with no fill side).
    @Override
    public int externalFillTankIndex() {
        return -1;
    }

    @Override
    public int externalDrainTankIndex() {
        return 0;
    }

    public int getStoredWater() {
        return this.tank.getStoredMb();
    }

    // Stable save format: the FluidTank compound {FluidName, Amount} under
    // the stable FluidHandler key.
    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        CompoundTag tankTag = new CompoundTag();
        if (!this.tank.isEmpty() && this.tank.getFluidId() != null) {
            tankTag.putString(NbtKeys.KEY_FLUID_NAME, this.tank.getFluidId().toString());
            tankTag.putInt(NbtKeys.KEY_AMOUNT, this.tank.getStoredMb());
        }
        output.store(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC, tankTag);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        input.read(NbtKeys.KEY_FLUID_HANDLER, CompoundTag.CODEC).ifPresent(tag -> {
            String fluidName = tag.getStringOr(NbtKeys.KEY_FLUID_NAME, "");
            int amount = tag.getIntOr(NbtKeys.KEY_AMOUNT, 0);
            if (!this.tank.isEmpty()) {
                this.tank.drain(this.tank.getStoredMb(), false);
            }
            if (!fluidName.isEmpty() && amount > 0) {
                this.tank.fill(Identifier.parse(fluidName), Math.min(amount, this.tank.getCapacityMb()), false);
            }
        });
    }
}
