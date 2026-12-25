package com.distractionreducer;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.Constants;
import net.runelite.api.GameObject;
import net.runelite.api.ItemContainer;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.api.gameval.VarbitID;

/** Works out whether the local player is doing a skilling activity that is switched on in the config. */
class SkillingDetector
{
	private static final int SPELLBOOK_STANDARD = 0;
	private static final int SPELLBOOK_LUNAR = 2;

	/** 0 = no party, 1 = in party, 2 = inside or spectating, 3 = dead */
	private static final int TOB_INSIDE = 2;

	/** Bosses and raids that use skilling animations. Looking away there gets players killed. */
	private static final Set<Integer> DANGEROUS_REGIONS = Set.of(
		12132, // Duke Sucellus
		12126, // Zalcano
		// Tombs of Amascut
		14160, // Nexus
		15698, // Crondis
		15700, // Zebak
		14162, // Scabaras
		14164, // Kephri
		15186, // Apmeken
		15188, // Ba-Ba
		14674, // Het
		14676, // Akkha
		15184, // Wardens P1/P2
		15696, // Wardens P3
		14672, // Tomb
		// The Fractured Archive
		16214, 16215, 16216, 16472, 16474, 16726, 16727, 16728
	);

	private static final int WINTERTODT_REGION = 6462;
	private static final int KRUKS_DUNGEON_REGION = 11662;
	private static final Set<Integer> ACTIVE_MONKEY_TRAPS = Set.of(
		ObjectID.HUNTING_MONKEYTRAP_SETTING,
		ObjectID.HUNTING_MONKEYTRAP_SET,
		ObjectID.HUNTING_MONKEYTRAP_TRAPPING_0,
		ObjectID.HUNTING_MONKEYTRAP_TRAPPING_1
	);
	private static final int[][] MONKEY_TRAP_OFFSETS = {{2, 0}, {-2, 0}, {0, 2}, {0, -2}};

	private static final Set<Integer> HOUSE_EXIT_PORTALS = Set.of(
		ObjectID.POH_EXIT_PORTAL,
		ObjectID.POH_EXIT_PORTAL_WILDERNESS
	);

	/** Clicks that play a generic pick-up animation once, without skilling */
	private static final List<String> ONE_OFF_OPTIONS = List.of(
		"take", "loot", "pick", "bury", "scatter", "search", "open", "build"
	);

	private final Client client;
	private final DistractionReducerConfig config;

	private Set<Integer> extraAnimations = Set.of();
	private Set<Integer> ignoredAnimations = Set.of();
	private String lastClickedOption = "";

	/** Whether the loaded scene is a player-owned house, or null if not checked since it loaded */
	private Boolean sceneIsHouse;

	@Inject
	SkillingDetector(Client client, DistractionReducerConfig config)
	{
		this.client = client;
		this.config = config;
	}

	void reset()
	{
		lastClickedOption = "";
		sceneIsHouse = null;
	}

	void onSceneLoading()
	{
		sceneIsHouse = null;
	}

	void reloadConfig()
	{
		extraAnimations = parseIds(config.extraAnimationIds());
		ignoredAnimations = parseIds(config.ignoredAnimationIds());
	}

	/** Reads numbers separated by commas or spaces and skips anything that is not a number. */
	static Set<Integer> parseIds(String text)
	{
		Set<Integer> ids = new HashSet<>();
		if (text == null)
		{
			return ids;
		}
		for (String part : text.split("[,;\\s]+"))
		{
			try
			{
				int id = Integer.parseInt(part);
				if (id >= 0)
				{
					ids.add(id);
				}
			}
			catch (NumberFormatException ignored)
			{
				// Half-typed or empty entry
			}
		}
		return ids;
	}

	void onOptionClicked(String option)
	{
		String clicked = option == null ? "" : option.toLowerCase(Locale.ENGLISH);
		// These do not interrupt what the player is doing
		if (!clicked.isEmpty() && !clicked.equals("examine") && !clicked.equals("cancel"))
		{
			lastClickedOption = clicked;
		}
	}

