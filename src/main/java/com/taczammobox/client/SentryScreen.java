package com.taczammobox.client;

import com.taczammobox.client.ui.TechTheme;
import com.taczammobox.menu.SentryMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Turret panel in the mod's Tech theme: gun slot on top, five ammo slots below. */
public class SentryScreen extends AbstractContainerScreen<SentryMenu> {
    private static final int WIDTH = 176;
    private static final int HEIGHT = 150;

    public SentryScreen(SentryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        TechTheme.window(graphics, x, y, WIDTH, HEIGHT);

        // gun slot
        TechTheme.slot(graphics, x + SentryMenu.GUN_X - 1, y + SentryMenu.GUN_Y - 1);
        // ammo slots
        for (int i = 0; i < 5; i++) {
            TechTheme.slot(graphics, x + SentryMenu.AMMO_X0 - 1 + i * SentryMenu.AMMO_STEP,
                    y + SentryMenu.AMMO_Y - 1);
        }
        if (this.menu.hasWhitelistSlot()) {
            TechTheme.slot(graphics, x + SentryMenu.WHITELIST_X - 1, y + SentryMenu.WHITELIST_Y - 1);
        }
        // player inventory + hotbar wells
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                TechTheme.slot(graphics, x + 8 - 1 + col * 18, y + 74 - 1 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            TechTheme.slot(graphics, x + 8 - 1 + col * 18, y + 132 - 1);
        }

        // Slot captions. The pose is already translated to leftPos/topPos, so these
        // use panel-relative coordinates (adding leftPos again pushed them off-panel).
        graphics.drawString(this.font, net.minecraft.network.chat.Component.translatable("gui.taczammobox.sentry.gun"),
                x + SentryMenu.GUN_X - 6, y + SentryMenu.GUN_Y - 11, TechTheme.TEXT, false);
        graphics.drawString(this.font, net.minecraft.network.chat.Component.translatable("gui.taczammobox.sentry.ammo"),
                x + SentryMenu.AMMO_X0 - 30, y + SentryMenu.AMMO_Y + 5, TechTheme.TEXT, false);
        if (this.menu.hasWhitelistSlot()) {
            graphics.drawString(this.font,
                    net.minecraft.network.chat.Component.translatable("gui.taczammobox.sentry.whitelist"),
                    x + SentryMenu.WHITELIST_X - 10, y + SentryMenu.WHITELIST_Y - 11, TechTheme.TEXT, false);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // Title is drawn by TechTheme.header in renderBg; nothing else to label.
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }
}
