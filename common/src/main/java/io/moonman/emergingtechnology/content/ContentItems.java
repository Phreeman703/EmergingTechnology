package io.moonman.emergingtechnology.content;


import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.content.items.CircuitItem;
import io.moonman.emergingtechnology.content.items.DrinkItem;
import io.moonman.emergingtechnology.content.items.EmptySyringeItem;
import io.moonman.emergingtechnology.content.items.FoodItem;
import io.moonman.emergingtechnology.content.items.RawMeatItem;
import io.moonman.emergingtechnology.content.items.SampleItem;
import io.moonman.emergingtechnology.content.items.SyringeItem;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.Consumable;

import org.jspecify.annotations.Nullable;

// Batch 1 (base content) items: all simple items plus the BlockItems for the
// ContentBlocks entries. Machine items from MachineContent (biomass/biochar/
// fertilizer) are reused, not duplicated; machine block items arrive with
// their own batches.
//
// INSTANCES ARE CREATED LAZILY (see ContentBlocks): create() runs from the
// platform registration suppliers once the registries are open.
public final class ContentItems {
    private ContentItems() {
    }

    public static final String RED_BULB_PATH = "redbulb";
    public static final String GREEN_BULB_PATH = "greenbulb";
    public static final String BLUE_BULB_PATH = "bluebulb";
    public static final String PURPLE_BULB_PATH = "purplebulb";
    public static final String NOZZLE_COMPONENT_PATH = "nozzlecomponent";
    public static final String NOZZLE_LONG_PATH = "nozzlelong";
    public static final String NOZZLE_SMART_PATH = "nozzlesmart";
    public static final String NOZZLE_PRECISE_PATH = "nozzleprecise";
    public static final String SHREDDED_PLASTIC_PATH = "shreddedplastic";
    public static final String SHREDDED_PLANT_PATH = "shreddedplant";
    public static final String SHREDDED_STARCH_PATH = "shreddedstarch";
    public static final String SHREDDED_PAPER_PATH = "shreddedpaper";
    public static final String PAPER_WASTE_PATH = "paperwaste";
    public static final String PAPER_PULP_PATH = "paperpulp";
    public static final String PLASTIC_WASTE_PATH = "plasticwaste";
    public static final String PLASTIC_ROD_PATH = "plasticrod";
    public static final String PLASTIC_SHEET_PATH = "plasticsheet";
    public static final String FILAMENT_PATH = "filament";
    public static final String PLASTIC_TISSUE_SCAFFOLD_PATH = "plastictissuescaffold";
    public static final String TURBINE_PATH = "turbine";
    public static final String EMPTY_SYRINGE_PATH = "emptysyringe";
    public static final String SYNTHETIC_COW_RAW_PATH = "syntheticcowraw";
    public static final String SYNTHETIC_CHICKEN_RAW_PATH = "syntheticchickenraw";
    public static final String SYNTHETIC_PIG_RAW_PATH = "syntheticpigraw";
    public static final String SYNTHETIC_COW_COOKED_PATH = "syntheticcowcooked";
    public static final String SYNTHETIC_CHICKEN_COOKED_PATH = "syntheticchickencooked";
    public static final String SYNTHETIC_PIG_COOKED_PATH = "syntheticpigcooked";
    public static final String SYNTHETIC_LEATHER_PATH = "syntheticleather";
    public static final String SYNTHETIC_SLIME_PATH = "syntheticslime";
    public static final String SYNTHETIC_SILK_PATH = "syntheticsilk";
    public static final String ALGAE_PATH = "algae";
    public static final String ALGAE_BAR_RAW_PATH = "algaebarraw";
    public static final String ALGAE_BAR_COOKED_PATH = "algaebarcooked";
    public static final String PLASTIC_BOTTLE_PATH = "plasticbottle";
    public static final String DRINK_POWDER_PATH = "drinkpowder";
    public static final String DRINK_PATH = "drink";
    public static final String CIRCUIT_PATH = "circuit";
    public static final String CIRCUIT_BASIC_PATH = "circuitbasic";
    public static final String CIRCUIT_ADVANCED_PATH = "circuitadvanced";
    public static final String CIRCUIT_SUPERIOR_PATH = "circuitsuperior";
    public static final String SYRINGE_COW_PATH = "minecraft_cowsyringe";
    public static final String SYRINGE_CHICKEN_PATH = "minecraft_chickensyringe";
    public static final String SYRINGE_PIG_PATH = "minecraft_pigsyringe";
    public static final String SYRINGE_HORSE_PATH = "minecraft_horsesyringe";
    public static final String SYRINGE_SPIDER_PATH = "minecraft_spidersyringe";
    public static final String SYRINGE_SLIME_PATH = "minecraft_slimesyringe";
    public static final String SYRINGE_ZOMBIE_PATH = "minecraft_zombiesyringe";
    public static final String SAMPLE_COW_PATH = "minecraft_cowsample";
    public static final String SAMPLE_CHICKEN_PATH = "minecraft_chickensample";
    public static final String SAMPLE_PIG_PATH = "minecraft_pigsample";
    public static final String SAMPLE_HORSE_PATH = "minecraft_horsesample";
    public static final String SAMPLE_SPIDER_PATH = "minecraft_spidersample";
    public static final String SAMPLE_SLIME_PATH = "minecraft_slimesample";
    public static final String SAMPLE_ZOMBIE_PATH = "minecraft_zombiesample";

