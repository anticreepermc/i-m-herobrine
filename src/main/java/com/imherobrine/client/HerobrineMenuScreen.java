package com.imherobrine.client;

import com.imherobrine.common.HerobrineAction;
import com.imherobrine.common.HerobrineClientConfig;
import com.imherobrine.common.HerobrineStructureBuilder;
import com.imherobrine.common.HerobrineStructureType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Rotation;

import java.util.function.Consumer;

public final class HerobrineMenuScreen extends Screen {
    private final Consumer<HerobrineAction> sender;
    private int selectedIndex;
    private int page;
    private int previewRotation;

    public HerobrineMenuScreen(Consumer<HerobrineAction> sender) {
        super(Component.translatable("screen.imherobrine.title"));
        this.sender = sender;
        this.sender.accept(HerobrineAction.RESET_STRUCTURE_ROTATION);
    }

    @Override
    protected void init() {
        clearWidgets();
        int center = width / 2;
        int top = height / 2 - 92;
        addRenderableWidget(Button.builder(Component.translatable("screen.imherobrine.lightning"), button -> {
            page = 0;
            rebuildWidgets();
        }).bounds(center - 154, top, 150, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("screen.imherobrine.structures"), button -> {
            page = 1;
            rebuildWidgets();
        }).bounds(center + 4, top, 150, 20).build());

        if (page == 0) {
            addAction(center, top + 30, "screen.imherobrine.bolt_single", HerobrineAction.SET_LIGHTNING_SINGLE);
            addAction(center, top + 53, "screen.imherobrine.bolt_burst", HerobrineAction.SET_LIGHTNING_BURST);
            addAction(center, top + 76, "screen.imherobrine.bolt_chain", HerobrineAction.SET_LIGHTNING_CHAIN);
            addAction(center, top + 99, "screen.imherobrine.bolt_ring", HerobrineAction.SET_LIGHTNING_RING);
            addAction(center, top + 122, "screen.imherobrine.bolt_storm", HerobrineAction.SET_LIGHTNING_STORM);
            addAction(center, top + 145, "screen.imherobrine.bolt_non_players", HerobrineAction.SET_LIGHTNING_NON_PLAYERS);
            addAction(center, top + 168, "screen.imherobrine.bolt_all_players", HerobrineAction.SET_LIGHTNING_ALL_PLAYERS);
            addRenderableWidget(Button.builder(Component.translatable("screen.imherobrine.strike"), button -> send(HerobrineAction.LIGHTNING))
                    .bounds(center - 100, top + 192, 200, 20).build());
        } else {
            HerobrineStructureType[] types = HerobrineStructureType.values();
            selectedIndex = Math.floorMod(selectedIndex, types.length);
            addRenderableWidget(Button.builder(Component.translatable("screen.imherobrine.previous"), button -> {
                selectedIndex = Math.floorMod(selectedIndex - 1, types.length);
                rebuildWidgets();
            }).bounds(center - 154, top + 29, 92, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.imherobrine.next"), button -> {
                selectedIndex = (selectedIndex + 1) % types.length;
                rebuildWidgets();
            }).bounds(center + 62, top + 29, 92, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.imherobrine.select"), button -> send(types[selectedIndex].selectionAction()))
                    .bounds(center - 49, top + 29, 98, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.imherobrine.rotate"), button -> {
                previewRotation = (previewRotation + 1) % 4;
                send(HerobrineAction.ROTATE_STRUCTURE);
            })
                    .bounds(center - 154, top + 182, 98, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.imherobrine.build"), button -> {
                send(types[selectedIndex].selectionAction());
                send(HerobrineAction.BUILD_SELECTED_STRUCTURE);
            }).bounds(center - 49, top + 182, 98, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                    .bounds(center + 56, top + 182, 98, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.imherobrine.import_help"), button -> {
                if (minecraft != null && minecraft.player != null) minecraft.player.displayClientMessage(
                        Component.translatable("message.imherobrine.import_help"), false);
            }).bounds(center - 154, top + 205, 150, 20).build());
            addRenderableWidget(Button.builder(Component.translatable("screen.imherobrine.reset_rotation"), button -> {
                previewRotation = 0;
                send(HerobrineAction.RESET_STRUCTURE_ROTATION);
            })
                    .bounds(center + 4, top + 205, 150, 20).build());
        }
    }

    private void addAction(int center, int y, String labelKey, HerobrineAction action) {
        addRenderableWidget(Button.builder(Component.translatable(labelKey), button -> send(action))
                .bounds(center - 100, y, 200, 20).build());
    }

    private void send(HerobrineAction action) {
        sender.accept(action);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int center = width / 2;
        int top = height / 2 - 92;
        graphics.drawCenteredString(font, title, center, top - 20, 0xFFFFFF);
        if (page == 1) {
            HerobrineStructureType type = HerobrineStructureType.values()[Math.floorMod(selectedIndex, HerobrineStructureType.values().length)];
            graphics.drawCenteredString(font, type.title(), center, top + 43, 0xFFE080);
            if (HerobrineClientConfig.previewEnabled()) {
                drawPreview(graphics, center, top + 52, type, previewRotation);
            } else {
                graphics.drawCenteredString(font, Component.translatable("screen.imherobrine.preview_disabled"), center, top + 97, 0xFFAAAAAA);
            }
        } else {
            graphics.drawCenteredString(font, Component.translatable("screen.imherobrine.lightning_hint"), center, top + 145, 0xB0B0B0);
        }
    }

    private void drawPreview(GuiGraphics graphics, int center, int top, HerobrineStructureType type, int rotation) {
        int previewWidth = Math.min(360, width - 24);
        int left = center - previewWidth / 2;
        int right = center + previewWidth / 2;
        int bottom = top + 124;
        graphics.fill(left, top, right, bottom, 0xD010141B);
        graphics.fill(left, top, right, top + 1, 0xFF68798D);
        graphics.fill(left, bottom - 1, right, bottom, 0xFF68798D);
        graphics.fill(left, top, left + 1, bottom, 0xFF68798D);
        graphics.fill(right - 1, top, right, bottom, 0xFF68798D);
        graphics.drawString(font, Component.translatable("screen.imherobrine.rotation", rotation * 90), left + 7, top + 5, 0xFFD0D8E0, false);

        var blocks = HerobrineStructureBuilder.previewBlocks(type);
        if (blocks.isEmpty() || minecraft == null) return;

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minY = blocks.stream().mapToInt(HerobrineStructureBuilder.PreviewBlock::y).min().orElse(0);
        int maxY = blocks.stream().mapToInt(HerobrineStructureBuilder.PreviewBlock::y).max().orElse(0) + 1;
        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (var block : blocks) {
            var rotated = HerobrineStructureBuilder.rotateOffset(block.x(), block.z(), rotation);
            minX = Math.min(minX, rotated.x());
            maxX = Math.max(maxX, rotated.x() + 1);
            minZ = Math.min(minZ, rotated.z());
            maxZ = Math.max(maxZ, rotated.z() + 1);
        }

        float centerWorldX = (minX + maxX) * 0.5F;
        float centerWorldY = (minY + maxY) * 0.5F;
        float centerWorldZ = (minZ + maxZ) * 0.5F;
        float yaw = (float) Math.toRadians(45.0D);
        float pitch = (float) Math.toRadians(30.0D);
        float cosYaw = (float) Math.cos(yaw);
        float sinYaw = (float) Math.sin(yaw);
        float cosPitch = (float) Math.cos(pitch);
        float sinPitch = (float) Math.sin(pitch);
        float projectedWidth = 0.0F;
        float projectedHeight = 0.0F;

        for (int xSide = 0; xSide <= 1; xSide++) for (int ySide = 0; ySide <= 1; ySide++) for (int zSide = 0; zSide <= 1; zSide++) {
            float x = (xSide == 0 ? minX : maxX) - centerWorldX;
            float y = (ySide == 0 ? minY : maxY) - centerWorldY;
            float z = (zSide == 0 ? minZ : maxZ) - centerWorldZ;
            float rotatedX = x * cosYaw - z * sinYaw;
            float rotatedZ = x * sinYaw + z * cosYaw;
            float rotatedY = y * cosPitch - rotatedZ * sinPitch;
            projectedWidth = Math.max(projectedWidth, Math.abs(rotatedX));
            projectedHeight = Math.max(projectedHeight, Math.abs(rotatedY));
        }

        float scale = Math.min((previewWidth - 32.0F) / Math.max(1.0F, projectedWidth * 2.0F),
                (bottom - top - 30.0F) / Math.max(1.0F, projectedHeight * 2.0F));
        scale = Math.min(scale, 18.0F);

        graphics.flush();
        PoseStack pose = new PoseStack();
        pose.translate(center, top + (bottom - top) * 0.56F, 100.0F);
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(30.0F));
        pose.mulPose(Axis.YP.rotationDegrees(45.0F));
        pose.translate(-centerWorldX, -centerWorldY, -centerWorldZ);

        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        for (var block : blocks) {
            pose.pushPose();
            var rotated = HerobrineStructureBuilder.rotateOffset(block.x(), block.z(), rotation);
            pose.translate(rotated.x(), block.y(), rotated.z());
            var state = block.state();
            for (int turn = 0; turn < Math.floorMod(rotation, 4); turn++) state = state.rotate(Rotation.CLOCKWISE_90);
            minecraft.getBlockRenderer().renderSingleBlock(state, pose, buffers, 0x00F000F0, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        buffers.endBatch();
        graphics.flush();
        graphics.renderOutline(left, top, previewWidth, bottom - top, 0xFF68798D);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
