package com.distractionreducer;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import net.runelite.client.config.Keybind;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

/** Key names are saved in players' profiles. Renaming one resets that setting for everybody. */
@ConfigGroup(DistractionReducerConfig.GROUP)
public interface DistractionReducerConfig extends Config
{
	String GROUP = "distractionreducer";

	@ConfigSection(
		name = "Skilling",
		description = "Choose which skills darken the screen",
		position = 0
	)
	String skilling = "skilling";

	@ConfigSection(
		name = "Agility",
		description = "Choose which agility courses darken the screen. Other courses and shortcuts never count",
		position = 1,
		closedByDefault = true
	)
	String agility = "agility";

	@ConfigSection(
		name = "Sailing",
		description = "Choose which sailing activities darken the screen",
		position = 2,
		closedByDefault = true
	)
	String sailingActivities = "sailingActivities";

	@ConfigSection(
		name = "Combat",
		description = "Darken the screen while fighting monsters you choose",
		position = 3
	)
	String combat = "combat";

	@ConfigSection(
		name = "Stay clear when",
		description = "What keeps the screen clear so you can react",
		position = 4,
		closedByDefault = true
	)
	String stayClear = "stayClear";

	@ConfigSection(
		name = "Where it works",
		description = "Places where the screen stays clear unless you allow it",
		position = 5,
		closedByDefault = true
	)
	String places = "places";

	@ConfigSection(
		name = "Look and timing",
		description = "Color of the blackout, what stays visible, and how quickly it darkens and clears for skilling",
		position = 6,
		closedByDefault = true
	)
	String lookAndTiming = "lookAndTiming";

	@ConfigSection(
		name = "Hotkeys",
		description = "Control the blackout from the keyboard",
		position = 7,
		closedByDefault = true
	)
	String hotkeys = "hotkeys";

	@ConfigSection(
		name = "Advanced",
		description = "Fix missing or unwanted activities yourself",
		position = 8,
		closedByDefault = true
	)
	String advanced = "advanced";

	@ConfigItem(
		keyName = "woodcutting",
		name = "Woodcutting",
		description = "Darken while chopping trees or collecting bloodwood sap",
		section = skilling,
		position = 0
	)
	default boolean woodcutting()
	{
		return true;
	}

	@ConfigItem(
		keyName = "fishing",
		name = "Fishing",
		description = "Darken while fishing",
		section = skilling,
		position = 1
	)
	default boolean fishing()
	{
		return true;
	}

	@ConfigItem(
		keyName = "mining",
		name = "Mining",
		description = "Darken while mining",
		section = skilling,
		position = 2
	)
	default boolean mining()
	{
		return true;
	}

	@ConfigItem(
		keyName = "cooking",
		name = "Cooking",
		description = "Darken while cooking, making wine or cutting up fish",
		section = skilling,
		position = 3
	)
	default boolean cooking()
	{
		return true;
	}

	@ConfigItem(
		keyName = "herblore",
		name = "Herblore",
		description = "Darken while making potions or tar, or grinding ingredients",
		section = skilling,
		position = 4
	)
	default boolean herblore()
	{
		return true;
	}

	@ConfigItem(
		keyName = "crafting",
		name = "Crafting",
		description = "Darken while crafting, including gems, glass, spinning, golems and dark essence",
		section = skilling,
		position = 5
	)
	default boolean crafting()
	{
		return true;
	}

	@ConfigItem(
		keyName = "fletching",
		name = "Fletching",
		description = "Darken while fletching, including arrows, bolts, darts and crossbows",
		section = skilling,
		position = 6
	)
	default boolean fletching()
	{
		return true;
	}

	@ConfigItem(
		keyName = "smithing",
		name = "Smithing",
		description = "Darken while smithing, smelting or casting cannonballs",
		section = skilling,
		position = 7
	)
	default boolean smithing()
	{
		return true;
	}

	@ConfigItem(
		keyName = "firemaking",
		name = "Firemaking",
		description = "Darken while adding logs to a fire",
		section = skilling,
		position = 8
	)
	default boolean firemaking()
	{
		return true;
	}

	@ConfigItem(
		keyName = "magic",
		name = "Magic",
		description = "Darken while enchanting, charging orbs, superheating or making tablets, and for the spells switched on below",
		section = skilling,
		position = 9
	)
	default boolean magic()
	{
		return true;
	}

	/** Replaces "plankMake", which never had any effect: the spell always counted, whatever it was set to. */
	@ConfigItem(
		keyName = "plankMakeSpell",
		name = "- Plank Make",
		description = "Include the Plank Make spell. Needs Magic to be on",
		section = skilling,
		position = 10
	)
	default boolean plankMakeSpell()
	{
		return true;
	}

