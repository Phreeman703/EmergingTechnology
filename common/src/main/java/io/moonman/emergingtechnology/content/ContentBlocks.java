package io.moonman.emergingtechnology.content;


import io.moonman.emergingtechnology.content.blocks.ETAquaponicGlass;
import io.moonman.emergingtechnology.content.blocks.ETClearPlasticBlock;
import io.moonman.emergingtechnology.content.blocks.ETFrame;
import io.moonman.emergingtechnology.content.blocks.ETLadder;
import io.moonman.emergingtechnology.content.blocks.ETTorch;
import io.moonman.emergingtechnology.content.blocks.PollutedBlock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;

import org.jspecify.annotations.Nullable;

// Batch 1 (base content) blocks: simple blocks without block entities.
// Machine blocks intentionally do NOT appear here - they arrive with their
// own batches, together with block entity types and menus.
//
// INSTANCES ARE CREATED LAZILY: on Forge/NeoForge the vanilla block registry
// is frozen while mod constructors run, and Block/Item construction needs an
// open registry (intrusive holders). create() therefore runs from the
// platform registration suppliers, when the registries are open again.
public final class ContentBlocks {
    private ContentBlocks() {
    }

    public static final String FRAME_PATH = "frame";
    public static final String LADDER_PATH = "ladder";
    public static final String AQUAPONIC_GLASS_PATH = "aquaponicglass";
    public static final String AQUAPONIC_BASE_PATH = "aquaponicbase";
    public static final String AQUAPONIC_BLOCK_PATH = "aquaponicblock";
    public static final String PLASTIC_BLOCK_PATH = "plasticblock";
    public static final String CLEAR_PLASTIC_BLOCK_PATH = "clearplasticblock";
    public static final String MACHINE_CASE_PATH = "machinecase";
    public static final String SHREDDED_PLANT_BLOCK_PATH = "shreddedplantblock";
    public static final String SHREDDED_PLASTIC_BLOCK_PATH = "shreddedplasticblock";
    public static final String SHREDDED_STARCH_BLOCK_PATH = "shreddedstarchblock";
    public static final String BIOCHAR_BLOCK_PATH = "biocharblock";
    public static final String TORCH_PATH = "torch";
    public static final String POLLUTED_DIRT_PATH = "polluteddirt";
    public static final String POLLUTED_GRAVEL_PATH = "pollutedgravel";
    public static final String POLLUTED_SAND_PATH = "pollutedsand";

    private static final List<String> PATHS = List.of(
        FRAME_PATH, LADDER_PATH, AQUAPONIC_GLASS_PATH, AQUAPONIC_BASE_PATH, AQUAPONIC_BLOCK_PATH,
        PLASTIC_BLOCK_PATH, CLEAR_PLASTIC_BLOCK_PATH, MACHINE_CASE_PATH,
        SHREDDED_PLANT_BLOCK_PATH, SHREDDED_PLASTIC_BLOCK_PATH, SHREDDED_STARCH_BLOCK_PATH,
        BIOCHAR_BLOCK_PATH, TORCH_PATH, POLLUTED_DIRT_PATH, POLLUTED_GRAVEL_PATH, POLLUTED_SAND_PATH);

    // Instances (created in create(); read only at registration/runtime).
    public static Block FRAME;
    public static Block LADDER;
    public static Block AQUAPONIC_GLASS;
    public static Block AQUAPONIC_BASE;
    public static Block AQUAPONIC_BLOCK;
    public static Block PLASTIC_BLOCK;
    public static Block CLEAR_PLASTIC_BLOCK;
    public static Block MACHINE_CASE;
    public static Block SHREDDED_PLANT_BLOCK;
    public static Block SHREDDED_PLASTIC_BLOCK;
    public static Block SHREDDED_STARCH_BLOCK;
    public static Block BIOCHAR_BLOCK;
    public static Block TORCH;
    public static PollutedBlock POLLUTED_DIRT;
    public static PollutedBlock POLLUTED_GRAVEL;
    public static PollutedBlock POLLUTED_SAND;

    private static @Nullable List<BlockEntry> BLOCKS;

