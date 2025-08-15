package com.oolmmloo.enchantmentlibrarymod.block.entity;

/*
 * This file is part of EnchantmentLibraryMod. This defines the block entity for the Enchantment Library.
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
import com.mojang.logging.LogUtils;
import com.oolmmloo.enchantmentlibrarymod.Config;
import com.oolmmloo.enchantmentlibrarymod.EnchantmentLibraryMod;
import com.oolmmloo.enchantmentlibrarymod.networking.ModMessages;
import com.oolmmloo.enchantmentlibrarymod.networking.packet.LibraryInputSlotC2SPacket;
import com.oolmmloo.enchantmentlibrarymod.objects.EnchantmentRecord;
import com.oolmmloo.enchantmentlibrarymod.networking.packet.EnchantmentRecordUpdateC2SPacket;
import com.oolmmloo.enchantmentlibrarymod.networking.packet.EnchantmentRecordUpdateS2CPacket;
import com.oolmmloo.enchantmentlibrarymod.screen.EnchantmentLibraryMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

public class EnchantmentLibraryBlockEntity extends BlockEntity implements MenuProvider {

    private final ItemStackHandler automationItemHandler = new ItemStackHandler(1) {
        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {

            // only allow items that match all the following conditions:
            // 1. input into the input slot (which is slot 0)
            // 2. the item is an enchanted book
            // 3. the book is valid (not a curse, not exceeding max level,
            //    and the library has enough space to store the enchantments)
            // 4. the input slot is empty (this is referring to the input slot of the main item handler, not the automation item handler)
            if (!level.isClientSide) {

                if (Config.debugLogging)
                    LogUtils.getLogger().info("automationItemHandler: insertItem called with slot: {}, stack: {}, enchantment: {}", slot, stack, EnchantmentHelper.getEnchantments(stack));

                if (slot == 0 && stack.is(Items.ENCHANTED_BOOK) && isBookValid(stack)) {
                    if (!simulate) {
                        tryStoreEnchantment(stack);
                        return ItemStack.EMPTY; // If the book is valid and enchantments are stored, return empty
                    }
                }
            }

            return super.insertItem(slot, stack, simulate);
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY; // Prevent item extraction
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            // Allow only enchanted books in the first slot
            if (Config.debugLogging) {
                LogUtils.getLogger().info("automationItemHandler: isItemValid called with slot: {}, stack: {}", slot, stack);
                LogUtils.getLogger().info("automationItemHandler: getStackInSlot(0): {}", itemHandler.getStackInSlot(0));
            }
            return slot == 0 && stack.getItem() == Items.ENCHANTED_BOOK && isBookValid(stack);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };

    private final ItemStackHandler itemHandler = new ItemStackHandler(1) {

        @Override
        public @NotNull ItemStack insertItem(int slot, @NotNull ItemStack stack, boolean simulate) {

            if (!level.isClientSide) {

                if (Config.debugLogging)
                    LogUtils.getLogger().info("itemHandler: insertItem called with slot: {}, stack: {}, enchantment: {}", slot, stack, EnchantmentHelper.getEnchantments(stack));

                if (stack.isEmpty()) {
                    return ItemStack.EMPTY; // Prevent inserting empty stacks
                }

                if (slot == 0 && stack.is(Items.ENCHANTED_BOOK) && isBookValid(stack)) {
                    if (tryStoreEnchantment(stack)) {
                        return ItemStack.EMPTY; // If the book is valid and enchantments are stored, return empty
                    } else {
                        return stack;
                    }
                }
            }

            return super.insertItem(slot, stack, simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {

            if (!level.isClientSide) {
                ItemStack stack = getStackInSlot(slot);
                if (slot == 0 && stack.getItem() == Items.ENCHANTED_BOOK) {
                    if (!isBookValid(stack)) {
                        if (Config.debugLogging)
                            LogUtils.getLogger().info("Invalid book detected in input slot: {}, enchantment: {}, sending packet to server", stack, EnchantmentHelper.getEnchantments(stack));
                        ModMessages.INSTANCE.sendToServer(new LibraryInputSlotC2SPacket(getBlockPos(), stack));
                        return;
                    }

                    // If the enchantment was successfully stored, clear the slot
                    if (tryStoreEnchantment(stack)) {
                        setStackInSlot(slot, ItemStack.EMPTY);
                    } else {
                        // send a packet to the server that a book is in the input slot
                        ModMessages.INSTANCE.sendToServer(new LibraryInputSlotC2SPacket(getBlockPos(), stack));
                    }
                }
            }
        }

        @Override
        public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot == 0) {
                if (menu != null) menu.operationIsInvalid = false; // Reset the operation invalid flag in the menu
            }
            return super.extractItem(slot, amount, simulate);
        }

        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            // Allow only enchanted books in the first slot
            return slot == 0 && stack.getItem() == Items.ENCHANTED_BOOK;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };

    private LazyOptional<IItemHandler> lazyItemHandler = LazyOptional.empty();
    public final EnchantmentRecord storedEnchantments;
    public EnchantmentLibraryMenu menu = null;

    public EnchantmentLibraryBlockEntity(BlockPos blockPos, BlockState blockState) {
        super(EnchantmentLibraryMod.ENCHANTMENT_LIBRARY_BLOCK_ENTITY.get(), blockPos, blockState);
        storedEnchantments = new EnchantmentRecord();
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("screen.enchantmentlibrarymod.enchantment_library_screen.title");
    }

    @Override
    public @Nullable AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        EnchantmentLibraryMenu menu = new EnchantmentLibraryMenu(id, inventory, this);
        menu.operationIsInvalid = false;
        this.menu = menu; // Store the menu instance for later use
        if (Config.debugLogging) {
            LogUtils.getLogger().info("EnchantmentLibraryBlockEntity: createMenu called with id: {}, inventory: {}, player: {}", id, inventory, player);
        }
        return menu;
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {

            if (side == null) {
                // internal use
                return lazyItemHandler.cast();
            } else {
                // block interaction
                return LazyOptional.of(() -> automationItemHandler).cast();
            }

        }
        return super.getCapability(cap, side);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        lazyItemHandler = LazyOptional.of(() -> itemHandler);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyItemHandler.invalidate();
    }

    // nbt
    @Override
    protected void saveAdditional(CompoundTag nbt) {
        nbt.put("inventory", itemHandler.serializeNBT());
        nbt.put("stored_enchantments", storedEnchantments.serializeNBT());
        super.saveAdditional(nbt);
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        itemHandler.deserializeNBT(nbt.getCompound("inventory"));
        storedEnchantments.deserializeNBT(nbt.getCompound("stored_enchantments"));
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = super.getUpdateTag();
        tag.put("inventory", itemHandler.serializeNBT());
        tag.put("stored_enchantments", storedEnchantments.serializeNBT());
        return tag;
    }

    @Override
    public void handleUpdateTag(CompoundTag tag) {
        super.handleUpdateTag(tag);
        itemHandler.deserializeNBT(tag.getCompound("inventory"));
        storedEnchantments.deserializeNBT(tag.getCompound("stored_enchantments"));
    }

    public void drops() {
        SimpleContainer inventory = new SimpleContainer(itemHandler.getSlots());
        for (int i = 0; i < itemHandler.getSlots(); i++)
            inventory.setItem(i, itemHandler.getStackInSlot(i));
        Containers.dropContents(level, worldPosition, inventory);
    }

    /** Checks if the given enchanted book is valid for storage.
     * A valid book is one that has enchantments that is not a curse,
     * does no exceed the maximum enchantment level,
     * and the library have enough space to store the enchantments.
     * @param stack The enchanted book item stack to check.
     * @return true if given a valid book, false otherwise.
     */
    public boolean isBookValid(ItemStack stack) {
        if (stack == null || stack.isEmpty() || stack.getItem() != Items.ENCHANTED_BOOK) return false;
        return storedEnchantments.canStoreEnchantedBook(stack);
    }

    public List<Component> getBookInValidTooltip(ItemStack itemStack) {
        if (itemStack.isEmpty() || itemStack.getItem() != Items.ENCHANTED_BOOK) return List.of();

        Map<Enchantment, Integer> bookEnchantments = EnchantmentHelper.getEnchantments(itemStack);
        List<Component> tooltip = Lists.newArrayList();
        tooltip.add(Component.translatable("tooltip.enchantmentlibrarymod.invalid_book"));

        for (Map.Entry<Enchantment, Integer> entry : bookEnchantments.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;

            // If any enchantment is a curse, add a tooltip
            if (!Config.inputAllowsCurseEnchantments && entry.getKey().isCurse()) {
                tooltip.add(Component.translatable("tooltip.enchantmentlibrarymod.invalid_book.curse", entry.getKey().getFullname(entry.getValue())));
            }

            // If any enchantment level exceeds the max level, add a tooltip
            if (!Config.inputAllowsEnchantmentsPassMaxLevel && (entry.getValue() > entry.getKey().getMaxLevel())) {
                tooltip.add(Component.translatable("tooltip.enchantmentlibrarymod.invalid_book.exceed_level", entry.getKey().getFullname(entry.getValue())));
            }

            // If any enchantment cannot be stored, add a tooltip
            if (storedEnchantments.enchantments.contains(entry.getKey())) {
                int index = storedEnchantments.enchantments.indexOf(entry.getKey());
                int oldCount = storedEnchantments.counts.get(index);
                int count = EnchantmentRecord.levelToCount(entry.getValue());
                if (oldCount + count < 0) {
                    tooltip.add(Component.translatable("tooltip.enchantmentlibrarymod.invalid_book.storage", entry.getKey().getFullname(entry.getValue())));
                }
            } else {
                int count = EnchantmentRecord.levelToCount(entry.getValue());
                if (count < 0) {
                    tooltip.add(Component.translatable("tooltip.enchantmentlibrarymod.invalid_book.storage", entry.getKey().getFullname(entry.getValue())));
                }
            }

        }

        return tooltip;
    }

    /** Attempts to store enchantments from the given enchanted book into the enchantment library.
     * @param itemStack The enchanted book item stack to store enchantments from.
     * @return true if enchantments were successfully stored, false otherwise.
     */
    public boolean tryStoreEnchantment(ItemStack itemStack) {
        if (level.isClientSide) return false;
        if (itemStack.isEmpty() || itemStack.getItem() != Items.ENCHANTED_BOOK) return false;
        if (!storedEnchantments.canStoreEnchantedBook(itemStack)) {
            if (menu != null) menu.operationIsInvalid = true; // Set the operation invalid flag in the menu
            return false; // If the book is invalid, do not store it
        }

        boolean success = false;
        Map<Enchantment, Integer> bookEnchantments = EnchantmentHelper.getEnchantments(itemStack);
        for (Map.Entry<Enchantment, Integer> entry : bookEnchantments.entrySet()) {
            if (entry.getKey() == null || entry.getValue() == null) continue;
            int count = EnchantmentRecord.levelToCount(entry.getValue());
            success = storedEnchantments.storeEnchantment(entry.getKey(), count);
            if (Config.debugLogging)
                LogUtils.getLogger().info("Attempting to store enchantment: {}, count: {}, success: {}", entry.getKey(), count, success);
        }

        if (success) {
            if (menu != null) menu.operationIsInvalid = false; // Reset the operation invalid flag in the menu
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
            if (Config.debugLogging)
                LogUtils.getLogger().info("Server: Stored enchantments: {}", storedEnchantments);
            ModMessages.INSTANCE.send(PacketDistributor.ALL.noArg(), new EnchantmentRecordUpdateS2CPacket(getBlockPos(), storedEnchantments));
            setChanged();
            return true;
        } else {
            if (menu != null) menu.operationIsInvalid = true; // Set the operation invalid flag in the menu
            return false;
        }
    }

    public EnchantmentRecord getEnchantmentRecord() {
        // return a list of enchantments for testing
        return storedEnchantments;
    }

    /** Sets the enchantment record and broadcasts the update packet to clients and servers.
     * @param enchantmentRecord The enchantment record to set.
     * @param broadcastPacketToClient Whether to broadcast the packet to clients.
     * @param broadcastPacketToServer Whether to send the packet to the server.
     */
    public void setEnchantmentRecord(EnchantmentRecord enchantmentRecord, boolean broadcastPacketToClient, boolean broadcastPacketToServer) {
        this.storedEnchantments.clear();
        for (int i = 0; i < enchantmentRecord.size(); i++) {
            Enchantment enchantment = enchantmentRecord.getEnchantmentAt(i);
            int count = enchantmentRecord.getCountAt(i);
            this.storedEnchantments.storeEnchantment(enchantment, count);
        }

        if (broadcastPacketToClient) {
            if (Config.debugLogging) LogUtils.getLogger().info("Sending enchantment record update packet to all clients");
            ModMessages.INSTANCE.send(PacketDistributor.ALL.noArg(), new EnchantmentRecordUpdateS2CPacket(getBlockPos(), storedEnchantments));
        }

        if (broadcastPacketToServer) {
            if (Config.debugLogging) LogUtils.getLogger().info("Sending enchantment record update packet to server");
            ModMessages.INSTANCE.sendToServer(new EnchantmentRecordUpdateC2SPacket(getBlockPos(), storedEnchantments));
        }

        setChanged();
    }

    @Override
    public @Nullable ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        CompoundTag tag = pkt.getTag();
        if (tag != null) {
            itemHandler.deserializeNBT(tag.getCompound("inventory"));
            storedEnchantments.deserializeNBT(tag.getCompound("stored_enchantments"));
        }
    }
}
