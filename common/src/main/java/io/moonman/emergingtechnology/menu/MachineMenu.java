package io.moonman.emergingtechnology.menu;

import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.helpers.machines.DiffuserHelper;
import io.moonman.emergingtechnology.helpers.machines.HydroponicHelper;
import io.moonman.emergingtechnology.helpers.machines.LightHelper;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.recipes.AlgaeBioreactorRecipes;
import io.moonman.emergingtechnology.recipes.AquaponicRecipes;
import io.moonman.emergingtechnology.recipes.BiomassRecipes;
import io.moonman.emergingtechnology.recipes.BioreactorRecipes;
import io.moonman.emergingtechnology.recipes.InjectorRecipes;
import io.moonman.emergingtechnology.recipes.OptimiserRecipes;
import io.moonman.emergingtechnology.recipes.ProcessorRecipes;
import io.moonman.emergingtechnology.recipes.ScaffolderRecipes;
import io.moonman.emergingtechnology.recipes.ScrubberRecipes;
import io.moonman.emergingtechnology.recipes.ShredderRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.jspecify.annotations.Nullable;

// Generic machine menu (multiloader port of the stable MachineMenu): machine
// slots from the per-machine layout, player inventory, and ContainerData
// sync with the hi/lo split for values above 32767. The client-side instance
// has no block entity and reads the cached values from setData.
public class MachineMenu extends AbstractContainerMenu {
    // Data indices: energy, max energy, fluid, max fluid, nutrient and max
    // nutrient travel as hi/lo pairs (the aquaponic tanks hold 100000 mB —
    // anything above 32767 must ride the hi slot, same rule as energy).
    // 10/11: battery totals; 12: packed battery side configuration.
    public static final int DATA_ENERGY_LO = 0;
    public static final int DATA_ENERGY_HI = 1;
    public static final int DATA_MAX_ENERGY_LO = 2;
    public static final int DATA_MAX_ENERGY_HI = 3;
    public static final int DATA_FLUID = 4;
    public static final int DATA_FLUID_HI = 5;
    public static final int DATA_MAX_FLUID = 6;
    public static final int DATA_MAX_FLUID_HI = 7;
    public static final int DATA_NUTRIENT = 8;
    public static final int DATA_NUTRIENT_HI = 9;
    public static final int DATA_MAX_NUTRIENT = 10;
    public static final int DATA_MAX_NUTRIENT_HI = 11;
    public static final int DATA_PROGRESS = 12;
    public static final int DATA_MAX_PROGRESS = 13;
    public static final int DATA_TOTAL_INPUT = 14;
    public static final int DATA_TOTAL_OUTPUT = 15;
    public static final int DATA_SIDES = 16;
    // Batch 3: cooker heat + optimiser boost assignment (cores + 4 types).
    public static final int DATA_HEAT = 17;
    public static final int DATA_OPT_FLUID = 18;
    public static final int DATA_OPT_ENERGY = 19;
    public static final int DATA_OPT_GAS = 20;
    public static final int DATA_OPT_PROGRESS = 21;
    public static final int DATA_OPT_CORES = 22;
    public static final int DATA_FAB_SELECTION = 23;
    public static final int DATA_FAB_PRINTING = 24;
    public static final int DATA_FAB_STATUS = 25;
    // beta.113 (batch 5): Aquaponic multiblock GUI fields.
    public static final int DATA_MULTIBLOCK = 26;
    public static final int DATA_FISHOUTPUT = 27;
    // Hydroponic Grow Bed growth panel: server-computed per-factor
    // percentages (see FIELD_GROWTH_* in MachineBlockEntity).
    public static final int DATA_GROWTH_MEDIUM = 28;
    public static final int DATA_GROWTH_FLUID = 29;
    public static final int DATA_BOOST_MEDIUM = 30;
    public static final int DATA_BOOST_FLUID = 31;
    public static final int DATA_GROWTH_LIGHT = 32;
    // Optimiser target summary: total followed by counts in OptimiserHelper order.
    public static final int DATA_OPT_TARGET_TOTAL = 33;
    public static final int DATA_OPT_TARGET_ALGAE_BIOREACTOR = 34;
    public static final int DATA_OPT_TARGET_AQUAPONIC = 35;
    public static final int DATA_OPT_TARGET_BIOREACTOR = 36;
    public static final int DATA_OPT_TARGET_FABRICATOR = 37;
    public static final int DATA_OPT_TARGET_INJECTOR = 38;
    public static final int DATA_OPT_TARGET_PROCESSOR = 39;
    public static final int DATA_OPT_TARGET_SCAFFOLDER = 40;
    public static final int DATA_OPT_TARGET_SCRUBBER = 41;
    public static final int DATA_OPT_TARGET_SHREDDER = 42;
    // Aquaponic structure tooltip: controller origin uses hi/lo pairs;
    // first-error positions are packed relative offsets, 0xFFFF means none.
    public static final int DATA_STRUCTURE_CONTROLLER_X_LO = 43;
    public static final int DATA_STRUCTURE_CONTROLLER_X_HI = 44;
    public static final int DATA_STRUCTURE_CONTROLLER_Y_LO = 45;
    public static final int DATA_STRUCTURE_CONTROLLER_Y_HI = 46;
    public static final int DATA_STRUCTURE_CONTROLLER_Z_LO = 47;
    public static final int DATA_STRUCTURE_CONTROLLER_Z_HI = 48;
    public static final int DATA_STRUCTURE_BASE_ERRORS = 49;
    public static final int DATA_STRUCTURE_FRAME_ERRORS = 50;
    public static final int DATA_STRUCTURE_CONTENTS_ERRORS = 51;
    public static final int DATA_STRUCTURE_BASE_FIRST = 52;
    public static final int DATA_STRUCTURE_FRAME_FIRST = 53;
    public static final int DATA_STRUCTURE_CONTENTS_FIRST = 54;
    public static final int DATA_COUNT = 55;

