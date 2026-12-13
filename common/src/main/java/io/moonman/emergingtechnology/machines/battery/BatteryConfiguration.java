package io.moonman.emergingtechnology.machines.battery;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;

// Battery side input/output configuration: input sides accept external
// energy, output sides spread it to neighbours. North defaults to input like
// the 1.12 original. Ported from the stable BatteryConfiguration.
public class BatteryConfiguration {
    // Stable save keys for the per-side input/output flags.
    private static final String KEY_SIDE_UP = "up";
    private static final String KEY_SIDE_DOWN = "down";
    private static final String KEY_SIDE_NORTH = "north";
    private static final String KEY_SIDE_SOUTH = "south";
    private static final String KEY_SIDE_EAST = "east";
    private static final String KEY_SIDE_WEST = "west";


    private boolean up = false;
    private boolean down = false;
    private boolean north = true;
    private boolean south = false;
    private boolean east = false;
    private boolean west = false;

    public boolean getSideInput(Direction facing) {
        return switch (facing) {
            case DOWN -> down;
            case EAST -> east;
            case NORTH -> north;
            case SOUTH -> south;
            case UP -> up;
            case WEST -> west;
        };
    }

    public void setSideInput(Direction facing, boolean value) {
        switch (facing) {
            case DOWN -> down = value;
            case EAST -> east = value;
            case NORTH -> north = value;
            case SOUTH -> south = value;
            case UP -> up = value;
            case WEST -> west = value;
        }
    }

    public void readFromNBT(CompoundTag compound) {
        this.up = compound.getBooleanOr(KEY_SIDE_UP, up);
        this.down = compound.getBooleanOr(KEY_SIDE_DOWN, down);
        this.north = compound.getBooleanOr(KEY_SIDE_NORTH, north);
        this.south = compound.getBooleanOr(KEY_SIDE_SOUTH, south);
        this.east = compound.getBooleanOr(KEY_SIDE_EAST, east);
        this.west = compound.getBooleanOr(KEY_SIDE_WEST, west);
    }

    public void writeToNBT(CompoundTag compound) {
        compound.putBoolean(KEY_SIDE_UP, this.up);
        compound.putBoolean(KEY_SIDE_DOWN, this.down);
        compound.putBoolean(KEY_SIDE_EAST, this.east);
        compound.putBoolean(KEY_SIDE_WEST, this.west);
        compound.putBoolean(KEY_SIDE_NORTH, this.north);
        compound.putBoolean(KEY_SIDE_SOUTH, this.south);
    }
}
