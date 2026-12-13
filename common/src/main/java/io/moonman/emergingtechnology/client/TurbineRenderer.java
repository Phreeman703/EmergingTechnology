package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.machines.MachineBlock;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/**
 * Client renderer for the tidal turbine (scrubber follows with batch 5).
 *
 * Replaces the 1.12 Forge AnimationStateMachine system (armatures/asms), which
 * no longer exists in modern Forge: the static frame model is baked (selected
 * by the {@code turbine} blockstate), and this renderer draws the original
 * armature boxes with {@link SubmitNodeCollector#submitCustomGeometry}.
 * Ported 1:1 from the stable TurbineRenderer.
 */
public abstract class TurbineRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, TurbineRenderer.State> {

        // The block atlas id; TextureAtlas.LOCATION_BLOCKS is deprecated — same value.
    private static final Identifier BLOCK_ATLAS = Identifier.withDefaultNamespace("textures/atlas/blocks.png");

    protected final float centerY;
    protected final float degreesPerTickSlow;
    protected final float degreesPerTickFast;

    protected TurbineRenderer(BlockEntityRendererProvider.Context context, float centerY,
        float degreesPerTickSlow, float degreesPerTickFast) {
        this.centerY = centerY;
        this.degreesPerTickSlow = degreesPerTickSlow;
        this.degreesPerTickFast = degreesPerTickFast;
    }

    public static class State extends BlockEntityRenderState {
        public float angle;
        public int turbine;
        public Direction facing = Direction.NORTH;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    /** Current turbine blockstate value for this block entity (0 off, 1 slow, 2 fast). */
    protected abstract int getTurbineState(T blockEntity);

    @Override
    public void extractRenderState(
        final T blockEntity,
        final State state,
        final float partialTicks,
        final Vec3 cameraPosition,
        final ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);

        state.turbine = this.getTurbineState(blockEntity);
        state.facing = this.getRotorFacing(blockEntity, blockEntity.getBlockState());
        float degreesPerTick = switch (state.turbine) {
            case 2 -> this.degreesPerTickFast;
            case 1 -> this.degreesPerTickSlow;
            default -> 0.0F;
        };

        // Wrap the tick count so the angle stays a precise float over long sessions.
        long gameTime = blockEntity.getLevel() != null ? blockEntity.getLevel().getGameTime() % 720720L : 0L;
        state.angle = gameTime * degreesPerTick + partialTicks * degreesPerTick;
    }

    @Override
    public void submit(
        final State state,
        final PoseStack poseStack,
        final SubmitNodeCollector submitNodeCollector,
        final CameraRenderState camera
    ) {
        if (state.turbine == 0) {
            return;
        }

        poseStack.pushPose();
        this.applyRotorTransform(poseStack, state);

        // Orient the horizontal rotation axis along the machine's facing.
        // (north model yaw = 0 => world rotation = facing yaw - 180)
        poseStack.mulPose(Axis.YP.rotationDegrees(state.facing.toYRot() - 180.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(state.angle + this.getRestingRotorAngle()));

        final int light = state.lightCoords;

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(BLOCK_ATLAS), (pose, buffer) -> {
            this.drawRotor(pose, buffer, light);
        });

        poseStack.popPose();
    }

    /** Initial rotation authored into the original armature model. */
    protected float getRestingRotorAngle() {
        return 0.0F;
    }

    /** Draws the rotor in the pose already oriented to its spin frame. */
    protected abstract void drawRotor(PoseStack.Pose pose, VertexConsumer buffer, int light);

    /** Horizontal facing of the rotor's machine. */
    protected Direction getRotorFacing(T blockEntity, BlockState blockState) {
        return blockState.hasProperty(MachineBlock.FACING)
            ? blockState.getValue(MachineBlock.FACING)
            : Direction.UP;
    }

    /**
     * Positions the rotor spin center. Default: block center + centerY offset.
     * Renderers override this to rotate the rotor frame to the block facing.
     */
    protected void applyRotorTransform(PoseStack poseStack, State state) {
        poseStack.translate(0.5F, this.centerY, 0.5F);
    }

    protected static TextureAtlasSprite[] faces(TextureAtlasSprite n, TextureAtlasSprite s, TextureAtlasSprite u,
        TextureAtlasSprite d, TextureAtlasSprite e, TextureAtlasSprite w) {
        return new TextureAtlasSprite[]{n, s, u, d, e, w};
    }

    /** Draws an original armature box around the shared [8,8,8] pivot. */
    protected static void box(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite[] faceSprites,
        int light, float x0, float y0, float z0, float x1, float y1, float z1) {
        box(pose, buffer, faceSprites, light, x0, y0, z0, x1, y1, z1, null);
    }

    protected static void box(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite[] faceSprites,
        int light, float x0, float y0, float z0, float x1, float y1, float z1, float[] northUv) {
        float ax = (x0 - 8.0F) / 16.0F;
        float ay = (y0 - 8.0F) / 16.0F;
        float az = (z0 - 8.0F) / 16.0F;
        float bx = (x1 - 8.0F) / 16.0F;
        float by = (y1 - 8.0F) / 16.0F;
        float bz = (z1 - 8.0F) / 16.0F;
        int overlay = OverlayTexture.NO_OVERLAY;

        quad(pose, buffer, light, overlay, faceSprites[0], ax, ay, az, bx, ay, az, bx, by, az, ax, by, az, 0, 0, -1, northUv);
        quad(pose, buffer, light, overlay, faceSprites[1], bx, ay, bz, ax, ay, bz, ax, by, bz, bx, by, bz, 0, 0, 1, null);
        quad(pose, buffer, light, overlay, faceSprites[2], ax, by, az, bx, by, az, bx, by, bz, ax, by, bz, 0, 1, 0, null);
        quad(pose, buffer, light, overlay, faceSprites[3], ax, ay, bz, bx, ay, bz, bx, ay, az, ax, ay, az, 0, -1, 0, null);
        quad(pose, buffer, light, overlay, faceSprites[4], bx, ay, az, bx, ay, bz, bx, by, bz, bx, by, az, 1, 0, 0, null);
        quad(pose, buffer, light, overlay, faceSprites[5], ax, ay, bz, ax, ay, az, ax, by, az, ax, by, bz, -1, 0, 0, null);
    }

    protected static void quad(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay,
        TextureAtlasSprite sprite, float x0, float y0, float z0, float x1, float y1, float z1,
        float x2, float y2, float z2, float x3, float y3, float z3, float nx, float ny, float nz) {
        quad(pose, buffer, light, overlay, sprite, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3, nx, ny, nz, null);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay,
        TextureAtlasSprite sprite, float x0, float y0, float z0, float x1, float y1, float z1,
        float x2, float y2, float z2, float x3, float y3, float z3, float nx, float ny, float nz, float[] uv) {
        float u0 = uv == null ? sprite.getU(0.0F) : sprite.getU(uv[0] / 16.0F);
        float v0 = uv == null ? sprite.getV(0.0F) : sprite.getV(uv[1] / 16.0F);
        float u1 = uv == null ? sprite.getU(1.0F) : sprite.getU(uv[2] / 16.0F);
        float v1 = uv == null ? sprite.getV(1.0F) : sprite.getV(uv[3] / 16.0F);
        buffer.addVertex(pose, x0, y0, z0).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