    private final @Nullable MachineBlockEntity machine;
    private final boolean clientSide;
    private final int machineSlotCount;
    private final int[] cached = new int[DATA_COUNT];

    @SuppressWarnings("this-escape") // vanilla menu idiom: slots are built in the constructor; addSlot only appends and is not overridden anywhere
    public MachineMenu(MenuType<?> type, int windowId, Inventory inventory, MachineBlockEntity machine) {
        this(type, windowId, inventory, machine.inventory(), machine, inventory.player.level().isClientSide());
    }

    // Client-side instance: built by the platform menu factories. A dummy
    // two-slot handler with the machine's slot rules keeps the slot layout
    // and validation in sync with the server menu (state arrives via the
    // data + slot sync).
    @SuppressWarnings("this-escape") // vanilla menu idiom: slots are built in the constructor; addSlot only appends and is not overridden anywhere
    public MachineMenu(MenuType<?> type, int windowId, Inventory inventory) {
        this(type, windowId, inventory, clientDummyHandler(type), null, true);
    }

    // The client knows the machine kind from the menu type and configures the
    // dummy handler with the same slot count and validation as the real
    // machine (a 2-slot dummy under a N-slot server menu shifts every sync
    // index after the machine slots).
    private static @Nullable MachineItemStackHandler clientDummyHandler(MenuType<?> type) {
        if (type == MachineContent.BATTERY_MENU_TYPE) {
            // The battery menu has no machine slots (side config GUI only).
            return null;
        }
        if (type == MachineContent.HYDROPONIC_MENU_TYPE) {
            // Single medium slot (limit 1) — a 2-slot dummy would mis-align
            // the 36 player slots and the data-slot indices.
            MachineItemStackHandler handler = new MachineItemStackHandler(1);
            handler.setSlotLimit(0, 1);
            handler.setValidator(0, HydroponicHelper::isItemStackValid);
            return handler;
        }
        if (type == MachineContent.SCAFFOLDER_MENU_TYPE) {
            // Scaffold (0) + extract-only output (1) + tissue sample (2, limit 1).
            MachineItemStackHandler handler = new MachineItemStackHandler(3);
            handler.setValidator(0, ScaffolderRecipes::isItemStackValidScaffold);
            handler.setValidator(2, ScaffolderRecipes::isValidInput);
            handler.setSlotLimit(2, 1);
            handler.setExtractOnly(1);
            return handler;
        }
        if (type == MachineContent.HARVESTER_MENU_TYPE) {
            // Seed store (0) + three extract-only outputs (1-3).
            MachineItemStackHandler handler = new MachineItemStackHandler(4);
            for (int i = 1; i < 4; i++) {
                handler.setExtractOnly(i);
            }
            return handler;
        }
        if (type == MachineContent.AQUAPONIC_MENU_TYPE) {
            // 3x3 aquarium (0-8, fish only) + three extract-only surplus
            // slots (9-11) — 1:1 with the controller's handler.
            MachineItemStackHandler handler = new MachineItemStackHandler(12);
            for (int i = 0; i < 12; i++) {
                handler.setValidator(i, AquaponicRecipes::isValidInput);
            }
            for (int i = 9; i < 12; i++) {
                handler.setExtractOnly(i);
            }
            return handler;
        }
        MachineItemStackHandler handler = new MachineItemStackHandler(2);
        if (type == MachineContent.BIOMASS_MENU_TYPE) {
            handler.setValidator(0, BiomassRecipes::isValidInput);
            handler.setExtractOnly(1);
        } else if (type == MachineContent.INJECTOR_MENU_TYPE) {
            handler.setValidator(0, InjectorRecipes::isValidInput);
            handler.setExtractOnly(1);
        } else if (type == MachineContent.SHREDDER_MENU_TYPE) {
            handler.setValidator(0, ShredderRecipes::isValidInput);
            handler.setExtractOnly(1);
        } else if (type == MachineContent.PROCESSOR_MENU_TYPE) {
            handler.setValidator(0, ProcessorRecipes::isValidInput);
            handler.setExtractOnly(1);
        } else if (type == MachineContent.COOKER_MENU_TYPE) {
            // Input validation needs the world recipe mirror — the client
            // accepts any input; the server side enforces the food rule.
            handler.setExtractOnly(1);
        } else if (type == MachineContent.FABRICATOR_MENU_TYPE) {
            handler.setValidator(0, s -> !s.isEmpty() && s.is(ContentItems.FILAMENT));
            handler.setExtractOnly(1);
        } else if (type == MachineContent.BIOREACTOR_MENU_TYPE) {
            handler.setValidator(0, BioreactorRecipes::isValidInput);
            handler.setExtractOnly(1);
        } else if (type == MachineContent.COLLECTOR_MENU_TYPE) {
            // The collector GUI shows the 5 extract-only output slots — the
            // client dummy must carry the SAME slot count as the server
            // (a 2-slot dummy would crash on the 5-slot client layout).
            handler = new MachineItemStackHandler(5);
            for (int i = 0; i < 5; i++) {
                handler.setExtractOnly(i);
            }
        } else if (type == MachineContent.OPTIMISER_MENU_TYPE) {
            // Single circuit slot (limit 1; cores > 0).
            handler = new MachineItemStackHandler(1);
            handler.setSlotLimit(0, 1);
            handler.setValidator(0, OptimiserRecipes::isValidInput);
        } else if (type == MachineContent.ALGAEBIOREACTOR_MENU_TYPE) {
            handler.setValidator(0, AlgaeBioreactorRecipes::isValidInput);
            handler.setExtractOnly(1);
        } else if (type == MachineContent.DIFFUSER_MENU_TYPE) {
            // Single nozzle slot (limit 1).
            handler = new MachineItemStackHandler(1);
            handler.setSlotLimit(0, 1);
            handler.setValidator(0, DiffuserHelper::isItemStackValid);
        } else if (type == MachineContent.LIGHT_MENU_TYPE) {
            // Single bulb slot (limit 1).
            handler = new MachineItemStackHandler(1);
            handler.setSlotLimit(0, 1);
            handler.setValidator(0, LightHelper::isItemStackValidBulb);
        } else if (type == MachineContent.SCRUBBER_MENU_TYPE) {
            // Biochar boost slot (0) + a never-filled second slot (1): the
            // scrubber's product is the gas tank, not an item slot.
            handler.setValidator(0, ScrubberRecipes::isBoostInput);
            handler.setExtractOnly(1);
        }
        return handler;
    }

