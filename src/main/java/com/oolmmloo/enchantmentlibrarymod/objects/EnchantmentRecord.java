package com.oolmmloo.enchantmentlibrarymod.objects;

/*
 * This file is part of EnchantmentLibraryMod. This defines the EnchantmentRecord class for managing the enchantments record.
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
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.*;

public class EnchantmentRecord {
    public final List<Enchantment> enchantments;
    public final List<Integer> counts;

    public EnchantmentRecord() {
        this.enchantments = new ArrayList<>();
        this.counts = new ArrayList<>();
    }

    /**
     * Checks if the enchantment record can store the given enchanted book.
     * @param stack the ItemStack representing the enchanted book.
     * @return true if the book can be stored, false otherwise.
     */
    public boolean canStoreEnchantedBook(ItemStack stack) {
        for (Map.Entry<Enchantment, Integer> entry : EnchantmentHelper.getEnchantments(stack).entrySet()) {
            if (!canStoreEnchantment(entry.getKey(), levelToCount(entry.getValue()))) return false;
        }
        return true;
    }

    /**
     * Returns whether the enchantment can be stored in the record.
     * @param enchantment the enchantment to store.
     * @param count the number of enchantments to be stored.
     * @return true if the enchantment can be stored, false otherwise.
     */
    public boolean canStoreEnchantment(Enchantment enchantment, int count) {
        if (count <= 0) return false; // Prevent storing non-positive counts

        if (!Config.inputAllowsCurseEnchantments && enchantment.isCurse()) {
            return false; // Prevent storing curse enchantments if not allowed
        }

        if (!Config.inputAllowsEnchantmentsPassMaxLevel && (levelToCount(enchantment.getMaxLevel()) < count)) {
            return false; // Prevent storing enchantments that exceed their max level
        }

        // If the enchantment already exists, check if adding the count would overflow
        if (this.enchantments.contains(enchantment)) {
            int index = this.enchantments.indexOf(enchantment);
            try {
                Math.addExact(this.counts.get(index), count); // throw ArithmeticException on overflow
            } catch (ArithmeticException e) {
                return false; // Prevent overflow
            }
        }

        return true;
    }

    /**
     * Add a count of enchantment into the record.
     * @param enchantment the enchantment to store.
     * @param count the count to store the enchantment.
     * @return true if the enchantment was successfully stored, false otherwise.
     */
    public boolean storeEnchantment(Enchantment enchantment, int count) {

        if (count <= 0)  return false; // Prevent storing non-positive counts

        // return positive index if found (0 or more), negative index if not found
        int index = Collections.binarySearch(this.enchantments, enchantment, Comparator.comparing(Enchantment::getDescriptionId));

        if (index >= 0) {
            // enchantment already exists, increment its count
            try {
                int newCount = Math.addExact(this.counts.get(index), count); // throw ArithmeticException on overflow
                this.counts.set(index, newCount);
            } catch (ArithmeticException e) {
                return false; // Prevent overflow
            }
        } else {
            // enchantment does not exist, insert it at the correct position to maintain a ordered list
            index = -index - 1; // get the insertion point
            this.enchantments.add(index, enchantment);
            this.counts.add(index, count);
        }

        return true;
    }

    /**
     * Remove a count of enchantment from the record.
     * @param enchantment the enchantment to retrieve.
     * @param count the count of enchantment to remove.
     * @return true if the retrieval was successful, false otherwise.
     */
    public boolean retrieveEnchantments(Enchantment enchantment, int count) {
        if (count <= 0)  return false; // Prevent retrieving non-positive counts

        int index = Collections.binarySearch(this.enchantments, enchantment, Comparator.comparing(Enchantment::getDescriptionId));
        if (index < 0) {
            LogUtils.getLogger().info("Enchantment {} not found in record", enchantment.getDescriptionId());
            return false;
        }

        int currentCount = this.counts.get(index);
        if (currentCount < count) {
            // Not enough enchantments to retrieve
            LogUtils.getLogger().info("Not enough enchantments to retrieve: requested {}, available {}", count, currentCount);
            return false;
        } else if (currentCount == count) {
            // If the count matches exactly, remove the enchantment and its count
            this.enchantments.remove(index);
            this.counts.remove(index);
            return true;
        } else {
            // If the count is more than requested, just decrement the count
            this.counts.set(index, currentCount - count);
            return true;
        }
    }

    /**
     * Gets the number of unique enchantments stored in the record.
     * @return the number of unique enchantments.
     */
    public int size() {
        return this.enchantments.size();
    }

    /**
     * Checks if the enchantment record is empty.
     * @return true if there are no enchantments stored,
     *          <br>false otherwise.
     */
    public boolean isEmpty() {
        return this.enchantments.isEmpty();
    }

    /**
     * Gets the count of a specific enchantment.
     * @param enchantment the enchantment to get the count for.
     * @return the count of the enchantment, or 0 if it is not present.
     */
    public int getCount(Enchantment enchantment) {
        int index = Collections.binarySearch(this.enchantments, enchantment, Comparator.comparing(Enchantment::getDescriptionId));
        if (index < 0) return 0;
        return this.counts.get(index);
    }

    /**
     * Gets the enchantment at a specific index.
     * @param index the index of the enchantment in the record.
     * @return the enchantment at the specified index.
     * @throws IndexOutOfBoundsException if the index is out of bounds.
     */
    public Enchantment getEnchantmentAt(int index) {
        if (index < 0 || index >= this.enchantments.size()) {
            if (Config.debugLogging) {
                LogUtils.getLogger().warn("getEnchantmentAt(): Index out of bounds for enchantment record: {}", index);
            }
            return null;
        }
        return this.enchantments.get(index);
    }

    /**
     * Gets the count of enchantments at a specific index.
     * @param index the index of the enchantment count in the record.
     * @return the count of enchantments at the specified index.
     * @throws IndexOutOfBoundsException if the index is out of bounds.
     */
    public int getCountAt(int index) {
        if (index < 0 || index >= this.counts.size()) {
            return 0;
        }
        return this.counts.get(index);
    }

    /**
     * Converts a level to a count based on the enchantment level system.
     * Level 1 corresponds to 1, level 2 to 2, level 3 to 4, and so on.
     * Return 0 for level 0 and negative levels.
     * @param level the enchantment level.
     * @return the corresponding count for the given level.
     */
    public static int levelToCount(int level) {
        return levelToCount(level, 0);
    }

    /**
     * Converts a level to a count based on the enchantment level system.
     * Level 1 corresponds to 1, level 2 to 2, level 3 to 4, and so on.
     * Return the countAtZero value for level 0.
     * Returns 0 for negative levels.
     * @param level the enchantment level.
     * @param countAtLevelZero the given count to return for level 0.
     * @return the corresponding count for the given level.
     */
    public static int levelToCount(int level, int countAtLevelZero) {
        if (level < 0) return 0;
        if (level == 0) return countAtLevelZero;
        return (1 << (level - 1));
    }

    /**
     * Counts the total count of enchantments that would be spent to reach a higher target level from a lower starting level.
     * @param startLevel the starting enchantment level.
     * @param targetLevel the target enchantment level.
     * @return the total count of enchantments needed to reach the target level.
     */
    public static int countSpend(int startLevel, int targetLevel) {
        if (startLevel < 0 || targetLevel < 0 || startLevel >= targetLevel) {
            return 0; // Invalid levels
        }
        int totalCount = 0;
        for (int level = startLevel; level < targetLevel; level++) {
            totalCount += levelToCount(level, 1);
        }
        return totalCount;
    }

    /**
     * Counts the total count of enchantments that would be gained to reach a lower target level from a higher starting level.
     * @param startLevel the starting enchantment level.
     * @param targetLevel the target enchantment level.
     * @return the total count of enchantments needed to reach the target level.
     */
    public static int countGain(int startLevel, int targetLevel) {
        if (startLevel < 0 || targetLevel < 0 || startLevel <= targetLevel) {
            return 0; // Invalid levels
        }
        int totalCount = 0;
        for (int level = startLevel; level > targetLevel; level--) {
            totalCount += levelToCount(level - 1, 1);
        }
        return totalCount;
    }

    /**
     * Clears all enchantments and counts from the record.
     */
    public void clear() {
        this.enchantments.clear();
        this.counts.clear();
    }

    /**
     * Creates a new EnchantmentRecord by copying from another record.
     * @param other the EnchantmentRecord to copy from.
     */
    public void addAll(EnchantmentRecord other) {
        for (int i = 0; i < other.enchantments.size(); i++) {
            this.enchantments.add(other.enchantments.get(i));
            this.counts.add(other.counts.get(i));
        }
    }

    /**
     * Serializes the enchantment record to NBT format.
     * @return a Tag containing the serialized enchantments and their counts.
     */
    public Tag serializeNBT() {
        CompoundTag nbt = new CompoundTag();
        ListTag enchantmentList = new ListTag();
        for (int i = 0; i < enchantments.size(); i++) {
            CompoundTag enchantmentData = new CompoundTag();
            enchantmentData.putString("enchantment", ForgeRegistries.ENCHANTMENTS.getKey(enchantments.get(i)).toString());
            enchantmentData.putInt("count", counts.get(i));
            enchantmentList.add(enchantmentData);
        }
        nbt.put("enchantments", enchantmentList);
        return nbt;
    }

    /**
     * Deserializes the enchantment record from NBT format.
     * @param nbt the Tag containing the serialized enchantments and their counts.
     * @throws IllegalArgumentException if the provided Tag is not a CompoundTag.
     */
    public void deserializeNBT(Tag nbt) {
        if (!(nbt instanceof CompoundTag compoundTag)) {
            throw new IllegalArgumentException("Expected CompoundTag for enchantment record");
        }

        ListTag enchantmentList = compoundTag.getList("enchantments", Tag.TAG_COMPOUND);
        this.enchantments.clear();
        this.counts.clear();
        for (int i = 0; i < enchantmentList.size(); i++) {
            CompoundTag enchantmentData = enchantmentList.getCompound(i);
            String enchantmentId = enchantmentData.getString("enchantment");
            int count = enchantmentData.getInt("count");
            Enchantment enchantment = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation(enchantmentId));
            if (enchantment != null) {
                this.storeEnchantment(enchantment, count);
            }
        }
    }

    /**
     * Returns a string representation of the enchantment record.
     * @return a string containing the enchantments and their counts.
     */
    public String toString() {
        StringBuilder sb = new StringBuilder("EnchantmentRecord{");
        for (int i = 0; i < enchantments.size(); i++) {
            sb.append(enchantments.get(i).getDescriptionId())
              .append(": ")
              .append(counts.get(i));
            if (i < enchantments.size() - 1) {
                sb.append(", ");
            }
        }
        sb.append('}');
        return sb.toString();
    }

}
