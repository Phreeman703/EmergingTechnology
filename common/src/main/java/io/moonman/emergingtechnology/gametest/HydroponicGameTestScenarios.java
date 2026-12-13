package io.moonman.emergingtechnology.gametest;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.helpers.PlantHelper;
import io.moonman.emergingtechnology.machines.hydroponic.HydroponicBlockEntity;
import io.moonman.emergingtechnology.mixin.BlockBehaviourRandomTickInvoker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

// Hydroponic Grow Bed scenarios use seeded cycles: the real growth and fluid
// paths run synchronously and produce exact state changes on every loader.
public final class HydroponicGameTestScenarios {

    public static void verifyGrowBedCycle(GameTestHelper helper, HydroponicBlockEntity bed) {
        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        RandomSource random = RandomSource.create(44);
        try {
            for (int i = 0; i < 32
                && helper.getLevel().getBlockState(bed.getBlockPos().above()).getValue(CropBlock.AGE) == 0; i++) {
                bed.cycle(random);
            }
        } finally {
            MachineConfig.setAccess(previous);
        }
        var aboveState = helper.getLevel().getBlockState(bed.getBlockPos().above());
        if (!aboveState.is(Blocks.WHEAT) || aboveState.getValue(CropBlock.AGE) <= 0 || bed.getWater() >= 1000) {
            helper.fail("Seeded grow-bed cycle mismatch (crop=" + aboveState + ", water=" + bed.getWater() + ")");
            return;
        }
        helper.succeed();
    }

    // beta.114: plant adapter (required=1 mixins) — plants SURVIVE above a
    // WATERED grow bed and refuse above a dry one (1:1 with the stable Forge
    // canSustainPlant = HAS_WATER). Checked directly through
    // BlockState#canSurvive for every mixin target (wheat/vegetation, sugar
    // cane, cactus) — deterministic, no random-tick dependence.
    public static void verifyPlantAdapterSurvival(GameTestHelper helper, HydroponicBlockEntity bed,
        HydroponicBlockEntity dryBed) {
        var level = helper.getLevel();
        BlockPos wetAbove = bed.getBlockPos().above();
        BlockPos dryAbove = dryBed.getBlockPos().above();

        var wheat = Blocks.WHEAT.defaultBlockState();
        var cane = Blocks.SUGAR_CANE.defaultBlockState();
        var cactus = Blocks.CACTUS.defaultBlockState();

        boolean[] wetSurvives = {wheat.canSurvive(level, wetAbove), cane.canSurvive(level, wetAbove),
            cactus.canSurvive(level, wetAbove)};
        boolean[] drySurvives = {wheat.canSurvive(level, dryAbove), cane.canSurvive(level, dryAbove),
            cactus.canSurvive(level, dryAbove)};

        String[] names = {"wheat", "sugar cane", "cactus"};
        for (int i = 0; i < 3; i++) {
            if (!wetSurvives[i]) {
                helper.fail("plant adapter: " + names[i] + " must survive above a WATERED grow bed");
                return;
            }
            if (drySurvives[i]) {
                helper.fail("plant adapter: " + names[i] + " must NOT survive above a dry grow bed");
                return;
            }
        }

        // The real-world survival check: the planted wheat stays in place
        // (growBedCycle already proves growth on top of the bed).
        var placed = level.getBlockState(wetAbove);
        if (!placed.is(Blocks.WHEAT)) {
            helper.fail("plant adapter: the wheat planted above the watered bed must stay in place");
            return;
        }
        helper.succeed();
    }

