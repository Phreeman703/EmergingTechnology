package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.fluid.ModFluidIds;
import io.moonman.emergingtechnology.machines.hydroponic.HydroponicBlockEntity;

import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/**
 * Draws the growth medium and fluid film inside the Hydroponic Grow Bed.
 * Fluid identity comes from the synced block entity; water receives the local
 * biome tint, while nutrient and lava use their textures without a water tint.
 */
public class HydroponicContentRenderer implements BlockEntityRenderer<HydroponicBlockEntity, HydroponicContentRenderer.State> {
    private static final Identifier BLOCK_ATLAS = Identifier.withDefaultNamespace("textures/atlas/blocks.png");
    private static final Identifier WATER_TEXTURE = Identifier.withDefaultNamespace("block/water_still");
    private static final Identifier LAVA_TEXTURE = Identifier.withDefaultNamespace("block/lava_still");
    private static final Identifier NUTRIENT_TEXTURE =
        Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/nutrient_still");
    private static final int DEFAULT_WATER_COLOR = 0x3F76E4;

    private static final Map<Integer, Identifier> MEDIUM_TEXTURES = Map.of(
        1, Identifier.withDefaultNamespace("block/dirt"),
        2, Identifier.withDefaultNamespace("block/sand"),
        3, Identifier.withDefaultNamespace("block/gravel"),
        4, Identifier.withDefaultNamespace("block/clay"),
        5, Identifier.withDefaultNamespace("block/clay"),
        6, Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/biocharblock")
    );

    private final SpriteGetter spriteGetter;

    public HydroponicContentRenderer(BlockEntityRendererProvider.Context context) {
        this.spriteGetter = context.sprites();
    }

    public static class State extends BlockEntityRenderState {
        public int mediumId;
        public boolean hasFluid;
        public @Nullable Identifier fluidId;
        public int waterColor = DEFAULT_WATER_COLOR;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
        final HydroponicBlockEntity blockEntity,
        final State state,
        final float partialTicks,
        final Vec3 cameraPosition,
        final ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        state.mediumId = blockEntity.getGrowthMediumId();
        state.hasFluid = blockEntity.getWater() > 0;
        state.fluidId = blockEntity.getFluidId();
        if (blockEntity.getLevel() instanceof ClientLevel clientLevel) {
            state.waterColor = BiomeColors.getAverageWaterColor(clientLevel, blockEntity.getBlockPos());
        }
    }

    @Override
    public void submit(
        final State state,
        final PoseStack poseStack,
        final SubmitNodeCollector submitNodeCollector,
        final CameraRenderState camera
    ) {
        if (state.mediumId > 0) {
            Identifier texture = MEDIUM_TEXTURES.get(state.mediumId);
            if (texture != null) {
                final TextureAtlasSprite mediumSprite = this.spriteGetter.get(new SpriteId(BLOCK_ATLAS, texture));
                final int light = state.lightCoords;
                final int overlay = OverlayTexture.NO_OVERLAY;
                submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(BLOCK_ATLAS), (pose, buffer) -> {
                    drawTopQuad(pose, buffer, mediumSprite, light, overlay, 0xFFFFFF, 255, 0.375F, 0.625F, 1.0F);
                });
            }
        }

        if (state.hasFluid) {
            TextureAtlasSprite fluidSprite = this.spriteGetter.get(new SpriteId(BLOCK_ATLAS, fluidTexture(state.fluidId)));
            final int light = state.lightCoords;
            final int overlay = OverlayTexture.NO_OVERLAY;
            final int color = ModFluidIds.WATER.equals(state.fluidId) ? state.waterColor : 0xFFFFFF;
            submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(BLOCK_ATLAS), (pose, buffer) -> {
                drawTopQuad(pose, buffer, fluidSprite, light, overlay, color, 204, 0.0625F, 0.9375F, 0.875F);
            });
        }
    }

    private static Identifier fluidTexture(@Nullable Identifier fluidId) {
        if (ModFluidIds.NUTRIENT.equals(fluidId)) {
            return NUTRIENT_TEXTURE;
        }
        if (ModFluidIds.LAVA.equals(fluidId)) {
            return LAVA_TEXTURE;
        }
        return WATER_TEXTURE;
    }

    private static void drawTopQuad(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite,
        int light, int overlay, int color, int alpha, float x0, float x1, float y) {
        float z0 = x0;
        float z1 = x1;
        float u0 = sprite.getU(0.0F);
        float v0 = sprite.getV(0.0F);
        float u1 = sprite.getU(1.0F);
        float v1 = sprite.getV(1.0F);
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;

        buffer.addVertex(pose, x0, y, z0).setColor(red, green, blue, alpha).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, 0, 1, 0);
        buffer.addVertex(pose, x0, y, z1).setColor(red, green, blue, alpha).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, 0, 1, 0);
        buffer.addVertex(pose, x1, y, z1).setColor(red, green, blue, alpha).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, 0, 1, 0);
        buffer.addVertex(pose, x1, y, z0).setColor(red, green, blue, alpha).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, 0, 1, 0);
    }
}
