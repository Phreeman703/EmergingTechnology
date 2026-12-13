package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.generators.WindBlockEntity;
import io.moonman.emergingtechnology.machines.generators.blocks.WindBlock;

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
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

import org.joml.Quaternionf;

/**
 * Client renderer for the wind generator rotor.
 *
 * The placed block renders only the static frame (blockstates/wind.json points
 * every variant to the {@code windframe} model — base plate, mast brackets).
 * The spinning rotor (the 1.12 {@code windturbine} armature joint: central
 * column, two yellow rods, white cross-bars, container cap) is drawn here as
 * custom geometry with the exact 1.12 element boxes, pivoting around the model
 * point [8, 11, 8] px and spinning around the joint's axis_y.
 *
 * Rotation speed comes from the synced TURBINE blockstate (0 off, 1 slow,
 * 2 fast); the tile accumulates the angle on the CLIENT ticker (see
 * {@link WindBlockEntity#clientTick}) and the renderer lerps prev/current.
 * Ported 1:1 from the stable WindTurbineRenderer.
 */
public class WindTurbineRenderer implements BlockEntityRenderer<WindBlockEntity, WindTurbineRenderer.State> {

        // The block atlas id; TextureAtlas.LOCATION_BLOCKS is deprecated — same value.
    private static final Identifier BLOCK_ATLAS = Identifier.withDefaultNamespace("textures/atlas/blocks.png");

    private final TextureAtlasSprite whiteSprite;
    private final TextureAtlasSprite yellowSprite;
    private final TextureAtlasSprite containerSprite;

