package io.moonman.emergingtechnology.forge;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.gametest.AdapterGameTestScenarios;
import io.moonman.emergingtechnology.machines.battery.BatteryBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.menu.MachineMenu;
import io.moonman.emergingtechnology.recipes.RecipeInputs;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;

import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.crafting.ingredients.CompoundIngredient;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.gametest.ForgeGameTestHooks;
import net.minecraftforge.gametest.GameTest;
import net.minecraftforge.gametest.GameTestNamespace;
import net.minecraftforge.gametest.GameTestPrefix;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.DeferredRegister;

import org.jspecify.annotations.Nullable;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.toml.TomlParser;
@GameTestNamespace(MachineContent.MOD_ID)
@GameTestPrefix("gametests")
public final class ForgeAdapterGameTests {
    public static final DeferredRegister<Consumer<GameTestHelper>> TEST_FUNCTIONS =
        DeferredRegister.create(Registries.TEST_FUNCTION, MachineContent.MOD_ID);

    static {
        Map<Identifier, ForgeGameTestHooks.TestReference> tests =
            ForgeGameTestHooks.gatherTests(ForgeAdapterGameTests.class, new ForgeAdapterGameTests());
        for (Map.Entry<Identifier, ForgeGameTestHooks.TestReference> entry : tests.entrySet()) {
            TEST_FUNCTIONS.register(entry.getKey().getPath(), entry.getValue()::consumer);
        }
    }

    private ForgeAdapterGameTests() {
    }

    @GameTest
    public void testAdapterBlock(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        // Presence/type check only: the scenario asserts the block itself.
        blockEntityAt(helper, pos);
        AdapterGameTestScenarios.verifyBlock(helper);
    }

