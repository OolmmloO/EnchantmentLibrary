package com.oolmmloo.enchantmentlibrarymod.networking;

/*
 * This file is part of EnchantmentLibraryMod. This registers the network messages for the mod.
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

import com.oolmmloo.enchantmentlibrarymod.EnchantmentLibraryMod;
import com.oolmmloo.enchantmentlibrarymod.networking.packet.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModMessages {

    public static SimpleChannel INSTANCE;

    private static int packetId = 0;
    private static int id() {
        return packetId++;
    }

    public static void register() {
        SimpleChannel net = NetworkRegistry.ChannelBuilder
//                .named(ResourceLocation.fromNamespaceAndPath(EnchantmentLibraryMod.MOD_ID, "messages"))
                .named(new ResourceLocation(EnchantmentLibraryMod.MOD_ID, "messages"))
                .networkProtocolVersion(() -> "1.0")
                .clientAcceptedVersions(s -> true)
                .serverAcceptedVersions(s -> true)
                .simpleChannel();

        INSTANCE = net;

        net.messageBuilder(EnchantmentRecordUpdateS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(EnchantmentRecordUpdateS2CPacket::decode)
                .encoder(EnchantmentRecordUpdateS2CPacket::encode)
                .consumerMainThread(EnchantmentRecordUpdateS2CPacket::handle)
                .add();

        net.messageBuilder(EnchantmentRecordUpdateC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(EnchantmentRecordUpdateC2SPacket::decode)
                .encoder(EnchantmentRecordUpdateC2SPacket::encode)
                .consumerMainThread(EnchantmentRecordUpdateC2SPacket::handle)
                .add();

        net.messageBuilder(LibraryOutputSlotC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(LibraryOutputSlotC2SPacket::decode)
                .encoder(LibraryOutputSlotC2SPacket::encode)
                .consumerMainThread(LibraryOutputSlotC2SPacket::handle)
                .add();

        net.messageBuilder(LibraryInputSlotS2CPacket.class, id(), NetworkDirection.PLAY_TO_CLIENT)
                .decoder(LibraryInputSlotS2CPacket::decode)
                .encoder(LibraryInputSlotS2CPacket::encode)
                .consumerMainThread(LibraryInputSlotS2CPacket::handle)
                .add();

        net.messageBuilder(LibraryInputSlotC2SPacket.class, id(), NetworkDirection.PLAY_TO_SERVER)
                .decoder(LibraryInputSlotC2SPacket::decode)
                .encoder(LibraryInputSlotC2SPacket::encode)
                .consumerMainThread(LibraryInputSlotC2SPacket::handle)
                .add();

    }

}
