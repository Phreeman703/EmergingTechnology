package io.moonman.emergingtechnology.client;

import io.moonman.emergingtechnology.content.MachineContent;
import io.moonman.emergingtechnology.machines.harvester.HarvesterBlockEntity;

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
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import org.jspecify.annotations.Nullable;

/**
 * Robot arm of the Harvester, animated (multiloader port of the stable
 * HarvesterArmRenderer).
 *
 * The placed block renders the static frame only (blockstates/harvester.json
 * points every variant to {@code harvesterframe} — the 38-element frame WITHOUT
 * the arm). The arm (the 14 remaining elements of the old full model) is drawn
 * here as custom geometry, hinge-relative, and swings +-20 degrees over the
 * front edge while the WORKING blockstate is set; idle it stands still
 * (visible always — no more disappearing arm).
 *
 * Orientation: shortest-arc rotation of the model front (-Z) onto the facing
 * (SOUTH is antiparallel -> explicit 180 degrees yaw; both keep the arm
 * upright). Hinge = model point [8, 13, 12] px; boxes are drawn
 * hinge-relative. Vertices use {@code setOverlay(OverlayTexture.NO_OVERLAY)}
 * — in 26.2 {@code setUv1(0,0)} lands on the red damage overlay.
 */
public class HarvesterArmRenderer implements BlockEntityRenderer<HarvesterBlockEntity, HarvesterArmRenderer.State> {

        // The block atlas id; TextureAtlas.LOCATION_BLOCKS is deprecated — same value.
    private static final Identifier BLOCK_ATLAS = Identifier.withDefaultNamespace("textures/atlas/blocks.png");

    private final TextureAtlasSprite whiteSprite;
    private final TextureAtlasSprite yellowSprite;
    private final TextureAtlasSprite greyFlatSprite;
    private final TextureAtlasSprite greySprite;
    private final TextureAtlasSprite darkSprite;