    public static synchronized void create() {
        if (BLOCKS != null) {
            return;
        }
        FRAME = new ETFrame(props(FRAME_KEY, MapColor.METAL, BlockSoundSets.METAL, 1.0F).noOcclusion());
        LADDER = new ETLadder(props(LADDER_KEY, MapColor.METAL, BlockSoundSets.STONE, 1.0F).noOcclusion());
        AQUAPONIC_GLASS = new ETAquaponicGlass(
            props(AQUAPONIC_GLASS_KEY, MapColor.NONE, BlockSoundSets.STONE, 1.0F).noOcclusion());
        AQUAPONIC_BASE = new Block(props(AQUAPONIC_BASE_KEY, MapColor.STONE, BlockSoundSets.STONE, 2.0F));
        AQUAPONIC_BLOCK = new Block(props(AQUAPONIC_BLOCK_KEY, MapColor.STONE, BlockSoundSets.STONE, 2.0F));
        PLASTIC_BLOCK = new Block(props(PLASTIC_BLOCK_KEY, MapColor.STONE, BlockSoundSets.STONE, 2.0F));
        CLEAR_PLASTIC_BLOCK = new ETClearPlasticBlock(
            props(CLEAR_PLASTIC_KEY, MapColor.NONE, BlockSoundSets.STONE, 1.0F).noOcclusion());
        MACHINE_CASE = new Block(props(MACHINE_CASE_KEY, MapColor.METAL, BlockSoundSets.METAL, 1.0F).noOcclusion());
        SHREDDED_PLANT_BLOCK = new Block(props(SHREDDED_PLANT_KEY, MapColor.PLANT, BlockSoundSets.GRASS, 1.0F));
        SHREDDED_PLASTIC_BLOCK = new Block(props(SHREDDED_PLASTIC_KEY, MapColor.STONE, BlockSoundSets.STONE, 1.0F));
        SHREDDED_STARCH_BLOCK = new Block(props(SHREDDED_STARCH_KEY, MapColor.PLANT, BlockSoundSets.GRASS, 1.0F));
        BIOCHAR_BLOCK = new Block(props(BIOCHAR_BLOCK_KEY, MapColor.WOOD, BlockSoundSets.WOOD, 1.0F));
        TORCH = new ETTorch(
            props(TORCH_KEY, MapColor.COLOR_YELLOW, BlockSoundSets.GLASS, 1.0F).noOcclusion().noCollision()
                .lightLevel(state -> 15));
        POLLUTED_DIRT = polluted(POLLUTED_DIRT_KEY, MapColor.DIRT,
            BlockSoundSets.GRAVEL, 1.0F, () -> Blocks.DIRT);
        POLLUTED_GRAVEL = polluted(POLLUTED_GRAVEL_KEY, MapColor.COLOR_GRAY,
            BlockSoundSets.GRAVEL, 1.0F, () -> Blocks.GRAVEL);
        POLLUTED_SAND = polluted(POLLUTED_SAND_KEY, MapColor.SAND,
            BlockSoundSets.SAND, 1.0F, () -> Blocks.SAND);

        List<BlockEntry> list = new ArrayList<>();
        list.add(new BlockEntry(FRAME_PATH, FRAME));
        list.add(new BlockEntry(LADDER_PATH, LADDER));
        list.add(new BlockEntry(AQUAPONIC_GLASS_PATH, AQUAPONIC_GLASS));
        list.add(new BlockEntry(AQUAPONIC_BASE_PATH, AQUAPONIC_BASE));
        list.add(new BlockEntry(AQUAPONIC_BLOCK_PATH, AQUAPONIC_BLOCK));
        list.add(new BlockEntry(PLASTIC_BLOCK_PATH, PLASTIC_BLOCK));
        list.add(new BlockEntry(CLEAR_PLASTIC_BLOCK_PATH, CLEAR_PLASTIC_BLOCK));
        list.add(new BlockEntry(MACHINE_CASE_PATH, MACHINE_CASE));
        list.add(new BlockEntry(SHREDDED_PLANT_BLOCK_PATH, SHREDDED_PLANT_BLOCK));
        list.add(new BlockEntry(SHREDDED_PLASTIC_BLOCK_PATH, SHREDDED_PLASTIC_BLOCK));
        list.add(new BlockEntry(SHREDDED_STARCH_BLOCK_PATH, SHREDDED_STARCH_BLOCK));
        list.add(new BlockEntry(BIOCHAR_BLOCK_PATH, BIOCHAR_BLOCK));
        list.add(new BlockEntry(TORCH_PATH, TORCH));
        list.add(new BlockEntry(POLLUTED_DIRT_PATH, POLLUTED_DIRT));
        list.add(new BlockEntry(POLLUTED_GRAVEL_PATH, POLLUTED_GRAVEL));
        list.add(new BlockEntry(POLLUTED_SAND_PATH, POLLUTED_SAND));
        BLOCKS = list;
    }

