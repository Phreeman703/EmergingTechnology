package io.moonman.emergingtechnology.gametest;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;
import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.item.MachineItemStackHandler;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.machines.biomass.BiomassGeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.harvester.HarvesterBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.machines.shredder.ShredderBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;
import io.moonman.emergingtechnology.recipes.BiomassRecipes;
import io.moonman.emergingtechnology.recipes.InjectorRecipes;
import io.moonman.emergingtechnology.recipes.ShredderRecipes;

import java.util.function.BiFunction;
import java.util.function.LongSupplier;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.storage.TagValueInput;

// Loader-independent machine assertions shared by the forge/neoforge/fabric
// machine tests: full production cycles, the energy network walk (consumer
// machines and foreign tiles through the platform receiver), injector
// chaining, config parameters, save/load and the machine menus.
public final class MachineGameTestScenarios {

    // One full biomass burn (26 ticks with the config defaults) turns one
    // biomass item into biochar and stored energy.
    public static void verifyBiomassFullCycle(GameTestHelper helper, BiomassGeneratorBlockEntity machine) {
        ItemStack output = machine.getOutputStack();
        if (output.isEmpty() || !output.is(MachineContent.BIOCHAR_ITEM) || output.getCount() != 1) {
            helper.fail("Biomass cycle must produce exactly one biochar");
            return;
        }
        if (!machine.getInputStack().isEmpty()) {
            helper.fail("The burned biomass must be consumed from the input slot");
            return;
        }
        if (machine.energyStorage().getStored() <= 0) {
            helper.fail("Biomass cycle must generate energy");
            return;
        }
        helper.succeed();
    }

    // Energy walk: the generator drains fully into the adjacent consumer
    // machine through the common receive hook.
    public static void verifyEnergyPushedToConsumerMachine(GameTestHelper helper,
        BiomassGeneratorBlockEntity generator, InjectorBlockEntity injector) {
        if (generator.energyStorage().getStored() != 0) {
            helper.fail("Generator must push its whole charge into the network");
            return;
        }
        if (injector.getEnergy() <= 0) {
            helper.fail("Adjacent consumer machine must receive the pushed energy");
            return;
        }
        helper.succeed();
    }

    // One full injector operation: fertilizer -> dirt byproduct + nutrient,
    // paid with water and energy over the configured duration.
    public static void verifyInjectorFullCycle(GameTestHelper helper, InjectorBlockEntity machine) {
        ItemStack planned = InjectorRecipes.getOutputByItemStack(new ItemStack(MachineContent.FERTILIZER_ITEM));
        ItemStack output = machine.getOutputStack();
        if (output.isEmpty() || !output.is(planned.getItem())) {
            helper.fail("Injector cycle must produce the recipe output item");
            return;
        }
        if (machine.getNutrientFluid() < MachineConfig.injectorFluidGenerated()
            || !ModFluidIds.NUTRIENT.equals(machine.fluidTanks()[1].getFluidId())) {
            helper.fail("Injector cycle must generate the configured nutrient amount with the nutrient fluid id");
            return;
        }
        if (machine.getWater() >= machine.fluidTanks()[0].getCapacityMb()) {
            helper.fail("Injector cycle must consume water");
            return;
        }
        if (!machine.getInputStack().isEmpty()) {
            helper.fail("The processed fertilizer must be consumed from the input slot");
            return;
        }
        if (machine.getEnergy() >= machine.energyStorage().getCapacity()) {
            helper.fail("Injector cycle must consume energy");
            return;
        }
        helper.succeed();
    }

