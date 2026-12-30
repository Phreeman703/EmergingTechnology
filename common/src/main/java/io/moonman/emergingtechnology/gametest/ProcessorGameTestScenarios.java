package io.moonman.emergingtechnology.gametest;

import io.moonman.emergingtechnology.NbtKeys;
import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;
import io.moonman.emergingtechnology.content.ContentBlocks;
import io.moonman.emergingtechnology.content.ContentItems;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.MachineFluidTank;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.machines.AquaponicHelper;
import io.moonman.emergingtechnology.helpers.machines.CollectorHelper;
import io.moonman.emergingtechnology.helpers.machines.OptimiserHelper;
import io.moonman.emergingtechnology.helpers.machines.SpeakerHelper;
import io.moonman.emergingtechnology.helpers.machines.enums.FabricatorStatusEnum;
import io.moonman.emergingtechnology.machines.MachineBlock;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.machines.algaebioreactor.AlgaeBioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponicport.AquaponicPortBlockEntity;
import io.moonman.emergingtechnology.machines.bioreactor.BioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.collector.CollectorBlock;
import io.moonman.emergingtechnology.machines.collector.CollectorBlockEntity;
import io.moonman.emergingtechnology.machines.cooker.CookerBlockEntity;
import io.moonman.emergingtechnology.machines.diffuser.DiffuserBlockEntity;
import io.moonman.emergingtechnology.machines.fabricator.FabricatorBlockEntity;
import io.moonman.emergingtechnology.machines.harvester.HarvesterBlockEntity;
import io.moonman.emergingtechnology.machines.hydroponic.HydroponicBlockEntity;
import io.moonman.emergingtechnology.machines.light.LightBlock;
import io.moonman.emergingtechnology.machines.light.LightBlockEntity;
import io.moonman.emergingtechnology.machines.optimiser.OptimiserBlockEntity;
import io.moonman.emergingtechnology.machines.processor.ProcessorBlockEntity;
import io.moonman.emergingtechnology.machines.scaffolder.ScaffolderBlockEntity;
import io.moonman.emergingtechnology.machines.scrubber.ScrubberBlock;
import io.moonman.emergingtechnology.machines.scrubber.ScrubberBlockEntity;
import io.moonman.emergingtechnology.machines.shredder.ShredderBlockEntity;
import io.moonman.emergingtechnology.machines.speaker.SpeakerBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;
import io.moonman.emergingtechnology.recipes.CookerRecipes;
import io.moonman.emergingtechnology.recipes.FabricatorRecipe;
import io.moonman.emergingtechnology.recipes.FabricatorRecipes;
import io.moonman.emergingtechnology.recipes.RecipeInputs;
import io.moonman.emergingtechnology.recipes.view.MachineDisplayRecipeFactory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.phys.AABB;

import org.jspecify.annotations.Nullable;

// Batch 3 (processors) scenarios: shredder/processor/cooker production cycles,
// the collector biome guard + HAS_ITEMS blockstate switch, the optimiser boost
// push to a surrounding machine, and the processor water NBT round trip
// (including the stable "FluidHandler" tag shape).
public final class ProcessorGameTestScenarios {

    private static final String DIAG_WATER = " water=";
    private static final String DIAG_PROGRESS = " progress=";

    // One shredder operation: energy paid, plant input consumed, one shredded
    // plant produced into the extract-only output slot.
    public static void verifyShredderCycle(GameTestHelper helper, ShredderBlockEntity machine) {
        ItemStack output = machine.getOutputStack();
        if (output.isEmpty() || !output.is(ContentItems.SHREDDED_PLANT) || output.getCount() != 1) {
            helper.fail("Shredder cycle must produce exactly one shredded plant");
            return;
        }
        if (!machine.getInputStack().isEmpty()) {
            helper.fail("The shredded input must be consumed from the input slot");
            return;
        }
        if (machine.getEnergy() >= machine.energyStorage().getCapacity()) {
            helper.fail("Shredder cycle must consume energy");
            return;
        }
        helper.succeed();
    }

    // One processor operation: 4 shredded plants + water + energy -> one
    // bioplastic block.
    public static void verifyProcessorCycle(GameTestHelper helper, ProcessorBlockEntity machine) {
        ItemStack planned = new ItemStack(ContentBlocks.PLASTIC_BLOCK);
        ItemStack output = machine.getOutputStack();
        if (output.isEmpty() || !output.is(planned.getItem()) || output.getCount() != 1) {
            helper.fail("Processor cycle must produce exactly one bioplastic block (output=" + output
                + DIAG_WATER + machine.getWater() + " energy=" + machine.getEnergy()
                + DIAG_PROGRESS + machine.getProgress() + " input=" + machine.getInputStack() + ")");
            return;
        }
        if (!machine.getInputStack().isEmpty()) {
            helper.fail("The four shredded plants must be consumed from the input slot");
            return;
        }
        if (machine.getWater() >= machine.fluidTanks()[0].getCapacityMb()) {
            helper.fail("Processor cycle must consume water");
            return;
        }
        helper.succeed();
    }