	/** True where other players can attack, so a dark screen is dangerous. */
	boolean isInPvpArea()
	{
		return client.getVarbitValue(VarbitID.INSIDE_WILDERNESS) == 1
			|| client.getVarbitValue(VarbitID.PVP_AREA_CLIENT) == 1;
	}

	boolean isSkilling(Player player)
	{
		int animation = player.getAnimation();

		if (config.boneOffering() && SkillingAnimations.BONE_OFFERING.contains(animation))
		{
			// The gilded altar is inside a house, so this ignores the house setting.
			// The other well-known altar is deep in the Wilderness.
			return !ignoredAnimations.contains(animation) && !isInPvpArea() && !isInDangerousPlace(player);
		}

		if (!isEnabledActivity(player, animation) || isInDangerousPlace(player))
		{
			return false;
		}

		// Tablets can only be made in a house, and extra ids were chosen on purpose
		return config.enableInPOH()
			|| SkillingAnimations.MAGIC_TABLETS.contains(animation)
			|| extraAnimations.contains(animation)
			|| !isInHouse(player);
	}

	private boolean isEnabledActivity(Player player, int animation)
	{
		if (config.hunterManiacalMonkeys() && isTrappingManiacalMonkeys(player))
		{
			return true;
		}
		if (animation < 0 || ignoredAnimations.contains(animation))
		{
			return false;
		}
		if (extraAnimations.contains(animation))
		{
			return true;
		}
		if (SkillingAnimations.GENERIC_PICKUP.contains(animation) && ONE_OFF_OPTIONS.stream().anyMatch(lastClickedOption::startsWith))
		{
			return false;
		}

		return config.woodcutting() && SkillingAnimations.WOODCUTTING.contains(animation)
			|| config.fishing() && SkillingAnimations.FISHING.contains(animation)
			|| config.cooking() && SkillingAnimations.FISH_CUTTING.contains(animation)
			|| config.mining() && SkillingAnimations.MINING.contains(animation)
			|| config.cooking() && SkillingAnimations.COOKING.contains(animation)
			|| config.herblore() && SkillingAnimations.HERBLORE.contains(animation)
			|| config.crafting() && SkillingAnimations.CRAFTING.contains(animation)
			|| config.fletching() && SkillingAnimations.FLETCHING.contains(animation)
			|| config.firemaking() && SkillingAnimations.FIREMAKING.contains(animation)
			|| config.smithing() && isSmithing(animation)
			|| config.thieving() && isThieving(animation)
			|| config.boneOffering() && animation == AnimationID.HUMAN_PRAY_BLESSED_BONE_SHARDS_01
			|| config.sailing() && SkillingAnimations.SAILING_SALVAGING.contains(animation)
			|| config.sailingSorting() && SkillingAnimations.SAILING_SORTING.contains(animation)
			|| config.sailingTrawling() && SkillingAnimations.SAILING_TRAWLING.contains(animation)
			|| config.magic() && isMagic(player, animation);
	}

	private boolean isSmithing(int animation)
	{
		if (SkillingAnimations.SMITHING.contains(animation))
		{
			return true;
		}
		if (animation != AnimationID.HUMAN_PICKUPFLOOR)
		{
			return false;
		}
		// Casting cannonballs
		ItemContainer inventory = client.getItemContainer(InventoryID.INV);
		return inventory != null
			&& (inventory.contains(ItemID.AMMO_MOULD) || inventory.contains(ItemID.DOUBLE_AMMO_MOULD));
	}

	private boolean isThieving(int animation)
	{
		// Stalls share their animation with STASH units, tables and more
		return SkillingAnimations.THIEVING.contains(animation)
			|| animation == AnimationID.HUMAN_PICKUPTABLE && lastClickedOption.startsWith("steal");
	}

