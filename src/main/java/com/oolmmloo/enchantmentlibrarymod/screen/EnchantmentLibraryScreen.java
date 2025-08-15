package com.oolmmloo.enchantmentlibrarymod.screen;

/*
 * This file is part of EnchantmentLibraryMod. This defines the screen for the Enchantment Library.
 * Copyright (C) 2025 OolmmloO
 *
 * This program is free software: you can redistribute it and/or modify it under the terms of the
 * GNU General Public License as published by the Free Software Foundation, either version 3 of the License,
 * or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the
 * implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 *
 * You should have received a copy of the GNU General Public License along with this program. If not, see
 * <https://www.gnu.org/licenses/>.
 */

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.oolmmloo.enchantmentlibrarymod.Config;
import com.oolmmloo.enchantmentlibrarymod.EnchantmentLibraryMod;
import com.oolmmloo.enchantmentlibrarymod.objects.EnchantmentRecord;
import com.oolmmloo.enchantmentlibrarymod.widget.EnchantmentListWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

import java.util.List;

public class EnchantmentLibraryScreen extends AbstractContainerScreen<EnchantmentLibraryMenu> {

//    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(EnchantmentLibraryMod.MOD_ID, "textures/gui/enchantment_library_gui.png");
    private static final ResourceLocation TEXTURE = new ResourceLocation(EnchantmentLibraryMod.MOD_ID, "textures/gui/enchantment_library_gui.png");

    protected EnchantmentListWidget enchantmentListWidget = null;
    protected EditBox filter = null;

    public EnchantmentLibraryScreen(EnchantmentLibraryMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.width = 176;
        this.height = 222;
        this.imageWidth = 176;
        this.imageHeight = 222;
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 128;
    }

    @Override
    protected void init() {
        super.init();
        this.enchantmentListWidget = this.addRenderableWidget(
            new EnchantmentListWidget(this.menu, this.font, this.leftPos + 9, this.topPos + 33, 138, 90)
        );

        this.filter = this.addRenderableWidget(
            new EditBox(this.font, this.leftPos + 10, this.topPos + 18, 100, this.font.lineHeight + 3, this.filter, Component.literal(""))
        );
        this.filter.setResponder(this::updateFilteredEnchantments);

        updateAllEnchantments();

    }

    @Override
    protected void renderBg(PoseStack stack, float pPartialTick, int pMouseX, int pMouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.setShaderTexture(0, TEXTURE);

        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;
        this.blit(stack, x, y, 0, 0, imageWidth, imageHeight);

        if (menu.operationIsInvalid) {
            blit(stack, leftPos + 150, topPos + 56, 177, 0, 16, 16);
        }

    }

    @Override
    public void render(PoseStack pPoseStack, int pMouseX, int pMouseY, float pPartialTick) {
        renderBackground(pPoseStack);
        super.render(pPoseStack, pMouseX, pMouseY, pPartialTick);
        this.renderTooltip(pPoseStack, pMouseX, pMouseY);

        if (this.enchantmentListWidget.isMouseOverWidget(pMouseX, pMouseY)) {
            List<Component> list = this.enchantmentListWidget.getTooltipForEnchantment(pMouseX, pMouseY);
            if (list != null && !list.isEmpty()) {
                this.renderComponentTooltip(pPoseStack, list, pMouseX + 4, pMouseY);
            }
        } else if (pMouseX >= leftPos + 150 && pMouseX < leftPos + 166 && pMouseY >= topPos + 56 && pMouseY < topPos + 72 && menu.operationIsInvalid) {
            // render tooltip for the invalid book icon
            List<Component> list = menu.blockEntity.getBookInValidTooltip(menu.getInputItemStack());
            this.renderComponentTooltip(pPoseStack, list, pMouseX + 4, pMouseY);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {

        // right click on the filter to clear it
        if (this.filter != null && this.filter.isMouseOver(mouseX, mouseY) && button == 1) {
            filter.setValue("");
            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {

        // cancel the close inventory event on the corresponding key when the filter is focused
        if (this.filter != null && this.filter.isFocused() && this.minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode))) {
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Updates the enchantment list widget with the current enchantment record from the block entity.
     * This method is called when the screen is initialized or when the enchantment record changes.
     */
    private void updateAllEnchantments() {
        if (Config.debugLogging) LogUtils.getLogger().info("Client GUI: Received enchantment record update.");
        this.enchantmentListWidget.updateEnchantmentList(this.menu.blockEntity.getEnchantmentRecord());
        updateFilteredEnchantments(this.filter.getValue().toLowerCase());
    }

    /** Updates the enchantment list widget with the current filter value.
     * This method is called when the filter text changes.
     */
    private void updateFilteredEnchantments(String newText) {
        this.enchantmentListWidget.filterEnchantments(newText.toLowerCase());
    }


    public void updateEnchantmentsFromPackage(EnchantmentRecord enchantmentRecord) {
        updateAllEnchantments();
    }
}
