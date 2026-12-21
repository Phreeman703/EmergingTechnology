package io.moonman.emergingtechnology.content.items;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Prediction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

// Right-clicking a supported mob turns it into a full syringe of that mob's
// tissue (see ModTissues for the supported entities).
// Ported from the stable Forge EmptySyringe.
public class EmptySyringeItem extends SyringeItem {

    public EmptySyringeItem(Properties properties) {
        super(properties, "");
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
        InteractionHand hand) {
        if (player.level().isClientSide()) {
            return InteractionResult.PASS;
        }

        String entityId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
        ModTissues.Tissue tissue = ModTissues.byEntityId(entityId);
        if (tissue == null) {
            return InteractionResult.PASS;
        }

        ItemStack syringe = new ItemStack(tissue.syringe().get());
        ItemStack remaining = stack.copy();
        remaining.shrink(1);
        player.setItemInHand(hand, remaining);

        if (!player.getInventory().add(syringe)) {
            player.drop(syringe, false, Prediction.SERVER_ONLY);
        }

        return InteractionResult.SUCCESS;
    }
}
