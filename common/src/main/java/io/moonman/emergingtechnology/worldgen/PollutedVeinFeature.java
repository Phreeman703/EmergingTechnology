package io.moonman.emergingtechnology.worldgen;

import io.moonman.emergingtechnology.config.MachineConfig;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.Feature;

/**
 * Configurable polluted-vein feature: every generation rule — the generate
 * flags, the biome restriction, the attempts per chunk, the Y range and the
 * vein size — is read from the loaded machine config at PLACEMENT time (the
 * original read the same values per chunk), so config changes apply to
 * newly generated chunks without touching the registered datapack features.
 * One attempt per chance picks a position in the placement chunk at a Y in
 * [minY, maxY) (the original's maxY was exclusive) and grows a vein from it:
 * a random walk of `size` steps (size rolled in
 * [minVeinSize, maxVeinSize], inclusive) replacing only the kind's exact
 * target block, like the original's WorldGenMinable matcher. The walk never
 * accesses blocks outside the placement chunk.
 */
public class PollutedVeinFeature implements Feature {

    public static final MapCodec<PollutedVeinFeature> CODEC = RecordCodecBuilder.mapCodec(instance -> instance
        .group(Codec.STRING.fieldOf("kind").forGetter(PollutedVeinFeature::configName))
        .apply(instance, PollutedVeinFeature::byName));

    private final PollutedKind kind;

    public PollutedVeinFeature(PollutedKind kind) {
        this.kind = kind;
    }

    @Override
    public MapCodec<PollutedVeinFeature> codec() {
        return CODEC;
    }

    private String configName() {
        return this.kind.configName();
    }

    private static PollutedVeinFeature byName(String name) {
        return new PollutedVeinFeature(PollutedKind.byName(name));
    }

    @Override
    public boolean place(WorldGenLevel level, ChunkGenerator generator, RandomSource random, BlockPos origin) {
        if (!MachineConfig.worldgenGenerateOverworld()) {
            return false;
        }
        if (!MachineConfig.worldgenGenerate(this.kind)) {
            return false;
        }
        ChunkPos generationChunk = ChunkPos.containing(origin);
        int chunkMinX = generationChunk.getMinBlockX();
        int chunkMinZ = generationChunk.getMinBlockZ();

        int chances = MachineConfig.worldgenChances(kind);
        int minY = MachineConfig.worldgenMinY(kind);
        int maxY = MachineConfig.worldgenMaxY(kind);
        int ySpan = Math.max(0, maxY - minY);
        int minVein = MachineConfig.worldgenMinVeinSize(kind);
        int maxVein = MachineConfig.worldgenMaxVeinSize(kind);
        int veinSpan = Math.max(0, maxVein - minVein);
        boolean restrictBiome = MachineConfig.worldgenBiomeRestriction(kind);
        if (restrictBiome && !level.getBiome(origin).is(PollutedWorldgen.HAS_POLLUTED_ORES_TAG)) {
            return false;
        }

        boolean placed = false;
        for (int attempt = 0; attempt < chances; attempt++) {
            BlockPos pos = new BlockPos(
                origin.getX() + random.nextInt(16),
                minY + (ySpan > 0 ? random.nextInt(ySpan) : 0),
                origin.getZ() + random.nextInt(16));

            int size = minVein + random.nextInt(veinSpan + 1);
            // A vein walks randomly from its origin and replaces only the
            // kind's target block wherever the walk touches it.
            for (int block = 0; block < size; block++) {
                if (pos.getX() >= chunkMinX && pos.getX() < chunkMinX + 16
                    && pos.getZ() >= chunkMinZ && pos.getZ() < chunkMinZ + 16) {
                    if (level.getBlockState(pos).is(kind.targetBlock())) {
                        level.setBlock(pos, kind.pollutedBlock().defaultBlockState(), Block.UPDATE_ALL);
                        placed = true;
                    }
                }
                pos = pos.offset(random.nextInt(3) - 1, random.nextInt(3) - 1, random.nextInt(3) - 1);
            }
        }
        return placed;
    }
}