    // Instances (created in create(); read only at registration/runtime).
    public static Item RED_BULB;
    public static Item GREEN_BULB;
    public static Item BLUE_BULB;
    public static Item PURPLE_BULB;
    public static Item NOZZLE_COMPONENT;
    public static Item NOZZLE_LONG;
    public static Item NOZZLE_SMART;
    public static Item NOZZLE_PRECISE;
    public static Item SHREDDED_PLASTIC;
    public static Item SHREDDED_PLANT;
    public static Item SHREDDED_STARCH;
    public static Item SHREDDED_PAPER;
    public static Item PAPER_WASTE;
    public static Item PAPER_PULP;
    public static Item PLASTIC_WASTE;
    public static Item PLASTIC_ROD;
    public static Item PLASTIC_SHEET;
    public static Item FILAMENT;
    public static Item PLASTIC_TISSUE_SCAFFOLD;
    public static Item TURBINE;
    public static Item EMPTY_SYRINGE;
    public static Item SYNTHETIC_COW_RAW;
    public static Item SYNTHETIC_CHICKEN_RAW;
    public static Item SYNTHETIC_PIG_RAW;
    public static Item SYNTHETIC_COW_COOKED;
    public static Item SYNTHETIC_CHICKEN_COOKED;
    public static Item SYNTHETIC_PIG_COOKED;
    public static Item SYNTHETIC_LEATHER;
    public static Item SYNTHETIC_SLIME;
    public static Item SYNTHETIC_SILK;
    public static Item ALGAE;
    public static Item ALGAE_BAR_RAW;
    public static Item ALGAE_BAR_COOKED;
    public static Item PLASTIC_BOTTLE;
    public static Item DRINK_POWDER;
    public static Item DRINK;
    public static Item CIRCUIT;
    public static CircuitItem CIRCUIT_BASIC;
    public static CircuitItem CIRCUIT_ADVANCED;
    public static CircuitItem CIRCUIT_SUPERIOR;
    public static Item SYRINGE_COW;
    public static Item SYRINGE_CHICKEN;
    public static Item SYRINGE_PIG;
    public static Item SYRINGE_HORSE;
    public static Item SYRINGE_SPIDER;
    public static Item SYRINGE_SLIME;
    public static Item SYRINGE_ZOMBIE;
    public static Item SAMPLE_COW;
    public static Item SAMPLE_CHICKEN;
    public static Item SAMPLE_PIG;
    public static Item SAMPLE_HORSE;
    public static Item SAMPLE_SPIDER;
    public static Item SAMPLE_SLIME;
    public static Item SAMPLE_ZOMBIE;