	private boolean isMagic(Player player, int animation)
	{
		int spellbook = client.getVarbitValue(VarbitID.SPELLBOOK);
		switch (animation)
		{
			case AnimationID.HUMAN_CASTCHARGEORB:
			case AnimationID.HUMAN_CASTSUPERHEATITEM:
				return true;
			case AnimationID.DREAM_PLAYER_MAKE_PLANK_SPELL:
				return config.plankMakeSpell();
			case AnimationID.LUNAR_HUMAN_MAGIC_SUMMON1:
				return config.stringJewelry() && spellbook == SPELLBOOK_LUNAR;
			case AnimationID.LUNAR_HUMAN_MAGIC_SUMMON2:
				// NPC Contact and other Lunar spells share the animation, only Bake Pie has this graphic
				return config.bakePie() && player.hasSpotAnim(SpotanimID.QUEST_LUNAR_BAKEPIE_SPOTANIM);
			default:
				return SkillingAnimations.MAGIC_TABLETS.contains(animation)
					|| spellbook == SPELLBOOK_STANDARD && SkillingAnimations.ENCHANTING.contains(animation);
		}
	}

	private boolean isInDangerousPlace(Player player)
	{
		// The raid varbit is also set in the lobby, which is not an instance
		if (client.getVarbitValue(VarbitID.RAIDS_CLIENT_INDUNGEON) > 0 && player.getWorldView().isInstance()
			|| client.getVarbitValue(VarbitID.PLAYER_IN_GAUNTLET) > 0
			|| client.getVarbitValue(VarbitID.TOB_CLIENT_PARTYSTATUS) >= TOB_INSIDE)
		{
			return true;
		}

		LocalPoint location = player.getLocalLocation();
		WorldPoint point = location == null ? null : WorldPoint.fromLocalInstance(client, location);
		return point != null && DANGEROUS_REGIONS.contains(point.getRegionID());
	}

	/** Wintertodt's cold and failed pickpockets hurt all the time, so they are no reason to look. */
	boolean isDamagePartOfActivity(Player player)
	{
		WorldPoint point = player.getWorldLocation();
		return lastClickedOption.startsWith("pickpocket")
			|| point != null && point.getRegionID() == WINTERTODT_REGION;
	}

	private boolean isInHouse(Player player)
	{
		WorldView worldView = player.getWorldView();
		if (!worldView.isInstance())
		{
			return false;
		}
		if (sceneIsHouse == null)
		{
			sceneIsHouse = hasHousePortal(worldView.getScene());
		}
		return sceneIsHouse;
	}

	/** Looks on every floor, because the portal is not on the player's floor when they are up or down stairs. */
	private static boolean hasHousePortal(Scene scene)
	{
		if (scene == null || scene.getTiles() == null)
		{
			return false;
		}
		for (Tile[][] plane : scene.getTiles())
		{
			for (Tile[] row : plane)
			{
				for (Tile tile : row)
				{
					if (hasObject(tile, HOUSE_EXIT_PORTALS))
					{
						return true;
					}
				}
			}
		}
		return false;
	}

	/** A trap two tiles away in a straight line, which is where the player stands while waiting on it. */
	private boolean isTrappingManiacalMonkeys(Player player)
	{
		WorldPoint worldPoint = player.getWorldLocation();
		LocalPoint localPoint = player.getLocalLocation();
		if (worldPoint == null || localPoint == null || worldPoint.getRegionID() != KRUKS_DUNGEON_REGION)
		{
			return false;
		}

		Tile[][] tiles = player.getWorldView().getScene().getTiles()[worldPoint.getPlane()];
		for (int[] offset : MONKEY_TRAP_OFFSETS)
		{
			int x = localPoint.getSceneX() + offset[0];
			int y = localPoint.getSceneY() + offset[1];
			if (x >= 0 && y >= 0 && x < Constants.SCENE_SIZE && y < Constants.SCENE_SIZE
				&& hasObject(tiles[x][y], ACTIVE_MONKEY_TRAPS))
			{
				return true;
			}
		}
		return false;
	}

	private static boolean hasObject(Tile tile, Set<Integer> ids)
	{
		if (tile == null)
		{
			return false;
		}
		for (GameObject object : tile.getGameObjects())
		{
			if (object != null && ids.contains(object.getId()))
			{
				return true;
			}
		}
		return false;
	}
}