    /** Path list without creating any instances (safe at construct time). */
    public static List<String> blockPaths() {
        return PATHS;
    }

    /** Creates the instances on first call; safe once registries are open. */
    public static synchronized void init() {
        create();
    }

    public static Block instanceByPath(String path) {
        create();
        for (BlockEntry entry : BLOCKS) {
            if (entry.path().equals(path)) {
                return entry.block();
            }
        }
        throw new IllegalArgumentException("Unknown ContentBlocks path: " + path);
    }

    public static List<BlockEntry> entries() {
        create();
        return Collections.unmodifiableList(BLOCKS);
    }

    private static PollutedBlock polluted(ResourceKey<Block> key, MapColor color, ResourceKey<BlockSoundSet> sound, float strength,
        Supplier<Block> convertsTo) {
        return new PollutedBlock(props(key, color, sound, strength), convertsTo,
            () -> ContentItems.PLASTIC_WASTE);
    }

    private static Properties props(ResourceKey<Block> key, MapColor color, ResourceKey<BlockSoundSet> sound, float strength) {
        return Properties.of().setId(key).mapColor(color).sound(sound).strength(strength);
    }

    private static ResourceKey<Block> blockKey(String path) {
        return ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, path));
    }

    private static final ResourceKey<Block> FRAME_KEY = blockKey(FRAME_PATH);
    private static final ResourceKey<Block> LADDER_KEY = blockKey(LADDER_PATH);
    private static final ResourceKey<Block> AQUAPONIC_GLASS_KEY = blockKey(AQUAPONIC_GLASS_PATH);
    private static final ResourceKey<Block> AQUAPONIC_BASE_KEY = blockKey(AQUAPONIC_BASE_PATH);
    private static final ResourceKey<Block> AQUAPONIC_BLOCK_KEY = blockKey(AQUAPONIC_BLOCK_PATH);
    private static final ResourceKey<Block> PLASTIC_BLOCK_KEY = blockKey(PLASTIC_BLOCK_PATH);
    private static final ResourceKey<Block> CLEAR_PLASTIC_KEY = blockKey(CLEAR_PLASTIC_BLOCK_PATH);
    private static final ResourceKey<Block> MACHINE_CASE_KEY = blockKey(MACHINE_CASE_PATH);
    private static final ResourceKey<Block> SHREDDED_PLANT_KEY = blockKey(SHREDDED_PLANT_BLOCK_PATH);
    private static final ResourceKey<Block> SHREDDED_PLASTIC_KEY = blockKey(SHREDDED_PLASTIC_BLOCK_PATH);
    private static final ResourceKey<Block> SHREDDED_STARCH_KEY = blockKey(SHREDDED_STARCH_BLOCK_PATH);
    private static final ResourceKey<Block> BIOCHAR_BLOCK_KEY = blockKey(BIOCHAR_BLOCK_PATH);
    private static final ResourceKey<Block> TORCH_KEY = blockKey(TORCH_PATH);
    private static final ResourceKey<Block> POLLUTED_DIRT_KEY = blockKey(POLLUTED_DIRT_PATH);
    private static final ResourceKey<Block> POLLUTED_GRAVEL_KEY = blockKey(POLLUTED_GRAVEL_PATH);
    private static final ResourceKey<Block> POLLUTED_SAND_KEY = blockKey(POLLUTED_SAND_PATH);

    public record BlockEntry(String path, Block block) {
    }
}
