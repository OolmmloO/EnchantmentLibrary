package com.oolmmloo.enchantmentlibrarymod.networking.packet;

/*
 * This file is part of EnchantmentLibraryMod. This defines the server-to-client packet to sync the input slot of the enchantment library.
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
import com.oolmmloo.enchantmentlibrarymod.block.entity.EnchantmentLibraryBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.network.NetworkEvent;

import java.util.Map;
import java.util.function.Supplier;

public class LibraryInputSlotS2CPacket {

    private static final boolean debug = false; // Set to true to enable debug logging

    private final BlockPos pos;
    private final ItemStack itemStack;

    public LibraryInputSlotS2CPacket(BlockPos pos, ItemStack itemStack) {
        this.pos = pos;
        this.itemStack = itemStack;
    }

    public static void encode(LibraryInputSlotS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeItem(msg.itemStack);
    }

    public static LibraryInputSlotS2CPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        ItemStack itemStack = buf.readItem();
        return new LibraryInputSlotS2CPacket(pos, itemStack);
    }

    public static void handle(LibraryInputSlotS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {

        if (debug)
            LogUtils.getLogger().info("LibraryOutputSlotPacket handled on side: {}", ctx.get().getDirection().getReceptionSide());

        // Ensure this packet is handled on the client side
        if (!ctx.get().getDirection().getReceptionSide().isClient()) return;
        ctx.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            BlockEntity be = mc.level.getBlockEntity(msg.pos);

            if (be instanceof EnchantmentLibraryBlockEntity libraryBE) {
                IItemHandler itemHandler = libraryBE.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);

                if (itemHandler != null) {
                    itemHandler.insertItem(0, msg.itemStack, false);
                    logBook("Inserting", msg.itemStack);
                    logBook("Slot 0 on Client", itemHandler.getStackInSlot(0));
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }

    public static void logBook(String message, ItemStack itemStack) {
        LogUtils.getLogger().info("{}: {}", message, itemStack.getHoverName().getString());
        Map<Enchantment, Integer> enchantments = EnchantmentHelper.getEnchantments(itemStack);
        for (Map.Entry<Enchantment, Integer> entry : enchantments.entrySet()) {
            LogUtils.getLogger().info("Enchantment: {}, Level: {}", entry.getKey().getDescriptionId(), entry.getValue());
        }
    }

}
