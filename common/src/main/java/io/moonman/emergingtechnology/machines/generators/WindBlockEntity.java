package io.moonman.emergingtechnology.machines.generators;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.machines.generators.blocks.WindBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Wind generator: requires open air around the turbine (5x5 grid), doubled
// output at optimal height or in a thunderstorm. The turbine speed mirrors
// into the `turbine` blockstate (0 off, 1 slow, 2 fast) — the client blade
// renderer arrives with the batch 6 render pass. Ported from the stable
// WindTile (client spin-angle animation lives with the renderer).
public class WindBlockEntity extends GeneratorBlockEntity {

    private TurbineSpeed speed = TurbineSpeed.OFF;

    public WindBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
        super(type, pos, state, capacity);
    }

    @Override
    public void generate() {
        if (level == null) {
            return;
        }

        if (isGeneratorInAir(level, getBlockPos())) {
            int energyGenerated = MachineConfig.windEnergyGenerated();
            if (isGeneratorAtOptimalHeight(getBlockPos()) || level.isThundering()) {
                energyGenerated *= 2;
                this.speed = TurbineSpeed.FAST;
            } else {
                this.speed = TurbineSpeed.SLOW;
            }
            this.energy.receive(energyGenerated, false);
        } else {
            this.speed = TurbineSpeed.OFF;
        }

        this.syncTurbineState();
    }

    public TurbineSpeed getSpeed() {
        return this.speed;
    }

    // --- Client-side spin animation (beta.108, batch 6 pull-forward; the ---
    // --- TURBINE blockstate syncs the speed, the client accumulates it)  ---

    private float clientAngle = 0.0F;
    private float prevClientAngle = 0.0F;

    /** Client block ticker (registered from {@link WindBlock#getTicker}). */
    public static void clientTick(Level level, BlockPos pos, BlockState state, WindBlockEntity tile) {
        tile.updateClientAnimation(state);
    }

    private void updateClientAnimation(BlockState state) {
        this.prevClientAngle = this.clientAngle;

        int turbine = state.hasProperty(WindBlock.TURBINE) ? state.getValue(WindBlock.TURBINE) : 0;
        float degreesPerTick = switch (turbine) {
            case 2 -> 30.0F;
            case 1 -> 12.0F;
            default -> 0.0F;
        };

        // Unwrapped on purpose: the renderer lerps prev->current, so wrapping
        // at 360 would spin the rotor backwards once per revolution. Floats
        // stay precise enough for hours; renormalize periodically.
        this.clientAngle += degreesPerTick;
        if (this.clientAngle > 720720.0F) {
            this.clientAngle -= 720720.0F;
            this.prevClientAngle -= 720720.0F;
        }
    }

    public float getClientAngle() {
        return this.clientAngle;
    }

    public float getPrevClientAngle() {
        return this.prevClientAngle;
    }

    // WindHelper: at least `windMinimumAirBlocks` passable blocks in the 5x5
    // ring at the machine's own height.
    public static boolean isGeneratorInAir(Level level, BlockPos pos) {
        BlockPos startPos = pos.offset(-2, 0, -2);
        int airBlockCount = 0;
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                BlockState neighbour = level.getBlockState(startPos.offset(x, 0, z));
                // blocksMotion() is deprecated — the modern "passable" check is an empty
                // collision shape (air, cobwebs, saplings all pass).
                if (neighbour.isAir()
                    || neighbour.getCollisionShape(level, startPos.offset(x, 0, z)).isEmpty()) {
                    airBlockCount++;
                    if (airBlockCount >= MachineConfig.windMinimumAirBlocks()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean isGeneratorAtOptimalHeight(BlockPos pos) {
        return pos.getY() < MachineConfig.windMaxOptimalHeight() && pos.getY() > MachineConfig.windMinOptimalHeight();
    }

    // Mirrors the turbine speed into the blockstate so the client renderer can
    // animate the blades without dedicated packets.
    private void syncTurbineState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        int speedId = this.speed.id();
        BlockState state = level.getBlockState(getBlockPos());
        if (state.hasProperty(WindBlock.TURBINE) && state.getValue(WindBlock.TURBINE) != speedId) {
            level.setBlock(getBlockPos(), state.setValue(WindBlock.TURBINE, speedId), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt(NbtKeys.KEY_SPEED, this.speed.id());
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        this.speed = TurbineSpeed.byId(input.getIntOr(NbtKeys.KEY_SPEED, 0));
    }
}
