package io.moonman.emergingtechnology.gametest;

import io.moonman.emergingtechnology.config.AdapterConfigSchema;
import io.moonman.emergingtechnology.config.MachineConfig;
import io.moonman.emergingtechnology.config.MultiloaderConfigSchema;
import io.moonman.emergingtechnology.content.ContentBlocks;
import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.worldgen.PollutedKind;
import io.moonman.emergingtechnology.worldgen.PollutedVeinConfig;
import io.moonman.emergingtechnology.worldgen.PollutedWorldgen;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

// Batch 6: the polluted dirt/sand/gravel ore generation wiring. The placed
// features come from the common datapack JSONs; each loader adds them to the
// tagged biomes its own way (Forge/NeoForge biome-modifier JSONs, Fabric
// BiomeModifications). The test reads the RESULT: the features exist and a
// tagged biome carries all three in its underground_ores step.
public final class WorldgenGameTestScenarios {

    private static final String[] ORE_FEATURES = {
        "polluted_dirt_placed", "polluted_sand_placed", "polluted_gravel_placed"
    };

    public static void verifyPollutedOresWired(GameTestHelper helper) {
        Registry<PlacedFeature> placed = helper.getLevel().registryAccess()
            .lookupOrThrow(Registries.PLACED_FEATURE);
        for (String name : ORE_FEATURES) {
            ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE,
                Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, name));
            if (!placed.containsKey(key)) {
                helper.fail("placed feature missing from the datapack: emergingtechnology:" + name);
                return;
            }
        }

        Registry<Biome> biomes = helper.getLevel().registryAccess().lookupOrThrow(Registries.BIOME);
        Biome beach = biomes.getValue(ResourceKey.create(Registries.BIOME,
            Identifier.withDefaultNamespace("beach")));
        if (beach == null) {
            helper.fail("minecraft:beach is missing from the biome registry");
            return;
        }

        int found = 0;
        // BiomeGenerationSettings stores one HolderSet per decoration step;
        // the underground_ores set sits at the step's ordinal. The ID SET must
        // equal the three expected features exactly — counting any three
        // namespace hits would also pass when the biome modifiers point three
        // times at the same feature.
        Set<String> foundIds = new HashSet<>();
        var oreSet = beach.getGenerationSettings().features()
            .get(GenerationStep.Decoration.UNDERGROUND_ORES.ordinal());
        for (Holder<PlacedFeature> holder : oreSet) {
            Identifier key = placed.getKey(holder.value());
            if (key != null && MachineContent.MOD_ID.equals(key.getNamespace())) {
                foundIds.add(key.getPath());
                found++;
            }
        }
        Set<String> expectedIds = new HashSet<>(Arrays.asList(ORE_FEATURES));
        if (!expectedIds.equals(foundIds) || found != ORE_FEATURES.length) {
            helper.fail("a tagged biome must carry exactly the 3 polluted ores in its underground_ores step "
                + "(expected " + expectedIds + ", found " + foundIds + ")");
            return;
        }
        helper.succeed();
    }


    // Config-driven worldgen rules: against a scenario snapshot (no platform
    // config file is touched) the vein feature must honour the biome
    // restriction, the generate flags, the per-chunk attempt count and the
    // configured Y window. The attempt origins are computed with a twin
    // RandomSource so the dirt targets can be pre-placed deterministically
    // (a vein of the tested sizes stays within one block of its origin).
    public static void verifyWorldgenConfigRules(GameTestHelper helper) {
        GameTestBounds.require(helper, new BlockPos(-4, -4, -4), new BlockPos(17, 8, 17));
        BlockPos origin = helper.absolutePos(new BlockPos(0, 0, 0));
        int baseY = origin.getY();

        MultiloaderConfigSchema.Snapshot snapshot = new MultiloaderConfigSchema.Snapshot(AdapterConfigSchema.SCHEMA);
        snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_GENERATE_OVERWORLD, true);
        snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_GENERATE_DIRT, true);
        snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_DIRT_BIOME_RESTRICTION, true);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_DIRT_CHANCES_TO_SPAWN, 2);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_DIRT_MIN_VEIN_SIZE, 1);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_DIRT_MAX_VEIN_SIZE, 2);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_DIRT_MIN_Y, baseY + 4);
        // Exclusive, like the original: attempts land at baseY+4..baseY+5.
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_DIRT_MAX_Y, baseY + 6);

        // Find a seed whose two attempt origins start inside the placement
        // chunk; their surrounding target boxes are pre-placed deterministically.
        long seed = 1;
        int originLocalX = origin.getX() & 15;
        int originLocalZ = origin.getZ() & 15;
        int[] xs = new int[2];
        int[] ys = new int[2];
        int[] zs = new int[2];
        while (true) {
            RandomSource probe = RandomSource.create(seed);
            boolean fits = true;
            for (int attempt = 0; attempt < 2 && fits; attempt++) {
                int lx = probe.nextInt(16);
                int ly = probe.nextInt(2);
                int lz = probe.nextInt(16);
                // Consume the vein-size roll and the walk steps: the real
                // sequence per attempt is x, y, z, size, then 3 rolls per
                // walked block (mirrors PollutedVeinFeature).
                int sizeProbe = probe.nextInt(2);
                for (int step = 0; step < sizeProbe; step++) {
                    probe.nextInt(3);
                    probe.nextInt(3);
                    probe.nextInt(3);
                }
                if (lx + originLocalX >= 16 || lz + originLocalZ >= 16) {
                    fits = false;
                } else {
                    xs[attempt] = lx;
                    ys[attempt] = baseY + 4 + ly;
                    zs[attempt] = lz;
                }
            }
            if (fits) {
                break;
            }
            seed++;
        }

        // Veins replace only dirt (the original's exact-block matcher): pre-
        // place a dirt box around every planned origin. The vanilla ore
        // feature iterates a box shifted below-left of the origin (x from
        // origin.x - ceil(size/8), y from origin.y - 2), so the dirt must
        // cover down-left; the segment points then stay within the dirt.
        for (int attempt = 0; attempt < 2; attempt++) {
            for (int dx = -3; dx <= 1; dx++) {
                for (int dy = -4; dy <= 1; dy++) {
                    for (int dz = -3; dz <= 1; dz++) {
                        helper.setBlock(new BlockPos(xs[attempt] + dx, ys[attempt] - baseY + dy,
                            zs[attempt] + dz), Blocks.DIRT);
                    }
                }
            }
        }

        MachineConfig.Access previous = MachineConfig.access();
        MachineConfig.setAccess(() -> snapshot);
        try {
            ServerLevel level = helper.getLevel();
            ChunkGenerator generator = level.getChunkSource().getGenerator();

            // 1. Biome restriction on: the gametest world's biome is not
            // tagged, so no attempt may generate. The probe also pins the
            // lookup to the safe placed-feature origin.
            AtomicReference<BlockPos> biomeProbe = new AtomicReference<>();
            WorldGenLevel biomeGuard = (WorldGenLevel) Proxy.newProxyInstance(
                WorldGenLevel.class.getClassLoader(), new Class<?>[] {WorldGenLevel.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("getBiome") && args != null && args.length == 1
                        && args[0] instanceof BlockPos pos) {
                        biomeProbe.set(pos);
                        return level.getBiome(pos);
                    }
                    throw new UnsupportedOperationException(method.toString());
                });
            boolean placed = placeOnce(biomeGuard, generator, origin, seed);
            if (!origin.equals(biomeProbe.get())) {
                helper.fail("The biome restriction must query only the placed-feature origin, got " + biomeProbe.get()
                    + " instead of " + origin);
                return;
            }
            if (placed || !pollutedPositions(helper, baseY).isEmpty()) {
                helper.fail("The biome restriction must prevent generation outside the tagged biomes");
                return;
            }

            // 2. Restriction off: the planned veins replace dirt, bounded by
            // chances x max vein size and near the configured Y window.
            snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_DIRT_BIOME_RESTRICTION, false);
            placed = placeOnce(level, generator, origin, seed);
            List<BlockPos> polluted = pollutedPositions(helper, baseY);
            if (!placed || polluted.isEmpty()) {
                helper.fail("With the restriction off the veins must generate (placed=" + placed
                    + ", found=" + polluted.size() + ", dirt=" + dirtPositions(helper, baseY)
                    + ", origin0=" + xs[0] + "," + (ys[0] - baseY) + "," + zs[0]
                    + ", origin1=" + xs[1] + "," + (ys[1] - baseY) + "," + zs[1] + ")");
                return;
            }
            if (polluted.size() > 4) {
                helper.fail("Two attempts of at most size 2 must place at most 4 blocks (found "
                    + polluted.size() + ")");
                return;
            }
            for (BlockPos pos : polluted) {
                int dy = pos.getY() - baseY;
                if (dy < -2 || dy > 6) {
                    helper.fail("A placed vein block is far outside the configured Y window (dy=" + dy + ")");
                    return;
                }
            }
            // 2b/2c. The same rules drive the sand and gravel veins: per-
            // kind config values, twin-computed origins and pre-placed
            // target-block boxes (sand veins run over sand, gravel over
            // gravel).
            veinScenario(helper, level, generator, origin, baseY, snapshot,
                PollutedKind.SAND, seed + 101);
            veinScenario(helper, level, generator, origin, baseY, snapshot,
                PollutedKind.GRAVEL, seed + 211);
            // Baseline for the disabled cases, taken after the per-kind
            // scenarios: their target boxes overwrite some of the dirt cells.
            int generated = pollutedPositions(helper, baseY).size();

            // 3. Master switch off: nothing may generate.
            snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_GENERATE_OVERWORLD, false);
            placed = placeOnce(level, generator, origin, seed + 1);
            if (placed || pollutedPositions(helper, baseY).size() != generated) {
                helper.fail("With worldgen disabled nothing may generate");
                return;
            }

            // 4. Kind flag off: nothing may generate.
            snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_GENERATE_OVERWORLD, true);
            snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_GENERATE_DIRT, false);
            placed = placeOnce(level, generator, origin, seed + 1);
            if (placed || pollutedPositions(helper, baseY).size() != generated) {
                helper.fail("With the dirt flag disabled nothing may generate");
                return;
            }

            // 5. Zero attempts: nothing may generate.
            snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_GENERATE_DIRT, true);
            snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_DIRT_CHANCES_TO_SPAWN, 0);
            placed = placeOnce(level, generator, origin, seed + 1);
            if (placed || pollutedPositions(helper, baseY).size() != generated) {
                helper.fail("With zero chances nothing may generate");
                return;
            }

            if (!verifyChunkBoundaries(helper, generator, origin, baseY, snapshot)) {
                return;
            }

        } finally {
            MachineConfig.setAccess(previous);
        }
        helper.succeed();
    }

    private static boolean placeOnce(WorldGenLevel level, ChunkGenerator generator, BlockPos origin, long seed) {
        return PollutedWorldgen.POLLUTED_VEIN.place(new FeaturePlaceContext<>(
            Optional.empty(), level, generator, RandomSource.create(seed), origin,
            new PollutedVeinConfig(PollutedKind.DIRT)));
    }

    private static int dirtPositions(GameTestHelper helper, int baseY) {
        int found = 0;
        for (int x = -4; x <= 17; x++) {
            for (int z = -4; z <= 17; z++) {
                for (int dy = -3; dy <= 7; dy++) {
                    BlockPos pos = helper.absolutePos(new BlockPos(x, dy, z));
                    if (helper.getLevel().getBlockState(pos).is(Blocks.DIRT)) {
                        found++;
                    }
                }
            }
        }
        return found;
    }

    private static List<BlockPos> pollutedPositions(GameTestHelper helper, int baseY) {
        return kindPositions(helper, baseY, ContentBlocks.POLLUTED_DIRT);
    }

    private static List<BlockPos> kindPositions(GameTestHelper helper, int baseY, Block kindBlock) {
        List<BlockPos> found = new ArrayList<>();
        for (int x = -4; x <= 17; x++) {
            for (int z = -4; z <= 17; z++) {
                for (int dy = -4; dy <= 8; dy++) {
                    BlockPos pos = helper.absolutePos(new BlockPos(x, dy, z));
                    if (helper.getLevel().getBlockState(pos).is(kindBlock)) {
                        found.add(pos);
                    }
                }
            }
        }
        return found;
    }

    // One per-kind vein scenario: per-kind config values in the shared
    // snapshot, twin-computed origins, pre-placed target-block boxes and
    // one place() call, with assertions on the placed count.
    private static int veinScenario(GameTestHelper helper, ServerLevel level, ChunkGenerator generator,
        BlockPos origin, int baseY, MultiloaderConfigSchema.Snapshot snapshot, PollutedKind kind, long seed) {
        snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, kind.generateKey(), true);
        snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, kind.biomeRestrictionKey(), false);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, kind.chancesKey(), 2);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, kind.minVeinSizeKey(), 1);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, kind.maxVeinSizeKey(), 2);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, kind.minYKey(), baseY + 4);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, kind.maxYKey(), baseY + 6);

        long chosen = 1;
        int originLocalX = origin.getX() & 15;
        int originLocalZ = origin.getZ() & 15;
        int[] xs = new int[2];
        int[] ys = new int[2];
        int[] zs = new int[2];
        while (true) {
            RandomSource probe = RandomSource.create(chosen);
            boolean fits = true;
            for (int attempt = 0; attempt < 2 && fits; attempt++) {
                int lx = probe.nextInt(16);
                int ly = probe.nextInt(2);
                int lz = probe.nextInt(16);
                int sizeProbe = probe.nextInt(2);
                for (int step = 0; step < sizeProbe; step++) {
                    probe.nextInt(3);
                    probe.nextInt(3);
                    probe.nextInt(3);
                }
                if (lx + originLocalX >= 16 || lz + originLocalZ >= 16) {
                    fits = false;
                } else {
                    xs[attempt] = lx;
                    ys[attempt] = baseY + 4 + ly;
                    zs[attempt] = lz;
                }
            }
            if (fits) {
                break;
            }
            chosen++;
        }

        for (int attempt = 0; attempt < 2; attempt++) {
            for (int dx = -3; dx <= 1; dx++) {
                for (int dy = -4; dy <= 1; dy++) {
                    for (int dz = -3; dz <= 1; dz++) {
                        helper.setBlock(new BlockPos(xs[attempt] + dx, ys[attempt] - baseY + dy,
                            zs[attempt] + dz), kind.targetBlock());
                    }
                }
            }
        }

        boolean placed = PollutedWorldgen.POLLUTED_VEIN.place(new FeaturePlaceContext<>(
            Optional.empty(), level, generator, RandomSource.create(chosen), origin,
            new PollutedVeinConfig(kind)));
        int found = kindPositions(helper, baseY, kind.pollutedBlock()).size();
        if (!placed || found == 0) {
            helper.fail(kind.configName() + " veins must generate with the restriction off (placed=" + placed
                + ", found=" + found + ")");
            return 0;
        }
        if (found > 4) {
            helper.fail(kind.configName() + ": two attempts of at most size 2 must place at most 4 blocks (found "
                + found + ")");
            return found;
        }
        return found;
    }

    private static boolean verifyChunkBoundaries(GameTestHelper helper, ChunkGenerator generator, BlockPos origin,
        int baseY, MultiloaderConfigSchema.Snapshot snapshot) {
        snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, AdapterConfigSchema.PARAM_GENERATE_OVERWORLD, true);
        snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, PollutedKind.SAND.generateKey(), true);
        snapshot.setBool(AdapterConfigSchema.SECTION_WORLDGEN, PollutedKind.SAND.biomeRestrictionKey(), false);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, PollutedKind.SAND.chancesKey(), 1);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, PollutedKind.SAND.minVeinSizeKey(), 96);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, PollutedKind.SAND.maxVeinSizeKey(), 96);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, PollutedKind.SAND.minYKey(), baseY + 4);
        snapshot.setInt(AdapterConfigSchema.SECTION_WORLDGEN, PollutedKind.SAND.maxYKey(), baseY + 4);

        BlockPos currentChunk = new BlockPos((origin.getX() >> 4) << 4, baseY, (origin.getZ() >> 4) << 4);
        BlockPos negativeChunk = new BlockPos(-16, baseY, -16);
        for (BlockPos placementOrigin : new BlockPos[] {currentChunk, negativeChunk}) {
            for (boolean upper : new boolean[] {false, true}) {
                if (!verifyChunkBoundary(helper, generator, placementOrigin, upper)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean verifyChunkBoundary(GameTestHelper helper, ChunkGenerator generator,
        BlockPos placementOrigin, boolean upper) {
        int chunkMinX = placementOrigin.getX();
        int chunkMinZ = placementOrigin.getZ();
        long seed = findBoundarySeed(chunkMinX, chunkMinZ, upper);

        AtomicReference<BlockPos> outsideAccess = new AtomicReference<>();
        WorldGenLevel chunkGuard = (WorldGenLevel) Proxy.newProxyInstance(
            WorldGenLevel.class.getClassLoader(), new Class<?>[] {WorldGenLevel.class},
            (proxy, method, args) -> {
                if (method.getName().equals("getBlockState") && args != null && args.length == 1
                    && args[0] instanceof BlockPos pos) {
                    if (outsideChunk(pos, chunkMinX, chunkMinZ)) {
                        outsideAccess.compareAndSet(null, pos);
                        return Blocks.AIR.defaultBlockState();
                    }
                    return PollutedKind.SAND.targetBlock().defaultBlockState();
                }
                if (method.getName().equals("setBlock") && args != null && args.length >= 1
                    && args[0] instanceof BlockPos pos) {
                    if (outsideChunk(pos, chunkMinX, chunkMinZ)) {
                        outsideAccess.compareAndSet(null, pos);
                    }
                    return true;
                }
                throw new UnsupportedOperationException(method.toString());
            });

        boolean placed = PollutedWorldgen.POLLUTED_VEIN.place(new FeaturePlaceContext<>(
            Optional.empty(), chunkGuard, generator, RandomSource.create(seed), placementOrigin,
            new PollutedVeinConfig(PollutedKind.SAND)));
        if (outsideAccess.get() != null) {
            helper.fail("Polluted vein accessed a block outside its placement chunk at " + outsideAccess.get()
                + "; chunk min=" + chunkMinX + "," + chunkMinZ + ", boundary=" + (upper ? "upper" : "lower"));
            return false;
        }
        if (!placed) {
            helper.fail("The bounded polluted vein must execute its in-chunk placement path");
            return false;
        }
        return true;
    }

    private static long findBoundarySeed(int chunkMinX, int chunkMinZ, boolean upper) {
        for (long seed = 1; seed < 100000; seed++) {
            RandomSource probe = RandomSource.create(seed);
            int x = chunkMinX + probe.nextInt(16);
            int z = chunkMinZ + probe.nextInt(16);
            probe.nextInt(1);
            int minX = x;
            int maxX = x;
            int minZ = z;
            int maxZ = z;
            for (int step = 0; step < 96; step++) {
                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);
                minZ = Math.min(minZ, z);
                maxZ = Math.max(maxZ, z);
                x += probe.nextInt(3) - 1;
                probe.nextInt(3);
                z += probe.nextInt(3) - 1;
            }
            boolean crosses = upper
                ? maxX >= chunkMinX + 16 && maxZ >= chunkMinZ + 16
                : minX < chunkMinX && minZ < chunkMinZ;
            if (crosses) {
                return seed;
            }
        }
        throw new IllegalStateException("No polluted-vein boundary seed found");
    }

    private static boolean outsideChunk(BlockPos pos, int chunkMinX, int chunkMinZ) {
        return pos.getX() < chunkMinX || pos.getX() >= chunkMinX + 16
            || pos.getZ() < chunkMinZ || pos.getZ() >= chunkMinZ + 16;
    }

    private WorldgenGameTestScenarios() {
    }
}
