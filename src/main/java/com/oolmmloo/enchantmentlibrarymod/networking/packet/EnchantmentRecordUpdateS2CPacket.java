package com.oolmmloo.enchantmentlibrarymod.networking.packet;

/*
 * This file is part of EnchantmentLibraryMod. This defines the server-to-client packet to sync the enchantment record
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
import com.oolmmloo.enchantmentlibrarymod.objects.EnchantmentRecord;
import com.oolmmloo.enchantmentlibrarymod.screen.EnchantmentLibraryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Supplier;

// Custom packet class
public class EnchantmentRecordUpdateS2CPacket {

    private static final boolean debug = false; // Set to true to enable debug logging

    private final BlockPos pos;
    private final EnchantmentRecord updatedEnchantments;

    public EnchantmentRecordUpdateS2CPacket(BlockPos pos, EnchantmentRecord updatedEnchantments) {
        this.pos = pos;
        this.updatedEnchantments = updatedEnchantments;
    }

    public static void encode(EnchantmentRecordUpdateS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeVarInt(msg.updatedEnchantments.size());
        for (int i = 0; i < msg.updatedEnchantments.size(); i++) {
            Enchantment enchantment = msg.updatedEnchantments.getEnchantmentAt(i);
            int level = msg.updatedEnchantments.getCount(enchantment);
            buf.writeResourceLocation(EnchantmentHelper.getEnchantmentId(enchantment));
            buf.writeVarInt(level);
        }
    }

    public static EnchantmentRecordUpdateS2CPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        int size = buf.readVarInt();
        EnchantmentRecord enchantmentRecord = new EnchantmentRecord();
        for (int i = 0; i < size; i++) {
            Enchantment enchantment = ForgeRegistries.ENCHANTMENTS.getValue(buf.readResourceLocation());
            int level = buf.readVarInt();
            enchantmentRecord.storeEnchantment(enchantment, level);
        }
        return new EnchantmentRecordUpdateS2CPacket(pos, enchantmentRecord);
    }

    public static void handle(EnchantmentRecordUpdateS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {

        if (debug)
            LogUtils.getLogger().info("EnchantmentUpdatePacket handled on side: {}", ctx.get().getDirection().getReceptionSide());

        // Ensure this packet is handled on the client side
        if (!ctx.get().getDirection().getReceptionSide().isClient()) return;
        ctx.get().enqueueWork(() -> {
            Minecraft mc = Minecraft.getInstance();
            BlockEntity be = mc.level.getBlockEntity(msg.pos);

            if (debug)
                LogUtils.getLogger().info("Client: Received enchantments: {}", msg.updatedEnchantments);

            if (be instanceof EnchantmentLibraryBlockEntity libraryBE) {
                libraryBE.setEnchantmentRecord(msg.updatedEnchantments, false, false);

                if (debug)
                    LogUtils.getLogger().info("Client: BlockEntity enchantments: {}", libraryBE.getEnchantmentRecord());
            }

            if (mc.level != null && mc.screen instanceof EnchantmentLibraryScreen) {
                ((EnchantmentLibraryScreen) mc.screen).updateEnchantmentsFromPackage(msg.updatedEnchantments);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
