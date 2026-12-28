# Distraction Reducer Plugin

[![ko-fi](https://ko-fi.com/img/githubbutton_sm.svg)](https://ko-fi.com/car_role)

## Overview
The Distraction Reducer plugin helps players focus on other things outside of OSRS by reducing visual distractions. When enabled, it overlays a customizable black screen while you're engaged in specific skilling actions, allowing you to concentrate on your task without being distracted by the game's visuals. When a click is needed the screen will return to normal.


https://github.com/user-attachments/assets/7b8ebbb9-dd03-405f-9714-868aa3af914c

https://github.com/user-attachments/assets/3c1d7267-9103-41e2-9f6a-79cfa498e330

## Features

**Skilling.** Each of these has its own switch:
- Woodcutting (including bloodwood sap), Fishing, Mining, Cooking (including wine and cutting fish), Smithing (including cannonballs)
- Herblore, Crafting (including gems, spinning, golems and dark essence)
- Fletching (bows, crossbows, arrows, bolts and darts)
- Firemaking (adding logs to a fire)
- Magic (enchanting jewellery and bolts, charging orbs, tablets, superheating, Plank Make, String Jewellery, Bake Pie)
- Prayer (bones on an altar, blessed bone shards)
- Thieving (pickpocketing, stalls, Varlamore houses)
- Hunter (maniacal monkeys)
- Sailing (salvaging, sorting salvage, trawling)
- Agility (Prison of Ræun and Colossal Wyrm courses only, both off by default). The screen darkens on the long stretches your character crosses alone and clears just before you need to click.

**Combat.** List monsters by name (`Vyrewatch*` matches every name that starts with Vyrewatch) or by ID. The screen stays clear at low health or prayer.

**Safety.** The screen clears when you:
- are attacked while skilling, or your boat loses health (you can turn this off). Poison, Wintertodt's cold and failed pickpockets do not count
- enter the Wilderness or another place where players can attack you (you can turn this off)
- move, or open a bank, shop, trade or the Grand Exchange
- are in a raid, the Gauntlet, or fighting Zalcano or Duke Sucellus. This applies to skilling, not to monsters you listed yourself.

**Screenshots.** The screen clears for automatic screenshots of level ups, pets, collection log items, combat and league tasks, quests, clues and reward chests. Boss kills and drops are included if you turned them on in RuneLite's Screenshot plugin. RuneLite's manual screenshot hotkey still captures the blackout.

**Hotkeys.** *Pause blackout* turns the plugin off and on. *Blackout now* darkens the screen until someone sends a trade request, you move, you are attacked, or you open a bank or shop. Neither has a key until you set one.

## How it works
1. Every game tick (0.6 seconds) the plugin checks your character's animation. If it belongs to an activity you switched on, the screen darkens.
2. When the activity stops, the screen clears after the restore delay. The default is 3 ticks, about 2 seconds.
3. Set an activation delay if short actions, such as clearing a rockfall, darken the screen.

## An activity is missing, or something darkens the screen that should not
First check that the activity is switched on. Skilling inside a player-owned house is off by default: turn on *Skilling in houses* under Where it works.

Otherwise you can fix it yourself without waiting for an update. Install the Identificator plugin from the Plugin Hub and turn on its player animation ID option. Do the activity, note the number, then add it to *Extra animation IDs* or *Ignored animation IDs* under Advanced. Please also open an issue with the ID, so that everyone gets the fix.

## Installation
1. Ensure you have RuneLite installed and updated to the latest version.
2. Open the Plugin Hub within RuneLite.
3. Search for "Distraction Reducer" and click "Install".

## Usage
1. Enable the plugin in RuneLite's plugin list.
2. Choose what darkens the screen under Skilling, Agility, Sailing and Combat. The groups below them set when the screen stays clear, where the plugin works, and how it looks. Click a group to open it.
3. Start skilling, and the overlay will automatically activate when appropriate.

## Support
If you encounter any issues or have suggestions for improvements, please open an issue on the GitHub repository or contact the plugin maintainer through the RuneLite Discord.

## Contributing
Contributions are welcome! If you'd like to contribute to the Distraction Reducer plugin, please fork the repository, make your changes, and submit a pull request.

## License
This plugin is released under the [BSD 2-Clause License](https://opensource.org/licenses/BSD-2-Clause).