    private static @Nullable List<ItemEntry> ITEMS;
    private static @Nullable List<Item> CREATIVE_ORDER;

    public static synchronized void create() {
        if (ITEMS != null) {
            return;
        }
        ContentBlocks.create();

        RED_BULB = new Item(props(RED_BULB_PATH));
        GREEN_BULB = new Item(props(GREEN_BULB_PATH));
        BLUE_BULB = new Item(props(BLUE_BULB_PATH));
        PURPLE_BULB = new Item(props(PURPLE_BULB_PATH));
        NOZZLE_COMPONENT = new Item(props(NOZZLE_COMPONENT_PATH));
        NOZZLE_LONG = new Item(props(NOZZLE_LONG_PATH));
        NOZZLE_SMART = new Item(props(NOZZLE_SMART_PATH));
        NOZZLE_PRECISE = new Item(props(NOZZLE_PRECISE_PATH));
        SHREDDED_PLASTIC = new Item(props(SHREDDED_PLASTIC_PATH));
        SHREDDED_PLANT = MachineHooks.SHREDDED_PLANT_ITEM_FACTORY.apply(props(SHREDDED_PLANT_PATH));
        SHREDDED_STARCH = new Item(props(SHREDDED_STARCH_PATH));
        SHREDDED_PAPER = new Item(props(SHREDDED_PAPER_PATH));
        PAPER_WASTE = new Item(props(PAPER_WASTE_PATH));
        PAPER_PULP = new Item(props(PAPER_PULP_PATH));
        PLASTIC_WASTE = new Item(props(PLASTIC_WASTE_PATH));
        PLASTIC_ROD = new Item(props(PLASTIC_ROD_PATH));
        PLASTIC_SHEET = new Item(props(PLASTIC_SHEET_PATH));
        FILAMENT = new Item(props(FILAMENT_PATH));
        PLASTIC_TISSUE_SCAFFOLD = new Item(props(PLASTIC_TISSUE_SCAFFOLD_PATH));
        TURBINE = new Item(props(TURBINE_PATH));
        EMPTY_SYRINGE = new EmptySyringeItem(props(EMPTY_SYRINGE_PATH));
        // Raw synthetic meat is deliberately NOT edible (stable behaviour).
        SYNTHETIC_COW_RAW = new RawMeatItem(props(SYNTHETIC_COW_RAW_PATH), "minecraft:cow");
        SYNTHETIC_CHICKEN_RAW = new RawMeatItem(props(SYNTHETIC_CHICKEN_RAW_PATH), "minecraft:chicken");
        SYNTHETIC_PIG_RAW = new RawMeatItem(props(SYNTHETIC_PIG_RAW_PATH), "minecraft:pig");
        // Cooked food: baked defaults only drive edibility/animation; real
        // values are read from MachineConfig at eat time.
        SYNTHETIC_COW_COOKED = new FoodItem(foodProps(SYNTHETIC_COW_COOKED_PATH, 7, 1.82F),
            MachineConfig::syntheticBeefHunger, MachineConfig::syntheticBeefSaturation);
        SYNTHETIC_CHICKEN_COOKED = new FoodItem(foodProps(SYNTHETIC_CHICKEN_COOKED_PATH, 6, 1.66F),
            MachineConfig::syntheticChickenHunger, MachineConfig::syntheticChickenSaturation);
        SYNTHETIC_PIG_COOKED = new FoodItem(foodProps(SYNTHETIC_PIG_COOKED_PATH, 7, 1.82F),
            MachineConfig::syntheticPorkchopHunger, MachineConfig::syntheticPorkchopSaturation);
        ALGAE_BAR_COOKED = new FoodItem(foodProps(ALGAE_BAR_COOKED_PATH, 5, 1.28F),
            MachineConfig::syntheticAlgaeHunger, MachineConfig::syntheticAlgaeSaturation);
        SYNTHETIC_LEATHER = new Item(props(SYNTHETIC_LEATHER_PATH));
        SYNTHETIC_SLIME = new Item(props(SYNTHETIC_SLIME_PATH));
        SYNTHETIC_SILK = new Item(props(SYNTHETIC_SILK_PATH));
        ALGAE = new Item(props(ALGAE_PATH));
        ALGAE_BAR_RAW = new Item(props(ALGAE_BAR_RAW_PATH));
        PLASTIC_BOTTLE = new Item(props(PLASTIC_BOTTLE_PATH));
        DRINK_POWDER = new Item(props(DRINK_POWDER_PATH));
        DRINK = new DrinkItem(drinkProps(DRINK_PATH),
            MachineConfig::syntheticDrinkHunger, MachineConfig::syntheticDrinkSaturation,
            () -> ContentItems.PLASTIC_BOTTLE);
        // Circuit cores feed the Optimiser boost logic (stable CircuitBasic 4,
        // CircuitAdvanced 8, CircuitSuperior 16).
        CIRCUIT = new Item(props(CIRCUIT_PATH));
        CIRCUIT_BASIC = new CircuitItem(props(CIRCUIT_BASIC_PATH), 4);
        CIRCUIT_ADVANCED = new CircuitItem(props(CIRCUIT_ADVANCED_PATH), 8);
        CIRCUIT_SUPERIOR = new CircuitItem(props(CIRCUIT_SUPERIOR_PATH), 16);
        // Tissue syringes/samples: dynamic per-mob items in 1.12, static base
        // tissues here (registry names keep the stable "minecraft_" prefix).
        SYRINGE_COW = new SyringeItem(props(SYRINGE_COW_PATH), "minecraft:cow");
        SYRINGE_CHICKEN = new SyringeItem(props(SYRINGE_CHICKEN_PATH), "minecraft:chicken");
        SYRINGE_PIG = new SyringeItem(props(SYRINGE_PIG_PATH), "minecraft:pig");
        SYRINGE_HORSE = new SyringeItem(props(SYRINGE_HORSE_PATH), "minecraft:horse");
        SYRINGE_SPIDER = new SyringeItem(props(SYRINGE_SPIDER_PATH), "minecraft:spider");
        SYRINGE_SLIME = new SyringeItem(props(SYRINGE_SLIME_PATH), "minecraft:slime");
        SYRINGE_ZOMBIE = new SyringeItem(props(SYRINGE_ZOMBIE_PATH), "minecraft:zombie");
        SAMPLE_COW = new SampleItem(props(SAMPLE_COW_PATH), "minecraft:cow");
        SAMPLE_CHICKEN = new SampleItem(props(SAMPLE_CHICKEN_PATH), "minecraft:chicken");
        SAMPLE_PIG = new SampleItem(props(SAMPLE_PIG_PATH), "minecraft:pig");
        SAMPLE_HORSE = new SampleItem(props(SAMPLE_HORSE_PATH), "minecraft:horse");
        SAMPLE_SPIDER = new SampleItem(props(SAMPLE_SPIDER_PATH), "minecraft:spider");
        SAMPLE_SLIME = new SampleItem(props(SAMPLE_SLIME_PATH), "minecraft:slime");
        SAMPLE_ZOMBIE = new SampleItem(props(SAMPLE_ZOMBIE_PATH), "minecraft:zombie");

        List<ItemEntry> list = new ArrayList<>();
        list.add(new ItemEntry(RED_BULB_PATH, RED_BULB));
        list.add(new ItemEntry(GREEN_BULB_PATH, GREEN_BULB));
        list.add(new ItemEntry(BLUE_BULB_PATH, BLUE_BULB));
        list.add(new ItemEntry(PURPLE_BULB_PATH, PURPLE_BULB));
        list.add(new ItemEntry(NOZZLE_COMPONENT_PATH, NOZZLE_COMPONENT));
        list.add(new ItemEntry(NOZZLE_LONG_PATH, NOZZLE_LONG));
        list.add(new ItemEntry(NOZZLE_SMART_PATH, NOZZLE_SMART));
        list.add(new ItemEntry(NOZZLE_PRECISE_PATH, NOZZLE_PRECISE));
        list.add(new ItemEntry("fertilizer", MachineContent.FERTILIZER_ITEM));
        list.add(new ItemEntry(SHREDDED_PLASTIC_PATH, SHREDDED_PLASTIC));
        list.add(new ItemEntry(SHREDDED_PLANT_PATH, SHREDDED_PLANT));
        list.add(new ItemEntry(SHREDDED_STARCH_PATH, SHREDDED_STARCH));
        list.add(new ItemEntry(SHREDDED_PAPER_PATH, SHREDDED_PAPER));
        list.add(new ItemEntry(PAPER_WASTE_PATH, PAPER_WASTE));
        list.add(new ItemEntry(PAPER_PULP_PATH, PAPER_PULP));
        list.add(new ItemEntry(PLASTIC_WASTE_PATH, PLASTIC_WASTE));
        list.add(new ItemEntry(PLASTIC_ROD_PATH, PLASTIC_ROD));
        list.add(new ItemEntry(PLASTIC_SHEET_PATH, PLASTIC_SHEET));
        list.add(new ItemEntry(FILAMENT_PATH, FILAMENT));
        list.add(new ItemEntry(PLASTIC_TISSUE_SCAFFOLD_PATH, PLASTIC_TISSUE_SCAFFOLD));
        list.add(new ItemEntry(TURBINE_PATH, TURBINE));
        list.add(new ItemEntry(EMPTY_SYRINGE_PATH, EMPTY_SYRINGE));
        list.add(new ItemEntry(SYNTHETIC_COW_RAW_PATH, SYNTHETIC_COW_RAW));
        list.add(new ItemEntry(SYNTHETIC_CHICKEN_RAW_PATH, SYNTHETIC_CHICKEN_RAW));
        list.add(new ItemEntry(SYNTHETIC_PIG_RAW_PATH, SYNTHETIC_PIG_RAW));
        list.add(new ItemEntry(SYNTHETIC_COW_COOKED_PATH, SYNTHETIC_COW_COOKED));
        list.add(new ItemEntry(SYNTHETIC_CHICKEN_COOKED_PATH, SYNTHETIC_CHICKEN_COOKED));
        list.add(new ItemEntry(SYNTHETIC_PIG_COOKED_PATH, SYNTHETIC_PIG_COOKED));
        list.add(new ItemEntry(SYNTHETIC_LEATHER_PATH, SYNTHETIC_LEATHER));
        list.add(new ItemEntry(SYNTHETIC_SLIME_PATH, SYNTHETIC_SLIME));
        list.add(new ItemEntry(SYNTHETIC_SILK_PATH, SYNTHETIC_SILK));
        list.add(new ItemEntry(ALGAE_PATH, ALGAE));
        list.add(new ItemEntry(ALGAE_BAR_RAW_PATH, ALGAE_BAR_RAW));
        list.add(new ItemEntry(ALGAE_BAR_COOKED_PATH, ALGAE_BAR_COOKED));
        list.add(new ItemEntry(PLASTIC_BOTTLE_PATH, PLASTIC_BOTTLE));
        list.add(new ItemEntry(DRINK_POWDER_PATH, DRINK_POWDER));
        list.add(new ItemEntry(DRINK_PATH, DRINK));
        list.add(new ItemEntry("biomass", MachineContent.BIOMASS_ITEM));
        list.add(new ItemEntry("biochar", MachineContent.BIOCHAR_ITEM));
        list.add(new ItemEntry(CIRCUIT_PATH, CIRCUIT));
        list.add(new ItemEntry(CIRCUIT_BASIC_PATH, CIRCUIT_BASIC));
        list.add(new ItemEntry(CIRCUIT_ADVANCED_PATH, CIRCUIT_ADVANCED));
        list.add(new ItemEntry(CIRCUIT_SUPERIOR_PATH, CIRCUIT_SUPERIOR));
        list.add(new ItemEntry(SYRINGE_COW_PATH, SYRINGE_COW));
        list.add(new ItemEntry(SYRINGE_CHICKEN_PATH, SYRINGE_CHICKEN));
        list.add(new ItemEntry(SYRINGE_PIG_PATH, SYRINGE_PIG));
        list.add(new ItemEntry(SYRINGE_HORSE_PATH, SYRINGE_HORSE));
        list.add(new ItemEntry(SYRINGE_SPIDER_PATH, SYRINGE_SPIDER));
        list.add(new ItemEntry(SYRINGE_SLIME_PATH, SYRINGE_SLIME));
        list.add(new ItemEntry(SYRINGE_ZOMBIE_PATH, SYRINGE_ZOMBIE));
        list.add(new ItemEntry(SAMPLE_COW_PATH, SAMPLE_COW));
        list.add(new ItemEntry(SAMPLE_CHICKEN_PATH, SAMPLE_CHICKEN));
        list.add(new ItemEntry(SAMPLE_PIG_PATH, SAMPLE_PIG));
        list.add(new ItemEntry(SAMPLE_HORSE_PATH, SAMPLE_HORSE));
        list.add(new ItemEntry(SAMPLE_SPIDER_PATH, SAMPLE_SPIDER));
        list.add(new ItemEntry(SAMPLE_SLIME_PATH, SAMPLE_SLIME));
        list.add(new ItemEntry(SAMPLE_ZOMBIE_PATH, SAMPLE_ZOMBIE));
        for (ContentBlocks.BlockEntry block : ContentBlocks.entries()) {
            list.add(new ItemEntry(block.path(), new BlockItem(block.block(), props(block.path()))));
        }
        ITEMS = list;

        CREATIVE_ORDER = List.<Item>of(
            RED_BULB, GREEN_BULB, BLUE_BULB, PURPLE_BULB,
            NOZZLE_COMPONENT, NOZZLE_LONG, NOZZLE_SMART, NOZZLE_PRECISE,
            MachineContent.FERTILIZER_ITEM,
            bi(ContentBlocks.AQUAPONIC_BASE_PATH), bi(ContentBlocks.AQUAPONIC_BLOCK_PATH),
            bi(ContentBlocks.AQUAPONIC_GLASS_PATH), bi(ContentBlocks.FRAME_PATH), bi(ContentBlocks.LADDER_PATH),
            SHREDDED_PLASTIC, SHREDDED_PLANT, SHREDDED_STARCH, SHREDDED_PAPER,
            PAPER_WASTE, PAPER_PULP, PLASTIC_WASTE, PLASTIC_ROD, PLASTIC_SHEET, FILAMENT,
            PLASTIC_TISSUE_SCAFFOLD, TURBINE,
            bi(ContentBlocks.PLASTIC_BLOCK_PATH), bi(ContentBlocks.CLEAR_PLASTIC_BLOCK_PATH),
            bi(ContentBlocks.MACHINE_CASE_PATH), bi(ContentBlocks.SHREDDED_PLANT_BLOCK_PATH),
            bi(ContentBlocks.SHREDDED_PLASTIC_BLOCK_PATH), bi(ContentBlocks.SHREDDED_STARCH_BLOCK_PATH),
            EMPTY_SYRINGE,
            SYNTHETIC_COW_RAW, SYNTHETIC_CHICKEN_RAW, SYNTHETIC_PIG_RAW,
            SYNTHETIC_COW_COOKED, SYNTHETIC_CHICKEN_COOKED, SYNTHETIC_PIG_COOKED,
            SYNTHETIC_LEATHER, SYNTHETIC_SLIME, SYNTHETIC_SILK,
            ALGAE, ALGAE_BAR_RAW, ALGAE_BAR_COOKED,
            PLASTIC_BOTTLE, DRINK_POWDER, DRINK,
            MachineContent.BIOMASS_ITEM, MachineContent.BIOCHAR_ITEM,
            MachineContent.BIOMASS_GENERATOR_ITEM, MachineContent.INJECTOR_ITEM,
            // Batch 2-4b machine block items (batch 1 stopped at the injector).
            MachineContent.SOLAR_ITEM, MachineContent.SOLAR_GLASS_MACHINE_ITEM,
            MachineContent.WIND_ITEM, MachineContent.TIDAL_GENERATOR_ITEM,
            MachineContent.PIEZOELECTRIC_ITEM, MachineContent.BATTERY_ITEM,
            MachineContent.SHREDDER_ITEM, MachineContent.PROCESSOR_ITEM,
            MachineContent.COOKER_ITEM, MachineContent.COLLECTOR_ITEM,
            MachineContent.OPTIMISER_ITEM, MachineContent.FABRICATOR_ITEM,
            MachineContent.BIOREACTOR_ITEM, MachineContent.ALGAEBIOREACTOR_ITEM,
            MachineContent.DIFFUSER_ITEM, MachineContent.LIGHT_ITEM,
            MachineContent.FILLER_ITEM, MachineContent.HYDROPONIC_ITEM,
            MachineContent.SCAFFOLDER_ITEM, MachineContent.SPEAKER_ITEM,
            MachineContent.SCRUBBER_ITEM, MachineContent.HARVESTER_ITEM,
            MachineContent.AQUAPONIC_ITEM, MachineContent.AQUAPONIC_PORT_ITEM,
            CIRCUIT, CIRCUIT_BASIC, CIRCUIT_ADVANCED, CIRCUIT_SUPERIOR,
            bi(ContentBlocks.BIOCHAR_BLOCK_PATH), bi(ContentBlocks.TORCH_PATH),
            SYRINGE_COW, SYRINGE_CHICKEN, SYRINGE_PIG, SYRINGE_HORSE, SYRINGE_SPIDER, SYRINGE_SLIME, SYRINGE_ZOMBIE,
            SAMPLE_COW, SAMPLE_CHICKEN, SAMPLE_PIG, SAMPLE_HORSE, SAMPLE_SPIDER, SAMPLE_SLIME, SAMPLE_ZOMBIE,
            bi(ContentBlocks.POLLUTED_DIRT_PATH), bi(ContentBlocks.POLLUTED_GRAVEL_PATH),
            bi(ContentBlocks.POLLUTED_SAND_PATH));
    }