	@ConfigItem(
		keyName = "stringJewelry",
		name = "- String Jewellery",
		description = "Include the String Jewellery spell. Needs Magic to be on",
		section = skilling,
		position = 11
	)
	default boolean stringJewelry()
	{
		return false;
	}

	@ConfigItem(
		keyName = "bakePie",
		name = "- Bake Pie",
		description = "Include the Bake Pie spell. Needs Magic to be on",
		section = skilling,
		position = 12
	)
	default boolean bakePie()
	{
		return false;
	}

	@ConfigItem(
		keyName = "boneOffering",
		name = "Prayer",
		description = "Darken while offering bones at an altar, including in a house, or using blessed bone shards. Never in the Wilderness",
		section = skilling,
		position = 13
	)
	default boolean boneOffering()
	{
		return true;
	}

	@ConfigItem(
		keyName = "thieving",
		name = "Thieving",
		description = "Darken while pickpocketing, stealing from stalls or searching Varlamore houses",
		section = skilling,
		position = 14
	)
	default boolean thieving()
	{
		return true;
	}

	@ConfigItem(
		keyName = "hunterManiacalMonkeys",
		name = "Hunter (Maniacal Monkeys)",
		description = "Darken while trapping maniacal monkeys",
		section = skilling,
		position = 15
	)
	default boolean hunterManiacalMonkeys()
	{
		return true;
	}

	@ConfigItem(
		keyName = "agilityPrisonOfRaeun",
		name = "Prison of R\u00e6un",
		description = "Darken while your character crosses this course alone, mostly on the slow route. Clears just before you need to click. Other courses and shortcuts never count",
		section = agility,
		position = 0
	)
	default boolean agilityPrisonOfRaeun()
	{
		return false;
	}

