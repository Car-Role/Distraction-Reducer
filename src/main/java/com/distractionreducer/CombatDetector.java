package com.distractionreducer;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Skill;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.client.util.Text;
import net.runelite.client.util.WildcardMatcher;

/** Works out whether the local player is fighting a monster from their list, and whether it is safe to look away. */
class CombatDetector
{
	private final Client client;
	private final DistractionReducerConfig config;

	private Set<Integer> targetIds = Set.of();
	private List<String> targetNames = List.of();

	/** Whether a prayer has been on since the plugin started. Players who never pray need no low prayer warning. */
	private boolean usesPrayer;

	@Inject
	CombatDetector(Client client, DistractionReducerConfig config)
	{
		this.client = client;
		this.config = config;
	}

	void reloadConfig()
	{
		targetIds = SkillingDetector.parseIds(config.monsterIds());
		targetNames = parseNames(config.monsterNames());
	}

	static List<String> parseNames(String text)
	{
		List<String> names = new ArrayList<>();
		if (text == null)
		{
			return names;
		}
		for (String part : text.split("[,\\n]"))
		{
			String name = cleanName(part);
			// A lone * would black out every fight, including bosses
			if (!name.replace("*", "").isEmpty())
			{
				names.add(name);
			}
		}
		return names;
	}

	private static String cleanName(String name)
	{
		return Text.removeTags(name).replace('\u00A0', ' ').trim();
	}

	/** Call once per tick, before {@link #isSafeToLookAway()}. */
	void onTick()
	{
		usesPrayer |= isAnyPrayerActive();
	}

	boolean isFightingTarget(Player player)
	{
		if (!config.enableCombatBlackout())
		{
			return false;
		}

		Actor target = player.getInteracting();
		return target instanceof NPC && isTarget((NPC) target);
	}

	/** A live monster that is not on the list. Bankers and fishing spots have no combat level. */
	boolean isFightingOther(Player player)
	{
		Actor target = player.getInteracting();
		return target instanceof NPC && !target.isDead() && target.getCombatLevel() > 0 && !isTarget((NPC) target);
	}

	private boolean isTarget(NPC npc)
	{
		return targetIds.contains(npc.getId()) || matchesName(npc.getName());
	}

	private boolean matchesName(String npcName)
	{
		if (npcName == null)
		{
			return false;
		}
		String name = cleanName(npcName);
		return targetNames.stream().anyMatch(pattern -> WildcardMatcher.matches(pattern, name));
	}

	boolean isSafeToLookAway()
	{
		if (config.enableHealthOverride() && isLow(Skill.HITPOINTS, config.healthThreshold()))
		{
			return false;
		}
		if (config.enablePrayerOverride() && usesPrayer && isLow(Skill.PRAYER, config.prayerThreshold()))
		{
			return false;
		}
		return !config.requireActivePrayer() || isAnyPrayerActive();
	}

	private boolean isLow(Skill skill, int threshold)
	{
		return client.getBoostedSkillLevel(skill) <= effectiveThreshold(threshold, client.getRealSkillLevel(skill));
	}

	/**
	 * A threshold at or above the player's own level would count as low even at full points, and the
	 * blackout could never start. Three quarters of the level is used instead.
	 */
	static int effectiveThreshold(int threshold, int level)
	{
		return threshold >= level ? level * 3 / 4 : threshold;
	}

	private boolean isAnyPrayerActive()
	{
		// Each varp is a bitmask of active prayers, the same three that RuneLite's party sync reads
		return client.getVarpValue(VarPlayerID.PRAYER0) != 0
			|| client.getVarpValue(VarPlayerID.PRAYER_ALLACTIVE_ALTERNATE_0) != 0
			|| client.getVarpValue(VarPlayerID.PRAYER_RUINOUS_0) != 0;
	}
}
