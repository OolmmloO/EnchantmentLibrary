package com.oolmmloo.enchantmentlibrarymod.networking.packet;

/*
 * This file is part of EnchantmentLibraryMod. This defines the client-to-server packet to sync the output slot of the enchantment library.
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
import com.oolmmloo.enchantmentlibrarymod.block.entity.EnchantmentLibraryBlockEntity;
import com.oolmmloo.enchantmentlibrarymod.screen.EnchantmentLibraryMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;

import java.util.Map;
import java.util.function.Supplier;

public class LibraryOutputSlotC2SPacket {

    private final BlockPos pos;
    private final ItemStack itemStack;

    public LibraryOutputSlotC2SPacket(BlockPos pos, ItemStack itemStack) {
        this.pos = pos;
        this.itemStack = itemStack;
    }

    public static void encode(LibraryOutputSlotC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeItem(msg.itemStack);
    }

    public static LibraryOutputSlotC2SPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        ItemStack itemStack = buf.readItem();
        return new LibraryOutputSlotC2SPacket(pos, itemStack);
    }

    public static void handle(LibraryOutputSlotC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {

        if (Config.debugLogging)
            LogUtils.getLogger().info("LibraryOutputSlotPacket handled on side: {}", ctx.get().getDirection().getReceptionSide());

        // Ensure this packet is handled on the server side
        if (!ctx.get().getDirection().getReceptionSide().isServer()) return;
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            BlockEntity be = player.level.getBlockEntity(msg.pos);
            if (be instanceof EnchantmentLibraryBlockEntity enchantmentLibraryBlockEntity) {
                EnchantmentLibraryMenu menu = enchantmentLibraryBlockEntity.menu;
                menu.setOutputItemStack(msg.itemStack);
                menu.broadcastChanges();

                if (Config.debugLogging) {
                    logBook("Inserting", msg.itemStack);
                    logBook("OnServer", menu.getOutputItemStack());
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