    public static void verifyInjectorPartialTankGuard(GameTestHelper helper, InjectorBlockEntity machine) {
        MachineFluidTank nutrient = machine.fluidTanks()[machine.externalDrainTankIndex()];
        int initialNutrient = nutrient.getCapacityMb() - MachineConfig.injectorFluidGenerated() + 20;
        nutrient.fill(ModFluidIds.NUTRIENT, initialNutrient, false);
        int initialWater = machine.getWater();
        int initialEnergy = machine.getEnergy();
        int initialItems = machine.getInputStack().getCount();

        machine.cycle();

        if (machine.getNutrientFluid() != initialNutrient || machine.getWater() != initialWater
            || machine.getEnergy() != initialEnergy || machine.getInputStack().getCount() != initialItems
            || machine.getField(MachineBlockEntity.FIELD_PROGRESS) != 0) {
            helper.fail("Injector must wait for the whole nutrient portion: nutrient="
                + machine.getNutrientFluid() + "/" + initialNutrient + ", water=" + machine.getWater()
                + "/" + initialWater + ", energy=" + machine.getEnergy() + "/" + initialEnergy
                + ", items=" + machine.getInputStack().getCount() + "/" + initialItems
                + ", progress=" + machine.getField(MachineBlockEntity.FIELD_PROGRESS));
            return;
        }
        nutrient.drain(initialNutrient, false);
    }

    // Nutrient push: nutrient appears in the adjacent Grow Bed with its fluid
    // id preserved. Two adjacent injectors bounce the charge between their
    // tanks within a single tick, so a second injector is not a stable target
    // to assert on.
    public static void verifyNutrientPushedToConsumer(GameTestHelper helper, MachineFluidTank targetTank) {
        if (targetTank.getStoredMb() <= 0 || !ModFluidIds.NUTRIENT.equals(targetTank.getFluidId())) {
            helper.fail("Adjacent consumer must receive nutrient with its fluid id preserved (amount="
                + targetTank.getStoredMb() + ", fluid=" + targetTank.getFluidId() + ")");
            return;
        }
        helper.succeed();
    }

    // Machine parameters must flow through the platform config binding; on a
    // fresh run directory the live values must equal the schema defaults the
    // config adapters serve.
    public static void verifyMachineConfig(GameTestHelper helper) {
        MultiloaderConfigSchema.MultiloaderConfig defaults =
            new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        if (MachineConfig.biomassEnergyGenerated() != defaults.getInt(AdapterConfigSchema.SECTION_BIOMASS, "energyGenerated")
            || MachineConfig.biomassTimeTaken() != defaults.getInt(AdapterConfigSchema.SECTION_BIOMASS, "timeTaken")
            || MachineConfig.biomassDisabled() != defaults.getBool(AdapterConfigSchema.SECTION_BIOMASS, AdapterConfigSchema.PARAM_DISABLED)
            || MachineConfig.injectorEnergyBaseUsage() != defaults.getInt(AdapterConfigSchema.SECTION_INJECTOR, "energyBaseUsage")
            || MachineConfig.injectorWaterBaseUsage() != defaults.getInt(AdapterConfigSchema.SECTION_INJECTOR, "waterBaseUsage")
            || MachineConfig.injectorFluidGenerated() != defaults.getInt(AdapterConfigSchema.SECTION_INJECTOR, "fluidGenerated")
            || MachineConfig.injectorBaseTimeTaken() != defaults.getInt(AdapterConfigSchema.SECTION_INJECTOR, "baseTimeTaken")
            || MachineConfig.injectorFluidTransferRate() != defaults.getInt(AdapterConfigSchema.SECTION_INJECTOR, "fluidTransferRate")
            || MachineConfig.injectorDisabled() != defaults.getBool(AdapterConfigSchema.SECTION_INJECTOR, AdapterConfigSchema.PARAM_DISABLED)) {
            helper.fail("Machine config values must match the schema defaults");
            return;
        }
        if (!BiomassRecipes.isValidInput(new ItemStack(MachineContent.BIOMASS_ITEM))
            || !InjectorRecipes.isValidInput(new ItemStack(MachineContent.FERTILIZER_ITEM))) {
            helper.fail("Machine recipes must accept their own content items");
            return;
        }
        helper.succeed();
    }

