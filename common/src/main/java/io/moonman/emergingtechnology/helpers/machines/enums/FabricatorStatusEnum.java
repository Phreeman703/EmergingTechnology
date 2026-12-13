package io.moonman.emergingtechnology.helpers.machines.enums;

// Fabricator status codes (1:1 with the stable FabricatorStatusEnum; the ids
// travel through the menu as the FABRICATORSTATUS field).
public enum FabricatorStatusEnum {
    ERROR,
    IDLE,
    OUTPUT_FULL,
    INVALID_OUTPUT,
    INVALID_INPUT,
    INSUFFICIENT_INPUT,
    INSUFFICIENT_ENERGY,
    RUNNING;

    public static FabricatorStatusEnum getById(int id) {
        return values()[id];
    }

    public static int getId(FabricatorStatusEnum status) {
        for (int i = 0; i < values().length; i++) {
            if (values()[i] == status) {
                return i;
            }
        }
        return 0;
    }
}