    public HarvesterArmRenderer(BlockEntityRendererProvider.Context context) {
        this.whiteSprite = context.sprites().get(new SpriteId(BLOCK_ATLAS,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/white")));
        this.yellowSprite = context.sprites().get(new SpriteId(BLOCK_ATLAS,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/yellow")));
        this.greyFlatSprite = context.sprites().get(new SpriteId(BLOCK_ATLAS,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/greyflat")));
        this.greySprite = context.sprites().get(new SpriteId(BLOCK_ATLAS,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/grey")));
        this.darkSprite = context.sprites().get(new SpriteId(BLOCK_ATLAS,
            Identifier.fromNamespaceAndPath(MachineContent.MOD_ID, "block/dark")));
    }

    public static class State extends BlockEntityRenderState {
        public float angle;
        public float yaw;
        public float reach;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(
        final HarvesterBlockEntity blockEntity,
        final State state,
        final float partialTicks,
        final Vec3 cameraPosition,
        final ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        // Smooth everything: the block's client ticker eases the yaw toward the
        // current facing (rotateFacing snaps the block model — the arm catches
        // up) and eases the swing in/out; the renderer interpolates prev -> current.
        state.yaw = Mth.lerp(partialTicks, blockEntity.getPrevClientYaw(), blockEntity.getClientYaw());
        state.angle = Mth.lerp(partialTicks, blockEntity.getPrevClientAngle(), blockEntity.getClientAngle());
        state.reach = Mth.lerp(partialTicks, blockEntity.getPrevClientReach(), blockEntity.getClientReach());
    }

    @Override
    public void submit(
        final State state,
        final PoseStack poseStack,
        final SubmitNodeCollector submitNodeCollector,
        final CameraRenderState camera
    ) {
        poseStack.pushPose();

        // The arm leg stands at the PLATE CENTER — the mast pivots around that
        // axis, so it always stays attached to the middle of the base.
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yaw));

        final int light = state.lightCoords;
        final int overlay = OverlayTexture.NO_OVERLAY;

        // Static mast (base + column), center-relative coordinates.
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(BLOCK_ATLAS), (pose, buffer) -> {
            this.drawMast(pose, buffer, light, overlay);
        });

        // The beam + claw pivot on the beam mount at [8, 13, 12] px (relative
        // to the plate center: +0, +5px, +4px) and swing +-20 degrees over the
        // front edge — only the claw part moves, the mast stays upright. The
        // 1.12 harvesterclaw joint also reaches 0.099 blocks toward the crop.
        poseStack.translate(0.0F, 0.3125F, 0.25F + state.reach);
        poseStack.mulPose(Axis.XP.rotationDegrees(state.angle));
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(BLOCK_ATLAS), (pose, buffer) -> {
            this.drawBeam(pose, buffer, light, overlay);
        });

        poseStack.popPose();
    }

    /**
     * The arm parts, element coordinates and FACE TEXTURES 1:1 from the 1.12
     * models/block/harvesterarm.json (its texture #1 = blocks/dark — the dark
     * base/column/bracket parts). Face sprites per box in order
     * [north, south, up, down, east, west].
     *
     * Two groups: the MAST (base + column) is static and drawn center-relative;
     * the BEAM + CLAW pivots on the beam mount [8, 13, 12] px — only the claw
     * part moves, the mast stays upright.
     */
    private void drawMast(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay) {
        TextureAtlasSprite w = this.whiteSprite;
        TextureAtlasSprite y = this.yellowSprite;
        TextureAtlasSprite f = this.greyFlatSprite;
        TextureAtlasSprite g = this.greySprite;
        TextureAtlasSprite d = this.darkSprite;

        // pivot = plate center [8, 8, 8] px
        box(pose, buffer, faces(d, d, d, d, d, d), light, overlay, 8, 8, 8, 6, 4, 6, 10, 7, 10);    // base block (#1 dark)
        box(pose, buffer, faces(y, y, y, y, y, y), light, overlay, 8, 8, 8, 7, 3, 10, 8, 7, 11);     // yellow rod (#9)
        box(pose, buffer, faces(d, d, d, d, d, d), light, overlay, 8, 8, 8, 7, 7, 11, 9, 9, 13);     // column mount (dark)
        box(pose, buffer, faces(w, w, d, w, w, w), light, overlay, 8, 8, 8, 6, 7, 6, 10, 9, 10);     // column collar (white walls, BLACK top cap)
        box(pose, buffer, faces(w, w, g, w, f, w), light, overlay, 8, 8, 8, 7, 7, 10, 9, 9, 11);     // collar ring (#4/#2/#3)
        box(pose, buffer, faces(w, w, w, w, w, f), light, overlay, 8, 8, 8, 9, 9, 11, 11, 14, 13);   // column (#4, west #3)
        box(pose, buffer, faces(d, d, d, d, d, d), light, overlay, 8, 8, 8, 9, 7, 11, 11, 9, 13);    // column foot (#1)
        box(pose, buffer, faces(d, d, d, d, d, d), light, overlay, 8, 8, 8, 9, 14, 11, 11, 16, 13);  // column cap (#1)
        box(pose, buffer, faces(d, d, d, d, d, d), light, overlay, 8, 8, 8, 7, 12, 12, 9, 14, 14);   // rear bracket (#1)
    }

    private void drawBeam(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay) {
        TextureAtlasSprite w = this.whiteSprite;
        TextureAtlasSprite f = this.greyFlatSprite;
        TextureAtlasSprite d = this.darkSprite;

        // pivot = beam mount on the column [8, 13, 12] px
        box(pose, buffer, faces(w, w, w, w, f, w), light, overlay, 8, 13, 12, 7, 12, 5, 9, 14, 12);    // beam (#4, east #3)
        box(pose, buffer, faces(d, d, d, d, d, d), light, overlay, 8, 13, 12, 7, 12, 4, 9, 14, 5);     // beam tip (#1)
        box(pose, buffer, faces(d, w, w, w, w, w), light, overlay, 8, 13, 12, 6, 12, 3, 10, 14, 4);    // beam head (#1 north)
        box(pose, buffer, faces(w, w, w, w, d, w), light, overlay, 8, 13, 12, 6, 12, 1, 7, 13, 3);     // beam claw (#4, east #1)
        box(pose, buffer, faces(w, w, w, w, w, d), light, overlay, 8, 13, 12, 9, 13, 1, 10, 14, 3);    // beam claw (#4, west #1)
    }

    private static TextureAtlasSprite[] faces(TextureAtlasSprite n, TextureAtlasSprite s, TextureAtlasSprite u,
        TextureAtlasSprite d, TextureAtlasSprite e, TextureAtlasSprite w) {
        return new TextureAtlasSprite[]{n, s, u, d, e, w};
    }

    /** Draws one axis-aligned textured box between pixel-space corners,
     *  relative to the given pivot (px units; the pivot transform is already
     *  applied to the PoseStack by the caller). */
    private static void box(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite[] faceSprites,
        int light, int overlay, float pivotX, float pivotY, float pivotZ,
        float x0, float y0, float z0, float x1, float y1, float z1) {
        float ax = (x0 - pivotX) / 16.0F, ay = (y0 - pivotY) / 16.0F, az = (z0 - pivotZ) / 16.0F;
        float bx = (x1 - pivotX) / 16.0F, by = (y1 - pivotY) / 16.0F, bz = (z1 - pivotZ) / 16.0F;

        // Six faces, each as one quad (cutout render type, single-sided); the
        // face order matches the array: north, south, up, down, east, west.
        quad(pose, buffer, light, overlay, faceSprites[0], ax, ay, az, bx, ay, az, bx, by, az, ax, by, az, 0, 0, -1);
        quad(pose, buffer, light, overlay, faceSprites[1], bx, ay, bz, ax, ay, bz, ax, by, bz, bx, by, bz, 0, 0, 1);
        quad(pose, buffer, light, overlay, faceSprites[2], ax, by, az, bx, by, az, bx, by, bz, ax, by, bz, 0, 1, 0);
        quad(pose, buffer, light, overlay, faceSprites[3], ax, ay, bz, bx, ay, bz, bx, ay, az, ax, ay, az, 0, -1, 0);
        quad(pose, buffer, light, overlay, faceSprites[4], bx, ay, az, bx, ay, bz, bx, by, bz, bx, by, az, 1, 0, 0);
        quad(pose, buffer, light, overlay, faceSprites[5], ax, ay, bz, ax, ay, az, ax, by, az, ax, by, bz, -1, 0, 0);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, TextureAtlasSprite sprite,
        float x0, float y0, float z0, float x1, float y1, float z1, float x2, float y2, float z2, float x3, float y3, float z3,
        float nx, float ny, float nz) {
        float u0 = sprite.getU(0.0F);
        float v0 = sprite.getV(0.0F);
        float u1 = sprite.getU(1.0F);
        float v1 = sprite.getV(1.0F);
        buffer.addVertex(pose, x0, y0, z0).setColor(255, 255, 255, 255).setUv(u0, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, x1, y1, z1).setColor(255, 255, 255, 255).setUv(u0, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, x2, y2, z2).setColor(255, 255, 255, 255).setUv(u1, v1).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, x3, y3, z3).setColor(255, 255, 255, 255).setUv(u1, v0).setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
    }
}