    private MachineMenu(MenuType<?> type, int windowId, Inventory inventory, @Nullable MachineItemStackHandler handler,
        @Nullable MachineBlockEntity machine, boolean clientSide) {
        super(type, windowId);
        this.machine = machine;
        this.clientSide = clientSide;
        this.machineSlotCount = handler != null ? handler.getSlots() : 0;

        if (handler != null) {
            int[][] layout = machine != null ? machine.slotLayout() : clientLayoutFor(type);
            for (int[] spec : layout) {
                addSlot(new Slot(handler, spec[0], spec[1], spec[2], Slot.Section.CONTAINER) {
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        // The handler carries the machine's rules: input
                        // validators reject foreign items, extract-only
                        // output slots reject any insertion.
                        return handler.isItemValid(spec[0], stack);
                    }
                });
            }
        }

        addPlayerSlots(inventory, type);
        addDataSlots(this.data);
    }

    // Client-side slot layout for menus without a block entity: 1:1 with the
    // stable per-machine tables (ModMenus.slotsFor).
    private static int[][] clientLayoutFor(MenuType<?> type) {
        if (type == MachineContent.COLLECTOR_MENU_TYPE) {
            // Stable CollectorTile row: 22/50/78/106/134, y=35.
            return new int[][] {{0, 22, 35}, {1, 50, 35}, {2, 78, 35}, {3, 106, 35}, {4, 134, 35}};
        }
        if (type == MachineContent.OPTIMISER_MENU_TYPE) {
            // Original OptimiserContainer: the circuit cell at (17, 35).
            return new int[][] {{0, 17, 35}};
        }
        if (type == MachineContent.DIFFUSER_MENU_TYPE
            || type == MachineContent.LIGHT_MENU_TYPE
            || type == MachineContent.HYDROPONIC_MENU_TYPE) {
            // Stable ONE_SLOT table (nozzle / bulb / grow-bed medium cells at 17,35).
            return new int[][] {{0, 17, 35}};
        }
        if (type == MachineContent.FABRICATOR_MENU_TYPE) {
            // Stable FabricatorContainer: input (17,35), output cell (123,35)
            // right of the print cell.
            return new int[][] {{0, 17, 35}, {1, 123, 35}};
        }
        if (type == MachineContent.HARVESTER_MENU_TYPE) {
            // Stable HarvesterContainer: seed store (17,35), outputs (52/80/108,35).
            return new int[][] {{0, 17, 35}, {1, 52, 35}, {2, 80, 35}, {3, 108, 35}};
        }
        if (type == MachineContent.SCAFFOLDER_MENU_TYPE) {
            // Stable ScaffolderContainer: scaffold (17,35), output (80,35),
            // tissue sample (80,72).
            return new int[][] {{0, 17, 35}, {1, 80, 35}, {2, 80, 72}};
        }
        if (type == MachineContent.AQUAPONIC_MENU_TYPE) {
            // Stable AquaponicContainer: 3x3 aquarium (13+24x, 26+24y) plus
            // the three surplus cells at (98+24x, 67).
            int[][] slots = new int[12][3];
            int counter = 0;
            for (int y = 0; y < 3; y++) {
                for (int x = 0; x < 3; x++) {
                    slots[counter] = new int[] {counter, 13 + (24 * x), 26 + (24 * y)};
                    counter++;
                }
            }
            for (int x = 0; x < 3; x++) {
                slots[counter] = new int[] {counter, 98 + (24 * x), 67};
                counter++;
            }
            return slots;
        }
        // Stable TWO_SLOT table (biomass/injector/shredder/processor/cooker
        // and the defensive default): input (17,35), output (80,35).
        return new int[][] {{0, 17, 35}, {1, 80, 35}};
    }

        // Player-inventory policy per menu type (stable playerInvFor 1:1):
        // battery = hotbar only at y=162; optimiser/fabricator/scaffolder
        // (185px GUIs) = 104/162; aquaponic (205px GUI) = 124/182; standard
        // = 84/142.
        private void addPlayerSlots(Inventory inventory, MenuType<?> type) {
        boolean battery = type == MachineContent.BATTERY_MENU_TYPE;
        boolean aquaponic = type == MachineContent.AQUAPONIC_MENU_TYPE;
        boolean tall = type == MachineContent.OPTIMISER_MENU_TYPE
            || type == MachineContent.FABRICATOR_MENU_TYPE
            || type == MachineContent.SCAFFOLDER_MENU_TYPE;
        int mainY = aquaponic ? 124 : (tall ? 104 : 84);
        int hotbarY = aquaponic ? 182 : ((battery || tall) ? 162 : 142);
        if (!battery) {
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, mainY + row * 18, Slot.Section.INVENTORY));
                }
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, hotbarY, Slot.Section.HOTBAR));
        }
    }

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            // Client slots hold the merged 32-bit value in the lo slot; the
            // hi data slot reads the upper half of that same slot.
            int raw = clientSide || machine == null
                ? cached[mergedIndexFor(index)]
                : machine.getField(liveFieldIndex(index));
            return splitField(index, raw);
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case DATA_ENERGY_LO -> cached[DATA_ENERGY_LO] = (cached[DATA_ENERGY_LO] & 0xFFFF0000) | (value & 0xFFFF);
                case DATA_ENERGY_HI -> cached[DATA_ENERGY_LO] = (cached[DATA_ENERGY_LO] & 0xFFFF) | ((value & 0xFFFF) << 16);
                case DATA_MAX_ENERGY_LO -> cached[DATA_MAX_ENERGY_LO] = (cached[DATA_MAX_ENERGY_LO] & 0xFFFF0000) | (value & 0xFFFF);
                case DATA_MAX_ENERGY_HI -> cached[DATA_MAX_ENERGY_LO] = (cached[DATA_MAX_ENERGY_LO] & 0xFFFF) | ((value & 0xFFFF) << 16);
                case DATA_FLUID -> cached[DATA_FLUID] = (cached[DATA_FLUID] & 0xFFFF0000) | (value & 0xFFFF);
                case DATA_FLUID_HI -> cached[DATA_FLUID] = (cached[DATA_FLUID] & 0xFFFF) | ((value & 0xFFFF) << 16);
                case DATA_MAX_FLUID -> cached[DATA_MAX_FLUID] = (cached[DATA_MAX_FLUID] & 0xFFFF0000) | (value & 0xFFFF);
                case DATA_MAX_FLUID_HI -> cached[DATA_MAX_FLUID] = (cached[DATA_MAX_FLUID] & 0xFFFF) | ((value & 0xFFFF) << 16);
                case DATA_NUTRIENT -> cached[DATA_NUTRIENT] = (cached[DATA_NUTRIENT] & 0xFFFF0000) | (value & 0xFFFF);
                case DATA_NUTRIENT_HI -> cached[DATA_NUTRIENT] = (cached[DATA_NUTRIENT] & 0xFFFF) | ((value & 0xFFFF) << 16);
                case DATA_MAX_NUTRIENT -> cached[DATA_MAX_NUTRIENT] = (cached[DATA_MAX_NUTRIENT] & 0xFFFF0000) | (value & 0xFFFF);
                case DATA_MAX_NUTRIENT_HI -> cached[DATA_MAX_NUTRIENT] = (cached[DATA_MAX_NUTRIENT] & 0xFFFF) | ((value & 0xFFFF) << 16);
                case DATA_STRUCTURE_CONTROLLER_X_LO -> cached[DATA_STRUCTURE_CONTROLLER_X_LO] = (cached[DATA_STRUCTURE_CONTROLLER_X_LO] & 0xFFFF0000) | (value & 0xFFFF);
                case DATA_STRUCTURE_CONTROLLER_X_HI -> cached[DATA_STRUCTURE_CONTROLLER_X_LO] = (cached[DATA_STRUCTURE_CONTROLLER_X_LO] & 0xFFFF) | ((value & 0xFFFF) << 16);
                case DATA_STRUCTURE_CONTROLLER_Y_LO -> cached[DATA_STRUCTURE_CONTROLLER_Y_LO] = (cached[DATA_STRUCTURE_CONTROLLER_Y_LO] & 0xFFFF0000) | (value & 0xFFFF);
                case DATA_STRUCTURE_CONTROLLER_Y_HI -> cached[DATA_STRUCTURE_CONTROLLER_Y_LO] = (cached[DATA_STRUCTURE_CONTROLLER_Y_LO] & 0xFFFF) | ((value & 0xFFFF) << 16);
                case DATA_STRUCTURE_CONTROLLER_Z_LO -> cached[DATA_STRUCTURE_CONTROLLER_Z_LO] = (cached[DATA_STRUCTURE_CONTROLLER_Z_LO] & 0xFFFF0000) | (value & 0xFFFF);
                case DATA_STRUCTURE_CONTROLLER_Z_HI -> cached[DATA_STRUCTURE_CONTROLLER_Z_LO] = (cached[DATA_STRUCTURE_CONTROLLER_Z_LO] & 0xFFFF) | ((value & 0xFFFF) << 16);
                default -> cached[index] = value & 0xFFFF;
            }
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    // The cached slot that stores the value behind a data slot: hi halves live
    // in the upper 16 bits of their lo counterpart.
    private static int mergedIndexFor(int index) {
        return switch (index) {
            case DATA_ENERGY_HI -> DATA_ENERGY_LO;
            case DATA_MAX_ENERGY_HI -> DATA_MAX_ENERGY_LO;
            case DATA_FLUID_HI -> DATA_FLUID;
            case DATA_MAX_FLUID_HI -> DATA_MAX_FLUID;
            case DATA_NUTRIENT_HI -> DATA_NUTRIENT;
            case DATA_MAX_NUTRIENT_HI -> DATA_MAX_NUTRIENT;
            case DATA_STRUCTURE_CONTROLLER_X_HI -> DATA_STRUCTURE_CONTROLLER_X_LO;
            case DATA_STRUCTURE_CONTROLLER_Y_HI -> DATA_STRUCTURE_CONTROLLER_Y_LO;
            case DATA_STRUCTURE_CONTROLLER_Z_HI -> DATA_STRUCTURE_CONTROLLER_Z_LO;
            default -> index;
        };
    }

    private static int liveFieldIndex(int dataIndex) {
        return switch (dataIndex) {
            case DATA_ENERGY_LO, DATA_ENERGY_HI -> MachineBlockEntity.FIELD_ENERGY;
            case DATA_MAX_ENERGY_LO, DATA_MAX_ENERGY_HI -> MachineBlockEntity.FIELD_MAX_ENERGY;
            case DATA_FLUID, DATA_FLUID_HI -> MachineBlockEntity.FIELD_FLUID;
            case DATA_MAX_FLUID, DATA_MAX_FLUID_HI -> MachineBlockEntity.FIELD_MAX_FLUID;
            case DATA_NUTRIENT, DATA_NUTRIENT_HI -> MachineBlockEntity.FIELD_NUTRIENT;
            case DATA_MAX_NUTRIENT, DATA_MAX_NUTRIENT_HI -> MachineBlockEntity.FIELD_MAX_NUTRIENT;
            case DATA_PROGRESS -> MachineBlockEntity.FIELD_PROGRESS;
            case DATA_MAX_PROGRESS -> MachineBlockEntity.FIELD_MAX_PROGRESS;
            case DATA_TOTAL_INPUT -> MachineBlockEntity.FIELD_TOTAL_INPUT;
            case DATA_TOTAL_OUTPUT -> MachineBlockEntity.FIELD_TOTAL_OUTPUT;
            case DATA_SIDES -> MachineBlockEntity.FIELD_SIDES;
            case DATA_HEAT -> MachineBlockEntity.FIELD_HEAT;
            case DATA_OPT_FLUID -> MachineBlockEntity.FIELD_OPT_FLUID;
            case DATA_OPT_ENERGY -> MachineBlockEntity.FIELD_OPT_ENERGY;
            case DATA_OPT_GAS -> MachineBlockEntity.FIELD_OPT_GAS;
            case DATA_OPT_PROGRESS -> MachineBlockEntity.FIELD_OPT_PROGRESS;
            case DATA_OPT_CORES -> MachineBlockEntity.FIELD_OPT_CORES;
            case DATA_FAB_SELECTION -> MachineBlockEntity.FIELD_FAB_SELECTION;
            case DATA_FAB_PRINTING -> MachineBlockEntity.FIELD_FAB_PRINTING;
            case DATA_FAB_STATUS -> MachineBlockEntity.FIELD_FAB_STATUS;
            case DATA_MULTIBLOCK -> MachineBlockEntity.FIELD_MULTIBLOCK;
            case DATA_FISHOUTPUT -> MachineBlockEntity.FIELD_FISHOUTPUT;
            case DATA_GROWTH_MEDIUM -> MachineBlockEntity.FIELD_GROWTH_MEDIUM;
            case DATA_GROWTH_FLUID -> MachineBlockEntity.FIELD_GROWTH_FLUID;
            case DATA_BOOST_MEDIUM -> MachineBlockEntity.FIELD_BOOST_MEDIUM;
            case DATA_BOOST_FLUID -> MachineBlockEntity.FIELD_BOOST_FLUID;
            case DATA_GROWTH_LIGHT -> MachineBlockEntity.FIELD_GROWTH_LIGHT;
            case DATA_OPT_TARGET_TOTAL -> MachineBlockEntity.FIELD_OPT_TARGET_TOTAL;
            case DATA_OPT_TARGET_ALGAE_BIOREACTOR -> MachineBlockEntity.FIELD_OPT_TARGET_ALGAE_BIOREACTOR;
            case DATA_OPT_TARGET_AQUAPONIC -> MachineBlockEntity.FIELD_OPT_TARGET_AQUAPONIC;
            case DATA_OPT_TARGET_BIOREACTOR -> MachineBlockEntity.FIELD_OPT_TARGET_BIOREACTOR;
            case DATA_OPT_TARGET_FABRICATOR -> MachineBlockEntity.FIELD_OPT_TARGET_FABRICATOR;
            case DATA_OPT_TARGET_INJECTOR -> MachineBlockEntity.FIELD_OPT_TARGET_INJECTOR;
            case DATA_OPT_TARGET_PROCESSOR -> MachineBlockEntity.FIELD_OPT_TARGET_PROCESSOR;
            case DATA_OPT_TARGET_SCAFFOLDER -> MachineBlockEntity.FIELD_OPT_TARGET_SCAFFOLDER;
            case DATA_OPT_TARGET_SCRUBBER -> MachineBlockEntity.FIELD_OPT_TARGET_SCRUBBER;
            case DATA_OPT_TARGET_SHREDDER -> MachineBlockEntity.FIELD_OPT_TARGET_SHREDDER;
            case DATA_STRUCTURE_CONTROLLER_X_LO, DATA_STRUCTURE_CONTROLLER_X_HI -> MachineBlockEntity.FIELD_STRUCTURE_CONTROLLER_X;
            case DATA_STRUCTURE_CONTROLLER_Y_LO, DATA_STRUCTURE_CONTROLLER_Y_HI -> MachineBlockEntity.FIELD_STRUCTURE_CONTROLLER_Y;
            case DATA_STRUCTURE_CONTROLLER_Z_LO, DATA_STRUCTURE_CONTROLLER_Z_HI -> MachineBlockEntity.FIELD_STRUCTURE_CONTROLLER_Z;
            case DATA_STRUCTURE_BASE_ERRORS -> MachineBlockEntity.FIELD_STRUCTURE_BASE_ERRORS;
            case DATA_STRUCTURE_FRAME_ERRORS -> MachineBlockEntity.FIELD_STRUCTURE_FRAME_ERRORS;
            case DATA_STRUCTURE_CONTENTS_ERRORS -> MachineBlockEntity.FIELD_STRUCTURE_CONTENTS_ERRORS;
            case DATA_STRUCTURE_BASE_FIRST -> MachineBlockEntity.FIELD_STRUCTURE_BASE_FIRST;
            case DATA_STRUCTURE_FRAME_FIRST -> MachineBlockEntity.FIELD_STRUCTURE_FRAME_FIRST;
            case DATA_STRUCTURE_CONTENTS_FIRST -> MachineBlockEntity.FIELD_STRUCTURE_CONTENTS_FIRST;
            default -> 0;
        };
    }

    private static int splitField(int dataIndex, int raw) {
        return switch (dataIndex) {
            case DATA_ENERGY_HI, DATA_MAX_ENERGY_HI,
                DATA_FLUID_HI, DATA_MAX_FLUID_HI, DATA_NUTRIENT_HI, DATA_MAX_NUTRIENT_HI,
                DATA_STRUCTURE_CONTROLLER_X_HI, DATA_STRUCTURE_CONTROLLER_Y_HI, DATA_STRUCTURE_CONTROLLER_Z_HI -> (raw >>> 16) & 0xFFFF;
            default -> raw & 0xFFFF;
        };
    }

    private int synced(int loIndex, int hiIndex) {
        return (data.get(hiIndex) << 16) | (data.get(loIndex) & 0xFFFF);
    }

    public int syncedEnergy() {
        return synced(DATA_ENERGY_LO, DATA_ENERGY_HI);
    }

    public int syncedMaxEnergy() {
        return synced(DATA_MAX_ENERGY_LO, DATA_MAX_ENERGY_HI);
    }

    public int syncedFluid() {
        return synced(DATA_FLUID, DATA_FLUID_HI);
    }

    public int syncedMaxFluid() {
        return synced(DATA_MAX_FLUID, DATA_MAX_FLUID_HI);
    }

    public int syncedNutrient() {
        return synced(DATA_NUTRIENT, DATA_NUTRIENT_HI);
    }

    public int syncedMaxNutrient() {
        return synced(DATA_MAX_NUTRIENT, DATA_MAX_NUTRIENT_HI);
    }

    public int syncedProgress() {
        return data.get(DATA_PROGRESS);
    }

    public int syncedMaxProgress() {
        return data.get(DATA_MAX_PROGRESS);
    }

    public int syncedTotalInput() {
        return data.get(DATA_TOTAL_INPUT);
    }

    public int syncedTotalOutput() {
        return data.get(DATA_TOTAL_OUTPUT);
    }

    // beta.113 (batch 5): Aquaponic multiblock GUI state.
    public int syncedMultiblock() {
        return data.get(DATA_MULTIBLOCK);
    }

    public int syncedFishOutput() {
        return data.get(DATA_FISHOUTPUT);
    }

    public int syncedStructureBaseErrors() {
        return data.get(DATA_STRUCTURE_BASE_ERRORS);
    }

    public int syncedStructureFrameErrors() {
        return data.get(DATA_STRUCTURE_FRAME_ERRORS);
    }

    public int syncedStructureContentsErrors() {
        return data.get(DATA_STRUCTURE_CONTENTS_ERRORS);
    }

    public @Nullable BlockPos syncedStructureBaseFirst() {
        return syncedStructureFirst(DATA_STRUCTURE_BASE_FIRST);
    }

    public @Nullable BlockPos syncedStructureFrameFirst() {
        return syncedStructureFirst(DATA_STRUCTURE_FRAME_FIRST);
    }

    public @Nullable BlockPos syncedStructureContentsFirst() {
        return syncedStructureFirst(DATA_STRUCTURE_CONTENTS_FIRST);
    }

    private @Nullable BlockPos syncedStructureFirst(int index) {
        int packed = data.get(index) & 0xFFFF;
        if (packed == 0xFFFF) {
            return null;
        }
        BlockPos controller = new BlockPos(
            synced(DATA_STRUCTURE_CONTROLLER_X_LO, DATA_STRUCTURE_CONTROLLER_X_HI),
            synced(DATA_STRUCTURE_CONTROLLER_Y_LO, DATA_STRUCTURE_CONTROLLER_Y_HI),
            synced(DATA_STRUCTURE_CONTROLLER_Z_LO, DATA_STRUCTURE_CONTROLLER_Z_HI));
        int x = (packed & 0xF) - 4;
        int y = (packed >>> 4) & 0x7;
        int z = ((packed >>> 7) & 0xF) - 4;
        return controller.offset(x, y, z);
    }

    // Hydroponic Grow Bed growth panel: per-factor percentages computed on
    // the server tile (medium/fluid base values, ideal boosts, light total).
    public int syncedGrowthMedium() {
        return data.get(DATA_GROWTH_MEDIUM);
    }

    public int syncedGrowthFluid() {
        return data.get(DATA_GROWTH_FLUID);
    }

    public int syncedBoostMedium() {
        return data.get(DATA_BOOST_MEDIUM);
    }

    public int syncedBoostFluid() {
        return data.get(DATA_BOOST_FLUID);
    }

    public int syncedGrowthLight() {
        return data.get(DATA_GROWTH_LIGHT);
    }

    /** Packed battery side configuration: bit i = BatteryBlockEntity.SIDE_ORDER[i] is an input. */
    public int syncedSides() {
        return data.get(DATA_SIDES);
    }

    // Batch 3: cooker heat + optimiser boost assignment.
    public int syncedHeat() {
        return data.get(DATA_HEAT);
    }

    public int syncedOptFluid() {
        return data.get(DATA_OPT_FLUID);
    }

    public int syncedOptEnergy() {
        return data.get(DATA_OPT_ENERGY);
    }

    public int syncedOptGas() {
        return data.get(DATA_OPT_GAS);
    }

    public int syncedOptProgress() {
        return data.get(DATA_OPT_PROGRESS);
    }

    public int syncedOptCores() {
        return data.get(DATA_OPT_CORES);
    }

    public int syncedOptTargetTotal() {
        return data.get(DATA_OPT_TARGET_TOTAL);
    }

    public int syncedOptTarget(int type) {
        return data.get(DATA_OPT_TARGET_ALGAE_BIOREACTOR + type);
    }

    // Batch 4: fabricator program selection/printing/status.
    public int syncedFabricatorSelection() {
        return data.get(DATA_FAB_SELECTION);
    }

    public boolean syncedFabricatorPrinting() {
        return data.get(DATA_FAB_PRINTING) == 1;
    }

    public int syncedFabricatorStatus() {
        return data.get(DATA_FAB_STATUS);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        // Battery side toggles (12 buttons, 1.12 GuiBatteryHandler protocol);
        // the server menu forwards to the tile, the client predicts nothing.
        if (!clientSide && machine != null && machine.clickMenuButton(id)) {
            return true;
        }
        return super.clickMenuButton(player, id);
    }

    public MachineBlockEntity machine() {
        return machine;
    }

    // Raw data-slot read for the sync tests: the server side must serve the
    // lo/hi split of the live tile value, the client side reassembles it.
    public int rawDataSlot(int index) {
        return data.get(index);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int playerStart = machineSlotCount;
        if (index < playerStart) {
            if (!moveItemStackTo(stack, playerStart, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, 0, playerStart, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (machine == null) {
            return true;
        }
        BlockPos pos = machine.getBlockPos();
        Level level = machine.getLevel();
        return level != null && level.getBlockEntity(pos) == machine
            && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
