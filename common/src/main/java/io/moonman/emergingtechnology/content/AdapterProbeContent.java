package io.moonman.emergingtechnology.content;

import io.moonman.emergingtechnology.RegistryHandle;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import org.jspecify.annotations.Nullable;


// Test content for the adapter layer: one block with an item/energy/fluid
// block entity. Block and item are created eagerly here (vanilla classes only);
// the block entity type instance is created by the platform module during its
// registration (Forge's block entity registry is intrusive and requires the
// key to be assigned through the platform registration path). Platform modules
// own their menu/creative tab registration (CreativeModeTab.Output is
// protected in vanilla).
public final class AdapterProbeContent {
    public static final String ADAPTER_PROBE_PATH = "adapter_probe";

    private static final ResourceKey<Block> BLOCK_KEY = ResourceKey.create(Registries.BLOCK, id(ADAPTER_PROBE_PATH));
    private static final ResourceKey<Item> ITEM_KEY = ResourceKey.create(Registries.ITEM, id(ADAPTER_PROBE_PATH));

    public static final Block ADAPTER_PROBE_BLOCK = new AdapterProbeBlock(
        BlockBehaviour.Properties.of().setId(BLOCK_KEY).strength(1.0f));
    public static final Item ADAPTER_PROBE_ITEM = new BlockItem(ADAPTER_PROBE_BLOCK, new Item.Properties().setId(ITEM_KEY));
    public static @Nullable BlockEntityType<?> ADAPTER_PROBE_BLOCK_ENTITY_TYPE;

    public static final RegistryHandle<Block> ADAPTER_PROBE_BLOCK_HANDLE = new RegistryHandle<>(() -> ADAPTER_PROBE_BLOCK);
    public static final RegistryHandle<Item> ADAPTER_PROBE_ITEM_HANDLE = new RegistryHandle<>(() -> ADAPTER_PROBE_ITEM);
    public static final RegistryHandle<BlockEntityType<?>> ADAPTER_PROBE_BLOCK_ENTITY_HANDLE =
        new RegistryHandle<>(() -> ADAPTER_PROBE_BLOCK_ENTITY_TYPE);
    // MenuType instances are platform-owned: Forge uses IForgeMenuType.create,
    // NeoForge its own extension, Fabric the vanilla constructor.

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, path);
    }

    private AdapterProbeContent() {
    }
}
