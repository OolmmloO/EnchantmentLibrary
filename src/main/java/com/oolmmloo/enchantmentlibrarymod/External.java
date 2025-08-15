package com.oolmmloo.enchantmentlibrarymod;

/*
 * This file is part of EnchantmentLibraryMod. This provides a link to external methods from other mods.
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
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.enchantment.Enchantment;

import java.lang.reflect.Method;

public class External {

    // enchDesc
    private static Method getDescriptionMethod;

    // jech
    private static Method containsMethod;

    static {
        if (Config.enchDescLoaded) loadEnchDescMethod();
        if (Config.jechLoaded) loadJechMethod();
    }

    private static void loadEnchDescMethod() {
        try {
            // https://github.com/Darkhax-Minecraft/Enchantment-Descriptions/blob/1.19.2/Common/src/main/java/net/darkhax/enchdesc/DescriptionManager.java
            getDescriptionMethod = Class.forName("net.darkhax.enchdesc.DescriptionManager").getMethod("getDescription", Enchantment.class);
        } catch (Exception e) {
            if (Config.debugLogging) {
                LogUtils.getLogger().error("EnchantmentLibraryMod: Failed to load Enchantment Description methods", e);
            }
            Config.enchDescLoaded = false;
        }
    }

    private static void loadJechMethod() {
        try {
            // https://github.com/Towdium/JustEnoughCharacters/blob/1.19/src/main/java/me/towdium/jecharacters/utils/Match.java
            containsMethod = Class.forName("me.towdium.jecharacters.utils.Match").getMethod("contains", String.class, CharSequence.class);
        } catch (Exception e) {
            if (Config.debugLogging) {
                LogUtils.getLogger().error("EnchantmentLibraryMod: Failed to load Just Enough Characters methods", e);
            }
            Config.jechLoaded = false;
        }
    }

    /**
     * Get the description of an enchantment from the Enchantment Description mod.
     * Make sure the mod is loaded with {@link Config#enchDescLoaded}.
     *
     * @param enchantment the enchantment to get the description for
     * @return the description of the enchantment as a Component
     * @throws RuntimeException if the method fails to invoke
     */
    public static Component getEnchantmentDescription(Enchantment enchantment) {
        if (Config.enchDescLoaded && getDescriptionMethod != null) {
            try {
                return (Component) getDescriptionMethod.invoke(null, enchantment);
            } catch (Exception e) {
                throw new RuntimeException("EnchantmentLibraryMod: Failed to get enchantment description", e);
            }
        }
        return Component.translatable(enchantment.getDescriptionId());
    }

    public static boolean pinYinContains(String str, String search) {
        if (Config.jechLoaded && containsMethod != null) {
            try {
                return (boolean) containsMethod.invoke(null, str, search);
            } catch (Exception e) {
                throw new RuntimeException("EnchantmentLibraryMod: Failed to check Pinyin match", e);
            }
        }
        return false;
    }

}
