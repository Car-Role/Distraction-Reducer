package com.distractionreducer;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import javax.inject.Inject;
import net.runelite.client.config.ConfigManager;

/**
 * Recognises the moments when RuneLite's Screenshot plugin takes a picture on its own, so the
 * blackout can step aside. Boss kills and valuable or untradeable drops are off by default in that
 * plugin, so they only count when the player has switched them on there.
 */
class ScreenshotTriggers
{
	private static final String SCREENSHOT_GROUP = "screenshot";

	private static final List<String> MESSAGES = List.of(
		"Congratulations, you've just advanced your",
		"Congratulations, you've reached the highest possible", // Level 99
		"New item added to your collection log:",
		"You have a funny feeling like you're being followed", // Pets
		"You feel something weird sneaking into your backpack",
		"You have a funny feeling like you would have been followed"
	);
	private static final Pattern COMBAT_TASK_MESSAGE = Pattern.compile("completed an? .*combat task");
	private static final Pattern BOSS_KILL_MESSAGE = Pattern.compile("Your .+ (?:kill|success) count is: ?<col=");

	private static final Set<String> POPUP_TITLES = Set.of(
		"collection log", "combat task completed!", "league task complete!"
	);
	private static final Pattern LEVEL_UP_TEXT = Pattern.compile("Your [a-zA-Z]+ (?:level is|are)? ?now \\d+\\.");

	private final ConfigManager configManager;

	@Inject
	ScreenshotTriggers(ConfigManager configManager)
	{
		this.configManager = configManager;
	}

	boolean matchesMessage(String message)
	{
		return isDefaultMessage(message)
			|| message.contains("Valuable drop:") && isSwitchedOn("valuableDrop")
			|| message.contains("Untradeable drop:") && isSwitchedOn("untradeableDrop")
			|| BOSS_KILL_MESSAGE.matcher(message).find() && isSwitchedOn("boss");
	}

	private boolean isSwitchedOn(String key)
	{
		return "true".equals(configManager.getConfiguration(SCREENSHOT_GROUP, key));
	}

	static boolean isDefaultMessage(String message)
	{
		return MESSAGES.stream().anyMatch(message::contains) || COMBAT_TASK_MESSAGE.matcher(message).find();
	}

	static boolean isPopupTitle(String title)
	{
		return title != null && POPUP_TITLES.contains(title.toLowerCase());
	}

	static boolean isLevelUpText(String text)
	{
		return text != null && LEVEL_UP_TEXT.matcher(text).find();
	}
}