    // Biomass save/load round trip through the real block entity lifecycle.
    // The stable save format (GeneratorTileBase + BiomassGeneratorTile)
    // persists GuiEnergy/EnergyHandler, GuiProgress, UsedInputId and the
    // inventory — all of it must survive the round trip.
    public static void verifyBiomassSaveLoad(GameTestHelper helper, BiomassGeneratorBlockEntity machine) {
        int energy = machine.energyStorage().getStored();
        int progress = machine.getField(MachineBlockEntity.FIELD_PROGRESS);
        if (progress <= 0 || energy <= 0) {
            helper.fail("The biomass machine must have progressed and generated energy before the save");
            return;
        }
        ItemStack input = machine.getInputStack().copy();
        CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
        if (!saved.contains(NbtKeys.KEY_GUI_ENERGY) || !saved.contains(NbtKeys.KEY_ENERGY_HANDLER)) {
            helper.fail("The save must carry the stable energy keys (GuiEnergy + EnergyHandler)");
            return;
        }
        BiomassGeneratorBlockEntity restored =
            new BiomassGeneratorBlockEntity(machine.getBlockPos(), machine.getBlockState());
        restored.postConstruct();
        restored.loadWithComponents(TagValueInput.create(
            ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        if (restored.energyStorage().getStored() != energy
            || restored.getField(MachineBlockEntity.FIELD_PROGRESS) != progress) {
            helper.fail("Saved energy and progress must round-trip without loss");
            return;
        }
        if (!ItemStack.isSameItemSameComponents(restored.getInputStack(), input)
            || restored.getInputStack().getCount() != input.getCount()) {
            helper.fail("Saved inventory must round-trip without loss");
            return;
        }
        helper.succeed();
    }

    // Machine inventories load the bare save shape the machines have always
    // persisted: the "Inventory" child compound holding the "Items" list of
    // typed ItemStackWithSlot entries {Slot, id, count}. The hand-built tag
    // below mimics an old world file byte for byte and goes through the real
    // block entity load path, so any regression of the child key, the list
    // key or the entry codec fails here before it would break worlds saved
    // by older builds.
    public static void verifyMachineInventoryLegacyNbt(GameTestHelper helper) {
        CompoundTag entry = new CompoundTag();
        entry.putByte(NbtKeys.KEY_SLOT, (byte) 0);
        entry.putString(NbtKeys.KEY_ID, MachineContent.MOD_ID + ":" + MachineContent.BIOMASS_ITEM_PATH);
        entry.putInt(NbtKeys.KEY_COUNT, 2);
        CompoundTag overflow = new CompoundTag();
        overflow.putByte(NbtKeys.KEY_SLOT, (byte) 9);
        overflow.putString(NbtKeys.KEY_ID, MachineContent.MOD_ID + ":" + MachineContent.BIOMASS_ITEM_PATH);
        overflow.putInt(NbtKeys.KEY_COUNT, 1);
        ListTag itemList = new ListTag();
        itemList.add(entry);
        itemList.add(overflow);
        CompoundTag inventoryTag = new CompoundTag();
        inventoryTag.put(NbtKeys.KEY_ITEMS, itemList);
        CompoundTag root = new CompoundTag();
        root.put(NbtKeys.KEY_INVENTORY, inventoryTag);

        BiomassGeneratorBlockEntity machine = new BiomassGeneratorBlockEntity(
            new BlockPos(0, 0, 0), MachineContent.BIOMASS_GENERATOR_BLOCK.defaultBlockState());
        machine.postConstruct();
        machine.loadWithComponents(TagValueInput.create(
            ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), root));
        ItemStack restored = machine.getInputStack();
        if (restored.isEmpty() || !restored.is(MachineContent.BIOMASS_ITEM) || restored.getCount() != 2) {
            helper.fail("The legacy Inventory tag must restore biomass x2 into slot 0, got "
                + restored);
            return;
        }
        if (!machine.getOutputStack().isEmpty()) {
            helper.fail("Slot 1 must stay empty; nothing was saved there");
            return;
        }
        helper.succeed();
    }

    // Injector save/load round trip through the real block entity lifecycle.
    public static void verifyInjectorSaveLoad(GameTestHelper helper, InjectorBlockEntity machine) {
        int energy = machine.getEnergy();
        int progress = machine.getField(MachineBlockEntity.FIELD_PROGRESS);
        int water = machine.getWater();
        int nutrient = machine.getNutrientFluid();
        CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
        InjectorBlockEntity restored =
            new InjectorBlockEntity(machine.getBlockPos(), machine.getBlockState());
        restored.postConstruct();
        restored.loadWithComponents(TagValueInput.create(
            ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        if (restored.getEnergy() != energy || restored.getField(MachineBlockEntity.FIELD_PROGRESS) != progress
            || restored.getWater() != water || restored.getNutrientFluid() != nutrient) {
            helper.fail("Injector state must round-trip without loss");
            return;
        }
        helper.succeed();
    }

    // Machine menus: 38 slots on both sides, and the client dummy rebuilds the
    // machine state from the vanilla setData sync (hi/lo energy, fluids,
    // progress).
    public static void verifyMachineMenuData(GameTestHelper helper, MachineMenu serverMenu, MachineMenu clientMenu) {
        if (serverMenu.slots.size() != 38 || clientMenu.slots.size() != 38) {
            helper.fail("Machine menu must expose the machine slots plus the player inventory (38)");
            return;
        }
        int expectedEnergy = 123_456;
        clientMenu.setData(MachineMenu.DATA_ENERGY_LO, expectedEnergy & 0xFFFF);
        clientMenu.setData(MachineMenu.DATA_ENERGY_HI, (expectedEnergy >>> 16) & 0xFFFF);
        if (clientMenu.syncedEnergy() != expectedEnergy) {
            helper.fail("Client menu must reassemble the hi/lo energy split ("
                + clientMenu.syncedEnergy() + ")");
            return;
        }
        clientMenu.setData(MachineMenu.DATA_FLUID, 777);
        clientMenu.setData(MachineMenu.DATA_NUTRIENT, 55);
        clientMenu.setData(MachineMenu.DATA_PROGRESS, 12);
        if (clientMenu.syncedFluid() != 777 || clientMenu.syncedNutrient() != 55 || clientMenu.syncedProgress() != 12) {
            helper.fail("Client menu must sync fluid, nutrient and progress data slots");
            return;
        }
        helper.succeed();
    }

    // Automation extraction through the platform capability/lookup: external
    // pipes may only pull from the extract-only output slots; the input stays
    // under the machine's control, while the player (GUI path = the raw
    // handler) can still take the input item. `externalExtractor` is the
    // platform lookup: (slot, amount) -> extracted count.
    public static void verifyAutomationExtraction(GameTestHelper helper, MachineBlockEntity machine,
        BiFunction<Integer, Integer, Integer> externalExtractor) {
        machine.inventory().insert(0, new ItemStack(MachineContent.BIOMASS_ITEM), false);
        machine.inventory().insertInternal(1, new ItemStack(MachineContent.BIOCHAR_ITEM), false);

        // 1) external extraction from the input slot is denied
        if (externalExtractor.apply(0, 16) != 0) {
            helper.fail("Automation must not extract from the input slot");
            return;
        }
        // 2) external extraction from the output slot works
        if (externalExtractor.apply(1, 16) != 1) {
            helper.fail("Automation must extract the produced output");
            return;
        }
        if (!machine.inventory().getStackInSlot(1).isEmpty()) {
            helper.fail("The extracted output must leave the machine");
            return;
        }
        // 3) the player (GUI path = the raw handler) can still take the input
        ItemStack taken = machine.inventory().extract(0, 1, false);
        if (taken.isEmpty() || !machine.inventory().getStackInSlot(0).isEmpty()) {
            helper.fail("The player must still extract the input item through the GUI");
            return;
        }
        helper.succeed();
    }

    // Stack merge limit for insert(): the merge cap honours the item stack
    // size as well as the slot limit — 10 + 10 ender pearls stay at 16 with
    // a remainder of 4 (the 15.2 machines only carried 64-stack items, so the
    // bug stayed hidden; the base handler serves the later batches too).
    public static void verifyStackMergeInsert(GameTestHelper helper) {
        MachineItemStackHandler handler = new MachineItemStackHandler(1);
        ItemStack rest1 = handler.insert(0, new ItemStack(Items.ENDER_PEARL, 10), false);
        if (!rest1.isEmpty() || handler.getStackInSlot(0).getCount() != 10) {
            helper.fail("The first insert must take all 10 pearls");
            return;
        }
        ItemStack rest2 = handler.insert(0, new ItemStack(Items.ENDER_PEARL, 10), false);
        if (handler.getStackInSlot(0).getCount() != 16 || rest2.getCount() != 4) {
            helper.fail("10 + 10 pearls must cap at the stack size (16) and leave 4");
            return;
        }
        helper.succeed();
    }

    // Stack merge limit for insertInternal() (the machine writing its own
    // product into the output slot) — same cap, same expectation.
    public static void verifyStackMergeInsertInternal(GameTestHelper helper) {
        MachineItemStackHandler handler = new MachineItemStackHandler(1);
        handler.setExtractOnly(0);
        ItemStack rest1 = handler.insertInternal(0, new ItemStack(Items.ENDER_PEARL, 10), false);
        if (!rest1.isEmpty() || handler.getStackInSlot(0).getCount() != 10) {
            helper.fail("The first internal insert must take all 10 pearls");
            return;
        }
        ItemStack rest2 = handler.insertInternal(0, new ItemStack(Items.ENDER_PEARL, 10), false);
        if (handler.getStackInSlot(0).getCount() != 16 || rest2.getCount() != 4) {
            helper.fail("10 + 10 pearls must cap at the stack size (16) and leave 4");
            return;
        }
        helper.succeed();
    }

    // Nested Fabric transactions: an inner commit must NOT survive an outer
    // abort — the automation storage registers its snapshot callbacks on every
    // open nesting level (the 15.1 depth-keyed contract).
    // `nestedInsertCommitThenAbort` performs an insertion inside a committed
    // inner transaction inside an aborted outer one; `nestedExtractCommitThenAbort`
    // does the same with an extraction from the output slot.
    public static void verifyAutomationNestedRollback(GameTestHelper helper, MachineBlockEntity machine,
        Runnable nestedInsertCommitThenAbort, Runnable nestedExtractCommitThenAbort) {
        if (!machine.inventory().getStackInSlot(0).isEmpty()) {
            helper.fail("The input slot must start empty");
            return;
        }
        // 1) insertion: inner commit + outer abort must leave the input empty.
        nestedInsertCommitThenAbort.run();
        if (!machine.inventory().getStackInSlot(0).isEmpty()) {
            helper.fail("An inner-committed insertion must roll back when the outer transaction aborts");
            return;
        }
        // 2) extraction: the produced output is placed, then pulled by an
        //    inner-committed extraction; the outer abort must keep it in place.
        machine.inventory().insertInternal(1, new ItemStack(MachineContent.BIOCHAR_ITEM), false);
        if (machine.inventory().getStackInSlot(1).isEmpty()) {
            helper.fail("The output item must be in place before the nested extraction");
            return;
        }
        nestedExtractCommitThenAbort.run();
        if (machine.inventory().getStackInSlot(1).isEmpty()) {
            helper.fail("An inner-committed extraction must roll back when the outer transaction aborts");
            return;
        }
        helper.succeed();
    }

    // Nested Fabric transactions for energy: an inner-committed insertion
    // must NOT survive an outer abort (same depth-keyed contract as items).
    public static void verifyEnergyNestedRollback(GameTestHelper helper, MachineBlockEntity machine,
        LongSupplier storedAmount, Runnable nestedInsertCommitThenAbort) {
        if (storedAmount.getAsLong() != 0) {
            helper.fail("The machine energy buffer must start empty");
            return;
        }
        nestedInsertCommitThenAbort.run();
        if (storedAmount.getAsLong() != 0) {
            helper.fail("An inner-committed energy insertion must roll back when the outer transaction aborts");
            return;
        }
        helper.succeed();
    }

    private MachineGameTestScenarios() {
    }

    // The BlockEntityType supplier is the world-load construction path
    // (BlockEntity.loadStatic): postConstruct must run there too, or loaded
    // machines lose their change callbacks. Probed through the extract-only
    // slot rule, which only postConstruct installs.
    public static void verifySupplierPostConstruct(GameTestHelper helper) {
        BlockEntityType<?> type = MachineContent.HARVESTER_BLOCK_ENTITY_TYPE;
        BlockEntity blockEntity = type.create(helper.absolutePos(new BlockPos(0, 0, 0)),
            MachineContent.HARVESTER_BLOCK.defaultBlockState());
        if (!(blockEntity instanceof HarvesterBlockEntity harvester)) {
            helper.fail("The block entity supplier must build a HarvesterBlockEntity");
            return;
        }
        ItemStack junk = new ItemStack(Items.DIRT);
        ItemStack rejected = harvester.inventory().insert(1, junk, true);
        if (rejected.getCount() != junk.getCount()) {
            helper.fail("Supplier-built harvester accepted insertion into the extract-only slot 1: postConstruct did not run");
            return;
        }
        helper.succeed();
    }

    // Disabled-policy regression: a disabled machine accepts and processes no
    // input while the block's crafting recipe stays registered; flipping the
    // flag back restores processing. Runs against a scenario config snapshot
    // (no platform config file is touched), fully synchronous so the save /
    // restore of the config access cannot leak into the other tests.
    public static void verifyDisabledRecipePolicy(GameTestHelper helper, ShredderBlockEntity machine) {
        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        snapshot.setBool(AdapterConfigSchema.SECTION_SHREDDER, AdapterConfigSchema.PARAM_DISABLED, true);

        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        try {
            // The machine's crafting recipe must stay registered while it is
            // disabled (the flag gates processing, not crafting).
            boolean recipePresent = false;
            if (helper.getLevel() instanceof ServerLevel serverLevel) {
                for (var holder : serverLevel.recipeAccess().getRecipes()) {
                    if (holder.id().identifier().getPath().equals(MachineContent.SHREDDER_PATH)) {
                        recipePresent = true;
                        break;
                    }
                }
            }
            if (!recipePresent) {
                helper.fail("A disabled machine's crafting recipe must stay registered");
                return;
            }

            // Disabled: the recipe table rejects the input and the machine
            // cannot process it (no output; an item already inside the slot
            // stays there, unprocessed).
            ItemStack cane = new ItemStack(Items.SUGAR_CANE);
            if (ShredderRecipes.isValidInput(cane)) {
                helper.fail("A disabled machine's recipe table must reject inputs");
                return;
            }
            machine.energyCapabilityView().receive(5000, false);
            machine.inventory().insertInternal(0, cane.copy(), false);
            for (int i = 0; i < 40; i++) {
                machine.cycle();
            }
            if (!machine.getOutputStack().isEmpty() || machine.getInputStack().getCount() != 1) {
                helper.fail("A disabled machine must not process its input (output=" + machine.getOutputStack()
                    + ", input=" + machine.getInputStack() + ")");
                return;
            }

            // Re-enabled: the same machine processes the same input again.
            snapshot.setBool(AdapterConfigSchema.SECTION_SHREDDER, AdapterConfigSchema.PARAM_DISABLED, false);
            if (!ShredderRecipes.isValidInput(cane)) {
                helper.fail("Re-enabling the machine must restore its recipe table");
                return;
            }
            for (int i = 0; i < 100; i++) {
                machine.cycle();
            }
            ItemStack output = machine.getOutputStack();
            if (output.isEmpty() || !output.is(ContentItems.SHREDDED_PLANT) || !machine.getInputStack().isEmpty()) {
                helper.fail("Re-enabling the machine must restore processing (output=" + output
                    + ", input=" + machine.getInputStack() + ")");
                return;
            }
        } finally {
            MachineConfig.setAccess(previous);
        }
        helper.succeed();
    }
}