    public WindTurbineRenderer(BlockEntityRendererProvider.Context context) {
        this.whiteSprite = context.sprites().get(new SpriteId(BLOCK_ATLAS,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/white")));
        this.yellowSprite = context.sprites().get(new SpriteId(BLOCK_ATLAS,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/yellow")));
        this.containerSprite = context.sprites().get(new SpriteId(BLOCK_ATLAS,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/container")));
    }

    public static class State extends BlockEntityRenderState {
        public float angle;
        public Direction facing = Direction.UP;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
        final WindBlockEntity blockEntity,
        final State state,
        final float partialTicks,
        final Vec3 cameraPosition,
        final ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        // Smooth interpolation between the tile's client ticks (vanilla
        // EnchantTableRenderer does the same with its flip/open fields).
        state.angle = Mth.lerp(partialTicks, blockEntity.getPrevClientAngle(), blockEntity.getClientAngle());
        state.facing = blockEntity.getBlockState().getValue(WindBlock.FACING);
    }

    @Override
    public void submit(
        final State state,
        final PoseStack poseStack,
        final SubmitNodeCollector submitNodeCollector,
        final CameraRenderState camera
    ) {
        poseStack.pushPose();

        // Pivot: block center, pushed 3px (0.1875) out along the mounting
        // normal — the 1.12 armature origin [8, 11, 8] px generalized to any
        // facing (floor: [8,11,8]; wall: centered on the plate face).
        Direction facing = state.facing;
        poseStack.translate(
            0.5F + facing.getStepX() * 0.1875F,
            0.5F + facing.getStepY() * 0.1875F,
            0.5F + facing.getStepZ() * 0.1875F
        );

        // Orient the model +Y (the rotor column) along the mounting normal —
        // shortest-arc rotation, no per-facing magic numbers. For UP this is
        // the identity (the confirmed floor look); for walls the column points
        // straight out of the wall and the rotor wheel stands vertical.
        poseStack.mulPose(new Quaternionf().rotationTo(
            0.0F, 1.0F, 0.0F,
            facing.getStepX(), facing.getStepY(), facing.getStepZ()
        ));

        // The 1.12 armature clip: uniform axis_y rotation (model-space spin
        // around the rotor's own column axis).
        poseStack.mulPose(Axis.YP.rotationDegrees(state.angle));

        final int light = state.lightCoords;
        final int overlay = OverlayTexture.NO_OVERLAY;

        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(BLOCK_ATLAS), (pose, buffer) -> {
            this.drawRotor(pose, buffer, light, overlay);
        });

        poseStack.popPose();
    }

    /**
     * The rotor boxes, element coordinates 1:1 from the 1.12
     * models/block/windturbine.json (pixel units, block-local 0..16).
     */
    private void drawRotor(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay) {
        box(pose, buffer, this.whiteSprite, light, overlay, 7, 4, 7, 9, 15, 9);      // central column
        box(pose, buffer, this.yellowSprite, light, overlay, 7, 5, 12, 8, 15, 13);   // yellow rod (back)
        box(pose, buffer, this.yellowSprite, light, overlay, 8, 5, 3, 9, 15, 4);     // yellow rod (front)
        box(pose, buffer, this.whiteSprite, light, overlay, 8, 14, 4, 9, 15, 7);     // cross-bar
        box(pose, buffer, this.whiteSprite, light, overlay, 8, 5, 4, 9, 6, 7);       // cross-bar
        box(pose, buffer, this.whiteSprite, light, overlay, 7, 14, 9, 8, 15, 12);    // cross-bar
        box(pose, buffer, this.whiteSprite, light, overlay, 7, 5, 9, 8, 6, 12);      // cross-bar
        box(pose, buffer, this.containerSprite, light, overlay, 7, 15, 7, 9, 16, 9); // top cap
    }

    /** Draws one axis-aligned textured box between pixel-space corners.
     *  Coordinates are block-corner-origin pixels; the pivot (the 1.12
     *  armature origin [8, 11, 8] px, already applied to the PoseStack) is
     *  subtracted here, otherwise the rotor renders a full pivot-height above
     *  the machine and orbits around the spin axis instead of spinning in
     *  place (the beta.59 bug). */
    private static final float PIVOT_X = 8.0F;
    private static final float PIVOT_Y = 11.0F;
    private static final float PIVOT_Z = 8.0F;

    private static void box(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite sprite,
        int light, int overlay, float x0, float y0, float z0, float x1, float y1, float z1) {
        float ax = (x0 - PIVOT_X) / 16.0F, ay = (y0 - PIVOT_Y) / 16.0F, az = (z0 - PIVOT_Z) / 16.0F;
        float bx = (x1 - PIVOT_X) / 16.0F, by = (y1 - PIVOT_Y) / 16.0F, bz = (z1 - PIVOT_Z) / 16.0F;
        float u0 = sprite.getU(0.0F);
        float v0 = sprite.getV(0.0F);
        float u1 = sprite.getU(1.0F);
        float v1 = sprite.getV(1.0F);

        // Six faces, each as one quad (cutout render type, single-sided).
        quad(pose, buffer, light, overlay, u0, v0, u1, v1, ax, ay, az, bx, ay, az, bx, by, az, ax, by, az, 0, 0, -1);
        quad(pose, buffer, light, overlay, u0, v0, u1, v1, bx, ay, bz, ax, ay, bz, ax, by, bz, bx, by, bz, 0, 0, 1);
        quad(pose, buffer, light, overlay, u0, v0, u1, v1, ax, by, az, bx, by, az, bx, by, bz, ax, by, bz, 0, 1, 0);
        quad(pose, buffer, light, overlay, u0, v0, u1, v1, ax, ay, bz, bx, ay, bz, bx, ay, az, ax, ay, az, 0, -1, 0);
        quad(pose, buffer, light, overlay, u0, v0, u1, v1, bx, ay, az, bx, ay, bz, bx, by, bz, bx, by, az, 1, 0, 0);
        quad(pose, buffer, light, overlay, u0, v0, u1, v1, ax, ay, bz, ax, ay, az, ax, by, az, ax, by, az, -1, 0, 0);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay,
        float u0, float v0, float u1, float v1,
        float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
        float nx, float ny, float nz) {
        buffer.addVertex(pose, x0, y0, z0).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
