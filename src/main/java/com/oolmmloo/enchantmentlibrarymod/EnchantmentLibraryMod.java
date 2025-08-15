package com.oolmmloo.enchantmentlibrarymod;

/*
 * This file is part of EnchantmentLibraryMod. This is the main class of the mod.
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
import com.oolmmloo.enchantmentlibrarymod.block.custom.EnchantmentLibraryBlock;
import com.oolmmloo.enchantmentlibrarymod.block.entity.EnchantmentLibraryBlockEntity;
import com.oolmmloo.enchantmentlibrarymod.item.EnchantmentLibraryBlockItem;
import com.oolmmloo.enchantmentlibrarymod.networking.ModMessages;
import com.oolmmloo.enchantmentlibrarymod.screen.EnchantmentLibraryMenu;
import com.oolmmloo.enchantmentlibrarymod.screen.EnchantmentLibraryScreen;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Material;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

@Mod(EnchantmentLibraryMod.MOD_ID)
public class EnchantmentLibraryMod {

    public static final String MOD_ID = "enchantmentlibrarymod";
    private static final Logger LOGGER = LogUtils.getLogger();

    // deferred registers
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, MOD_ID);

    // block
    public static final RegistryObject<Block> ENCHANTMENT_LIBRARY_BLOCK = BLOCKS.register(
            "enchantment_library_block", () -> new EnchantmentLibraryBlock(BlockBehaviour.Properties
                    .of(Material.WOOD)
                    .strength(1.5f))
    );

    // block item
    public static final RegistryObject<Item> ENCHANTMENT_LIBRARY_BLOCK_ITEM = ITEMS.register(
            "enchantment_library_block",
            () -> new EnchantmentLibraryBlockItem(ENCHANTMENT_LIBRARY_BLOCK.get(),
                    new Item.Properties()
                            .tab(CreativeModeTab.TAB_BUILDING_BLOCKS)
                            .fireResistant()
                            .rarity(Rarity.UNCOMMON))
    );

    // block entity
    public static final RegistryObject<BlockEntityType<EnchantmentLibraryBlockEntity>> ENCHANTMENT_LIBRARY_BLOCK_ENTITY = BLOCK_ENTITIES.register(
            "enchantment_library",
            () -> BlockEntityType.Builder
                    .of(EnchantmentLibraryBlockEntity::new, ENCHANTMENT_LIBRARY_BLOCK.get())
                    .build(null)
    );

    // menu type
    public static final RegistryObject<MenuType<EnchantmentLibraryMenu>> ENCHANTMENT_LIBRARY_MENU = MENUS.register(
            "enchantment_library_menu",
            () -> IForgeMenuType.create(EnchantmentLibraryMenu::new)
    );


    public EnchantmentLibraryMod() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);

        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register ourselves for server and other game events we are interested in
        MinecraftForge.EVENT_BUS.register(this);

        // Register our mod's ForgeConfigSpec so that Forge can create and load the config file for us
        ModLoadingContext context = ModLoadingContext.get(); 
        context.registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC);
    }


    public EnchantmentLibraryMod(FMLJavaModLoadingContext context) {
        IEventBus modEventBus = context.getModEventBus();

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        MENUS.register(modEventBus);

        // Register the commonSetup method for modloading
        modEventBus.addListener(this::commonSetup);

        // Register ourselves for server and other game events we are interested in
        MinecraftForge.EVENT_BUS.register(this);

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, Config.COMMON_SPEC);
//        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModMessages.register();
        });
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        // Do something when the server starts

        if (Config.enchDescLoaded) {
            LOGGER.info("EnchantmentDesc is loaded, enchantment descriptions will be available.");
        } else {
            LOGGER.info("EnchantmentDesc is not loaded, enchantment descriptions will not be available.");
        }

        if (Config.jechLoaded) {
            LOGGER.info("JECharacters is loaded, Pinyin search is available.");
        } else {
            LOGGER.info("JECharacters is not loaded, Pinyin search is not available.");
        }
    }



    @Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            MenuScreens.register(ENCHANTMENT_LIBRARY_MENU.get(), EnchantmentLibraryScreen::new);
        }
    }

    @Mod.EventBusSubscriber
    static class EventHandler {
        @SubscribeEvent
        public static void onPlayerLogin(EntityJoinLevelEvent event) {
            if ((event.getEntity() instanceof Player) && (event.getEntity().level.isClientSide())) {
                if (!Config.debugLogging) return;

                if (Config.debugLogging && Config.enchDescLoaded) {
                    event.getEntity().sendSystemMessage(Component.literal("EnchantmentDesc is loaded, enchantment descriptions will be available."));
                }

                if (Config.debugLogging && Config.jechLoaded) {
                    event.getEntity().sendSystemMessage(Component.literal("JECharacters is loaded, Pinyin search is available."));
                }
            }
        }
    }
}
