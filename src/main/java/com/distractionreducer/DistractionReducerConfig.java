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
		description = "Choose which activities darken the screen",
		position = 0
	)
	String skillingToggles = "skillingToggles";

	@ConfigSection(
		name = "Combat",
		description = "Darken the screen while fighting monsters you choose",
		position = 1
	)
	String combatIntegration = "combatIntegration";

	@ConfigSection(
		name = "Safety",
		description = "When the screen clears so you can react",
		position = 2
	)
	String safety = "safety";

	@ConfigSection(
		name = "Appearance",
		description = "Color of the blackout and what stays visible",
		position = 3
	)
	String overlaySettings = "overlaySettings";

	@ConfigSection(
		name = "Timing",
		description = "How quickly the screen darkens and clears",
		position = 4
	)
	String timing = "timing";

	@ConfigSection(
		name = "Hotkeys",
		description = "Control the blackout from the keyboard",
		position = 5
	)
	String hotkeys = "hotkeys";

	@ConfigSection(
		name = "Advanced",
		description = "Fix missing or unwanted activities yourself",
		position = 6
	)
	String advanced = "advanced";

	@ConfigItem(
		keyName = "woodcutting",
		name = "Woodcutting",
		description = "Darken while chopping trees or collecting bloodwood sap",
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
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
		section = skillingToggles,
		position = 15
	)
	default boolean hunterManiacalMonkeys()
	{
		return true;
	}

	@ConfigItem(
		keyName = "sailing",
		name = "Sailing (Salvaging)",
		description = "Darken while salvaging shipwrecks",
		section = skillingToggles,
		position = 16
	)
	default boolean sailing()
	{
		return true;
	}

	@ConfigItem(
		keyName = "sailingSorting",
		name = "Sailing (Sorting Salvage)",
		description = "Darken while sorting salvage",
		section = skillingToggles,
		position = 17
	)
	default boolean sailingSorting()
	{
		return false;
	}

	@ConfigItem(
		keyName = "sailingTrawling",
		name = "Sailing (Trawling)",
		description = "Darken while working a trawling net. You will not see when the net depth needs changing",
		section = skillingToggles,
		position = 18
	)
	default boolean sailingTrawling()
	{
		return false;
	}

	@ConfigItem(
		keyName = "enableInPOH",
		name = "Skill in houses",
		description = "Also darken for skilling inside a player-owned house. Altars, tablets and your extra animation IDs always count",
		section = skillingToggles,
		position = 19
	)
	default boolean enableInPOH()
	{
		return false;
	}

	@ConfigItem(
		keyName = "enableCombatBlackout",
		name = "Enable combat blackout",
		description = "Darken the screen while fighting the monsters below",
		section = combatIntegration,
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
		section = combatIntegration,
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
		section = combatIntegration,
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
		section = combatIntegration,
		position = 3
	)
	default int combatRestoreDelay()
	{
		return 8;
	}

	@ConfigItem(
		keyName = "enableHealthOverride",
		name = "Clear at low health",
		description = "Keep the screen clear during combat at or below the health threshold",
		section = combatIntegration,
		position = 4
	)
	default boolean enableHealthOverride()
	{
		return true;
	}

	@ConfigItem(
		keyName = "healthThreshold",
		name = "Health threshold",
		description = "Hitpoints that count as low. If this is not below your level, three quarters of your level is used",
		section = combatIntegration,
		position = 5
	)
	default int healthThreshold()
	{
		return 30;
	}

	@ConfigItem(
		keyName = "enablePrayerOverride",
		name = "Clear at low prayer",
		description = "Keep the screen clear during combat at or below the prayer threshold. Turn this off if you never use prayer",
		section = combatIntegration,
		position = 6
	)
	default boolean enablePrayerOverride()
	{
		return true;
	}

	@ConfigItem(
		keyName = "prayerThreshold",
		name = "Prayer threshold",
		description = "Prayer points that count as low. If this is not below your level, three quarters of your level is used",
		section = combatIntegration,
		position = 7
	)
	default int prayerThreshold()
	{
		return 20;
	}

	@ConfigItem(
		keyName = "requireActivePrayer",
		name = "Require an active prayer",
		description = "Keep the screen clear during combat while no prayer is on, for example after your prayer ran out",
		section = combatIntegration,
		position = 8
	)
	default boolean requireActivePrayer()
	{
		return false;
	}

	@ConfigItem(
		keyName = "clearOnDamage",
		name = "Clear when hurt",
		description = "Clear the screen for a few seconds when you or your boat are attacked. Does not apply at Wintertodt, to pickpocketing, or while fighting a monster from your list",
		section = safety,
		position = 0
	)
	default boolean clearOnDamage()
	{
		return true;
	}

	@ConfigItem(
		keyName = "skillingInWilderness",
		name = "Skill in PvP areas",
		description = "Darken for skilling in the Wilderness and other places where players can attack you",
		section = safety,
		position = 1
	)
	default boolean skillingInWilderness()
	{
		return false;
	}

	@ConfigItem(
		keyName = "enableWildernessOverride",
		name = "Fight in PvP areas",
		description = "Darken for combat in the Wilderness and other places where players can attack you",
		section = safety,
		position = 2
	)
	default boolean enableWildernessOverride()
	{
		return false;
	}

	@ConfigItem(
		keyName = "hideOverlayForScreenshots",
		name = "Clear for screenshots",
		description = "Clear the screen for a moment on level ups, pets, collection log items, completed tasks and other times RuneLite can take an automatic screenshot",
		section = safety,
		position = 3
	)
	default boolean hideOverlayForScreenshots()
	{
		return true;
	}

	@Alpha
	@ConfigItem(
		keyName = "overlayColor",
		name = "Color",
		description = "Color and opacity of the blackout",
		section = overlaySettings,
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
		section = overlaySettings,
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
		section = overlaySettings,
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
		section = overlaySettings,
		position = 3
	)
	default boolean showOrbs()
	{
		return false;
	}

	@Range(max = BlackoutState.MAX_DELAY_TICKS)
	@Units(Units.TICKS)
	@ConfigItem(
		keyName = "restoreDelay",
		name = "Restore delay",
		description = "How long after your last skilling action the screen clears. Raise this if the screen flickers",
		section = timing,
		position = 0
	)
	default int restoreDelay()
	{
		return 3;
	}

	@Range(max = BlackoutState.MAX_DELAY_TICKS)
	@Units(Units.TICKS)
	@ConfigItem(
		keyName = "activationDelay",
		name = "Activation delay",
		description = "How long you must be skilling before the screen darkens. Raise this to ignore short actions such as clearing a rockfall",
		section = timing,
		position = 1
	)
	default int activationDelay()
	{
		return 0;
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
