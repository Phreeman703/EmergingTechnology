package io.moonman.emergingtechnology.machines.generators;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.machines.generators.blocks.TidalGeneratorBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

// Tidal generator: requires surrounding water (5x5 grid), doubled output at
// the optimal depth. Turbine speed mirrors into the blockstate. Ported from
// the stable TidalGeneratorTile.
public class TidalGeneratorBlockEntity extends GeneratorBlockEntity {

    private TurbineSpeed speed = TurbineSpeed.OFF;

    public TidalGeneratorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int capacity) {
        super(type, pos, state, capacity);
    }

    @Override
    public void generate() {
        if (level == null) {
            return;
        }

        if (isGeneratorInWater(level, getBlockPos())) {
            int energyGenerated = MachineConfig.tidalEnergyGenerated();
            if (isGeneratorAtOptimalDepth(getBlockPos())) {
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

    // TidalHelper: at least `tidalMinimumWaterBlocks` fluid blocks in the 5x5
    // ring at the machine's own height. (The stable biome requirement helper
    // exists but the stable tile never calls it — ported the same way.)
    public static boolean isGeneratorInWater(Level level, BlockPos pos) {
        BlockPos startPos = pos.offset(-2, 0, -2);
        int waterBlockCount = 0;
        for (int x = 0; x < 5; x++) {
            for (int z = 0; z < 5; z++) {
                if (!level.getBlockState(startPos.offset(x, 0, z)).getFluidState().isEmpty()) {
                    waterBlockCount++;
                    if (waterBlockCount >= MachineConfig.tidalMinimumWaterBlocks()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean isGeneratorAtOptimalDepth(BlockPos pos) {
        return pos.getY() < MachineConfig.tidalMaxOptimalDepth() && pos.getY() > MachineConfig.tidalMinOptimalDepth();
    }

    private void syncTurbineState() {
        if (level == null || level.isClientSide()) {
            return;
        }
        int speedId = this.speed.id();
        BlockState state = level.getBlockState(getBlockPos());
        if (state.hasProperty(TidalGeneratorBlock.TURBINE) && state.getValue(TidalGeneratorBlock.TURBINE) != speedId) {
            level.setBlock(getBlockPos(), state.setValue(TidalGeneratorBlock.TURBINE, speedId), Block.UPDATE_CLIENTS);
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
