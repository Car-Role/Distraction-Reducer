package com.distractionreducer;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.runelite.api.gameval.AnimationID;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class SkillingAnimationsTest
{
	private static Map<Integer, String> gameNames() throws Exception
	{
		Map<Integer, String> names = new HashMap<>();
		for (Field field : AnimationID.class.getFields())
		{
			if (field.getType() == int.class)
			{
				names.put(field.getInt(null), field.getName());
			}
		}
		return names;
	}

	@SuppressWarnings("unchecked")
	private static Map<String, Set<Integer>> activities() throws Exception
	{
		Map<String, Set<Integer>> activities = new HashMap<>();
		for (Field field : SkillingAnimations.class.getDeclaredFields())
		{
			if (field.getType() == Set.class && !field.getName().equals("GENERIC_PICKUP"))
			{
				activities.put(field.getName(), (Set<Integer>) field.get(null));
			}
		}
		assertTrue(activities.size() > 10);
		return activities;
	}

	/** Wave, Stun, Enfeeble and Telegrab were once listed as enchanting and blacked out fights. */
	@Test
	public void noCombatOrCombatSpellAnimations() throws Exception
	{
		Map<Integer, String> names = gameNames();
		for (Map.Entry<String, Set<Integer>> activity : activities().entrySet())
		{
			for (int id : activity.getValue())
			{
				String name = names.get(id);
				assertNotNull(activity.getKey() + " has an id the game does not know: " + id, name);
				assertFalse(activity.getKey() + " contains " + name,
					name.matches("HUMAN_CAST(?!_ENCHANT).*|.*(ATTACK|DEFEND|DEATH|_BLOCK|TELEPORT).*"));
			}
		}
	}

	@Test
	public void eachAnimationBelongsToOneActivity() throws Exception
	{
		Map<Integer, String> owners = new HashMap<>();
		for (Map.Entry<String, Set<Integer>> activity : activities().entrySet())
		{
			for (int id : activity.getValue())
			{
				String other = owners.put(id, activity.getKey());
				assertEquals("Animation " + id + " is in two activities", null, other);
			}
		}
	}

	/** Players keep reporting a single missing tool or tier. Whole families must stay complete. */
	@Test
	public void toolFamiliesAreComplete() throws Exception
	{
		for (Map.Entry<Integer, String> game : gameNames().entrySet())
		{
			String name = game.getValue();
			int id = game.getKey();
			if (name.matches("HUMAN_WOODCUTTING_.*_AXE(_NO_INFERNAL)?") && !name.contains("BLESSED")
				&& !name.matches(".*(MISC|GAUNTLET|TWITCHER).*"))
			{
				assertTrue(name, SkillingAnimations.WOODCUTTING.contains(id));
			}
			if (name.matches("HUMAN_HARPOON(_.*)?") && !name.contains("GAUNTLET"))
			{
				assertTrue(name, SkillingAnimations.FISHING.contains(id));
			}
			if (name.matches("PICKAXE_POWER_SWING.*"))
			{
				assertTrue(name, SkillingAnimations.MINING.contains(id));
			}
			if (name.matches("FORESTRY_2H_AXE_CHOPPING_.*"))
			{
				assertTrue(name, SkillingAnimations.WOODCUTTING.contains(id));
			}
			if (name.matches("FORESTRY_CAMPFIRE_BURNING_.*") && !name.contains("SPOTANIM"))
			{
				assertTrue(name, SkillingAnimations.FIREMAKING.contains(id));
			}
			if (name.matches("HUMAN_FLETCHING_ADD_.*|XBOWS_STRINGING_CROSSBOW_.*|STRINGING_.*BOW"))
			{
				assertTrue(name, SkillingAnimations.FLETCHING.contains(id));
			}
			if (name.matches("HUMAN_MINING_(BRONZE|IRON|STEEL|BLACK|MITHRIL|ADAMANT|RUNE|GILDED|DRAGON|INFERNAL|3A|CRYSTAL|TRAILBLAZER.*)_PICKAXE.*"))
			{
				assertTrue(name, SkillingAnimations.MINING.contains(id));
			}
		}
	}
}