    @GameTest
    public void testAdapterItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        InjectorBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifyItemHandlerSimCommitAbort(helper, blockEntity.inventory());
        // The main scenario leaves the input slot occupied; the component
        // round-trip needs an empty machine.
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifyItemComponentRoundTrip(helper, blockEntity.inventory());
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        IItemHandler items = itemCapability(helper, blockEntity);
        ItemStack rest = items.insertItem(0, new ItemStack(MachineContent.FERTILIZER_ITEM, 20), false);
        if (!rest.isEmpty() || blockEntity.inventory().getStackInSlot(0).getCount() != 20) {
            helper.fail("Forge item adapter insert failed");
            return;
        }
        if (items.insertItem(1, new ItemStack(Items.DIAMOND, 4), false).getCount() != 4) {
            helper.fail("Forge item adapter must respect the output slot");
            return;
        }
        helper.succeed();
    }

    @GameTest
    public void testAdapterEnergy(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.BATTERY_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BatteryBlockEntity blockEntity)) {
            helper.fail("Battery block entity missing");
            return;
        }
        AdapterGameTestScenarios.verifyEnergySimCommitAbort(helper, blockEntity.energyStorage());
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, MachineContent.BATTERY_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BatteryBlockEntity resetEntity)) {
            helper.fail("Battery block entity missing after reset");
            return;
        }
        blockEntity = resetEntity;
        IEnergyStorage energy = energyCapability(helper, blockEntity);
        if (energy.receiveEnergy(50_000, true) != 50_000
            || blockEntity.energyStorage().getStored() != 0) {
            helper.fail("Forge energy adapter simulate failed");
            return;
        }
        if (energy.receiveEnergy(50_000, false) != 50_000
            || blockEntity.energyStorage().getStored() != 50_000) {
            helper.fail("Forge energy adapter commit failed");
            return;
        }
        helper.succeed();
    }

    @GameTest
    public void testAdapterFluid(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        InjectorBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        if (!ForgeFluids.NUTRIENT_TYPE.get().getDescriptionId().equals("fluid.emergingtechnology.nutrient")
            || !ForgeFluids.CARBON_DIOXIDE_TYPE.get().getDescriptionId()
                .equals("fluid.emergingtechnology.carbondioxide")) {
            helper.fail("Forge fluid types must use their fluid.* translation keys");
            return;
        }
        AdapterGameTestScenarios.verifyFluidSimCommitAbort(helper, blockEntity.fluidTanks()[1]);
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        IFluidHandler tank = fluidCapability(helper, blockEntity);
        int filled = tank.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        if (filled != 1000 || blockEntity.getWater() != 1000) {
            helper.fail("Forge injector water input failed");
            return;
        }
        blockEntity.fillNutrient(1000);
        FluidStack drained = tank.drain(400, IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount() != 400 || blockEntity.getNutrientFluid() != 600 || blockEntity.getWater() != 1000) {
            helper.fail("Forge injector nutrient output must use the output tank");
            return;
        }
        FluidStack all = tank.drain(1000, IFluidHandler.FluidAction.EXECUTE);
        if (all.getAmount() != 600 || blockEntity.getNutrientFluid() != 0 || blockEntity.getWater() != 1000) {
            helper.fail("Forge injector full nutrient drain failed");
            return;
        }
        helper.succeed();
    }

    @GameTest
    public void testAdapterConfigRanges(GameTestHelper helper) {
        AdapterGameTestScenarios.verifyConfigRanges(helper);
    }

    @GameTest
    public void testAdapterConfigFile(GameTestHelper helper) {
        MultiloaderConfigSchema.MultiloaderConfig previous = ForgeConfigAdapter.currentValues();
        Path path = null;
        try {
            path = Files.createTempFile("emergingtechnology-forge-config-", ".toml");
            Files.writeString(path, """
                [boosts.dirt]
                wheatAddedProbability = 37
                [biomass]
                disabled = true
                [syntheticfood]
                chickenHungerSaturation = 2.5
                """);
            CommentedConfig config = new TomlParser().parse(Files.newBufferedReader(path));
            ForgeConfigAdapter.SPEC.acceptConfig(config);
            MultiloaderConfigSchema.MultiloaderConfig values = ForgeConfigAdapter.currentValues();
            if (values.getInt("boosts.dirt", "wheatAddedProbability") != 37
                || !values.getBool(AdapterConfigSchema.SECTION_BIOMASS, AdapterConfigSchema.PARAM_DISABLED)
                || values.getDouble(AdapterConfigSchema.SECTION_SYNTHETIC_FOOD, "chickenHungerSaturation") != 2.5) {
                helper.fail("Forge config reload must apply boost, boolean and double values from the real file");
                return;
            }
            if (config.get(List.of("boosts", "boosts", "dirt", "wheatAddedProbability")) != null) {
                helper.fail("Forge config must not accumulate a second boosts path segment");
                return;
            }
        } catch (Exception error) {
            helper.fail("Forge config file test failed: " + error);
            return;
        } finally {
            ForgeConfigAdapter.SPEC.acceptConfig(snapshotAsConfig(previous));
            if (path != null) {
                try {
                    Files.deleteIfExists(path);
                } catch (Exception error) {
                    helper.fail("Forge config test cleanup failed: " + error);
                }
            }
        }
        helper.succeed();
    }

    private static CommentedConfig snapshotAsConfig(MultiloaderConfigSchema.MultiloaderConfig snapshot) {
        CommentedConfig config = CommentedConfig.inMemory();
        for (MultiloaderConfigSchema.IntEntry entry : AdapterConfigSchema.SCHEMA.ints().values()) {
            List<String> path = new ArrayList<>(List.of(entry.section().split("\\.")));
            path.add(entry.key());
            config.set(path, snapshot.getInt(entry.section(), entry.key()));
        }
        for (MultiloaderConfigSchema.BoolEntry entry : AdapterConfigSchema.SCHEMA.bools().values()) {
            List<String> path = new ArrayList<>(List.of(entry.section().split("\\.")));
            path.add(entry.key());
            config.set(path, snapshot.getBool(entry.section(), entry.key()));
        }
        for (MultiloaderConfigSchema.DoubleEntry entry : AdapterConfigSchema.SCHEMA.doubles().values()) {
            List<String> path = new ArrayList<>(List.of(entry.section().split("\\.")));
            path.add(entry.key());
            config.set(path, snapshot.getDouble(entry.section(), entry.key()));
        }
        return config;
    }

    @GameTest
    public void testAdapterIdealGrowthBoosts(GameTestHelper helper) {
        AdapterGameTestScenarios.verifyIdealGrowthBoostConfig(helper);
    }

    @GameTest
    public void testAdapterSurvivalRecipes(GameTestHelper helper) {
        verifyCompoundIngredient(helper);
        AdapterGameTestScenarios.verifySurvivalRecipes(helper);
    }

    private static void verifyCompoundIngredient(GameTestHelper helper) {
        var compound = CompoundIngredient.of(Ingredient.of(Items.BEEF), Ingredient.of(Items.COOKED_BEEF));
        var resolved = RecipeInputs.resolveDisplay(compound, SlotDisplayContext.fromLevel(helper.getLevel()));
        if (resolved.size() != 2
            || resolved.stream().noneMatch(stack -> stack.is(Items.BEEF))
            || resolved.stream().noneMatch(stack -> stack.is(Items.COOKED_BEEF))) {
            helper.fail("Custom compound ingredient must resolve both children: " + resolved);
        }
    }

    @GameTest
    public void testAdapterSaveLoad(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.INJECTOR_BLOCK);
        InjectorBlockEntity blockEntity = blockEntityAt(helper, pos);
        if (blockEntity == null) {
            return;
        }
        AdapterGameTestScenarios.verifySaveLoad(helper, blockEntity);
    }

    @GameTest
    public void testAdapterMenu(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.BATTERY_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof BatteryBlockEntity blockEntity)) {
            helper.fail("Battery block entity missing");
            return;
        }
        blockEntity.energyStorage().setStored(100_000);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        MachineMenu menu = new MachineMenu(
            ForgePlatform.batteryMenuType(), 1, player.getInventory(), blockEntity);
        AdapterGameTestScenarios.verifyMenuData(helper, menu);
        AdapterGameTestScenarios.verifyMenuClientSync(helper, ForgePlatform.batteryMenuType());
    }

    private static @Nullable InjectorBlockEntity blockEntityAt(GameTestHelper helper, BlockPos pos) {
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof InjectorBlockEntity blockEntity)) {
            helper.fail("Adapter test block entity missing");
            return null;
        }
        return blockEntity;
    }

    private static IItemHandler itemCapability(GameTestHelper helper, InjectorBlockEntity blockEntity) {
        IItemHandler handler = blockEntity.getCapability(ForgeCapabilities.ITEM_HANDLER, Direction.UP).resolve().orElse(null);
        if (handler == null) {
            helper.fail("Item capability missing");
            return null;
        }
        return handler;
    }

    private static IEnergyStorage energyCapability(GameTestHelper helper, BatteryBlockEntity blockEntity) {
        IEnergyStorage storage = blockEntity.getCapability(ForgeCapabilities.ENERGY, Direction.NORTH).resolve().orElse(null);
        if (storage == null) {
            helper.fail("Energy capability missing");
            return null;
        }
        return storage;
    }

    private static IFluidHandler fluidCapability(GameTestHelper helper, InjectorBlockEntity blockEntity) {
        IFluidHandler handler = blockEntity.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP).resolve().orElse(null);
        if (handler == null) {
            helper.fail("Fluid capability missing");
            return null;
        }
        return handler;
    }
}
