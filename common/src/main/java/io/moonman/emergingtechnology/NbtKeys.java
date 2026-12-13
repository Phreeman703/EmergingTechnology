package io.moonman.emergingtechnology;


/**
 * Stable save-format keys shared across classes (block entities, energy and
 * fluid storages, and the game tests that verify the save shape byte-for-byte).
 * The literals mirror the stable Forge-port NBT layout: renaming any of them
 * breaks loading of existing worlds. Keys used by a single class live as
 * private constants in that class instead.
 */
public final class NbtKeys {
    public static final String KEY_ENERGY = "Energy";
    public static final String KEY_ENERGY_HANDLER = "EnergyHandler";
    public static final String KEY_FLUID_HANDLER = "FluidHandler";
    public static final String KEY_GAS_HANDLER = "GasHandler";
    public static final String KEY_FLUID_NAME = "FluidName";
    public static final String KEY_FLUID_ID = "FluidId";
    public static final String KEY_FLUID_AMOUNT = "FluidAmount";
    public static final String KEY_AMOUNT = "Amount";
    public static final String KEY_CAPACITY = "Capacity";
    public static final String KEY_MAX_RECEIVE = "MaxReceive";
    public static final String KEY_MAX_EXTRACT = "MaxExtract";
    public static final String KEY_GUI_ENERGY = "GuiEnergy";
    public static final String KEY_GUI_PROGRESS = "GuiProgress";
    public static final String KEY_INPUT_TANK = "InputTank";
    public static final String KEY_OUTPUT_TANK = "OutputTank";
    public static final String KEY_SLOT = "Slot";
    public static final String KEY_STACK = "Stack";
    public static final String KEY_ID = "id";
    public static final String KEY_COUNT = "count";
    public static final String KEY_ITEMS = "Items";
    public static final String KEY_INVENTORY = "Inventory";
    public static final String KEY_SIZE = "Size";
    public static final String KEY_BATTERY_CONFIG = "BatteryConfig";
    public static final String KEY_GUI_MULTIBLOCK = "GuiMultiblock";
    public static final String KEY_GUI_FISH_OUT = "GuiFishOut";
    public static final String KEY_GUI_TOTAL_INPUT = "GuiTotalInput";
    public static final String KEY_GUI_TOTAL_OUTPUT = "GuiTotalOutput";
    public static final String KEY_USED_INPUT_ID = "UsedInputId";
    public static final String KEY_GUI_HEAT = "GuiHeat";
    public static final String KEY_GUI_SELECTION = "GuiSelection";
    public static final String KEY_GUI_PRINTING = "GuiPrinting";
    public static final String KEY_GUI_STATUS = "GuiStatus";
    public static final String KEY_GUI_MEDIUM = "GuiMedium";
    public static final String KEY_BULB_TYPE_ID = "BulbTypeId";
    public static final String KEY_BOOST = "Boost";
    public static final String KEY_SPEAKER_NAME = "SpeakerName";
    public static final String KEY_STORED_MB = "StoredMb";
    public static final String KEY_STORED = "Stored";
    public static final String KEY_FLUID = "Fluid";
    public static final String KEY_SPEED = "Speed";

    private NbtKeys() {
    }
}