    /** Path list without creating any instances (safe at construct time). */
    public static List<String> itemPaths() {
        return PATHS;
    }

    /** Creates the instances on first call; safe once registries are open. */
    public static synchronized void init() {
        create();
    }

    public static Item instanceByPath(String path) {
        create();
        for (ItemEntry entry : ITEMS) {
            if (entry.path().equals(path)) {
                return entry.item();
            }
        }
        throw new IllegalArgumentException("Unknown ContentItems path: " + path);
    }

    public static List<ItemEntry> entries() {
        create();
        return Collections.unmodifiableList(ITEMS);
    }

    /** Creative tab order (stable ModItems order; machine items join as their
     * batches land). */
    public static List<Item> creativeOrder() {
        create();
        return CREATIVE_ORDER;
    }

    private static Item bi(String path) {
        for (ItemEntry entry : ITEMS) {
            if (entry.path().equals(path)) {
                return entry.item();
            }
        }
        throw new IllegalArgumentException("Unknown ContentItems path: " + path);
    }

    private static Item.Properties props(String path) {
        return new Item.Properties().setId(itemKey(path));
    }

    // Baked default food drives edibility/animation; the APPLIED values are
    // read from MachineConfig at eat time (stable foodProps helper).
    private static Item.Properties foodProps(String path, int nutrition, float saturation) {
        return props(path).food(new FoodProperties(nutrition, saturation, false));
    }