    // Processor water NBT round trip through the real block entity lifecycle,
    // and the save must carry the stable "FluidHandler" tag shape.
    public static void verifyProcessorWaterRoundTrip(GameTestHelper helper, ProcessorBlockEntity machine) {
        int water = machine.getWater();
        if (water <= 0) {
            helper.fail("The processor must hold water before the save");
            return;
        }
        CompoundTag saved = machine.saveWithFullMetadata(helper.getLevel().registryAccess());
        if (!saved.contains(NbtKeys.KEY_FLUID_HANDLER)) {
            helper.fail("The save must carry the stable FluidHandler key");
            return;
        }
        ProcessorBlockEntity restored =
            new ProcessorBlockEntity(machine.getBlockPos(), machine.getBlockState());
        restored.postConstruct();
        restored.loadWithComponents(TagValueInput.create(
            ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), saved));
        if (restored.getWater() != water) {
            helper.fail("Processor water must round-trip without loss");
            return;
        }
        helper.succeed();
    }

    // One solar cooker operation: sunlight heat accumulates to the required
    // threshold, then the edible input cooks over the configured duration —
    // with no fuel and no energy.
    public static void verifyCookerCycle(GameTestHelper helper, CookerBlockEntity machine) {
        ItemStack planned = CookerRecipes.getOutputByItemStack(new ItemStack(Items.BEEF));
        ItemStack output = machine.getOutputStack();
        if (output.isEmpty() || !output.is(planned.getItem())) {
            helper.fail("Cooker cycle must cook the beef input in sunlight (output=" + output
                + " planned=" + planned.getItem() + " heat=" + machine.getHeat()
                + DIAG_PROGRESS + machine.getProgress() + ")");
            return;
        }
        if (!machine.getInputStack().isEmpty()) {
            helper.fail("The cooked beef must be consumed from the input slot");
            return;
        }
        verifyCookerDisplayParity(helper);
        // Sunlight keeps heating: at the cap the cooker simply holds 675K —
        // no "consumption" assertion here (1:1 with the stable cooker).
        helper.succeed();
    }

    private static void verifyCookerDisplayParity(GameTestHelper helper) {
        if (!(helper.getLevel() instanceof ServerLevel level)) {
            helper.fail("Cooker display parity requires a server level");
            return;
        }
        var context = SlotDisplayContext.fromLevel(level);
        var woolTag = level.registryAccess().lookupOrThrow(Registries.ITEM).get(ItemTags.WOOL).orElseThrow();
        var woolIngredient = Ingredient.of(woolTag);
        var wool = RecipeInputs.resolveDisplay(woolIngredient, context);
        if (wool.isEmpty() || wool.stream().anyMatch(stack -> !stack.is(ItemTags.WOOL))) {
            helper.fail("Ingredient display must expand the named wool tag into concrete stacks");
            return;
        }
        var emptyContext = ContextMap.builder().buildAndValidate(SlotDisplayContext.CONTEXT);
        var fallbackWool = RecipeInputs.resolveDisplay(woolIngredient, emptyContext);
        if (fallbackWool.size() != wool.size() || fallbackWool.stream().anyMatch(stack -> !stack.is(ItemTags.WOOL))) {
            helper.fail("Ingredient fallback must preserve a named tag without registry context");
            return;
        }
        for (var holder : level.recipeAccess().getRecipes()) {
            if (holder.value() instanceof SmeltingRecipe recipe && recipe.input().test(new ItemStack(Items.BEEF))) {
                var displays = MachineDisplayRecipeFactory.cookerSmelting(holder, context);
                boolean matches = displays.stream().anyMatch(display ->
                    display.inputs().stream().anyMatch(stack -> stack.is(Items.BEEF))
                        && display.outputs().stream().anyMatch(stack -> stack.is(Items.COOKED_BEEF)));
                if (!matches) {
                    helper.fail("Cooker display path must preserve the beef smelting recipe");
                }
                return;
            }
        }
        helper.fail("Cooker display parity requires the vanilla beef smelting recipe");
    }

    // Waste collector: the GTS world is superflat (plains) — explicitly
    // verify the biome guard blocks passive collection (while the water
    // requirement IS satisfied, so the guard is the only blocker), then the
    // manual-recovery part: a recovered item flips the HAS_ITEMS blockstate
    // and the slots allow automation extraction.
    public static void verifyCollectorGuardAndState(GameTestHelper helper, CollectorBlockEntity machine) {
        BlockPos pos = machine.getBlockPos();
        // Guard precondition: the biome must be unsuitable...
        if (CollectorHelper.isInValidBiome(helper.getLevel(), pos)) {
            helper.fail("The test biome must NOT be an ocean/beach for the guard check");
            return;
        }
        // ...while the water requirement is satisfied: if the biome guard
        // were broken, collection would run — this is the only blocker here.
        if (!CollectorHelper.isFloatingInWater(helper.getLevel(), pos)) {
            helper.fail("The collector must be floating on its 5x5 water ring");
            return;
        }
        for (int i = 0; i < 5; i++) {
            if (!machine.inventory().getStackInSlot(i).isEmpty()) {
                helper.fail("The collector must not fish items outside an ocean biome");
                return;
            }
        }
        // Recovered waste flips the world model to the full variant (the
        // blockstate switch happens in the machine cycle).
        machine.inventory().insertInternal(0, new ItemStack(ContentItems.PLASTIC_WASTE), false);
        machine.cycle();
        if (!machine.getBlockState().getValue(CollectorBlock.HAS_ITEMS)) {
            helper.fail("Recovered items must flip the HAS_ITEMS blockstate");
            return;
        }
        // Automation may extract from the collector slots.
        ItemStack extracted = machine.inventory().extractForAutomation(0, 1, false);
        if (extracted.isEmpty() || !machine.inventory().getStackInSlot(0).isEmpty()) {
            helper.fail("The collector slots must allow automation extraction");
            return;
        }
        helper.succeed();
    }

    // Optimiser boost: the circuit cores are assigned to the progress boost
    // through the 1.12 button protocol, then the REAL machine cycle must
    // build that packet (buildPacket) and push it to the surrounding
    // optimisable machine — no manual packet substitution. The assertion
    // runs inside the scenario (before the shredder's next tick can reset
    // its packet), so the pushed boost is deterministic.
    public static void verifyOptimiserBoost(GameTestHelper helper, OptimiserBlockEntity optimiser,
        ShredderBlockEntity shredder) {
        GameTestBounds.requireAbsolute(helper, optimiser.getBlockPos(), shredder.getBlockPos(),
            optimiser.getBlockPos().relative(Direction.SOUTH));
        if (optimiser.getField(MachineBlockEntity.FIELD_OPT_CORES) != 4) {
            helper.fail("The basic circuit must provide 4 cores");
            return;
        }
        if (optimiser.getField(MachineBlockEntity.FIELD_OPT_PROGRESS) != 2) {
            helper.fail("The two assigned progress boosts must persist");
            return;
        }
        if (!verifyOptimiserTargets(helper, optimiser)) {
            return;
        }
        // The real optimiser cycle: builds the packet from the assigned
        // boosts and pushes it through OptimiserHelper to every surrounding
        // IOptimisable machine.
        optimiser.cycle();
        if (shredder.getPacket().progressModifier != 2) {
            helper.fail("The optimiser cycle must push the assigned progress boost to the shredder (packet progress="
                + shredder.getPacket().progressModifier + ")");
            return;
        }
        if (shredder.getPacket().energyModifier != 0 || shredder.getPacket().fluidModifier != 0) {
            helper.fail("Only the assigned boost types must be non-zero");
            return;
        }
        helper.succeed();
    }

    private static boolean verifyOptimiserTargets(GameTestHelper helper, OptimiserBlockEntity optimiser) {
        helper.setBlock(optimiser.getBlockPos().relative(Direction.SOUTH), MachineContent.DIFFUSER_BLOCK);
        int targetTotal = optimiser.getField(MachineBlockEntity.FIELD_OPT_TARGET_TOTAL);
        if (targetTotal != 1) {
            helper.fail("Only the compatible shredder must be counted as an optimiser target, got " + targetTotal
                + " at " + optimiser.getBlockPos());
            return false;
        }

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        var menuType = MachineContent.menuTypeFor(optimiser);
        if (menuType == null) {
            helper.fail("Optimiser menu type missing");
            return false;
        }
        MachineMenu server = new MachineMenu(menuType, 1, player.getInventory(), optimiser);
        MachineMenu client = new MachineMenu(menuType, 2, player.getInventory());
        client.setData(MachineMenu.DATA_OPT_TARGET_TOTAL,
            server.rawDataSlot(MachineMenu.DATA_OPT_TARGET_TOTAL));
        if (client.syncedOptTargetTotal() != 1) {
            helper.fail("Optimiser target total did not reach the client: " + client.syncedOptTargetTotal());
            return false;
        }

        for (int type = 0; type < OptimiserHelper.TARGET_TYPE_COUNT; type++) {
            int expected = type == OptimiserHelper.TARGET_SHREDDER ? 1 : 0;
            int field = MachineBlockEntity.FIELD_OPT_TARGET_ALGAE_BIOREACTOR + type;
            int data = MachineMenu.DATA_OPT_TARGET_ALGAE_BIOREACTOR + type;
            int actual = optimiser.getField(field);
            int serverValue = server.rawDataSlot(data);
            client.setData(data, serverValue);
            if (actual != expected || serverValue != expected || client.syncedOptTarget(type) != expected) {
                helper.fail("Optimiser target count mismatch at type " + type + ": expected=" + expected
                    + ", tile=" + actual + ", server=" + serverValue + ", client=" + client.syncedOptTarget(type));
                return false;
            }
        }
        return true;
    }

    private ProcessorGameTestScenarios() {
    }

    // Batch 4: one fabricator print — the selected program's output lands in
    // the output slot and the status returns to RUNNING.
    public static void verifyFabricatorCycle(GameTestHelper helper,
        FabricatorBlockEntity machine) {
        FabricatorRecipes.build();
        FabricatorRecipe recipe =
            FabricatorRecipes.getRecipeByIndex(machine.getSelection());
        if (recipe == null) {
            helper.fail("The fabricator program table must contain the selected program");
            return;
        }
        ItemStack output = machine.getOutputStack();
        if (output.isEmpty() || !ItemStack.isSameItemSameComponents(output, recipe.getOutput())) {
            helper.fail("The fabricator must print the selected program output, got " + output
                + " status=" + machine.getStatus() + DIAG_PROGRESS + machine.getProgress());
            return;
        }
        if (machine.getStatus() != FabricatorStatusEnum.RUNNING) {
            helper.fail("The fabricator must report RUNNING after a completed print");
            return;
        }
        helper.succeed();
    }

    // Batch 4: one bioreactor conversion — a syringe becomes its sample;
    // water and energy are consumed. The expected output is looked up from
    // the injected tissue (cow syringe) — the input slot is empty after the
    // completed cycle, so the recipe cannot be looked up from it anymore.
    public static void verifyBioreactorCycle(GameTestHelper helper,
        BioreactorBlockEntity machine) {
        ItemStack expected = new ItemStack(ContentItems.SAMPLE_COW);
        ItemStack output = machine.getOutputStack();
        if (output.isEmpty() || !ItemStack.isSameItemSameComponents(output, expected)) {
            helper.fail("The bioreactor must produce the cow sample, got " + output
                + DIAG_PROGRESS + machine.getProgress() + DIAG_WATER + machine.getWater()
                + " input=" + machine.getInputStack());
            return;
        }
        if (!machine.getInputStack().isEmpty()) {
            helper.fail("The syringe must be consumed from the input slot");
            return;
        }
        if (machine.getWater() >= 10000) {
            helper.fail("The bioreactor must consume water");
            return;
        }
        helper.succeed();
    }

    // Batch 4b: one algae growth cycle — algae + water + CO2 + energy
    // produce two algae (the UV grow light above divides the base time).
    public static void verifyAlgaeBioreactorCycle(GameTestHelper helper,
        AlgaeBioreactorBlockEntity machine) {
        ItemStack expected = new ItemStack(ContentItems.ALGAE, 2);
        ItemStack output = machine.getOutputStack();
        if (output.isEmpty() || !ItemStack.isSameItemSameComponents(output, expected)) {
            helper.fail("The algae bioreactor must produce two algae, got " + output
                + DIAG_PROGRESS + machine.getProgress() + DIAG_WATER + machine.getWater()
                + " gas=" + machine.getGas() + " input=" + machine.getInputStack());
            return;
        }
        if (machine.getWater() >= 5000) {
            helper.fail("The algae bioreactor must consume water");
            return;
        }
        if (machine.getGas() >= 5000) {
            helper.fail("The algae bioreactor must consume CO2");
            return;
        }
        helper.succeed();
    }

    // Batch 4b: the diffuser guard — without a nozzle installed the gas and
    // energy must stay untouched (the boost never fires).
    public static void verifyDiffuserGuards(GameTestHelper helper,
        DiffuserBlockEntity machine) {
        if (machine.getGas() != 10000) {
            helper.fail("The nozzle-less diffuser must not consume gas, got " + machine.getGas());
            return;
        }
        if (machine.energyStorage().getStored() != 5000) {
            helper.fail("The nozzle-less diffuser must not consume energy");
            return;
        }
        helper.succeed();
    }

    // One seeded diffuser cycle: the crop advances exactly once and the
    // precise nozzle consumes exactly one gas dose and one energy dose.
    public static void verifyDiffuserBoost(GameTestHelper helper,
        DiffuserBlockEntity machine,
        BlockPos cropPos) {
        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        snapshot.setInt(AdapterConfigSchema.SECTION_DIFFUSER,
            AdapterConfigSchema.PARAM_DIFFUSER_BASE_BOOST_PROBABILITY, 101);
        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        try {
            machine.cycle(RandomSource.create(42));
        } finally {
            MachineConfig.setAccess(previous);
        }
        BlockState crop = helper.getLevel().getBlockState(helper.absolutePos(cropPos));
        if (!crop.is(Blocks.WHEAT) || crop.getValue(CropBlock.AGE) <= 0
            || machine.getGas() != 9990 || machine.energyStorage().getStored() != 4900) {
            helper.fail("Seeded diffuser cycle mismatch (crop=" + crop + ", gas=" + machine.getGas()
                + ", energy=" + machine.energyStorage().getStored() + ")");
            return;
        }
        helper.succeed();
    }

    // One seeded grow-light cycle: POWERED/BULBTYPE and the single wheat
    // growth step are asserted together, without waiting for random ticks.
    public static void verifyGrowLight(GameTestHelper helper,
        LightBlockEntity light,
        BlockPos lightPos, BlockPos cropPos) {
        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        snapshot.setInt(AdapterConfigSchema.SECTION_GROWLIGHT, "growthPurpleBulbModifier", 101);
        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        try {
            light.cycle(RandomSource.create(43));
        } finally {
            MachineConfig.setAccess(previous);
        }
        BlockState state = helper.getLevel().getBlockState(helper.absolutePos(lightPos));
        BlockState crop = helper.getLevel().getBlockState(helper.absolutePos(cropPos));
        if (!state.getValue(LightBlock.POWERED) || state.getValue(LightBlock.BULBTYPE) != 4
            || !crop.is(Blocks.WHEAT) || crop.getValue(CropBlock.AGE) <= 0) {
            helper.fail("Seeded grow-light cycle mismatch (state=" + state + ", crop=" + crop + ")");
            return;
        }
        helper.succeed();
    }
    // Grow lights consume direct external power and never share it with
    // neighbouring lights.
    public static void verifyLightDirectPower(GameTestHelper helper,
        LightBlockEntity source, LightBlockEntity... targets) {
        if (source.energyStorage().getStored() != 5950) {
            helper.fail("The directly powered grow light must consume 50 E, got "
                + source.energyStorage().getStored());
            return;
        }
        for (int i = 0; i < targets.length; i++) {
            int stored = targets[i].energyStorage().getStored();
            if (stored != 0) {
                helper.fail("Grow light must not transfer energy to horizontal neighbour " + i
                    + " (stored=" + stored + ")");
                return;
            }
        }
        helper.succeed();
    }
    // beta.108 review: SMART_FILL must accept water AND CO2 through the
    // platform fluid adapter (the Forge isFluidValid previously rejected both
    // for the algae bioreactor because fillIndex == SMART_FILL). The platform
    // tests insert through the adapter first and verify both tank contents.
    public static void verifyAlgaeBioreactorSmartFill(GameTestHelper helper,
        AlgaeBioreactorBlockEntity algae) {
        if (algae.fluidTanks()[0].getStoredMb() <= 0) {
            helper.fail("The water tank must accept water through the adapter");
            return;
        }
        if (algae.fluidTanks()[1].getStoredMb() <= 0) {
            helper.fail("The CO2 tank must accept CO2 through the adapter");
            return;
        }
        helper.succeed();
    }



    // Batch 4b review: the machine tank must read the STABLE FluidTank tag
    // ({FluidName, Amount}) — worlds saved by the stable port keep their
    // water/CO2 — and still round-trip its own save format.
    public static void verifyMachineTankLegacyNbt(GameTestHelper helper) {
        MachineFluidTank tank =
            new MachineFluidTank(5000);
        CompoundTag legacy = new CompoundTag();
        legacy.putString(NbtKeys.KEY_FLUID_NAME, ModFluidIds.WATER_PATH);
        legacy.putInt(NbtKeys.KEY_AMOUNT, 1234);
        tank.load(legacy);
        if (tank.getStoredMb() != 1234 || !ModFluidIds.WATER.equals(tank.getFluidId())) {
            helper.fail("Legacy stable tank tag must load, got " + tank.getStoredMb() + " " + tank.getFluidId());
            return;
        }
        tank = new MachineFluidTank(5000);
        CompoundTag legacyCo2 = new CompoundTag();
        legacyCo2.putString(NbtKeys.KEY_FLUID_NAME, ModFluidIds.CARBON_DIOXIDE_PATH);
        legacyCo2.putInt(NbtKeys.KEY_AMOUNT, 5000);
        tank.load(legacyCo2);
        if (!ModFluidIds.CARBON_DIOXIDE.equals(tank.getFluidId())) {
            helper.fail("Legacy bare CO2 path must resolve to the mod fluid, got " + tank.getFluidId());
            return;
        }
        Tag roundTrip = tank.save();
        tank = new MachineFluidTank(5000);
        tank.load(roundTrip);
        if (tank.getStoredMb() != 5000 || !ModFluidIds.CARBON_DIOXIDE.equals(tank.getFluidId())) {
            helper.fail("The tank must round-trip its own save format");
            return;
        }
        helper.succeed();
    }

    // Batch 5: the Tissue Scaffolder — one full cycle turns the scaffold
    // (consumed) + cow sample (kept) into synthetic cow raw.
    public static void verifyScaffolderCycle(GameTestHelper helper, ScaffolderBlockEntity machine) {
        ItemStack output = machine.getOutputStack();
        if (output.isEmpty() || !output.is(ContentItems.SYNTHETIC_COW_RAW)) {
            helper.fail("The scaffolder must produce synthetic cow raw from the cow sample");
            return;
        }
        if (!machine.getScaffoldStack().isEmpty()) {
            helper.fail("The scaffold must be consumed per product");
            return;
        }
        if (machine.getSampleStack().isEmpty()) {
            helper.fail("The tissue sample must stay in the machine (1:1 with the original)");
            return;
        }
        helper.succeed();
    }

    // Batch 5: the Smart Speaker — command parser 1:1 and a non-throwing
    // broadcast on the game test server.
    public static void verifySpeakerCommand(GameTestHelper helper, SpeakerBlockEntity speaker) {
        if (speaker.speakerName == null || speaker.speakerName.isEmpty()) {
            helper.fail("The speaker must carry a random UUID name");
            return;
        }
        if (SpeakerHelper.getCommandIdFromMessage("hello") != 1
            || SpeakerHelper.getCommandIdFromMessage("good morning") != 1
            || SpeakerHelper.getCommandIdFromMessage("yo!!!") != 1) {
            helper.fail("Greeting watchwords must map to command 1");
            return;
        }
        if (SpeakerHelper.getCommandIdFromMessage("buy dirt") != 0) {
            helper.fail("Non-greeting messages must map to command 0");
            return;
        }
        speaker.handleCommand(1);
        helper.succeed();
    }

    // Batch 5: the CO2 Scrubber — the turbine blockstate mirrors the working
    // flag 1:1 with the stable test (spins while water+energy last, stops
    // without energy).
    public static void verifyScrubberTurbineState(GameTestHelper helper, ScrubberBlockEntity scrubber) {
        for (int i = 0; i < 20; i++) {
            scrubber.cycle();
            if (helper.getLevel().getBlockState(scrubber.getBlockPos())
                .getValue(ScrubberBlock.TURBINE) != 1) {
                helper.fail("scrubber turbine must remain enabled while water and energy are available (cycle " + i + ")");
                return;
            }
        }

        scrubber.energyStorage().extract(Integer.MAX_VALUE, false);
        scrubber.cycle();
        if (helper.getLevel().getBlockState(scrubber.getBlockPos())
            .getValue(ScrubberBlock.TURBINE) != 0) {
            helper.fail("scrubber turbine must stop without energy");
            return;
        }
        helper.succeed();
    }

    // Batch 5: a full production cycle — water + energy in, CO2 gas out.
    // Runs the cycle loop synchronously (same style as the stable
    // testScrubberTurbineState) and tops up water/energy like an external
    // network would, so the test stays deterministic and day-independent.
    public static void verifyScrubberProducesGas(GameTestHelper helper, ScrubberBlockEntity scrubber) {
        int safety = 0;
        while (scrubber.getGas() <= 0 && safety < 500) {
            if (scrubber.getWater() < MachineConfig.scrubberWaterBaseUsage()) {
                scrubber.fluidTanks()[0].fill(ModFluidIds.WATER,
                    MachineContent.SCRUBBER_FLUID_CAPACITY, false);
            }
            if (scrubber.getEnergy() < MachineConfig.scrubberEnergyBaseUsage()) {
                scrubber.energyCapabilityView().receive(MachineContent.SCRUBBER_ENERGY_CAPACITY, false);
            }
            scrubber.cycle();
            safety++;
        }
        if (scrubber.getGas() <= 0) {
            helper.fail("the scrubber must produce CO2 while water and energy are available (gas=" + scrubber.getGas()
                + DIAG_WATER + scrubber.getWater() + " energy=" + scrubber.getEnergy() + DIAG_PROGRESS + scrubber.getProgress() + ")");
            return;
        }
        helper.succeed();
    }

    // Batch 5: the Harvester — a mature wheat crop in a horizontal neighbour
    // is broken, the drops are vacuumed (produce into the output slots, seeds
    // into the seed store) and the machine pays the energy cost.
    public static void verifyHarvesterHarvests(GameTestHelper helper, HarvesterBlockEntity harvester, BlockPos cropPos) {
        var cropLeft = helper.getLevel().getBlockState(helper.absolutePos(cropPos));
        String diagnostic = " (crop=" + cropLeft + ", energy=" + harvester.getEnergy()
            + ", seed=" + harvester.inventory().getStackInSlot(0)
            + ", output1=" + harvester.inventory().getStackInSlot(1)
            + ", output2=" + harvester.inventory().getStackInSlot(2)
            + ", output3=" + harvester.inventory().getStackInSlot(3)
            + ", drops=" + helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(cropPos)).inflate(2.0)).stream()
                    .map(entity -> entity.getItem().toString()).toList() + ")";
        if (!cropLeft.isAir()) {
            helper.fail("the mature wheat crop must be broken by the harvester" + diagnostic);
            return;
        }
        ItemStack produce = harvester.inventory().getStackInSlot(1);
        if (produce.isEmpty() || !produce.is(Items.WHEAT)) {
            helper.fail("the harvester must vacuum the wheat produce into its output" + diagnostic);
            return;
        }
        if (harvester.getEnergy() >= MachineContent.HARVESTER_ENERGY_CAPACITY) {
            helper.fail("the harvester must pay the energy cost for the harvest" + diagnostic);
            return;
        }
        helper.succeed();
    }

    public static void verifyHarvesterEnergyTransfer(GameTestHelper helper) {
        BlockPos sourcePos = new BlockPos(0, 0, 0);
        BlockPos targetPos = new BlockPos(1, 0, 0);
        helper.setBlock(sourcePos, MachineContent.HARVESTER_BLOCK);
        helper.setBlock(targetPos, MachineContent.HARVESTER_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(sourcePos)) instanceof HarvesterBlockEntity source)
            || !(helper.getLevel().getBlockEntity(helper.absolutePos(targetPos)) instanceof HarvesterBlockEntity target)) {
            helper.fail("Harvester block entities missing");
            return;
        }
        source.energyStorage().receive(1000, false);
        source.doEnergyTransferProcess();
        int transferRate = MachineConfig.harvesterEnergyTransferRate();
        if (source.getEnergy() != 1000 - transferRate || target.getEnergy() != transferRate) {
            helper.fail("Harvester energy transfer mismatch (rate=" + transferRate
                + ", source=" + source.getEnergy() + ", target=" + target.getEnergy() + ")");
            return;
        }
        target.doEnergyTransferProcess();
        if (source.getEnergy() != 1000 || target.getEnergy() != 0) {
            helper.fail("Harvester reverse energy transfer mismatch (rate=" + transferRate
                + ", source=" + source.getEnergy() + ", target=" + target.getEnergy() + ")");
            return;
        }
        helper.succeed();
    }

    // beta.113 (batch 5): builds the 1:1 stable test aquarium — the 24-cell
    // base (the port slot replaces a base cell), the two glass frame layers
    // with an empty interior, a grow bed beside the port, and finally the
    // controller facing WEST so the whole structure stays inside the positive
    // GTS bounds (controller at (4,0,4), behind = +X, port at (4,0,2)).
    public static void buildAquaponicTestStructure(GameTestHelper helper) {
        GameTestBounds.require(helper, new BlockPos(8, 2, 6));
        BlockPos controllerPos = new BlockPos(4, 0, 4);
        Direction facing = Direction.WEST;
        Direction left = facing.getClockWise();
        Direction right = facing.getCounterClockWise();
        Direction behind = facing.getOpposite();

        for (int i = 0; i < 5; i++) {
            BlockPos row = controllerPos.relative(behind, i);
            if (i > 0) {
                helper.setBlock(row, ContentBlocks.AQUAPONIC_BASE);
            }
            helper.setBlock(row.relative(left, 1), ContentBlocks.AQUAPONIC_BASE);
            helper.setBlock(row.relative(left, 2), ContentBlocks.AQUAPONIC_BASE);
            helper.setBlock(row.relative(right, 1), ContentBlocks.AQUAPONIC_BASE);
            helper.setBlock(row.relative(right, 2), ContentBlocks.AQUAPONIC_BASE);
        }
        for (int h = 1; h < 3; h++) {
            for (int i = 0; i < 5; i++) {
                BlockPos row = controllerPos.relative(behind, i).above(h);
                if (i == 0 || i == 4) {
                    helper.setBlock(row, ContentBlocks.AQUAPONIC_GLASS);
                    helper.setBlock(row.relative(left, 1), ContentBlocks.AQUAPONIC_GLASS);
                    helper.setBlock(row.relative(right, 1), ContentBlocks.AQUAPONIC_GLASS);
                } else {
                    helper.setBlock(row.relative(left, 2), ContentBlocks.AQUAPONIC_GLASS);
                    helper.setBlock(row.relative(right, 2), ContentBlocks.AQUAPONIC_GLASS);
                }
            }
        }
        for (int h = 1; h < 3; h++) {
            for (int i = 1; i < 4; i++) {
                BlockPos row = controllerPos.relative(behind, i).above(h);
                helper.setBlock(row, Blocks.AIR);
                helper.setBlock(row.relative(left, 1), Blocks.AIR);
                helper.setBlock(row.relative(right, 1), Blocks.AIR);
            }
        }

        BlockPos portPos = controllerPos.relative(left, 2);
        BlockPos bedPos = portPos.relative(left);
        helper.setBlock(portPos, MachineContent.AQUAPONIC_PORT_BLOCK);
        helper.setBlock(bedPos, MachineContent.HYDROPONIC_BLOCK);
        helper.setBlock(controllerPos, MachineContent.AQUAPONIC_MACHINE_BLOCK.defaultBlockState()
            .setValue(MachineBlock.FACING, facing));
    }

    // beta.113 (batch 5): the GUI IN/OUT buttons toggle the FISHOUTPUT field
    // through the real clickMenuButton path (the server menu forwards ids 0/1
    // to the tile). Verifies the SERVER state actually changes — the user
    // reported the UI icons switching while the behaviour seemed frozen.
    public static void verifyAquaponicFishOutToggle(GameTestHelper helper) {
        helper.setBlock(new BlockPos(0, 0, 0), MachineContent.AQUAPONIC_MACHINE_BLOCK);
        var tile = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(0, 0, 0)));
        if (!(tile instanceof AquaponicBlockEntity controller)) {
            helper.fail("aquaponic controller block entity was not created on placement");
            return;
        }

        Player player =
            helper.makeMockPlayer(GameType.SURVIVAL);
        var type = MachineContent.menuTypeFor(controller);
        if (type == null) {
            helper.fail("aquaponic controller has no menu type");
            return;
        }
        MachineMenu menu =
            new MachineMenu(type, 1, player.getInventory(), controller);

        if (controller.getField(MachineBlockEntity.FIELD_FISHOUTPUT) != 1) {
            helper.fail("default mode must be OUT (surplus pool)");
            return;
        }

        menu.clickMenuButton(player, 0);
        if (controller.getField(MachineBlockEntity.FIELD_FISHOUTPUT) != 0) {
            helper.fail("button 0 must switch the mode to IN (tank)");
            return;
        }

        menu.clickMenuButton(player, 1);
        if (controller.getField(MachineBlockEntity.FIELD_FISHOUTPUT) != 1) {
            helper.fail("button 1 must switch the mode back to OUT (surplus)");
            return;
        }

        helper.succeed();
    }

    // beta.113 (batch 5): 1:1 with the stable testAquaponicPortClearedOnBreak —
    // breaking a port must not duplicate the controller inventory, and a port
    // whose controller was removed must not pump nutrient into the bed.
    public static void verifyAquaponicPortClearedOnBreak(GameTestHelper helper) {
        buildAquaponicTestStructure(helper);

        BlockPos controllerPos = helper.absolutePos(new BlockPos(4, 0, 4));
        BlockPos portPos = helper.absolutePos(new BlockPos(4, 0, 2));

        var controllerTile = helper.getLevel().getBlockEntity(controllerPos);
        var portTile = helper.getLevel().getBlockEntity(portPos);
        var bedTile = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(4, 0, 1)));
        if (!(controllerTile instanceof AquaponicBlockEntity controller)
            || !(portTile instanceof AquaponicPortBlockEntity port)
            || !(bedTile instanceof HydroponicBlockEntity bed)) {
            helper.fail("aquaponic test block entities were not created");
            return;
        }

        controller.cycle();
        if (!controller.getIsMultiblock()) {
            var state = helper.getLevel().getBlockState(controllerPos);
            helper.fail("aquaponic test structure must be valid: "
                + AquaponicHelper.scanStructureDiagnostic(helper.getLevel(), controllerPos,
                    state.getValue(MachineBlock.FACING)));
            return;
        }

        controller.getItemHandler().setItem(0, new ItemStack(Items.COD));
        helper.getLevel().destroyBlock(port.getBlockPos(), false);
        boolean controllerFishDropped = helper.getLevel()
            .getEntitiesOfClass(ItemEntity.class,
                new AABB(port.getBlockPos()).inflate(2.0))
            .stream()
            .anyMatch(entity -> entity.getItem().is(Items.COD));
        if (controllerFishDropped) {
            helper.fail("breaking an aquaponic port must not duplicate the controller inventory");
            return;
        }

        helper.setBlock(new BlockPos(4, 0, 2), MachineContent.AQUAPONIC_PORT_BLOCK);
        var replacementTile = helper.getLevel().getBlockEntity(portPos);
        if (!(replacementTile instanceof AquaponicPortBlockEntity replacementPort)) {
            helper.fail("replacement aquaponic port was not created");
            return;
        }

        controller.cycle();
        replacementPort.setController(controller);
        controller.getNutrientFluidHandler().fill(ModFluidIds.NUTRIENT, 1000, false);
        helper.getLevel().destroyBlock(controllerPos, false);
        replacementPort.cycle();
        if (bed.getWater() != 0) {
            helper.fail("a port must not pump nutrient from a removed aquaponic controller");
            return;
        }
        helper.succeed();
    }

    // Batch-5 review: fluid generation is proportional to the fish inside —
    // one cycle with three fish (one per species, so breeding never fires:
    // it needs quantity > 1) must produce exactly 3 mB of nutrient.
    public static void verifyAquaponicFluidFromFish(GameTestHelper helper) {
        AquaponicBlockEntity controller =
            placeAquaponicController(helper, new BlockPos(1, 1, 1));
        if (controller == null) {
            return;
        }
        controller.getWaterFluidHandler().fill(ModFluidIds.WATER,
            MachineContent.AQUAPONIC_FLUID_CAPACITY, false);
        controller.energyCapabilityView().receive(MachineContent.AQUAPONIC_ENERGY_CAPACITY, false);
        controller.getItemHandler().setItem(0, new ItemStack(Items.COD));
        controller.getItemHandler().setItem(1, new ItemStack(Items.SALMON));
        controller.getItemHandler().setItem(2, new ItemStack(Items.TROPICAL_FISH));
        controller.cycle();
        int nutrient = controller.getNutrientFluid();
        if (nutrient != 3) {
            helper.fail("one cycle with 3 fish must produce exactly 3 mB of nutrient (got " + nutrient + ")");
            return;
        }
        helper.succeed();
    }

    // Batch-5 review: the old fixed aquaponicFluidGenerated() produced 60 mB
    // per cycle regardless of fish — a fishless controller must produce NO
    // nutrient (water/energy alone generate nothing).
    public static void verifyAquaponicNoFishNoNutrient(GameTestHelper helper) {
        AquaponicBlockEntity controller =
            placeAquaponicController(helper, new BlockPos(1, 1, 1));
        if (controller == null) {
            return;
        }
        controller.getWaterFluidHandler().fill(ModFluidIds.WATER,
            MachineContent.AQUAPONIC_FLUID_CAPACITY, false);
        controller.energyCapabilityView().receive(MachineContent.AQUAPONIC_ENERGY_CAPACITY, false);
        controller.cycle();
        if (controller.getNutrientFluid() != 0) {
            helper.fail("a fishless controller must not produce nutrient (got "
                + controller.getNutrientFluid() + " mB)");
            return;
        }
        helper.succeed();
    }

    // Batch-5 review: automation takes from the surplus-fish pool (9-11) and
    // never from the aquarium slots (0-8); the surplus slots reject insertion.
    public static void verifyAquaponicSurplusAutomation(GameTestHelper helper) {
        AquaponicBlockEntity controller =
            placeAquaponicController(helper, new BlockPos(1, 1, 1));
        if (controller == null) {
            return;
        }
        controller.getItemHandler().setItem(9, new ItemStack(Items.COD, 2));
        controller.getItemHandler().setItem(0, new ItemStack(Items.SALMON, 4));

        ItemStack taken = controller.getItemHandler().extractForAutomation(9, 64, false);
        if (taken.isEmpty() || taken.getCount() != 2) {
            helper.fail("automation must extract surplus fish from slot 9 (got " + taken.getCount() + ")");
            return;
        }
        if (!controller.getItemHandler().extractForAutomation(0, 1, false).isEmpty()) {
            helper.fail("automation must not extract from the aquarium slots");
            return;
        }
        if (controller.getItemHandler().isItemValid(9, new ItemStack(Items.COD))) {
            helper.fail("the surplus slots must reject insertion through the GUI/automation view");
            return;
        }
        helper.succeed();
    }

    // Batch-5 review: automation takes from the harvester output slots (1-3)
    // and never from the seed store (0); the outputs reject insertion so junk
    // cannot block the harvest vacuum.
    public static void verifyHarvesterOutputAutomation(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), MachineContent.HARVESTER_BLOCK);
        var tile = helper.getLevel().getBlockEntity(helper.absolutePos(new BlockPos(1, 1, 1)));
        if (!(tile instanceof HarvesterBlockEntity harvester)) {
            helper.fail("harvester block entity was not created on placement");
            return;
        }
        harvester.inventory().setItem(1, new ItemStack(Items.WHEAT, 5));
        harvester.inventory().setItem(0, new ItemStack(Items.WHEAT_SEEDS, 3));

        ItemStack taken = harvester.inventory().extractForAutomation(1, 64, false);
        if (taken.isEmpty() || taken.getCount() != 5) {
            helper.fail("automation must extract wheat from harvester output slot 1 (got " + taken.getCount() + ")");
            return;
        }
        if (!harvester.inventory().extractForAutomation(0, 1, false).isEmpty()) {
            helper.fail("automation must not extract the seed store");
            return;
        }
        if (harvester.inventory().isItemValid(1, new ItemStack(Items.DIRT))) {
            helper.fail("harvester output slots must reject insertion through the GUI/automation view");
            return;
        }
        helper.succeed();
    }

    // Batch-5 review: the client menu (dummy handler + client layout) must
    // mirror the server menu 1:1 in slot count and coordinates for the
    // batch-5 machines — the dummy once carried a fixed 2-slot layout, which
    // shifted every sync index behind the machine slots.
    public static void verifyMenuLayoutParity(GameTestHelper helper) {
        GameTestBounds.require(helper, new BlockPos(7, 1, 3));
        Player player =
            helper.makeMockPlayer(GameType.SURVIVAL);

        BlockPos[] positions = {
            new BlockPos(1, 1, 1), new BlockPos(3, 1, 1), new BlockPos(5, 1, 1),
            new BlockPos(7, 1, 1), new BlockPos(1, 1, 3)
        };
        MachineBlockEntity[] machines = {
            placeMachine(helper, positions[0], MachineContent.HYDROPONIC_BLOCK),
            placeMachine(helper, positions[1], MachineContent.SCAFFOLDER_BLOCK),
            placeMachine(helper, positions[2], MachineContent.HARVESTER_BLOCK),
            placeMachine(helper, positions[3], MachineContent.AQUAPONIC_MACHINE_BLOCK),
            placeMachine(helper, positions[4], MachineContent.OPTIMISER_BLOCK),
        };
        String[] names = {
            MachineContent.HYDROPONIC_PATH, MachineContent.SCAFFOLDER_PATH, MachineContent.HARVESTER_PATH,
            MachineContent.AQUAPONIC_PATH, MachineContent.OPTIMISER_PATH
        };

        for (int i = 0; i < machines.length; i++) {
            if (machines[i] == null) {
                helper.fail(names[i] + " block entity was not created on placement");
                return;
            }
            var type = MachineContent.menuTypeFor(machines[i]);
            if (type == null) {
                helper.fail(names[i] + " has no menu type");
                return;
            }
            MachineMenu serverMenu =
                new MachineMenu(type, 1, player.getInventory(), machines[i]);
            MachineMenu clientMenu =
                new MachineMenu(type, 2, player.getInventory());

            if (machines[i] instanceof OptimiserBlockEntity
                && (serverMenu.slots.get(0).x != 17 || serverMenu.slots.get(0).y != 35)) {
                helper.fail("Optimiser circuit slot must use the original (17,35) position, got ("
                    + serverMenu.slots.get(0).x + "," + serverMenu.slots.get(0).y + ")");
                return;
            }
            if (clientMenu.slots.size() != serverMenu.slots.size()) {
                helper.fail(names[i] + ": client menu has " + clientMenu.slots.size()
                    + " slots, server menu has " + serverMenu.slots.size());
                return;
            }
            for (int s = 0; s < serverMenu.slots.size(); s++) {
                var serverSlot = serverMenu.slots.get(s);
                var clientSlot = clientMenu.slots.get(s);
                if (serverSlot.x != clientSlot.x || serverSlot.y != clientSlot.y) {
                    helper.fail(names[i] + ": slot " + s + " sits at (" + clientSlot.x + "," + clientSlot.y
                        + ") on the client but (" + serverSlot.x + "," + serverSlot.y + ") on the server");
                    return;
                }
            }
        }
        helper.succeed();
    }

    // The aquaponic menu must reassemble large fluid values and the structure
    // tooltip data, including absolute first-error coordinates.
    public static void verifyFluidHiLoSync(GameTestHelper helper) {
        GameTestBounds.require(helper, new BlockPos(-1, 3, 5));
        AquaponicBlockEntity controller =
            placeAquaponicController(helper, new BlockPos(1, 1, 1));
        if (controller == null) {
            return;
        }
        controller.updateStructureDiagnostic();
        Player player =
            helper.makeMockPlayer(GameType.SURVIVAL);
        var type = MachineContent.menuTypeFor(controller);
        MachineMenu serverMenu =
            new MachineMenu(type, 1, player.getInventory(), controller);
        MachineMenu clientMenu =
            new MachineMenu(type, 2, player.getInventory());

        int maxFluid = MachineContent.AQUAPONIC_FLUID_CAPACITY;
        int lo = maxFluid & 0xFFFF;
        int hi = (maxFluid >>> 16) & 0xFFFF;
        int serverLo = serverMenu.rawDataSlot(MachineMenu.DATA_MAX_FLUID);
        int serverHi = serverMenu.rawDataSlot(MachineMenu.DATA_MAX_FLUID_HI);
        if (serverLo != lo || serverHi != hi) {
            helper.fail("server data must split max fluid hi/lo (got lo=" + serverLo + " hi=" + serverHi
                + ", expected lo=" + lo + " hi=" + hi + ")");
            return;
        }

        clientMenu.setData(MachineMenu.DATA_MAX_FLUID, lo);
        clientMenu.setData(MachineMenu.DATA_MAX_FLUID_HI, hi);
        clientMenu.setData(MachineMenu.DATA_FLUID, 0x1234);
        clientMenu.setData(MachineMenu.DATA_FLUID_HI, 0x0001);
        if (clientMenu.syncedMaxFluid() != maxFluid) {
            helper.fail("client must reassemble the hi/lo max fluid halves (got " + clientMenu.syncedMaxFluid() + ")");
            return;
        }
        if (clientMenu.syncedFluid() != 0x11234) {
            helper.fail("client must reassemble the hi/lo fluid halves (got " + clientMenu.syncedFluid() + ")");
            return;
        }

        for (int index = 0; index < MachineMenu.DATA_COUNT; index++) {
            clientMenu.setData(index, serverMenu.rawDataSlot(index));
        }
        BlockPos controllerPos = controller.getBlockPos();
        Direction facing = controller.getBlockState().getValue(MachineBlock.FACING);
        BlockPos[] expectedFirst = {
            controllerPos.relative(facing.getClockWise(), 1),
            controllerPos.above(),
            null
        };
        int[] expectedErrors = {24, 24, 0};
        int[] actualErrors = {
            clientMenu.syncedStructureBaseErrors(),
            clientMenu.syncedStructureFrameErrors(),
            clientMenu.syncedStructureContentsErrors()
        };
        BlockPos[] actualFirst = {
            clientMenu.syncedStructureBaseFirst(),
            clientMenu.syncedStructureFrameFirst(),
            clientMenu.syncedStructureContentsFirst()
        };
        for (int layer = 0; layer < expectedErrors.length; layer++) {
            boolean positionMatches = expectedFirst[layer] == null
                ? actualFirst[layer] == null
                : expectedFirst[layer].equals(actualFirst[layer]);
            if (actualErrors[layer] != expectedErrors[layer] || !positionMatches) {
                helper.fail("Aquaponic structure tooltip sync mismatch at layer " + layer
                    + ": expected errors=" + expectedErrors[layer] + " first=" + expectedFirst[layer]
                    + ", actual errors=" + actualErrors[layer] + " first=" + actualFirst[layer]);
                return;
            }
        }
        helper.succeed();
    }

    private static @Nullable AquaponicBlockEntity placeAquaponicController(
        GameTestHelper helper, BlockPos pos) {
        var tile = placeMachine(helper, pos, MachineContent.AQUAPONIC_MACHINE_BLOCK);
        if (!(tile instanceof AquaponicBlockEntity controller)) {
            helper.fail("aquaponic controller block entity was not created on placement");
            return null;
        }
        return controller;
    }

    private static MachineBlockEntity placeMachine(GameTestHelper helper, BlockPos pos,
        Block block) {
        helper.setBlock(pos, block);
        return helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof MachineBlockEntity machine
            ? machine
            : null;
    }

    // beta.120: the port forwards the controller's resources to in-mod
    // machine-to-machine pushes — networked energy received at the port
    // charges the controller, and the port exposes the controller's tanks
    // (a Water Filler next to the port fills the controller's water tank).
    public static void verifyAquaponicPortForwardsResources(GameTestHelper helper) {
        buildAquaponicTestStructure(helper);

        BlockPos controllerPos = helper.absolutePos(new BlockPos(4, 0, 4));
        BlockPos portPos = helper.absolutePos(new BlockPos(4, 0, 2));

        var controllerTile = helper.getLevel().getBlockEntity(controllerPos);
        var portTile = helper.getLevel().getBlockEntity(portPos);
        if (!(controllerTile instanceof AquaponicBlockEntity controller)
            || !(portTile instanceof AquaponicPortBlockEntity port)) {
            helper.fail("aquaponic test block entities were not created");
            return;
        }

        controller.cycle();
        if (!controller.getIsMultiblock()) {
            var state = helper.getLevel().getBlockState(controllerPos);
            helper.fail("aquaponic test structure must be valid: "
                + AquaponicHelper.scanStructureDiagnostic(helper.getLevel(), controllerPos,
                    state.getValue(MachineBlock.FACING)));
            return;
        }

        // Energy: the port must accept networked energy on the controller's
        // behalf (the energy network walk calls receiveNetworkedEnergy on the
        // neighbouring MachineBlockEntity — the port here).
        int energyBefore = controller.getEnergy();
        int accepted = port.receiveNetworkedEnergy(500);
        if (accepted <= 0 || controller.getEnergy() != energyBefore + accepted) {
            helper.fail("the port must forward networked energy to the controller (accepted " + accepted
                + ", energy " + energyBefore + " -> " + controller.getEnergy() + ")");
            return;
        }

        // Water: the port must expose the controller's tanks to the fill path
        // a Water Filler uses (fluidTanks() + externalFillTankIndex()).
        MachineFluidTank[] tanks = port.fluidTanks();
        if (tanks.length != 2) {
            helper.fail("the port must forward the controller's 2 tanks (got " + tanks.length + ")");
            return;
        }
        int fillIndex = port.externalFillTankIndex();
        if (fillIndex < 0 || fillIndex >= tanks.length) {
            helper.fail("the port must forward the controller's fill tank index (got " + fillIndex + ")");
            return;
        }
        int waterBefore = controller.getWater();
        int filled = tanks[fillIndex].fill(ModFluidIds.WATER, 1000, false);
        if (filled != 1000 || controller.getWater() != waterBefore + filled) {
            helper.fail("water pushed at the port must land in the controller's water tank (filled " + filled
                + ", water " + waterBefore + " -> " + controller.getWater() + ")");
            return;
        }
        helper.succeed();
    }
}