	@ConfigItem(
		keyName = "agilityColossalWyrm",
		name = "Colossal Wyrm",
		description = "Darken while your character crosses this course alone, on the basic and advanced routes. Clears just before you need to click. Other courses and shortcuts never count",
		section = agility,
		position = 1
	)
	default boolean agilityColossalWyrm()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sailing",
		name = "Salvaging",
		description = "Darken while salvaging shipwrecks",
		section = sailingActivities,
		position = 0
	)
	default boolean sailing()
	{
		return true;
	}

	@ConfigItem(
		keyName = "sailingSorting",
		name = "Sorting salvage",
		description = "Darken while sorting salvage",
		section = sailingActivities,
		position = 1
	)
	default boolean sailingSorting()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sailingTrawling",
		name = "Trawling",
		description = "Darken while working a trawling net. You will not see when the net depth needs changing",
		section = sailingActivities,
		position = 2
	)
	default boolean sailingTrawling()
	{
		return false;
	}

	@ConfigItem(
		keyName = "enableCombatBlackout",
		name = "Enable combat blackout",
		description = "Darken the screen while fighting the monsters below",
		section = combat,
		position = 0
	)
	default boolean enableCombatBlackout()
	{
		return true;
	}

	@ConfigItem(
		keyName = "monsterNames",
		name = "Monster names",
		description = "Names separated by commas. Use * for any text, for example Vyrewatch*",
		section = combat,
		position = 1
	)
	default String monsterNames()
	{
		return "Gemstone Crab";
	}

	@ConfigItem(
		keyName = "monsterIds",
		name = "Monster IDs",
		description = "NPC IDs separated by commas, for monsters that share a name with others",
		section = combat,
		position = 2
	)
	default String monsterIds()
	{
		return "";
	}

	@Range(max = BlackoutState.MAX_DELAY_TICKS)
	@Units(Units.TICKS)
	@ConfigItem(
		keyName = "combatRestoreDelay",
		name = "Combat restore delay",
		description = "How long after your last target the screen clears",
		section = combat,
		position = 3
	)
	default int combatRestoreDelay()
	{
		return 8;
	}

	@ConfigItem(
		keyName = "clearOnDamage",
		name = "Hurt",
		description = "Clear the screen for a few seconds when you or your boat are attacked. Does not apply at Wintertodt, to pickpocketing, or while fighting a monster from your list",
		section = stayClear,
		position = 0
	)
	default boolean clearOnDamage()
	{
		return true;
	}

	@ConfigItem(
		keyName = "enableHealthOverride",
		name = "Low health in combat",
		description = "Keep the screen clear during combat at or below the health threshold",
		section = stayClear,
		position = 1
	)
	default boolean enableHealthOverride()
	{
		return true;
	}

	@ConfigItem(
		keyName = "healthThreshold",
		name = "Health threshold",
		description = "Hitpoints that count as low. If this is not below your level, three quarters of your level is used",
		section = stayClear,
		position = 2
	)
	default int healthThreshold()
	{
		return 30;
	}

	@ConfigItem(
		keyName = "enablePrayerOverride",
		name = "Low prayer in combat",
		description = "Keep the screen clear during combat at or below the prayer threshold. Turn this off if you never use prayer",
		section = stayClear,
		position = 3
	)
	default boolean enablePrayerOverride()
	{
		return true;
	}

	@ConfigItem(
		keyName = "prayerThreshold",
		name = "Prayer threshold",
		description = "Prayer points that count as low. If this is not below your level, three quarters of your level is used",
		section = stayClear,
		position = 4
	)
	default int prayerThreshold()
	{
		return 20;
	}

	@ConfigItem(
		keyName = "requireActivePrayer",
		name = "No active prayer in combat",
		description = "Keep the screen clear during combat while no prayer is on, for example after your prayer ran out",
		section = stayClear,
		position = 5
	)
	default boolean requireActivePrayer()
	{
		return false;
	}

	@ConfigItem(
		keyName = "hideOverlayForScreenshots",
		name = "Taking screenshots",
		description = "Clear the screen for a moment on level ups, pets, collection log items, completed tasks and other times RuneLite can take an automatic screenshot",
		section = stayClear,
		position = 6
	)
	default boolean hideOverlayForScreenshots()
	{
		return true;
	}

	@ConfigItem(
		keyName = "enableInPOH",
		name = "Skilling in houses",
		description = "Also darken for skilling inside a player-owned house. Altars, tablets and your extra animation IDs always count",
		section = places,
		position = 0
	)
	default boolean enableInPOH()
	{
		return false;
	}

	@ConfigItem(
		keyName = "skillingInWilderness",
		name = "Skilling in PvP areas",
		description = "Darken for skilling in the Wilderness and other places where players can attack you",
		section = places,
		position = 1
	)
	default boolean skillingInWilderness()
	{
		return false;
	}

	@ConfigItem(
		keyName = "enableWildernessOverride",
		name = "Combat in PvP areas",
		description = "Darken for combat in the Wilderness and other places where players can attack you",
		section = places,
		position = 2
	)
	default boolean enableWildernessOverride()
	{
		return false;
	}

	@Alpha
	@ConfigItem(
		keyName = "overlayColor",
		name = "Color",
		description = "Color and opacity of the blackout",
		section = lookAndTiming,
		position = 0
	)
	default Color overlayColor()
	{
		return new Color(0, 0, 0, 180);
	}

	@ConfigItem(
		keyName = "showChat",
		name = "Show chat",
		description = "Leave the chatbox uncovered",
		section = lookAndTiming,
		position = 1
	)
	default boolean showChat()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showInventory",
		name = "Show inventory",
		description = "Leave the inventory and skills tabs uncovered",
		section = lookAndTiming,
		position = 2
	)
	default boolean showInventory()
	{
		return false;
	}

	@ConfigItem(
		keyName = "showOrbs",
		name = "Show orbs",
		description = "Leave the health, prayer, run and special attack orbs uncovered",
		section = lookAndTiming,
		position = 3
	)
	default boolean showOrbs()
	{
		return false;
	}

	@Range(max = BlackoutState.MAX_DELAY_TICKS)
	@Units(Units.TICKS)
	@ConfigItem(
		keyName = "activationDelay",
		name = "Activation delay",
		description = "How long you must be skilling before the screen darkens. Raise this to ignore short actions such as clearing a rockfall",
		section = lookAndTiming,
		position = 4
	)
	default int activationDelay()
	{
		return 0;
	}

	@Range(max = BlackoutState.MAX_DELAY_TICKS)
	@Units(Units.TICKS)
	@ConfigItem(
		keyName = "restoreDelay",
		name = "Restore delay",
		description = "How long after your last skilling action the screen clears. Raise this if the screen flickers",
		section = lookAndTiming,
		position = 5
	)
	default int restoreDelay()
	{
		return 3;
	}

	@ConfigItem(
		keyName = "toggleHotkey",
		name = "Pause blackout",
		description = "Pause or resume the plugin",
		section = hotkeys,
		position = 0
	)
	default Keybind toggleHotkey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "blackoutHotkey",
		name = "Blackout now",
		description = "Darken the screen until you get a trade request, move, are attacked, open a bank or shop, or press this again. Works while paused",
		section = hotkeys,
		position = 1
	)
	default Keybind blackoutHotkey()
	{
		return Keybind.NOT_SET;
	}

	@ConfigItem(
		keyName = "extraAnimationIds",
		name = "Extra animation IDs",
		description = "Animation IDs that should also count as skilling, separated by commas",
		section = advanced,
		position = 0
	)
	default String extraAnimationIds()
	{
		return "";
	}

	@ConfigItem(
		keyName = "ignoredAnimationIds",
		name = "Ignored animation IDs",
		description = "Animation IDs that should never darken the screen as skilling, separated by commas",
		section = advanced,
		position = 1
	)
	default String ignoredAnimationIds()
	{
		return "";
	}
}
