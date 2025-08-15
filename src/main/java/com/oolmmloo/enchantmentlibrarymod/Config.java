package com.oolmmloo.enchantmentlibrarymod;

/*
 * This file is part of EnchantmentLibraryMod. This defines the config for the mod.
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

import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;

// An example config class. This is not required, but it's a good idea to have one to keep your config organized.
// Demonstrates how to use Forge's config APIs
@Mod.EventBusSubscriber(modid = EnchantmentLibraryMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class Config {
    private static final ForgeConfigSpec.Builder COMMON_BUILDER = new ForgeConfigSpec.Builder();

//    // a list of strings that are treated as resource locations for items
//    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> ITEM_STRINGS = BUILDER
//            .comment("A list of items to log on common setup.")
//            .defineListAllowEmpty(Collections.singletonList("items"), () -> List.of("minecraft:iron_ingot"), Config::validateItemName);

    private static final ForgeConfigSpec.BooleanValue INPUT_ALLOWS_CURSE_ENCHANTMENTS = COMMON_BUILDER
            .comment("Whether the library accepts enchanted books with curse enchantments")
            .translation("enchantmentlibrarymod.config.input_allow_curse")
            .define("libraryAllowsCurseEnchantments", false);

    private static final ForgeConfigSpec.BooleanValue INPUT_ALLOWS_ENCHANTMENTS_PASS_MAX_LEVEL = COMMON_BUILDER
            .comment("Whether the library accepts enchanted books with enchantments that pass their max level")
            .translation("enchantmentlibrarymod.config.input_allow_exceed_level")
            .define("libraryAllowsEnchantmentsPassMaxLevel", false);

    private static final ForgeConfigSpec.BooleanValue OUTPUT_ALLOWS_INCOMPATIBLE_ENCHANTMENTS = COMMON_BUILDER
            .comment("Whether the library allows adding incompatible enchantment to the output book")
            .translation("enchantmentlibrarymod.config.output_incompatible_enchantments")
            .define("libraryAllowsIncompatibleEnchantments", false);

    private static final ForgeConfigSpec.DoubleValue LIBRARY_ENCHANT_POWER = COMMON_BUILDER
            .comment("The enchant power of the library. Vanilla bookshelf gives 1 enchant power per bookshelf")
            .translation("enchantmentlibrarymod.config.library_enchant_power")
            .defineInRange("libraryEnchantPower", 2F, 0F, Float.MAX_VALUE);

    private static final ForgeConfigSpec.BooleanValue DEBUG_LOGGING = COMMON_BUILDER
            .comment("Whether to enable debug logging. Don't enable this unless you know what you're doing!")
            .translation("enchantmentlibrarymod.config.debug_logging")
            .define("debugLogging", false);

    static final ForgeConfigSpec COMMON_SPEC = COMMON_BUILDER.build();

    public static boolean inputAllowsCurseEnchantments;
    public static boolean inputAllowsEnchantmentsPassMaxLevel;
    public static boolean outputAllowsIncompatibleEnchantments;
    public static float libraryEnchantPower;
    public static boolean enchDescLoaded;
    public static boolean jechLoaded;
    public static boolean debugLogging;

//    public static Set<Item> items;

//    private static boolean validateItemName(final Object obj) {
//        return obj instanceof final String itemName && ForgeRegistries.ITEMS.containsKey(ResourceLocation.parse(itemName));
//    }

    @SubscribeEvent
    static void onLoad(final ModConfigEvent event) {

        inputAllowsCurseEnchantments = INPUT_ALLOWS_CURSE_ENCHANTMENTS.get();
        inputAllowsEnchantmentsPassMaxLevel = INPUT_ALLOWS_ENCHANTMENTS_PASS_MAX_LEVEL.get();
        outputAllowsIncompatibleEnchantments = OUTPUT_ALLOWS_INCOMPATIBLE_ENCHANTMENTS.get();
        libraryEnchantPower = LIBRARY_ENCHANT_POWER.get().floatValue();

        enchDescLoaded = ModList.get().isLoaded("enchdesc");
        jechLoaded = ModList.get().isLoaded("jecharacters");

        debugLogging = DEBUG_LOGGING.get();

        // convert the list of strings into a set of items
//        items = ITEM_STRINGS.get().stream()
//                .map(itemName -> ForgeRegistries.ITEMS.getValue(ResourceLocation.parse(itemName)))
//                .collect(Collectors.toSet());
    }

    @SubscribeEvent
    public static void onConfigChange(ModConfigEvent event) {
        if (event.getConfig().getSpec() == COMMON_SPEC) {
            onLoad(event);
        }
    }

}
