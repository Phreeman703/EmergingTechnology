package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.scrubber.ScrubberBlock;
import io.moonman.emergingtechnology.machines.scrubber.ScrubberBlockEntity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

/**
 * The original five-element fan from the 1.12 scrubberturbine model: a dark
 * central shaft and four off-white blades spinning around Z (multiloader
 * port of the stable ScrubberTurbineRenderer). Working (turbine=1) shows the
 * armless frame model plus these rotating blades; idle falls back to the
 * static bladed model via the blockstate.
 */
public class ScrubberTurbineRenderer extends TurbineRenderer<ScrubberBlockEntity> {

        // The block atlas id; TextureAtlas.LOCATION_BLOCKS is deprecated — same value.
    private static final Identifier BLOCK_ATLAS = Identifier.withDefaultNamespace("textures/atlas/blocks.png");

    private final TextureAtlasSprite greyFlatSprite;
    private final TextureAtlasSprite darkSprite;
    private final TextureAtlasSprite offWhiteSprite;

    public ScrubberTurbineRenderer(BlockEntityRendererProvider.Context context) {
        super(context, 0.5F, 18.0F, 18.0F);
        this.greyFlatSprite = sprite(context, "greyflat");
        this.darkSprite = sprite(context, "dark");
        this.offWhiteSprite = sprite(context, "offwhite");
    }

    private static TextureAtlasSprite sprite(BlockEntityRendererProvider.Context context, String name) {
        return context.sprites().get(new SpriteId(BLOCK_ATLAS,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/" + name)));
    }

    @Override
    protected int getTurbineState(ScrubberBlockEntity blockEntity) {
        return blockEntity.getBlockState().getValue(ScrubberBlock.TURBINE);
    }

    @Override
    protected void drawRotor(PoseStack.Pose pose, VertexConsumer buffer, int light) {
        TextureAtlasSprite[] shaft = faces(this.greyFlatSprite, this.darkSprite, this.darkSprite,
            this.darkSprite, this.darkSprite, this.darkSprite);
        TextureAtlasSprite[] blade = faces(this.offWhiteSprite, this.offWhiteSprite, this.offWhiteSprite,
            this.offWhiteSprite, this.offWhiteSprite, this.offWhiteSprite);

        box(pose, buffer, shaft, light, 7, 7, 0, 9, 9, 4);
        box(pose, buffer, blade, light, 9, 7, 0, 13, 9, 1);
        box(pose, buffer, blade, light, 3, 7, 0, 7, 9, 1);
        box(pose, buffer, blade, light, 7, 9, 0, 9, 13, 1);
        box(pose, buffer, blade, light, 7, 3, 0, 9, 7, 1);
    }
}
