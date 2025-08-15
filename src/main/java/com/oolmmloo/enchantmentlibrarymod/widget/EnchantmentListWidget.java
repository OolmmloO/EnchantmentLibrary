package com.oolmmloo.enchantmentlibrarymod.widget;

/*
 * This file is part of EnchantmentLibraryMod. This defines the list widget for the enchantment library GUI.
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

import com.google.common.collect.Lists;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.logging.LogUtils;
import com.oolmmloo.enchantmentlibrarymod.Config;
import com.oolmmloo.enchantmentlibrarymod.External;
import com.oolmmloo.enchantmentlibrarymod.Utils;
import com.oolmmloo.enchantmentlibrarymod.networking.ModMessages;
import com.oolmmloo.enchantmentlibrarymod.objects.EnchantmentRecord;
import com.oolmmloo.enchantmentlibrarymod.networking.packet.LibraryOutputSlotC2SPacket;
import com.oolmmloo.enchantmentlibrarymod.screen.EnchantmentLibraryMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;

import java.util.List;
import java.util.Map;

public class EnchantmentListWidget extends AbstractWidget {

    // dimensions
    private static final int BORDER_THICKNESS = 2;
    private static final int BUTTON_ROW_HEIGHT = 18;
    private static final int SCROLLBAR_WIDTH = 2;
    // colors
    private static final int BORDER_COLOR = 0xFFA07943;
    private static final int BACKGROUND_COLOR = 0xFF111111;
    private static final int BUTTON_BACKGROUND_COLOR = 0xFF333333;
    private static final int BUTTON_BACKGROUND_COLOR_HOVER = 0xFF444444;
    private static final int BUTTON_TEXT_COLOR = 0xFFFFFFFF;
    private static final int BUTTON_TEXT_COLOR_CANNOT = 0xFFFF4444;
    private static final int BUTTON_SEPARATOR_COLOR = 0xFF555555;
    private static final int SCROLLBAR_HANDLE_COLOR = 0xFFAAAAAA;
    private static final int SCROLLBAR_BACKGROUND_COLOR = 0xFF333333;

    private final EnchantmentLibraryMenu menu;
    private final EnchantmentRecord fullEnchantmentRecord;
    private final EnchantmentRecord filteredEnchantmentRecord;
    private final int visibleRows;
    private final Font font;

    private int rowScrollOffset = 0;

    public EnchantmentListWidget(EnchantmentLibraryMenu menu, Font font, int x, int y, int width, int height) {
        super(x, y, width, height, Component.empty());
        this.menu = menu;
        this.font = font;
        this.fullEnchantmentRecord = new EnchantmentRecord();
        this.filteredEnchantmentRecord = new EnchantmentRecord();
        this.visibleRows = height / BUTTON_ROW_HEIGHT;

    }

    @Override
    public void renderButton(PoseStack stack, int mouseX, int mouseY, float partialTicks) {

        // render border
        fill(stack, x - BORDER_THICKNESS, y - BORDER_THICKNESS, x + width + BORDER_THICKNESS, y + height + BORDER_THICKNESS, BORDER_COLOR);

        // render background
        fill(stack, x  , y, x + width, y + height, BACKGROUND_COLOR);

        // render buttons for the list of enchantments
        int mouseOverRow = -1;
        if (isMouseOverWidget(mouseX, mouseY)) {
            mouseOverRow = (mouseY - y) / BUTTON_ROW_HEIGHT;
        }
        int showRowCount = Math.min(filteredEnchantmentRecord.size() - rowScrollOffset, visibleRows);
        for (int i = 0; i < showRowCount; i++) {
            int rowIndex = i + rowScrollOffset;
            int yPosition = y + i * BUTTON_ROW_HEIGHT;
            int btn_bgColor = (mouseOverRow == i) ? BUTTON_BACKGROUND_COLOR_HOVER : BUTTON_BACKGROUND_COLOR;
            int textYPosition = yPosition + (BUTTON_ROW_HEIGHT - font.lineHeight) / 2 + 1;
            Enchantment enchantment = filteredEnchantmentRecord.getEnchantmentAt(rowIndex);

            int btn_txtColor;
            if (!isEnchantmentMaxLevel(enchantment) && haveEnoughEnchantmentCount(enchantment) && isCompatibleWithOutputItemStack(enchantment)) {
                btn_txtColor = BUTTON_TEXT_COLOR;
            } else {
                btn_txtColor = BUTTON_TEXT_COLOR_CANNOT;
            }

            // button background
            fill(stack, x, yPosition, x + width, yPosition + BUTTON_ROW_HEIGHT, btn_bgColor);

            // enchantment name (left-aligned)
            Component name = Component.translatable(enchantment.getDescriptionId());
            font.draw(stack, name, x + 4, textYPosition, btn_txtColor);

            // enchantment count (right-aligned)
            int count = filteredEnchantmentRecord.getCountAt(rowIndex);
            String countText = Utils.toSuffixNumber(count);
            int countWidth = font.width(countText);
            font.draw(stack, countText, x + width - countWidth - 4, textYPosition, btn_txtColor);

            // separator line
            if (i < showRowCount - 1) {
                fill(stack, x, yPosition + BUTTON_ROW_HEIGHT - 1, x + width, yPosition + BUTTON_ROW_HEIGHT, BUTTON_SEPARATOR_COLOR);
            }

        }

        // render scroll bar track
        int barX = x + width - SCROLLBAR_WIDTH;
        int barY = y;
        int barHeight = height;
        fill(stack, barX, barY, barX + SCROLLBAR_WIDTH, barY + barHeight, SCROLLBAR_BACKGROUND_COLOR);

        // render scroll bar thumb
        int minThumbHeight = 10; // Minimum height for the scrollbar thumb
        int totalRows = Math.max(1, filteredEnchantmentRecord.size());
        if (totalRows > visibleRows) {
            // Calculate the thumb position and size
            int scrollBarHeight = Math.max(minThumbHeight, (int) ((double) visibleRows / totalRows * barHeight));
            int scrollBarY = barY + (int) ((double) rowScrollOffset / (totalRows - visibleRows) * (barHeight - scrollBarHeight));
            fill(stack, barX, scrollBarY, barX + SCROLLBAR_WIDTH, scrollBarY + scrollBarHeight, SCROLLBAR_HANDLE_COLOR);
        } else {
            // If there are no scrollable rows, draw a full-height thumb
            fill(stack, barX, barY, barX + SCROLLBAR_WIDTH, barY + barHeight, SCROLLBAR_HANDLE_COLOR);
        }

    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {

        if (!isMouseOverWidget(mouseX, mouseY)) return false; // mouse click outside the widget bounds

        // get the enchantment under the mouse
        int clickedRow = (int)((mouseY - y) / BUTTON_ROW_HEIGHT);
        int selectedIndex = rowScrollOffset + clickedRow;
        if (selectedIndex < 0 || selectedIndex >= filteredEnchantmentRecord.size()) {
            return false; // Clicked outside the valid range of enchantments
        }

        Enchantment selectedEnchantment = filteredEnchantmentRecord.getEnchantmentAt(selectedIndex);
        if (selectedEnchantment == null) return false; // No enchantment found at the clicked row
        if (!isCompatibleWithOutputItemStack(selectedEnchantment)) return false; // selected enchantment is incompatible with the output book

        // handle clicks
        if (button == 0) {
            // Left-click to add selectedEnchantment to output slot
            if (handleLeftClick(selectedEnchantment)) {
                this.playDownSound(Minecraft.getInstance().getSoundManager());
                return true;
            }
        } else if (button == 1) {
            // Right-click to retrieve selectedEnchantment from output slot
            if (handleRightClick(selectedEnchantment)) {
                this.playDownSound(Minecraft.getInstance().getSoundManager());
                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int maxOffset = Math.max(0, filteredEnchantmentRecord.size() - visibleRows);
        if (delta < 0) {
            rowScrollOffset = Math.min(rowScrollOffset + 1, maxOffset);
        } else if (delta > 0) {
            rowScrollOffset = Math.max(rowScrollOffset - 1, 0);
        }
        return true;
    }

    @Override
    public void updateNarration(NarrationElementOutput output) {
//        output.add(NarrationElementOutput.createNarrationMessage(Component.translatable("widget.enchantment_list")));
    }

    /**
     * Handle left-click on the enchantment list widget.
     * Adds the selected enchantment to the output book.
     * If Shift is held, adds multiple levels until max level or not enough enchantments.
     *
     * @param selectedEnchantment The enchantment to add to the book
     */
    private boolean handleLeftClick(Enchantment selectedEnchantment) {

        ItemStack book = menu.getOutputItemStack();
        if (book == null || book.isEmpty())
            book = new ItemStack(Items.ENCHANTED_BOOK);

        int oldLevel = getEnchantmentLevelFromOutputItemStack(selectedEnchantment);
        boolean changed = false;
        if (Screen.hasShiftDown()) {
            // Shift-click to add selectedEnchantment to output slot until max level or not enough enchantments
            while (oldLevel < selectedEnchantment.getMaxLevel() && haveEnoughEnchantmentCount(selectedEnchantment) && isCompatibleWithOutputItemStack(selectedEnchantment)) {
                int requiredCount = EnchantmentRecord.levelToCount(oldLevel, 1);
                if (Config.debugLogging) LogUtils.getLogger().info("Client: Adding enchantment {} {}->{} (need {} count) to output book", selectedEnchantment.getDescriptionId(), oldLevel, oldLevel + 1, requiredCount);
                if (!fullEnchantmentRecord.retrieveEnchantments(selectedEnchantment, requiredCount)) break;

                filteredEnchantmentRecord.retrieveEnchantments(selectedEnchantment, requiredCount);
                removeEnchantmentFromItemStack(book, selectedEnchantment);
                EnchantedBookItem.addEnchantment(book, new EnchantmentInstance(selectedEnchantment, oldLevel+1));
                menu.setOutputItemStack(book);
                changed = true;
                oldLevel++;
            }
        } else {
            // Normal click to add 1 level of selectedEnchantment to output slot
            if (!isEnchantmentMaxLevel(selectedEnchantment) && haveEnoughEnchantmentCount(selectedEnchantment) && isCompatibleWithOutputItemStack(selectedEnchantment)) {
                int requiredCount = EnchantmentRecord.levelToCount(oldLevel, 1);
                if (Config.debugLogging) LogUtils.getLogger().info("Client: Adding enchantment {} {}->{} (need {} count) to output book", selectedEnchantment.getDescriptionId(), oldLevel, oldLevel + 1, requiredCount);
                if (fullEnchantmentRecord.retrieveEnchantments(selectedEnchantment, requiredCount)) {
                    filteredEnchantmentRecord.retrieveEnchantments(selectedEnchantment, requiredCount);
                    removeEnchantmentFromItemStack(book, selectedEnchantment);
                    EnchantedBookItem.addEnchantment(book, new EnchantmentInstance(selectedEnchantment, oldLevel + 1));
                    menu.setOutputItemStack(book);
                    changed = true;
                } else {
                    if (Config.debugLogging) LogUtils.getLogger().warn("Client: Not enough enchantments to add {}", selectedEnchantment.getDescriptionId());
                }
            } else {
                if (Config.debugLogging) LogUtils.getLogger().warn("Client: Cannot add more {} enchantment", selectedEnchantment.getDescriptionId());
            }
        }

        if (changed) {
            // send packet to server to update the enchantment record
            menu.blockEntity.setEnchantmentRecord(fullEnchantmentRecord, false, true);

            // send packet to server to update the output slot
            ModMessages.INSTANCE.sendToServer(new LibraryOutputSlotC2SPacket(menu.blockEntity.getBlockPos(), book));

            return true;
        } else {
            return false;
        }

    }

    /**
     * Handle right-click on the enchantment list widget.
     * Removes the selected enchantment from the output book.
     * If Shift is held, removes all levels of the enchantment.
     *
     * @param selectedEnchantment The enchantment to remove from the book
     */
    private boolean handleRightClick(Enchantment selectedEnchantment) {

        ItemStack book = menu.getOutputItemStack();
        int level = getEnchantmentLevelFromOutputItemStack(selectedEnchantment);
        boolean changed = false;

        if (Screen.hasShiftDown()) {
            // Shift-click to remove all levels of selectedEnchantment from book
            while (level > 0 && canStoreEnchantment(selectedEnchantment)) {

                int count = EnchantmentRecord.levelToCount(level - 1, 1);
                if (Config.debugLogging) LogUtils.getLogger().info("Client: Lower enchantment {} {}->{} (gain {} count) to output book", selectedEnchantment.getDescriptionId(), level, level - 1, count);
                removeEnchantmentFromItemStack(book, selectedEnchantment);
                if (level > 1) {
                    EnchantedBookItem.addEnchantment(book, new EnchantmentInstance(selectedEnchantment, level - 1));
                }
                filteredEnchantmentRecord.storeEnchantment(selectedEnchantment, count);
                fullEnchantmentRecord.storeEnchantment(selectedEnchantment, count);
                level--;
                changed = true;
            }
            if (hasAnyEnchantmentOnItemStack()) {
                // If there are still enchantments left, update the output slot
                menu.setOutputItemStack(book);
            } else {
                // If no enchantments left, clear the output slot
                book = ItemStack.EMPTY;
                menu.setOutputItemStack(book);
            }

        } else {
            // Normal click to remove one level of selectedEnchantment from book
            if (level > 0) {

                int count = EnchantmentRecord.levelToCount(level - 1, 1);
                if (Config.debugLogging) LogUtils.getLogger().info("Client: Lower enchantment {} {}->{} (gain {} count) to output book", selectedEnchantment.getDescriptionId(), level, level - 1, count);
                if (canStoreEnchantment(selectedEnchantment)) {
                    removeEnchantmentFromItemStack(book, selectedEnchantment);
                    if (level > 1) {
                        // If the level is greater than 1, we add back the enchantment back with a lower level
                        EnchantedBookItem.addEnchantment(book, new EnchantmentInstance(selectedEnchantment, level - 1));
                    }
                    filteredEnchantmentRecord.storeEnchantment(selectedEnchantment, count);
                    fullEnchantmentRecord.storeEnchantment(selectedEnchantment, count);

                    if (!hasAnyEnchantmentOnItemStack()) {
                        // Clear the output slot if no enchantments left
                        book = ItemStack.EMPTY;
                    }
                    menu.setOutputItemStack(book);

                    changed = true;
                } else {
                    if (Config.debugLogging) LogUtils.getLogger().warn("Client: Failed to remove {} {} enchantment", selectedEnchantment.getDescriptionId(), level);
                }

            } else {
                if (Config.debugLogging) LogUtils.getLogger().warn("Client: No enchantment {} found in book", selectedEnchantment.getDescriptionId());
            }
        }

        if (changed) {
            // send packets to server to update the record and output slot
            menu.blockEntity.setEnchantmentRecord(fullEnchantmentRecord, false, true);
            ModMessages.INSTANCE.sendToServer(new LibraryOutputSlotC2SPacket(menu.blockEntity.getBlockPos(), book));
            return true;
        } else {
            return false;
        }
    }

    public void updateEnchantmentList(EnchantmentRecord enchantmentRecord) {
        this.fullEnchantmentRecord.clear();
        for (int i = 0; i < enchantmentRecord.size(); i++) {
            Enchantment enchantment = enchantmentRecord.getEnchantmentAt(i);
            int count = enchantmentRecord.getCountAt(i);
            this.fullEnchantmentRecord.storeEnchantment(enchantment, count);
        }
        if (Config.debugLogging) LogUtils.getLogger().info("Client: GUI updated with enchantments: {}", this.fullEnchantmentRecord);

        this.rowScrollOffset = Math.min(rowScrollOffset, Math.max(0, fullEnchantmentRecord.size() - visibleRows));
        this.rowScrollOffset = Math.max(0, this.rowScrollOffset);
    }


    /**
     * Check if the mouse is over this widget.
     * @param mouseX The x coordinate of the mouse
     * @param mouseY The y coordinate of the mouse
     * @return true if the mouse is over the widget,
     *          <br>false otherwise
     */
    public boolean isMouseOverWidget(double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + width - SCROLLBAR_WIDTH && mouseY >= y && mouseY < y + height;
    }

    /**
     * Get the tooltip for the enchantment at the specified mouse position.
     * This will return a list of components to be displayed in the tooltip.
     * @param pMouseX The x coordinate of the mouse
     * @param pMouseY The y coordinate of the mouse
     * @return A list of components to be displayed in the tooltip, or null if not applicable
     */
    public List<Component> getTooltipForEnchantment(int pMouseX, int pMouseY) {
        if (!isMouseOverWidget(pMouseX, pMouseY)) return null; // mouse is not over the widget
        int mouseOverRow = ((pMouseY - y) / BUTTON_ROW_HEIGHT) + rowScrollOffset;
        if (mouseOverRow < 0 || mouseOverRow >= filteredEnchantmentRecord.size()) return null; // clicked outside the valid range of enchantments

        Enchantment enchantment = filteredEnchantmentRecord.getEnchantmentAt(mouseOverRow);
        List<Component> list = Lists.newArrayList();
        if (enchantment != null) {
            list.add(Component.translatable(enchantment.getDescriptionId()));
            tryAddDescription(list, enchantment);
            list.add(Component.translatable("tooltip.enchantmentlibrarymod.enchantment_info_max_level", Utils.toRomanNumeral(enchantment.getMaxLevel()), enchantment.getMaxLevel()));
            list.add(Component.translatable("tooltip.enchantmentlibrarymod.enchantment_info_stored_count", filteredEnchantmentRecord.getCountAt(mouseOverRow)));

            list.add(Component.translatable("tooltip.enchantmentlibrarymod.enchantment_info_hint_0"));
            list.add(Component.translatable("tooltip.enchantmentlibrarymod.enchantment_info_hint_1"));
            list.add(Component.translatable("tooltip.enchantmentlibrarymod.enchantment_info_hint_2"));
            list.add(Component.translatable("tooltip.enchantmentlibrarymod.enchantment_info_hint_3"));
            list.add(Component.translatable("tooltip.enchantmentlibrarymod.enchantment_info_hint_4"));
        }
        return list;
    }

    /**
     * Get the level of the target enchantment from the the outputted book.
     * @param enchantment The target enchantment
     * @return the level of the enchantment in the item stack,
     *          <br>0 if the enchantment is not present
     */
    private int getEnchantmentLevelFromOutputItemStack(Enchantment enchantment) {
        ItemStack book = menu.getOutputItemStack();

        // the book is empty or is not an enchanted book, return 0
        if (book.isEmpty() || book.getItem() != Items.ENCHANTED_BOOK) return 0;

        // loop through the enchantments in the book
        ListTag listtag = EnchantedBookItem.getEnchantments(book);
        ResourceLocation targetId = EnchantmentHelper.getEnchantmentId(enchantment);
        for(int i = 0; i < listtag.size(); ++i) {
            // check by enchantment id
            CompoundTag compoundtag = listtag.getCompound(i);
            ResourceLocation id = EnchantmentHelper.getEnchantmentId(compoundtag);
            if (id != null && id.equals(targetId)) {
                return EnchantmentHelper.getEnchantmentLevel(compoundtag);
            }
        }

        // the enchantment is not found, return 0
        return 0;
    }

    /**
     * Check if the target enchantment on the output book is at its max level.
     * @param enchantment The target enchantment
     * @return true if the enchantment is maxed out,
     *          <br>false otherwise
     */
    private boolean isEnchantmentMaxLevel(Enchantment enchantment) {
        return enchantment.getMaxLevel() <= getEnchantmentLevelFromOutputItemStack(enchantment);
    }

    /**
     * Check if there are enough enchantment levels in storage to increase the target enchantment level by 1.
     * @param enchantment The target enchantment
     * @return true if there are enough enchantments available,
     *          <br>false otherwise
     */
    private boolean haveEnoughEnchantmentCount(Enchantment enchantment) {
        if (fullEnchantmentRecord.isEmpty()) return false; // No enchantments available

        // level(n) + level(n) = level(n + 1)
        // count(n) = 2^n
        int requiredLevel = getEnchantmentLevelFromOutputItemStack(enchantment);
        int requiredCount = EnchantmentRecord.levelToCount(requiredLevel, 1); // We are trying to increase the level by 1
        int availableCount = fullEnchantmentRecord.getCount(enchantment);

        return availableCount >= requiredCount;
    }

    /**
     * Check if the enchantment can be stored in the enchantment record.
     * This checks if there is enough space to store the enchantment at the next level.
     * @param enchantment The target enchantment
     * @return true if the enchantment can be stored,
     *          <br>false otherwise
     */
    public boolean canStoreEnchantment(Enchantment enchantment) {
        int enchLevel = getEnchantmentLevelFromOutputItemStack(enchantment);
        int countToStore = EnchantmentRecord.levelToCount(enchLevel - 1, 1);
        return fullEnchantmentRecord.canStoreEnchantment(enchantment, countToStore);
    }

    /**
     * Remove the specified enchantment from the item stack.
     * @param itemStack The item stack to remove the enchantment from
     * @param enchantment The enchantment to remove
     * @return true if the enchantment was successfully removed,
     *          <br>false if the enchantment was not found
     */
    public boolean removeEnchantmentFromItemStack(ItemStack itemStack, Enchantment enchantment) {
        ListTag listtag = EnchantedBookItem.getEnchantments(itemStack);
        ResourceLocation enchantmentId = EnchantmentHelper.getEnchantmentId(enchantment);

        for(int i = 0; i < listtag.size(); ++i) {
            CompoundTag compoundtag = listtag.getCompound(i);
            ResourceLocation resourcelocation1 = EnchantmentHelper.getEnchantmentId(compoundtag);
            if (resourcelocation1 != null && resourcelocation1.equals(enchantmentId)) {
                listtag.remove(i);
                itemStack.getOrCreateTag().put("StoredEnchantments", listtag);
                return true;
            }
        }
        return false;
    }

    /**
     * Filter the enchantments in the list based on the provided filter text.
     * This will update the filteredEnchantmentRecord with only the enchantments that match the filter.
     * @param filterText The text to filter enchantments by
     */
    public void filterEnchantments(String filterText) {
        this.filteredEnchantmentRecord.clear();

        if (filterText.isBlank()) {
            this.filteredEnchantmentRecord.addAll(fullEnchantmentRecord);
            return;
        }

        for (int i = 0; i < fullEnchantmentRecord.size(); i++) {
            Enchantment enchantment = fullEnchantmentRecord.getEnchantmentAt(i);
            if (enchantmentMatchFilter(enchantment, filterText)) {
                filteredEnchantmentRecord.storeEnchantment(enchantment, fullEnchantmentRecord.getCountAt(i));
            }
        }

        // move the scroll offset to accommodate the new filtered enchantments
        this.rowScrollOffset = Math.min(rowScrollOffset, filteredEnchantmentRecord.size() - visibleRows);
        this.rowScrollOffset = Math.max(0, this.rowScrollOffset);
    }

    public boolean enchantmentMatchFilter(Enchantment enchantment, String filterText) {
        // check if the description ID contains the filter text
        // this act as a english name filter when the user is playing in a different language
        String s1 = enchantment.getDescriptionId(); // the enchantment key (e.g. "enchantment.minecraft.sharpness"/"enchantment.minecraft.feather_falling")
        String s2 = s1.substring(s1.lastIndexOf('.') + 1).replaceAll("_", " ").toLowerCase(); // the in-game name (e.g. "sharpness"/"feather_falling)
        if (Utils.contains_startsOfWord(s2, filterText)) return true;
        // check if the enchantment name in local language contains the filter text
        if (!isEnglishLocale() && Utils.contains_startsOfWord(Component.translatable(enchantment.getDescriptionId()).getString().toLowerCase(), filterText)) return true;
        // Pinyin support if the language is Chinese
        if (isChineseLocale() && Config.jechLoaded && External.pinYinContains(Component.translatable(enchantment.getDescriptionId()).getString(), filterText)) return true;
        // default to false if no match found
        return false;
    }

    /**
     * Check if there is at least one enchantment on the item stack in the output slot.
     * @return true if there is at least one enchantment, false otherwise
     */
    public boolean hasAnyEnchantmentOnItemStack() {
        ItemStack itemStack = menu.getOutputItemStack();
        if (itemStack.isEmpty()) return false;

        return !EnchantedBookItem.getEnchantments(itemStack).isEmpty();
    }

    /**
     * Check if the given enchantment is compatible with the existing enchantments in the output item stack.
     * This checks if the enchantment can be added to the book without conflicts.
     * This does not check if the enchantment is at max level, that is handled by {@link #isEnchantmentMaxLevel(Enchantment)}.
     * @param enchantment The enchantment to check compatibility with
     * @return true if the enchantment can be added, false otherwise
     */
    public boolean isCompatibleWithOutputItemStack(Enchantment enchantment) {
        if (Config.outputAllowsIncompatibleEnchantments) return true;

        ItemStack stack = menu.getOutputItemStack();
        if (stack.isEmpty()) return true; // If the output item stack is empty, we can add any new enchantment
        // Check if the enchantment can be added to the book
        for (Map.Entry<Enchantment, Integer> entry : EnchantmentHelper.getEnchantments(stack).entrySet()) {
            Enchantment other = entry.getKey();

            if (other == enchantment) {
                return true; // If the enchantment is the same, it is compatible. Levels is handled by isEnchantmentMaxLevel(Enchantment)
            }
            if (!enchantment.isCompatibleWith(other)) {
                return false; // The enchantment is incompatible with the book
            }
        }
        return true; // All existing enchantments are compatible with the new enchantment
    }

    /**
     * Try to add a description for the given enchantment from the Enchantment-Descriptions mod.
     * If the mod is not loaded or an error occurs, no description will be added (the list will remain unchanged).
     * @param list The list to add the description to
     * @param enchantment The enchantment to get the description for
     */
    public void tryAddDescription(List<Component> list, Enchantment enchantment) {
        if (Config.enchDescLoaded) {
            try {
                Component description = External.getEnchantmentDescription(enchantment);
                list.add(description);
            } catch (Exception e) {
                if (Config.debugLogging) LogUtils.getLogger().warn("Failed to get enchantment description for {}: {}", enchantment.getDescriptionId(), e.getMessage());
            }
        }
    }

    private boolean isEnglishLocale() {
        return Minecraft.getInstance().getLanguageManager().getSelected().getCode().equals("en_us");
    }

    private boolean isChineseLocale() {
        return Minecraft.getInstance().getLanguageManager().getSelected().getCode().startsWith("zh");
    }

}