    // A fixed random sequence advances sugar cane through its natural AGE tick.
    public static void verifyGrowBedGrowsSugarCane(GameTestHelper helper, HydroponicBlockEntity bed) {
        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        RandomSource random = RandomSource.create(45);
        try {
            for (int i = 0; i < 32
                && helper.getLevel().getBlockState(bed.getBlockPos().above()).getValue(SugarCaneBlock.AGE) == 0; i++) {
                bed.cycle(random);
            }
        } finally {
            MachineConfig.setAccess(previous);
        }
        var level = helper.getLevel();
        var aboveState = level.getBlockState(bed.getBlockPos().above());
        if (!(aboveState.getBlock() instanceof SugarCaneBlock)) {
            helper.fail("the sugar cane above the watered bed must still be present: " + caneDiag(bed, aboveState));
            return;
        }
        int age = aboveState.getValue(SugarCaneBlock.AGE);
        int stackHeight = 0;
        var scan = bed.getBlockPos().above();
        while (level.getBlockState(scan).getBlock() instanceof SugarCaneBlock) {
            stackHeight++;
            scan = scan.above();
        }
        if (age <= 0 && stackHeight < 2) {
            helper.fail("the grow bed must grow sugar cane: " + caneDiag(bed, aboveState)
                + " stackHeight=" + stackHeight);
            return;
        }
        helper.succeed();
    }

    private static String caneDiag(HydroponicBlockEntity bed, BlockState aboveState) {
        return "cane age=" + aboveState.getValue(SugarCaneBlock.AGE)
            + " bedWater=" + bed.getWater()
            + " medium=" + bed.getItemStack()
            + " ageProp=" + PlantHelper.hasAgeProperty(aboveState)
            + " invoker=" + (aboveState.getBlock() instanceof BlockBehaviourRandomTickInvoker);
    }

    // A fixed random sequence drives both the bed roll and the internal 10%
    // gate in NetherWartBlock.randomTick. The bounded loop is deterministic.
    public static void verifyGrowBedGrowsNetherWart(GameTestHelper helper, HydroponicBlockEntity bed) {
        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        RandomSource random = RandomSource.create(46);
        try {
            for (int i = 0; i < 32
                && helper.getLevel().getBlockState(bed.getBlockPos().above()).getValue(NetherWartBlock.AGE) == 0; i++) {
                bed.cycle(random);
            }
        } finally {
            MachineConfig.setAccess(previous);
        }
        var aboveState = helper.getLevel().getBlockState(bed.getBlockPos().above());
        if (!(aboveState.getBlock() instanceof NetherWartBlock)) {
            helper.fail("the nether wart above the lava-watered bed must still be present: " + wartDiag(bed, aboveState));
            return;
        }
        int age = aboveState.getValue(NetherWartBlock.AGE);
        if (age <= 0) {
            boolean probe = bed.doGrowthMultiplierProcess();
            helper.fail("the grow bed must grow nether wart: " + wartDiag(bed, aboveState)
                + " probe=" + probe);
            return;
        }
        helper.succeed();
    }

    private static String wartDiag(HydroponicBlockEntity bed, BlockState aboveState) {
        return "wart age=" + aboveState.getValue(NetherWartBlock.AGE)
            + " bedWater=" + bed.getWater()
            + " medium=" + bed.getItemStack()
            + " ageProp=" + PlantHelper.hasAgeProperty(aboveState)
            + " invoker=" + (aboveState.getBlock() instanceof BlockBehaviourRandomTickInvoker);
    }

    public static void verifyGrowBedLavaBucket(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, MachineContent.HYDROPONIC_BLOCK);
        if (!(helper.getLevel().getBlockEntity(helper.absolutePos(pos)) instanceof HydroponicBlockEntity bed)) {
            helper.fail("Hydroponic block entity missing");
            return;
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));
        BlockPos absolutePos = helper.absolutePos(pos);
        helper.useBlock(pos, player, new BlockHitResult(
            Vec3.atCenterOf(absolutePos), Direction.UP, absolutePos, false));
        if (bed.getWater() != 1000 || !ModFluidIds.LAVA.equals(bed.getFluidId())) {
            helper.fail("Lava bucket must fill the grow bed (fluid=" + bed.getFluidId()
                + ", amount=" + bed.getWater() + ")");
            return;
        }
        if (!player.getMainHandItem().is(Items.BUCKET)) {
            helper.fail("A survival lava bucket must be replaced by an empty bucket");
            return;
        }
        helper.succeed();
    }

    private HydroponicGameTestScenarios() {
    }
}
