package com.oolmmloo.enchantmentlibrarymod;

/*
 * This file is part of EnchantmentLibraryMod. This provides utility methods for the mod.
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


import java.util.*;

public class Utils {

    private static final NavigableMap<Integer, String> numberSuffixes = new TreeMap<>();
    private static final TreeMap<Integer, String> romanNumeralMap = new TreeMap<>();
    static {
        numberSuffixes.put(1_000, "k");
        numberSuffixes.put(1_000_000, "M");
        numberSuffixes.put(1_000_000_000, "G");

        romanNumeralMap.put(100, "C");
        romanNumeralMap.put(90, "XC");
        romanNumeralMap.put(50, "L");
        romanNumeralMap.put(40, "XL");
        romanNumeralMap.put(10, "X");
        romanNumeralMap.put(9, "IX");
        romanNumeralMap.put(5, "V");
        romanNumeralMap.put(4, "IV");
        romanNumeralMap.put(1, "I");
    }

    /**
     * Formats a integer number into a more readable string with suffixes.
     * For example, 1500 becomes "1.5k", 2,500,000 becomes "2.5M".
     * Supports up to Integer.MAX_VALUE(2_147_483_647).
     *
     * @param value the number to format
     * @return a formatted string representation of the number
     */
    public static String toSuffixNumber(int value) {
        if (value < 0) return "<0";

        if (value < 1000) return String.valueOf(value);
        Map.Entry<Integer, String> entry = numberSuffixes.floorEntry(value);
        int divideBy = entry.getKey();
        String suffix = entry.getValue();

        int truncatedValue = value / (divideBy / 10);
        boolean hasDecimal = truncatedValue < 100 && ((truncatedValue / 10f) != (truncatedValue / 10));
        return hasDecimal
                ? (truncatedValue / 10f) + suffix
                : (truncatedValue / 10) + suffix;
    }

    /**
     * Converts an integer to a Roman numeral string.
     * Supports numbers from 1 to 399, and returns the number itself for numbers <= 0 or numbers >= 399.
     * This should be more than enough for enchantment levels in Minecraft, which cannot exceed 255.
     *
     * @param number the number to convert
     * @return the Roman numeral representation of the number
     */
    public static String toRomanNumeral(int number) {
        if (number <= 0) return String.valueOf(number);
        if (number >= 399) return String.valueOf(number);

        int l = romanNumeralMap.floorKey(number);
        if (number == l) {
            return romanNumeralMap.get(l);
        }
        return romanNumeralMap.get(l) + toRomanNumeral(number - l);
    }

    public static boolean contains_startsOfWord(String text, String str) {
        // Check for null or empty inputs
        if (text == null || str == null || text.isBlank() || str.isBlank()) {
            return false;
        }

        // Split the string into words (including camel case)
        List<String> words = splitBySpaceAndCamel(text);

        // Check if any word starts with the targetStr (case insensitive)
        for (String word : words) {
            if (word.toLowerCase().startsWith(str.toLowerCase())) {
                return true;
            }
        }

        return false;
    }

    public static List<String> splitBySpaceAndCamel(String str) {
        List<String> words = new ArrayList<>();

        // Split by spaces first
        String[] parts = str.split("\\s+");
        for (String part : parts) {
            // Split camel case words into separate components
            String[] camelCaseParts = part.split("(?=[A-Z])");
            Collections.addAll(words, camelCaseParts);
        }

        return words;
    }

}
