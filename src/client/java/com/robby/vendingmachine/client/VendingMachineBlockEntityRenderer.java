package com.robby.vendingmachine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.robby.vendingmachine.VendingMachineMod;
import com.robby.vendingmachine.block.VendingMachineBlock;
import com.robby.vendingmachine.blockentity.VendingMachineBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

public final class VendingMachineBlockEntityRenderer implements BlockEntityRenderer<VendingMachineBlockEntity, VendingMachineBlockEntityRenderer.State> {
    private static final Identifier INGOTS = signTexture("ingots");
    private static final Identifier FOOD = signTexture("food");
    private static final Identifier TOOLS = signTexture("tools");
    private static final Identifier[] SIGNS = {INGOTS, FOOD, TOOLS, INGOTS, FOOD, TOOLS, INGOTS};

    private static Identifier signTexture(String name) {
        return Identifier.fromNamespaceAndPath(VendingMachineMod.MOD_ID, "textures/sign/vendor_sign_" + name + ".png");
    }

    private final ItemModelResolver itemModelResolver;
    public VendingMachineBlockEntityRenderer(BlockEntityRendererProvider.Context context) { this.itemModelResolver = context.itemModelResolver(); }

    @Override public State createRenderState() { return new State(); }

    @Override
    public void extractRenderState(VendingMachineBlockEntity entity, State state, float partialTick, Vec3 cameraPosition,
                                  ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderer.super.extractRenderState(entity, state, partialTick, cameraPosition, breakProgress);
        BlockState blockState = entity.getBlockState();
        state.lower = blockState.getValue(VendingMachineBlock.HALF) == DoubleBlockHalf.LOWER;
        state.facing = blockState.getValue(VendingMachineBlock.FACING);
        state.sign = Math.floorMod(entity.getSignPreset(), SIGNS.length);
        state.items = new ItemStackRenderState[VendingMachineBlockEntity.SALE_SLOT_COUNT];
        for (int i = 0; i < state.items.length; i++) {
            ItemStackRenderState item = new ItemStackRenderState();
            this.itemModelResolver.updateForTopItem(item, entity.getConfiguredSellStack(i), ItemDisplayContext.FIXED, entity.getLevel(), null, i);
            state.items[i] = item;
        }
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.lower) return;
        poseStack.pushPose();
        float rotation = switch (state.facing) {
            case NORTH -> 180.0F;
            case SOUTH -> 0.0F;
            case WEST -> 270.0F;
            case EAST -> 90.0F;
            default -> 0.0F;
        };
        poseStack.translate(0.5D, 0.0D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
        poseStack.translate(-0.5D, 0.0D, -0.5D);
        submitSign(poseStack, collector, SIGNS[state.sign]);
        float[] xs = {3.4F / 16.0F, 6.0F / 16.0F, 8.6F / 16.0F};
        float[] ys = {19.55F / 16.0F, 15.55F / 16.0F, 11.55F / 16.0F};
        for (int i = 0; i < state.items.length; i++) {
            ItemStackRenderState item = state.items[i];
            if (item.isEmpty()) continue;
            poseStack.pushPose();
            poseStack.translate(xs[i % 3], ys[i / 3], 14.85F / 16.0F);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
            poseStack.scale(0.16F, 0.16F, 0.16F);
            item.submit(poseStack, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
        poseStack.popPose();
    }

    private void submitSign(PoseStack poseStack, SubmitNodeCollector collector, Identifier texture) {
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(texture), (pose, buffer) -> {
            Matrix4f matrix = pose.pose();
            addVertex(buffer, matrix, 2.0F / 16, 27.0F / 16, 15.55F / 16, 0, 0);
            addVertex(buffer, matrix, 10.0F / 16, 27.0F / 16, 15.55F / 16, 1, 0);
            addVertex(buffer, matrix, 10.0F / 16, 24.0F / 16, 15.55F / 16, 1, 1);
            addVertex(buffer, matrix, 2.0F / 16, 24.0F / 16, 15.55F / 16, 0, 1);
        });
    }

    private static void addVertex(VertexConsumer consumer, Matrix4f pose, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(255,255,255,255).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(0,0,1);
    }

    public static final class State extends BlockEntityRenderState {
        private boolean lower;
        private Direction facing = Direction.SOUTH;
        private int sign;
        private ItemStackRenderState[] items = new ItemStackRenderState[0];
    }
}
