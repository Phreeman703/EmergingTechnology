package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.content.MachineContent;

import net.minecraft.world.level.block.entity.BlockEntityType;

// Small bridge between the Forge block entity subclasses and the batch 2
// block entity types: the types are created by ForgePlatform during the
// registration phase and published here (the subclasses' constructors need
// them, and reading MachineContent fields directly from the subclasses would
// be equally valid — this indirection keeps one lookup point).
final class MachineContentAccess {
    private MachineContentAccess() {
    }

    static BlockEntityType<?> solarType() {
        return MachineContent.SOLAR_BLOCK_ENTITY_TYPE;
    }

    static int solarCapacity() {
        return MachineContent.SOLAR_ENERGY_CAPACITY;
    }

    static BlockEntityType<?> solarGlassType() {
        return MachineContent.SOLAR_GLASS_BLOCK_ENTITY_TYPE;
    }

    static int solarGlassCapacity() {
        return MachineContent.SOLARGLASS_ENERGY_CAPACITY;
    }

    static BlockEntityType<?> windType() {
        return MachineContent.WIND_BLOCK_ENTITY_TYPE;
    }

    static int windCapacity() {
        return MachineContent.WIND_ENERGY_CAPACITY;
    }

    static BlockEntityType<?> tidalType() {
        return MachineContent.TIDAL_BLOCK_ENTITY_TYPE;
    }

    static int tidalCapacity() {
        return MachineContent.TIDAL_ENERGY_CAPACITY;
    }

    static BlockEntityType<?> piezoelectricType() {
        return MachineContent.PIEZOELECTRIC_BLOCK_ENTITY_TYPE;
    }

    static int piezoelectricCapacity() {
        return MachineContent.PIEZOELECTRIC_ENERGY_CAPACITY;
    }

    static BlockEntityType<?> batteryType() {
        return MachineContent.BATTERY_BLOCK_ENTITY_TYPE;
    }
}
