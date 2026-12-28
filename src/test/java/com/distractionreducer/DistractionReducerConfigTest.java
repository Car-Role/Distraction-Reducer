package com.distractionreducer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;
import org.junit.Test;

public class DistractionReducerConfigTest
{
	/** Players' settings are saved under these names. Add new ones, but never rename or remove one. */
	private static final Set<String> SAVED_KEYS = Set.of(
		"activationDelay", "agilityColossalWyrm", "agilityPrisonOfRaeun", "bakePie", "blackoutHotkey",
		"boneOffering", "clearOnDamage", "combatRestoreDelay", "cooking", "crafting", "enableCombatBlackout",
		"enableHealthOverride", "enableInPOH", "enablePrayerOverride", "enableWildernessOverride",
		"extraAnimationIds", "firemaking", "fishing", "fletching", "healthThreshold", "herblore",
		"hideOverlayForScreenshots", "hunterManiacalMonkeys", "ignoredAnimationIds", "magic", "mining",
		"monsterIds", "monsterNames", "overlayColor", "plankMakeSpell", "prayerThreshold",
		"requireActivePrayer", "restoreDelay", "sailing", "sailingSorting", "sailingTrawling", "showChat",
		"showInventory", "showOrbs", "skillingInWilderness", "smithing", "stringJewelry", "thieving",
		"toggleHotkey", "woodcutting"
	);

	private static Set<ConfigItem> items()
	{
		Set<ConfigItem> items = new HashSet<>();
		for (Method method : DistractionReducerConfig.class.getDeclaredMethods())
		{
			ConfigItem item = method.getAnnotation(ConfigItem.class);
			if (item != null)
			{
				items.add(item);
			}
		}
		return items;
	}

	@Test
	public void savedSettingsKeepTheirNames()
	{
		Set<String> keys = new TreeSet<>();
		items().forEach(item -> keys.add(item.keyName()));
		assertEquals(new TreeSet<>(SAVED_KEYS), keys);
	}

	@Test
	public void everySettingHasItsOwnPlaceInASection() throws IllegalAccessException
	{
		Map<String, Integer> sizes = new HashMap<>();
		Set<Integer> sectionPositions = new HashSet<>();
		for (Field field : DistractionReducerConfig.class.getDeclaredFields())
		{
			ConfigSection section = field.getAnnotation(ConfigSection.class);
			if (section != null)
			{
				assertTrue(section.name(), sectionPositions.add(section.position()));
				sizes.put((String) field.get(null), 0);
			}
		}

		Set<String> places = new HashSet<>();
		for (ConfigItem item : items())
		{
			assertTrue(item.keyName(), sizes.containsKey(item.section()));
			assertTrue(item.keyName(), places.add(item.section() + item.position()));
			sizes.merge(item.section(), 1, Integer::sum);
		}
		sizes.forEach((section, size) -> assertTrue(section + " is empty", size > 0));
	}
}
