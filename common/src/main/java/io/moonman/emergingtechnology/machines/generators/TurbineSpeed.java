package io.moonman.emergingtechnology.machines.generators;

// Turbine rotation speed of the wind and tidal generators, mirrored into the
// `turbine` blockstate (0 off, 1 slow, 2 fast) for the client renderer.
// Ported from the stable TurbineSpeedEnum.
public enum TurbineSpeed {
    OFF,
    SLOW,
    FAST;

    public static TurbineSpeed byId(int id) {
        TurbineSpeed[] values = values();
        if (id < 0 || id >= values.length) {
            return OFF;
        }
        return values[id];
    }

    public int id() {
        return ordinal();
    }
}
