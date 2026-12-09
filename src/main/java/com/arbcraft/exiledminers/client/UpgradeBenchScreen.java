package com.arbcraft.exiledminers.client;

import com.arbcraft.exiledminers.workshop.BenchUpgrade;
import com.arbcraft.exiledminers.workshop.UpgradeBenchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

public final class UpgradeBenchScreen extends AbstractContainerScreen<UpgradeBenchMenu> {
    private static final String TEXT = "arbcraftexiledminers.bench.";
    private static final int PANEL_WIDTH = 130;
    private static final int PANEL_GAP = 6;
    private static final int ROW_HEIGHT = 18;
    private static final int GOLD = 0xFFFFCF78;
    private static final int LIGHT = 0xFFE1E7EC;
    private static final int MUTED = 0xFFA8B5C2;

    public UpgradeBenchScreen(UpgradeBenchMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        leftPos = (width - imageWidth - PANEL_GAP - PANEL_WIDTH) / 2;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        drawPanel(graphics, leftPos, topPos, imageWidth, imageHeight);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x - 1;
            int y = topPos + slot.y - 1;
            graphics.fill(x, y, x + 18, y + 18, 0xFF12171F);
            graphics.renderOutline(x, y, 18, 18, 0xFF536171);
        }
        graphics.drawString(font, "→", leftPos + 116, topPos + 50, GOLD);
        drawRecipes(graphics);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawCenteredString(font, Component.translatable(TEXT + "title", menu.tier()), imageWidth / 2, 9, GOLD);
        graphics.drawCenteredString(font, Component.translatable(TEXT + "tool"), 26, 34, MUTED);
        graphics.drawCenteredString(font, Component.translatable(TEXT + "input"), 78, 34, MUTED);
        graphics.drawCenteredString(font, Component.translatable(TEXT + "result"), 148, 34, MUTED);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, MUTED);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        int index = (mouseY - topPos - 3) / ROW_HEIGHT;
        if (mouseX >= recipeLeft() && mouseX < recipeLeft() + PANEL_WIDTH
                && mouseY >= topPos + 3 && index < BenchUpgrade.RECIPES.size()) {
            BenchUpgrade recipe = BenchUpgrade.RECIPES.get(index);
            graphics.renderComponentTooltip(font, List.of(
                    Component.translatable(recipe.translationKey()),
                    Component.translatable(recipe.translationKey() + ".effect"),
                    Component.translatable(TEXT + "requires", recipe.tier()),
                    Component.translatable(TEXT + "ingredients", recipe.catalyst().getDescription(), recipe.reagent().getDescription())),
                    mouseX, mouseY);
        }
    }

    private void drawRecipes(GuiGraphics graphics) {
        int left = recipeLeft();
        drawPanel(graphics, left, topPos, PANEL_WIDTH, imageHeight);
        for (int i = 0; i < BenchUpgrade.RECIPES.size(); i++) {
            BenchUpgrade recipe = BenchUpgrade.RECIPES.get(i);
            int y = topPos + 3 + i * ROW_HEIGHT;
            boolean available = recipe.tier() <= menu.tier();
            if (i % 2 == 0) {
                graphics.fill(left + 2, y, left + PANEL_WIDTH - 2, y + ROW_HEIGHT, 0xFF232E3A);
            }
            graphics.renderItem(recipe.catalyst().getDefaultInstance(), left + 6, y + 1);
            graphics.renderItem(recipe.reagent().getDefaultInstance(), left + 25, y + 1);
            String nameKey = recipe.translationKey();
            Component name = Component.translatableWithFallback(nameKey + ".short", Component.translatable(nameKey).getString());
            graphics.drawString(font, name, left + 45, y + 5,
                    available ? LIGHT : MUTED);
            graphics.drawString(font, "T" + recipe.tier(), left + PANEL_WIDTH - 17, y + 5, available ? GOLD : MUTED);
        }
    }

    private int recipeLeft() {
        return leftPos + imageWidth + PANEL_GAP;
    }

    private static void drawPanel(GuiGraphics graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF1A222D);
        graphics.renderOutline(x, y, width, height, 0xFF536171);
    }
}
