package com.oolmmloo.enchantmentlibrarymod.item;

/*
 * This file is part of EnchantmentLibraryMod. This defines the block item for the Enchantment Library.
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

import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.EntityDamageSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class EnchantmentLibraryBlockItem extends BlockItem {

    public EnchantmentLibraryBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);

        // add tooltip to indicate the item has stored enchantments
        if (stack.hasTag() && stack.getTag().contains("stored_enchantments")) {
            tooltip.add(Component.translatable("tooltip.enchantmentlibrarymod.contain_enchantments"));
        }
    }

    @Override
    public boolean canBeHurtBy(DamageSource pDamageSource) {
        // fire damage immune is handled by Item.Properties().fireResistant() when registering the item

        if (pDamageSource.isExplosion() || pDamageSource == EntityDamageSource.CACTUS || pDamageSource == EntityDamageSource.LIGHTNING_BOLT) {
            // Prevents the block item from being damaged by explosions, cactus, or lightning
            return false;
        }
        return super.canBeHurtBy(pDamageSource);
    }
}
