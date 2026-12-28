package com.distractionreducer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import net.runelite.api.MenuAction;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.gameval.ObjectID;
import org.junit.Test;

/** Guards against darkening anywhere except on the two supported courses. */
public class AgilityDetectorTest
{
	private static final WorldPoint RAEUN = new WorldPoint(2700, 10540, 0);
	private static final WorldPoint WYRM = new WorldPoint(1640, 2920, 1);

	/** Lumbridge, the Grand Exchange, rooftop courses, the Prifddinas course, and places next to the two courses */
	private static final WorldPoint[] ELSEWHERE = {
		new WorldPoint(3222, 3218, 0),
		new WorldPoint(3165, 3487, 0),
		new WorldPoint(2729, 3488, 3),
		new WorldPoint(2673, 3298, 3),
		new WorldPoint(3253, 6109, 0),
		new WorldPoint(1599, 2920, 1),
		new WorldPoint(1664, 2920, 1),
		new WorldPoint(1640, 2879, 1),
		new WorldPoint(1640, 2944, 1),
		new WorldPoint(2700, 10431, 0),
		new WorldPoint(2700, 10624, 0),
	};

	private boolean raeunEnabled = true;
	private boolean wyrmEnabled = true;

	private final AgilityDetector detector = new AgilityDetector(new DistractionReducerConfig()
	{
		@Override
		public boolean agilityPrisonOfRaeun()
		{
			return raeunEnabled;
		}

		@Override
		public boolean agilityColossalWyrm()
		{
			return wyrmEnabled;
		}
	});

	/** Clicks an object and watches for a few seconds, moving and animating like on an obstacle. */
	private boolean darkens(MenuAction action, int id, WorldPoint start)
	{
		detector.reset();
		detector.isCrossing(start, false);
		detector.onClick(action, id);
		boolean dark = false;
		for (int i = 0; i < 8; i++)
		{
			dark |= detector.isCrossing(start.dy(i % 2), true);
		}
		return dark;
	}

	private static Map<Integer, String> allObjects() throws IllegalAccessException
	{
		Map<Integer, String> objects = new TreeMap<>();
		for (Class<?> constants = ObjectID.class; constants != Object.class; constants = constants.getSuperclass())
		{
			for (Field field : constants.getDeclaredFields())
			{
				if (field.getType() == int.class)
				{
					field.setAccessible(true);
					objects.put(field.getInt(null), field.getName());
				}
			}
		}
		assertTrue("Expected the whole game's objects", objects.size() > 40000);
		return objects;
	}

	@Test
	public void onlyObstaclesOfTheCourseDarken() throws IllegalAccessException
	{
		TreeSet<String> raeun = new TreeSet<>();
		TreeSet<String> wyrm = new TreeSet<>();
		for (Map.Entry<Integer, String> object : allObjects().entrySet())
		{
			if (darkens(MenuAction.GAME_OBJECT_FIRST_OPTION, object.getKey(), RAEUN))
			{
				raeun.add(object.getValue());
			}
			if (darkens(MenuAction.GAME_OBJECT_FIRST_OPTION, object.getKey(), WYRM))
			{
				wyrm.add(object.getValue());
			}
		}
		// Of every object in the game. A new entry must be named after its own course.
		assertEquals(15, raeun.size());
		raeun.forEach(name -> assertTrue(name, name.startsWith("GRAVEYARD_POR_")));
		assertEquals(6, wyrm.size());
		wyrm.forEach(name -> assertTrue(name, name.startsWith("VARLAMORE_WYRM_AGILITY_")));
	}

	@Test
	public void nothingDarkensAwayFromTheCourses() throws IllegalAccessException
	{
		for (int id : allObjects().keySet())
		{
			for (WorldPoint place : ELSEWHERE)
			{
				if (darkens(MenuAction.GAME_OBJECT_FIRST_OPTION, id, place))
				{
					throw new AssertionError("Object " + id + " darkened at " + place);
				}
			}
		}
	}

	@Test
	public void onlyTheFirstOptionOfAnObstacleCounts()
	{
		for (MenuAction action : MenuAction.values())
		{
			assertEquals(action.name(), action == MenuAction.GAME_OBJECT_FIRST_OPTION,
				darkens(action, ObjectID.VARLAMORE_WYRM_AGILITY_BALANCE_1_TRIGGER, WYRM));
		}
	}

	@Test
	public void eachCourseHasItsOwnSwitch()
	{
		int raeun = ObjectID.GRAVEYARD_POR_COURSE_END;
		int wyrm = ObjectID.VARLAMORE_WYRM_AGILITY_END_ZIPLINE_TRIGGER;

		raeunEnabled = false;
		assertFalse(darkens(MenuAction.GAME_OBJECT_FIRST_OPTION, raeun, RAEUN));
		assertTrue(darkens(MenuAction.GAME_OBJECT_FIRST_OPTION, wyrm, WYRM));

		raeunEnabled = true;
		wyrmEnabled = false;
		assertTrue(darkens(MenuAction.GAME_OBJECT_FIRST_OPTION, raeun, RAEUN));
		assertFalse(darkens(MenuAction.GAME_OBJECT_FIRST_OPTION, wyrm, WYRM));
	}

	@Test
	public void clearsWhenTeleportingOffAnObstacle()
	{
		detector.onClick(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.VARLAMORE_WYRM_AGILITY_BALANCE_1_TRIGGER);
		assertTrue(tick(1655, 2925, 1));
		assertFalse(tick(3222, 3218, 0));
		// Back on the course without a new click
		assertFalse(tick(1655, 2925, 1));
	}

	@Test
	public void ropeStaysDarkThroughThePauseAndClearsBeforeLanding()
	{
		detector.onClick(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.VARLAMORE_WYRM_AGILITY_BASIC_MONKEYBARS_1_TRIGGER);
		assertTrue(tick(1631, 2910, 1));
		detector.onClick(MenuAction.CC_OP, 1);
		for (int i = 0; i < 11; i++)
		{
			assertTrue("Hanging still", tick(1629, 2912, 1));
		}
		assertTrue(tick(1627, 2918, 1));
		assertTrue(tick(1627, 2923, 1));
		assertTrue(tick(1627, 2931, 1));
		assertFalse("One tick before landing", tick(1627, 2931, 1));
	}

	@Test
	public void ziplineStaysDarkWhileChangingFloors()
	{
		detector.onClick(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.VARLAMORE_WYRM_AGILITY_END_ZIPLINE_TRIGGER);
		assertTrue(tick(1626, 2933, 2));
		for (int x = 1628; x <= 1644; x += 2)
		{
			assertTrue(tick(x, 2933, 2));
		}
		assertTrue(tick(1644, 2933, 0));
		assertFalse("One tick before the experience drop", tick(1645, 2933, 0));
	}

	@Test
	public void nextObstacleDarkensFromTheTileWhereTheLastStretchEnded()
	{
		detector.onClick(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.VARLAMORE_WYRM_AGILITY_BALANCE_1_TRIGGER);
		assertTrue(tick(1651, 2910, 1));
		assertTrue(tick(1649, 2910, 1));
		assertTrue(tick(1649, 2910, 1));
		assertFalse("One tick before landing", tick(1649, 2910, 1));
		assertFalse(tick(1649, 2910, 1));
		detector.onClick(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.VARLAMORE_WYRM_AGILITY_BASIC_BALANCE_1_TRIGGER);
		assertTrue(tick(1649, 2910, 1));
		assertTrue(tick(1647, 2910, 1));
	}

	private boolean tick(int x, int y, int plane)
	{
		return detector.isCrossing(new WorldPoint(x, y, plane), false);
	}
}
