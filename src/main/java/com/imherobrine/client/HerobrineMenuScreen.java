package com.imherobrine.client;

import com.imherobrine.common.HerobrineAction;
import com.imherobrine.common.HerobrineClientConfig;
import com.imherobrine.common.HerobrineStructureBuilder;
import com.imherobrine.common.HerobrineStructureType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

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

        float minX = Float.POSITIVE_INFINITY;
        float maxX = Float.NEGATIVE_INFINITY;
        float minY = Float.POSITIVE_INFINITY;
        float maxY = Float.NEGATIVE_INFINITY;
        for (var block : blocks) {
            var rotated = HerobrineStructureBuilder.rotateOffset(block.x(), block.z(), rotation);
            float x = (rotated.x() - rotated.z()) * 0.70710677F;
            float y = (rotated.x() + rotated.z()) * 0.35355338F - block.y() * 0.8660254F;
            minX = Math.min(minX, x - 0.70710677F);
            maxX = Math.max(maxX, x + 0.70710677F);
            minY = Math.min(minY, y - 0.96F);
            maxY = Math.max(maxY, y + 0.96F);
        }
        float scale = Math.min((previewWidth - 30.0F) / Math.max(1.0F, (maxX - minX) * 16.0F),
                (bottom - top - 30.0F) / Math.max(1.0F, (maxY - minY) * 16.0F));
        scale = Math.min(scale, 1.4F);
        float centerX = (minX + maxX) * 0.5F;
        float centerY = (minY + maxY) * 0.5F;

        graphics.pose().pushMatrix();
        graphics.pose().translate(center, top + (bottom - top) * 0.56F);
        graphics.pose().scale(scale, scale);
        blocks.stream()
                .sorted(java.util.Comparator.comparingDouble(block -> {
                    var rotated = HerobrineStructureBuilder.rotateOffset(block.x(), block.z(), rotation);
                    return rotated.x() + rotated.z() - block.y();
                }))
                .forEach(block -> {
                    var rotated = HerobrineStructureBuilder.rotateOffset(block.x(), block.z(), rotation);
                    float x = (rotated.x() - rotated.z()) * 0.70710677F - centerX;
                    float y = (rotated.x() + rotated.z()) * 0.35355338F - block.y() * 0.8660254F - centerY;
                    var stack = block.state().getBlock().asItem().getDefaultInstance();
                    if (!stack.isEmpty()) graphics.renderItem(stack, Math.round(x * 16.0F - 8.0F), Math.round(y * 16.0F - 8.0F));
                });
        graphics.pose().popMatrix();
        graphics.renderOutline(left, top, previewWidth, bottom - top, 0xFF68798D);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
