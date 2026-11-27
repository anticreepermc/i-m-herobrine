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
    private static final float PREVIEW_BLOCK_SPACING = 0.88F;
    private final Consumer<HerobrineAction> sender;
    private int selectedIndex;
    private int page;
    private static int previewRotation;

    public HerobrineMenuScreen(Consumer<HerobrineAction> sender) {
        super(Component.translatable("screen.imherobrine.title"));
        this.sender = sender;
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
        float minProjectedX = Float.POSITIVE_INFINITY;
        float maxProjectedX = Float.NEGATIVE_INFINITY;
        float minProjectedY = Float.POSITIVE_INFINITY;
        float maxProjectedY = Float.NEGATIVE_INFINITY;
        for (var block : blocks) {
            int[] rotated = rotatePreview(block.x(), block.z(), rotation);
            float x = rotated[0] * 0.79F - rotated[1] * 0.62F;
            float y = rotated[0] * 0.29F + rotated[1] * 0.37F - block.y() * 0.88F;
            minProjectedX = Math.min(minProjectedX, x);
            maxProjectedX = Math.max(maxProjectedX, x);
            minProjectedY = Math.min(minProjectedY, y);
            maxProjectedY = Math.max(maxProjectedY, y);
        }
        float scale = Math.min(0.9F, Math.min((previewWidth - 24.0F) / ((maxProjectedX - minProjectedX + 1.0F) * 16.0F),
                96.0F / ((maxProjectedY - minProjectedY + 1.0F) * 16.0F)));
        float centerX = (minProjectedX + maxProjectedX) / 2.0F;
        float centerY = (minProjectedY + maxProjectedY) / 2.0F;

        var matrix = graphics.pose();
        matrix.pushMatrix();
        matrix.translate(center, top + 66);
        matrix.scale(scale, scale);
        blocks.stream()
                .sorted(java.util.Comparator.comparingDouble(block -> {
                    int[] rotated = rotatePreview(block.x(), block.z(), rotation);
                    return rotated[0] * 0.62D + rotated[1] * 0.79D + block.y() * 0.47D;
                }))
                .forEach(block -> {
                    int[] rotated = rotatePreview(block.x(), block.z(), rotation);
                    float x = rotated[0] * 0.79F - rotated[1] * 0.62F - centerX;
                    float y = rotated[0] * 0.29F + rotated[1] * 0.37F - block.y() * 0.88F - centerY;
                    var stack = block.state().getBlock().asItem().getDefaultInstance();
                    if (!stack.isEmpty()) graphics.renderItem(stack,
                            Math.round(x * 16.0F * PREVIEW_BLOCK_SPACING - 8.0F),
                            Math.round(y * 16.0F * PREVIEW_BLOCK_SPACING - 8.0F));
                });
        matrix.popMatrix();
    }

    private static int[] rotatePreview(int x, int z, int rotation) {
        return switch (Math.floorMod(rotation, 4)) {
            case 1 -> new int[]{-z, x};
            case 2 -> new int[]{-x, -z};
            case 3 -> new int[]{z, -x};
            default -> new int[]{x, z};
        };
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
