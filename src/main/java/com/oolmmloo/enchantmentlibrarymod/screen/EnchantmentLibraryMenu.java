package com.oolmmloo.enchantmentlibrarymod.screen;

/*
 * This file is part of EnchantmentLibraryMod. This defines the menu for the Enchantment Library.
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

import com.mojang.logging.LogUtils;
import com.oolmmloo.enchantmentlibrarymod.Config;
import com.oolmmloo.enchantmentlibrarymod.EnchantmentLibraryMod;
import com.oolmmloo.enchantmentlibrarymod.block.entity.EnchantmentLibraryBlockEntity;
import com.oolmmloo.enchantmentlibrarymod.networking.ModMessages;
import com.oolmmloo.enchantmentlibrarymod.networking.packet.LibraryInputSlotC2SPacket;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.NotNull;

public class EnchantmentLibraryMenu extends AbstractContainerMenu {

    private final ResultContainer resultContainer = new ResultContainer();
    private final Container inputContainer = new SimpleContainer(1) {
        @Override
        public void setChanged() {
            super.setChanged();
            EnchantmentLibraryMenu.this.slotsChanged(this);
        }
    };

    public final EnchantmentLibraryBlockEntity blockEntity;
    private final Level level;
    public boolean operationIsInvalid = false;

    public EnchantmentLibraryMenu(int pContainerId, Inventory pPlayerInventory, FriendlyByteBuf extraData) {
        this(pContainerId, pPlayerInventory, pPlayerInventory.player.level.getBlockEntity(extraData.readBlockPos()));
    }

    public EnchantmentLibraryMenu(int pContainerId, Inventory pPlayerInventory, BlockEntity blockEntity) {
        super(EnchantmentLibraryMod.ENCHANTMENT_LIBRARY_MENU.get(), pContainerId);
        checkContainerSize(pPlayerInventory, 2);
        this.blockEntity = (EnchantmentLibraryBlockEntity) blockEntity;
        this.level = pPlayerInventory.player.level;

        addPlayerInventory(pPlayerInventory);
        addPlayerHotbar(pPlayerInventory);

        this.addSlot(new Slot(this.inputContainer, 0, 152, 38) {
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return stack.is(Items.ENCHANTED_BOOK);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }

            @Override
            public void setChanged() {
                super.setChanged();
                EnchantmentLibraryBlockEntity blockEntity = EnchantmentLibraryMenu.this.blockEntity;

                // do not check if the item is empty
                if (getItem() == ItemStack.EMPTY || getItem().isEmpty()) {
                    operationIsInvalid = false;
                    return;
                }

                if (Config.debugLogging) LogUtils.getLogger().debug("setChanged from menu");
                if (blockEntity.storedEnchantments.canStoreEnchantedBook(getItem())) {
                    operationIsInvalid = false;
                    if (!level.isClientSide) {
                        blockEntity.tryStoreEnchantment(getItem());
                        inputContainer.setItem(0, ItemStack.EMPTY);
                    }
                } else {
                    operationIsInvalid = true;
                    if (!level.isClientSide) {
                        ModMessages.INSTANCE.sendToServer(new LibraryInputSlotC2SPacket(blockEntity.getBlockPos(), getItem()));
                    }
                }
            }
        });
        this.addSlot(new Slot(this.resultContainer, 1, 152, 98) {
            @Override
            public boolean mayPlace(ItemStack pStack) {
                return false;
            }
        });
    }

    // CREDIT GOES TO: diesieben07 | https://github.com/diesieben07/SevenCommons
    private static final int HOTBAR_SLOT_COUNT = 9;
    private static final int PLAYER_INVENTORY_ROW_COUNT = 3;
    private static final int PLAYER_INVENTORY_COLUMN_COUNT = 9;
    private static final int PLAYER_INVENTORY_SLOT_COUNT = PLAYER_INVENTORY_COLUMN_COUNT * PLAYER_INVENTORY_ROW_COUNT;
    private static final int VANILLA_SLOT_COUNT = HOTBAR_SLOT_COUNT + PLAYER_INVENTORY_SLOT_COUNT;
    private static final int VANILLA_FIRST_SLOT_INDEX = 0;
    private static final int TE_INVENTORY_FIRST_SLOT_INDEX = VANILLA_FIRST_SLOT_INDEX + VANILLA_SLOT_COUNT;

    // THIS YOU HAVE TO DEFINE!
    private static final int TE_INVENTORY_SLOT_COUNT = 2 ;  // must be the number of slots you have!

    @Override
    public ItemStack quickMoveStack(Player playerIn, int index) {
        Slot sourceSlot = slots.get(index);
        if (sourceSlot == null || !sourceSlot.hasItem()) return ItemStack.EMPTY;  //EMPTY_ITEM
        ItemStack sourceStack = sourceSlot.getItem();
        ItemStack copyOfSourceStack = sourceStack.copy();

        // Check if the slot clicked is one of the vanilla container slots
        if (index < VANILLA_FIRST_SLOT_INDEX + VANILLA_SLOT_COUNT) {
            // This is a vanilla container slot so merge the stack into the tile inventory
            if (!moveItemStackTo(sourceStack, TE_INVENTORY_FIRST_SLOT_INDEX, TE_INVENTORY_FIRST_SLOT_INDEX + TE_INVENTORY_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;  // EMPTY_ITEM
            }
        } else if (index < TE_INVENTORY_FIRST_SLOT_INDEX + TE_INVENTORY_SLOT_COUNT) {
            // This is a TE slot so merge the stack into the players inventory
            if (!moveItemStackTo(sourceStack, VANILLA_FIRST_SLOT_INDEX, VANILLA_FIRST_SLOT_INDEX + VANILLA_SLOT_COUNT, false)) {
                return ItemStack.EMPTY;
            }
        } else {
            System.out.println("Invalid slotIndex:" + index);
            return ItemStack.EMPTY;
        }
        // If stack size == 0 (the entire stack was moved) set slot contents to null
        if (sourceStack.getCount() == 0) {
            sourceSlot.set(ItemStack.EMPTY);
        } else {
            sourceSlot.setChanged();
        }
        sourceSlot.onTake(playerIn, sourceStack);
        return copyOfSourceStack;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(
                ContainerLevelAccess.create(level, blockEntity.getBlockPos()),
                player,
                EnchantmentLibraryMod.ENCHANTMENT_LIBRARY_BLOCK.get());
    }

    private void addPlayerInventory(Inventory playerInventory) {
        for (int i = 0; i < 3; ++i) {
            for (int j = 0; j < 9; ++j) {
                this.addSlot(new Slot(playerInventory, j + i * 9 + 9, 8 + j * 18, 140 + i * 18));
            }
        }
    }

    private void addPlayerHotbar(Inventory playerInventory) {
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 198));
        }
    }

    @Override
    public void removed(Player pPlayer) {
        super.removed(pPlayer);
        this.clearContainer(pPlayer, this.inputContainer);
        this.clearContainer(pPlayer, this.resultContainer);
    }

    public boolean isInputEmpty() {
        return inputContainer.getItem(0).isEmpty();
    }

    public ItemStack getInputItemStack() {
        return inputContainer.getItem(0);
    }

    public void setInputItemStack(ItemStack stack) {
        inputContainer.setItem(0, stack);
        this.broadcastChanges();
    }

    public ItemStack getOutputItemStack() {
        return resultContainer.getItem(1);
    }

    public void setOutputItemStack(ItemStack stack) {
        resultContainer.setItem(1, stack);
        this.broadcastChanges();
    }

}
