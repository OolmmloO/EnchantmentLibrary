# Enchantment Library Mod

A Minecraft Forge mod that adds the Enchantment Library block, allowing players to store and manage enchantments more efficiently.

Tested on forge 43.3.5.

## Features

- A Enchantment Library block that can store enchantments from Enchanted Books.
  <img width="854" height="480" alt="2025-08-03_15 43 56" src="https://github.com/user-attachments/assets/137f8fb3-9177-44c1-bd86-ab5963a24c0e" />
  <img width="854" height="480" alt="2025-08-03_17 04 57" src="https://github.com/user-attachments/assets/9b1dcc71-49d4-4a9d-b2f5-4ffe39ebade3" />

- GUI screen for managing enchantments, textbox for filtering enchantments.
  <img width="854" height="480" alt="2025-08-03_15 46 24" src="https://github.com/user-attachments/assets/f2c2e689-6ca7-455e-bf2e-0abff848440b" />
  <img width="854" height="480" alt="2025-08-15_17 12 00" src="https://github.com/user-attachments/assets/dc1b5f4e-16df-4442-8a11-5d24356b4c00" />
  <img width="854" height="480" alt="2025-08-15_17 12 50" src="https://github.com/user-attachments/assets/d86a4f8b-4c7d-4683-a886-73484d5c83b9" />

- A item that retaining the storage will drop when the library block is broken. Placing it down to restore the storage.
  <img width="854" height="480" alt="2025-08-03_17 59 32" src="https://github.com/user-attachments/assets/527049ca-736f-4e93-a365-6500568fbe30" />

- Show a tooltip for the reasons of invalid enchantments.
  <img width="854" height="480" alt="2025-08-15_17 15 10" src="https://github.com/user-attachments/assets/fb40c49d-fe5f-486b-8872-b072b3ee19b9" />

- The block have the same Explosion Resistance as obsidian. The item entity is immune to fire, lava, lightning, explosion and cactus.

- Configurable options via config
  1. If the library accepts Enchanted Book with curse enchantments. By default, the library rejects enchanted books with any curse enchantments.
  2. If the library accepts Enchanted Book with enchantment level that exceeds the normal maximum for that enchantment. By default, the library rejects enchanted books with enchantments that exceed its max level.
  3. If the library allows incompatible enchantments on the output book.
  4. The enchant power (useful for Enchanting Table). By default, it provides 2 enchant power, which equals to the enchant power provided by two vanilla bookshelves.
 
## Functions

- When you store an enchanted book in the Enchantment Library block, each enchantment on the book is separated. The block converts the enchantment’s level into level-one-equivalent count. For example, Sharpness V equals to 16 Sharpness I combined. The block will add 16 counts to the storage.
  | Enchantment Level | Count (level-one-equivalent) |
  | :----: | :----: |
  | I | 1 |
  | II | 2 |
  | III | 4 |
  | IV | 8 |
  | V | 16 |
  | ... | ... |
  | n | 2^(n - 1) |
  
  This way, the library keeps track of how many levels of each enchantment you have stored, letting you later take them out.
- When you take out an enchanted book from the Enchantment Library, the maximum level you can select for each enchantment is limited to that enchantment’s normal max level in Minecraft, even if you have enough stored count for a higher level.
- You can combine compatible stored enchantments into a the output book.
- The library can store up to 2147483647 counts for each enchantments.
- The block have the same Explosion Resistance as obsidian. The item entity is immune to fire, lava, lightning, explosion and cactus.

## Installation

1. Download and install [Minecraft Forge](https://files.minecraftforge.net/) for your desired Minecraft version.
2. Download the latest release of Enchantment Library Mod from the [releases page](https://github.com/OolmmloO/EnchantmentLibrary/releases/latest).
3. Place the mod `.jar` file into your `mods` folder.
4. Launch Minecraft with Forge.

## Configuration

The mod generates a config file at `config/enchantmentlibrarymod-common.toml`.

## Optional Mod Integration

- **[Enchantment Descriptions](https://www.curseforge.com/minecraft/mc-mods/enchantment-descriptions)**: If installed, the mod will display the description of enchantments in the GUI.
  <img width="3440" height="1440" alt="2025-08-15_17 40 04" src="https://github.com/user-attachments/assets/51f731ac-9301-4a56-b5b3-3e0f4ddcda6c" />

- **[Just Enough Characters](https://www.curseforge.com/minecraft/mc-mods/just-enough-characters)**: If installed, players can use Pinyin search to filter enchantments in the GUI in Chinese.
  <img width="3440" height="1440" alt="2025-08-15_17 41 23" src="https://github.com/user-attachments/assets/6e3ce2e3-4df3-41af-83d0-316ed0e06ac6" />


## License

This mod is licensed under [GPLv3](https://www.gnu.org/licenses/gpl-3.0.html.en).

## Credits

Developed by OolmmloO  
Powered by Forge and Minecraft
