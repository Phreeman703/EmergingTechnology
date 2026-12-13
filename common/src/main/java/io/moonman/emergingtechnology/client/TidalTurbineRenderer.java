package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.generators.TidalGeneratorBlockEntity;
import io.moonman.emergingtechnology.machines.generators.blocks.TidalGeneratorBlock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;

/**
 * The original five-element water wheel from the 1.12 tidalgeneratorturbine
 * model: a central axle and four blades, authored at 45 degrees around Z.
 * Ported 1:1 from the stable TidalTurbineRenderer.
 */
public class TidalTurbineRenderer extends TurbineRenderer<TidalGeneratorBlockEntity> {

        // The block atlas id; TextureAtlas.LOCATION_BLOCKS is deprecated — same value.
    private static final Identifier BLOCK_ATLAS = Identifier.withDefaultNamespace("textures/atlas/blocks.png");

    private final TextureAtlasSprite greySprite;
    private final TextureAtlasSprite greyFlatSprite;
    private final TextureAtlasSprite whiteSprite;
    private final TextureAtlasSprite offWhiteSprite;
    private final TextureAtlasSprite containerSprite;

    public TidalTurbineRenderer(BlockEntityRendererProvider.Context context) {
        super(context, 0.5F, 15.0F, 36.0F);
        this.greySprite = sprite(context, "grey");
        this.greyFlatSprite = sprite(context, "greyflat");
        this.whiteSprite = sprite(context, "white");
        this.offWhiteSprite = sprite(context, "offwhite");
        this.containerSprite = sprite(context, "container");
    }

    private static TextureAtlasSprite sprite(BlockEntityRendererProvider.Context context, String name) {
        return context.sprites().get(new SpriteId(BLOCK_ATLAS,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/" + name)));
    }

    @Override
    protected int getTurbineState(TidalGeneratorBlockEntity blockEntity) {
        return blockEntity.getBlockState().getValue(TidalGeneratorBlock.TURBINE);
    }

    @Override
    protected float getRestingRotorAngle() {
        return 45.0F;
    }

    @Override
    protected void drawRotor(PoseStack.Pose pose, VertexConsumer buffer, int light) {
        TextureAtlasSprite[] axle = faces(this.containerSprite, this.greySprite, this.greyFlatSprite,
            this.greyFlatSprite, this.greyFlatSprite, this.greyFlatSprite);
        TextureAtlasSprite[] blade = faces(this.offWhiteSprite, this.greySprite, this.whiteSprite,
            this.whiteSprite, this.whiteSprite, this.whiteSprite);

        box(pose, buffer, axle, light, 7, 7, 3, 9, 9, 10, new float[]{5, 4, 7, 6});
        box(pose, buffer, blade, light, 8, 9, 4, 9, 11, 10);
        box(pose, buffer, blade, light, 7, 5, 4, 8, 7, 10);
        box(pose, buffer, blade, light, 5, 8, 4, 7, 9, 10);
        box(pose, buffer, blade, light, 9, 7, 4, 11, 8, 9);
    }
}
