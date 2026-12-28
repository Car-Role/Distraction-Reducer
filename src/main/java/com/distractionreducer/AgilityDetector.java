package com.distractionreducer;

import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import net.runelite.api.MenuAction;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ObjectID;

/**
 * Recognises the long stretches of two agility courses that the character crosses alone.
 *
 * <p>Shortcuts and other courses use the same animations, so an animation never starts a stretch. It takes
 * a click on one of the course's own obstacles, while the player is on that course.
 */
class AgilityDetector
{
	/** Waiting this long keeps the screen clear on the fast route, where players click every few ticks. */
	static final int QUIET_TICKS = 5;

	/** The character stands still for two or three ticks between the jumps of one stretch. */
	static final int STOPPED_TICKS = 4;

	/** The character hangs still for ten ticks on the ropes of the Colossal Wyrm course. */
	private static final int STOPPED_TICKS_WYRM = 12;

	/** A jump covers at least this many tiles. Running covers two. */
	private static final int JUMP_TILES = 3;

	/** No jump on these courses is this long, so the player teleported. */
	private static final int TELEPORT_TILES = 10;

	/** The map regions of each course. A click anywhere else in the world never counts. */
	private static final Set<Integer> RAEUN_REGIONS = Set.of(
		10659, 10660, 10661, 10915, 10916, 10917, 11171, 11172, 11173);
	private static final Set<Integer> WYRM_REGIONS = Set.of(6445);

	/**
	 * The Colossal Wyrm course, both routes. Each click starts a long stretch, and edges and ropes that
	 * follow need no click. Its ladders are not here, because they take only a few seconds.
	 */
	private static final Set<Integer> WYRM_OBSTACLES = Set.of(
		ObjectID.VARLAMORE_WYRM_AGILITY_BALANCE_1_TRIGGER,
		ObjectID.VARLAMORE_WYRM_AGILITY_BASIC_BALANCE_1_TRIGGER,
		ObjectID.VARLAMORE_WYRM_AGILITY_BASIC_MONKEYBARS_1_TRIGGER,
		ObjectID.VARLAMORE_WYRM_AGILITY_ADVANCED_JUMP_1_TRIGGER,
		ObjectID.VARLAMORE_WYRM_AGILITY_ADVANCED_BALANCE_1_TRIGGER,
		ObjectID.VARLAMORE_WYRM_AGILITY_END_ZIPLINE_TRIGGER
	);

	/** Where the character steps onto the obstacles that do not start with a jump. */
	private static final Set<WorldPoint> FIRST_TILES = Set.of(
		new WorldPoint(1655, 2925, 1), // First tightrope
		new WorldPoint(1646, 2910, 1), // Basic tightrope
		new WorldPoint(1631, 2910, 1), // Basic rope
		new WorldPoint(1633, 2908, 2), // Advanced tightrope
		new WorldPoint(1626, 2933, 2) // Zipline
	);

	/** The long stretches of the Prison of Raeun. A click on one of these always starts one, so there is no need to wait. */
	private static final Set<Integer> LONG_OBSTACLES = Set.of(
		ObjectID.GRAVEYARD_POR_OBSTACLE_1,
		ObjectID.GRAVEYARD_POR_OBSTACLE_3,
		ObjectID.GRAVEYARD_POR_OBSTACLE_7,
		ObjectID.GRAVEYARD_POR_OBSTACLE_11,
		ObjectID.GRAVEYARD_POR_OBSTACLE_12,
		ObjectID.GRAVEYARD_POR_COURSE_END
	);

	/**
	 * Obstacles that carry on by themselves unless the player clicks ahead. Floating debris and charged
	 * jumps are in neither list, because they need a click for every jump.
	 */
	private static final Set<Integer> OPTIONAL_OBSTACLES = Set.of(
		ObjectID.GRAVEYARD_POR_COURSE_START,
		ObjectID.GRAVEYARD_POR_STEPPINGSTONE_CLICK_LARGE,
		ObjectID.GRAVEYARD_POR_OBSTACLE_2,
		ObjectID.GRAVEYARD_POR_OBSTACLE_4_PARENT,
		ObjectID.GRAVEYARD_POR_OBSTACLE_5_PARENT,
		ObjectID.GRAVEYARD_POR_OBSTACLE_6_PARENT,
		ObjectID.GRAVEYARD_POR_OBSTACLE_8_PARENT,
		ObjectID.GRAVEYARD_POR_OBSTACLE_9_PARENT,
		ObjectID.GRAVEYARD_POR_OBSTACLE_10_PARENT
	);