    // DRINK consume animation + baked default food, no crumbs (stable drinkProps).
    private static Item.Properties drinkProps(String path) {
        return props(path).food(new FoodProperties(7, 1.82F, false),
            Consumable.builder()
                .consumeSeconds(1.6F)
                .animation(ItemUseAnimation.DRINK)
                .sound(SoundEvents.GENERIC_DRINK)
                .hasConsumeParticles(false)
                .build());
    }

    private static ResourceKey<Item> itemKey(String path) {
        return ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, path));
    }

    private static final List<String> PATHS = List.of(
        RED_BULB_PATH, GREEN_BULB_PATH, BLUE_BULB_PATH, PURPLE_BULB_PATH,
        NOZZLE_COMPONENT_PATH, NOZZLE_LONG_PATH, NOZZLE_SMART_PATH, NOZZLE_PRECISE_PATH,
        "fertilizer",
        SHREDDED_PLASTIC_PATH, SHREDDED_PLANT_PATH, SHREDDED_STARCH_PATH, SHREDDED_PAPER_PATH,
        PAPER_WASTE_PATH, PAPER_PULP_PATH, PLASTIC_WASTE_PATH, PLASTIC_ROD_PATH, PLASTIC_SHEET_PATH,
        FILAMENT_PATH, PLASTIC_TISSUE_SCAFFOLD_PATH, TURBINE_PATH,
        EMPTY_SYRINGE_PATH,
        SYNTHETIC_COW_RAW_PATH, SYNTHETIC_CHICKEN_RAW_PATH, SYNTHETIC_PIG_RAW_PATH,
        SYNTHETIC_COW_COOKED_PATH, SYNTHETIC_CHICKEN_COOKED_PATH, SYNTHETIC_PIG_COOKED_PATH,
        SYNTHETIC_LEATHER_PATH, SYNTHETIC_SLIME_PATH, SYNTHETIC_SILK_PATH,
        ALGAE_PATH, ALGAE_BAR_RAW_PATH, ALGAE_BAR_COOKED_PATH,
        PLASTIC_BOTTLE_PATH, DRINK_POWDER_PATH, DRINK_PATH,
        "biomass", "biochar",
        CIRCUIT_PATH, CIRCUIT_BASIC_PATH, CIRCUIT_ADVANCED_PATH, CIRCUIT_SUPERIOR_PATH,
        SYRINGE_COW_PATH, SYRINGE_CHICKEN_PATH, SYRINGE_PIG_PATH, SYRINGE_HORSE_PATH,
        SYRINGE_SPIDER_PATH, SYRINGE_SLIME_PATH, SYRINGE_ZOMBIE_PATH,
        SAMPLE_COW_PATH, SAMPLE_CHICKEN_PATH, SAMPLE_PIG_PATH, SAMPLE_HORSE_PATH,
        SAMPLE_SPIDER_PATH, SAMPLE_SLIME_PATH, SAMPLE_ZOMBIE_PATH,
        ContentBlocks.FRAME_PATH, ContentBlocks.LADDER_PATH, ContentBlocks.AQUAPONIC_GLASS_PATH,
        ContentBlocks.AQUAPONIC_BASE_PATH, ContentBlocks.AQUAPONIC_BLOCK_PATH, ContentBlocks.PLASTIC_BLOCK_PATH,
        ContentBlocks.CLEAR_PLASTIC_BLOCK_PATH, ContentBlocks.MACHINE_CASE_PATH,
        ContentBlocks.SHREDDED_PLANT_BLOCK_PATH, ContentBlocks.SHREDDED_PLASTIC_BLOCK_PATH,
        ContentBlocks.SHREDDED_STARCH_BLOCK_PATH, ContentBlocks.BIOCHAR_BLOCK_PATH, ContentBlocks.TORCH_PATH,
        ContentBlocks.POLLUTED_DIRT_PATH, ContentBlocks.POLLUTED_GRAVEL_PATH, ContentBlocks.POLLUTED_SAND_PATH);

    public record ItemEntry(String path, Item item) {
    }
}
