package io.moonman.emergingtechnology.helpers.machines;

import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.machines.IOptimisable;
import io.moonman.emergingtechnology.machines.MachineBlockEntity;
import io.moonman.emergingtechnology.machines.algaebioreactor.AlgaeBioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.aquaponic.AquaponicBlockEntity;
import io.moonman.emergingtechnology.machines.bioreactor.BioreactorBlockEntity;
import io.moonman.emergingtechnology.machines.fabricator.FabricatorBlockEntity;
import io.moonman.emergingtechnology.machines.injector.InjectorBlockEntity;
import io.moonman.emergingtechnology.machines.processor.ProcessorBlockEntity;
import io.moonman.emergingtechnology.machines.scaffolder.ScaffolderBlockEntity;
import io.moonman.emergingtechnology.machines.scrubber.ScrubberBlockEntity;
import io.moonman.emergingtechnology.machines.shredder.ShredderBlockEntity;
import io.moonman.emergingtechnology.recipes.OptimiserRecipe;
import io.moonman.emergingtechnology.recipes.OptimiserRecipes;

import java.util.function.Consumer;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

// Optimiser helpers: packet push to surrounding optimisable machines and
// circuit → cores lookup. Ported from the stable OptimiserHelper 1:1.
public class OptimiserHelper {

    public static final int TARGET_ALGAE_BIOREACTOR = 0;
    public static final int TARGET_AQUAPONIC = 1;
    public static final int TARGET_BIOREACTOR = 2;
    public static final int TARGET_FABRICATOR = 3;
    public static final int TARGET_INJECTOR = 4;
    public static final int TARGET_PROCESSOR = 5;
    public static final int TARGET_SCAFFOLDER = 6;
    public static final int TARGET_SCRUBBER = 7;
    public static final int TARGET_SHREDDER = 8;
    public static final int TARGET_TYPE_COUNT = 9;

    public static void pushPacketsToAdjacentMachines(Level level, BlockPos pos, OptimiserPacket packet) {
        forEachTarget(level, pos, machine -> machine.getPacket().merge(packet));
    }

    public static int[] countTargets(Level level, BlockPos pos) {
        int[] counts = new int[TARGET_TYPE_COUNT];
        forEachTarget(level, pos, machine -> {
            int type = targetType(machine);
            if (type >= 0) {
                counts[type]++;
            }
        });
        return counts;
    }

    private static void forEachTarget(Level level, BlockPos pos, Consumer<IOptimisable> action) {
        int range = MachineConfig.optimiserRange();

        for (Direction facing : Direction.values()) {
            for (int i = 1; i < range; i++) {
                BlockPos target = pos.relative(facing, i);

                if (!(level.getBlockEntity(target) instanceof MachineBlockEntity tile)) {
                    continue;
                }
                if (tile instanceof IOptimisable machine) {
                    action.accept(machine);
                }
            }
        }
    }

    private static int targetType(IOptimisable machine) {
        if (machine instanceof AlgaeBioreactorBlockEntity) {
            return TARGET_ALGAE_BIOREACTOR;
        }
        if (machine instanceof AquaponicBlockEntity) {
            return TARGET_AQUAPONIC;
        }
        if (machine instanceof BioreactorBlockEntity) {
            return TARGET_BIOREACTOR;
        }
        if (machine instanceof FabricatorBlockEntity) {
            return TARGET_FABRICATOR;
        }
        if (machine instanceof InjectorBlockEntity) {
            return TARGET_INJECTOR;
        }
        if (machine instanceof ProcessorBlockEntity) {
            return TARGET_PROCESSOR;
        }
        if (machine instanceof ScaffolderBlockEntity) {
            return TARGET_SCAFFOLDER;
        }
        if (machine instanceof ScrubberBlockEntity) {
            return TARGET_SCRUBBER;
        }
        if (machine instanceof ShredderBlockEntity) {
            return TARGET_SHREDDER;
        }
        return -1;
    }

    public static int getCoresFromItemStack(ItemStack itemStack) {
        if (itemStack == null || itemStack.isEmpty()) {
            return 0;
        }

        OptimiserRecipe recipe = OptimiserRecipes.find(itemStack);

        return recipe == null ? 0 : recipe.getCores();
    }

    private OptimiserHelper() {
    }
}