	/**
	 * The last tile of each stretch before the character lands, with the ticks from reaching it until one tick
	 * before the character lands. Clearing then gives the player time to find the next obstacle.
	 */
	private static final Map<WorldPoint, Integer> LAST_TILES = Map.ofEntries(
		// Prison of Raeun
		Map.entry(new WorldPoint(2727, 10505, 0), 1), // First shipwreck
		Map.entry(new WorldPoint(2749, 10512, 0), 4), // Rocky formations
		Map.entry(new WorldPoint(2760, 10542, 0), 2), // First narrow ledge
		Map.entry(new WorldPoint(2719, 10561, 0), 2), // Second narrow ledge
		Map.entry(new WorldPoint(2691, 10550, 0), 2), // Shipwrecks in the west
		Map.entry(new WorldPoint(2680, 10508, 0), 2), // Third narrow ledge
		Map.entry(new WorldPoint(2714, 10490, 0), 1), // Final shipwreck
		// Colossal Wyrm
		Map.entry(new WorldPoint(1649, 2910, 1), 2), // First tightrope and edge
		Map.entry(new WorldPoint(1635, 2910, 1), 0), // Basic tightrope
		Map.entry(new WorldPoint(1627, 2931, 1), 1), // Basic rope and edge
		Map.entry(new WorldPoint(1635, 2907, 2), 1), // Advanced edge
		Map.entry(new WorldPoint(1624, 2931, 2), 1), // Advanced tightrope and rope
		Map.entry(new WorldPoint(1645, 2933, 0), 0) // Zipline
	);

	private final DistractionReducerConfig config;

	private boolean onObstacle;
	/** Whether that obstacle belongs to the Colossal Wyrm course */
	private boolean onWyrm;
	/** Whether the last click was on an obstacle that always starts a long stretch */
	private boolean committed;
	/** Whether the character is on a long stretch, where the game ignores clicks until the end */
	private boolean underway;
	private int ticksSinceClick;
	private int stillTicks;
	private int ticksOnTile;
	private WorldPoint tile;

	@Inject
	AgilityDetector(DistractionReducerConfig config)
	{
		this.config = config;
	}

	void reset()
	{
		onObstacle = false;
		ticksSinceClick = 0;
		stillTicks = 0;
		committed = false;
		underway = false;
		ticksOnTile = 0;
		tile = null;
	}

	void onClick(MenuAction action, int id)
	{
		if (underway)
		{
			return;
		}
		switch (action)
		{
			case GAME_OBJECT_FIRST_OPTION:
				onWyrm = WYRM_OBSTACLES.contains(id);
				committed = onWyrm || LONG_OBSTACLES.contains(id);
				onObstacle = committed || OPTIONAL_OBSTACLES.contains(id);
				ticksSinceClick = 0;
				stillTicks = 0;
				break;
			case CC_OP:
			case CC_OP_LOW_PRIORITY:
			case CANCEL:
			case EXAMINE_OBJECT:
			case EXAMINE_NPC:
			case EXAMINE_ITEM_GROUND:
			case EXAMINE_ITEM:
			case RUNELITE:
			case RUNELITE_OVERLAY:
			case RUNELITE_OVERLAY_CONFIG:
			case RUNELITE_INFOBOX:
			case RUNELITE_WIDGET:
				// Looking at a tab or examining something does not stop the character
				break;
			default:
				onObstacle = false;
				committed = false;
		}
	}

	/**
	 * Call once per tick.
	 *
	 * @param position where the character is
	 * @param animating whether the character is playing an animation
	 * @return true while the character is crossing the course without needing a click
	 */
	boolean isCrossing(WorldPoint position, boolean animating)
	{
		boolean moved = tile != null && !tile.equals(position);
		// The zipline changes floors, which is not a teleport
		int distance = moved ? tile.distanceTo2D(position) : 0;
		tile = position;
		ticksOnTile = moved ? 0 : ticksOnTile + 1;
		stillTicks = moved || animating ? 0 : stillTicks + 1;
		ticksSinceClick++;

		underway |= committed && (distance >= JUMP_TILES || FIRST_TILES.contains(position));

		if (!isOnCourse(position) || distance >= TELEPORT_TILES || hasStopped() || isAboutToLand())
		{
			onObstacle = false;
			committed = false;
			underway = false;
		}
		boolean enabled = onWyrm ? config.agilityColossalWyrm() : config.agilityPrisonOfRaeun();
		return enabled && onObstacle && (committed || ticksSinceClick >= QUIET_TICKS);
	}

	private boolean isOnCourse(WorldPoint position)
	{
		return (onWyrm ? WYRM_REGIONS : RAEUN_REGIONS).contains(position.getRegionID());
	}

	private boolean hasStopped()
	{
		int limit = onWyrm && underway ? STOPPED_TICKS_WYRM : STOPPED_TICKS;
		return stillTicks >= limit && ticksSinceClick >= QUIET_TICKS;
	}

	private boolean isAboutToLand()
	{
		Integer ticksToEnd = LAST_TILES.get(tile);
		// The next obstacle can be clicked from the tile where the last stretch ended
		boolean reachedSinceClick = ticksOnTile < ticksSinceClick;
		return ticksToEnd != null && ticksOnTile >= ticksToEnd && reachedSinceClick;
	}
}
