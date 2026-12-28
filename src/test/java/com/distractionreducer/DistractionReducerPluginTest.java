package com.distractionreducer;

import com.google.inject.AbstractModule;
import com.google.inject.Guice;
import java.awt.Container;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;
import net.runelite.api.ChatMessageType;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.GameState;
import net.runelite.api.Hitsplat;
import net.runelite.api.HitsplatID;
import net.runelite.api.ItemContainer;
import net.runelite.api.MenuAction;
import net.runelite.api.NPC;
import net.runelite.api.Player;
import net.runelite.api.Scene;
import net.runelite.api.ScriptID;
import net.runelite.api.Skill;
import net.runelite.api.Tile;
import net.runelite.api.WorldView;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.events.ActorDeath;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.HitsplatApplied;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.ScriptPreFired;
import net.runelite.api.events.WidgetLoaded;
import net.runelite.api.gameval.AnimationID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.ItemID;
import net.runelite.api.gameval.ObjectID;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.api.gameval.VarClientID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.api.widgets.Widget;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.config.Keybind;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.input.KeyListener;
import net.runelite.client.input.KeyManager;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayManager;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Plays short scenes through the real plugin and checks whether the player would see a dark screen. */
public class DistractionReducerPluginTest
{
	private static final int MINING = AnimationID.HUMAN_MINING_RUNE_PICKAXE;

	private final Client client = mock(Client.class);
	private final ClientThread clientThread = mock(ClientThread.class);
	private final OverlayManager overlayManager = mock(OverlayManager.class);
	private final KeyManager keyManager = mock(KeyManager.class);
	private final ConfigManager configManager = mock(ConfigManager.class);
	/** Every setting returns its real default unless a test changes it */
	private final DistractionReducerConfig config = mock(DistractionReducerConfig.class, CALLS_REAL_METHODS);
	private final Player player = mock(Player.class);
	private final WorldView worldView = mock(WorldView.class);

	private DistractionReducerPlugin plugin;
	private DistractionReducerOverlay overlay;

	@Before
	public void setUp()
	{
		doAnswer(call ->
		{
			((Runnable) call.getArgument(0)).run();
			return null;
		}).when(clientThread).invoke(any(Runnable.class));

		when(client.getGameState()).thenReturn(GameState.LOGGED_IN);
		when(client.getLocalPlayer()).thenReturn(player);
		when(client.getWorldView(anyInt())).thenReturn(worldView);
		when(client.getTopLevelWorldView()).thenReturn(worldView);
		when(client.getBoostedSkillLevel(any(Skill.class))).thenReturn(99);
		when(client.getRealSkillLevel(any(Skill.class))).thenReturn(99);
		when(player.getWorldView()).thenReturn(worldView);
		when(player.getLocalLocation()).thenReturn(new LocalPoint(6464, 6464, 0));
		when(worldView.getSizeX()).thenReturn(104);
		when(worldView.getSizeY()).thenReturn(104);
		standAt(3200, 3200);
		animate(-1);

		plugin = new DistractionReducerPlugin();
		overlay = new DistractionReducerOverlay(config, client);
		Guice.createInjector(new AbstractModule()
		{
			@Override
			protected void configure()
			{
				bind(Client.class).toInstance(client);
				bind(ClientThread.class).toInstance(clientThread);
				bind(KeyManager.class).toInstance(keyManager);
				bind(ConfigManager.class).toInstance(configManager);
				bind(OverlayManager.class).toInstance(overlayManager);
				bind(DistractionReducerConfig.class).toInstance(config);
				bind(DistractionReducerOverlay.class).toInstance(overlay);
			}
		}).injectMembers(plugin);
		plugin.startUp();
	}

	private void standAt(int x, int y)
	{
		when(player.getWorldLocation()).thenReturn(new WorldPoint(x, y, 0));
		when(worldView.getBaseX()).thenReturn(x - 50);
		when(worldView.getBaseY()).thenReturn(y - 50);
	}

	private void animate(int animation)
	{
		when(player.getAnimation()).thenReturn(animation);
	}

	private boolean tick()
	{
		plugin.onGameTick(new GameTick());
		return overlay.isVisible();
	}

	private boolean darkWhile(int animation)
	{
		plugin.onConfigChanged(configEvent());
		animate(animation);
		return tick();
	}

	private static ConfigChanged configEvent()
	{
		ConfigChanged event = new ConfigChanged();
		event.setGroup(DistractionReducerConfig.GROUP);
		event.setKey("mining");
		return event;
	}

	private void varbit(int id, int value)
	{
		when(client.getVarbitValue(id)).thenReturn(value);
	}

	private void hit(int type, int amount)
	{
		Hitsplat hitsplat = mock(Hitsplat.class);
		when(hitsplat.getAmount()).thenReturn(amount);
		when(hitsplat.getHitsplatType()).thenReturn(type);
		HitsplatApplied event = new HitsplatApplied();
		event.setActor(player);
		event.setHitsplat(hitsplat);
		plugin.onHitsplatApplied(event);
	}

	private void message(ChatMessageType type, String text)
	{
		ChatMessage event = new ChatMessage();
		event.setType(type);
		event.setMessage(text);
		plugin.onChatMessage(event);
	}

	private void click(String option)
	{
		MenuOptionClicked event = mock(MenuOptionClicked.class);
		when(event.getMenuOption()).thenReturn(option);
		when(event.getMenuAction()).thenReturn(MenuAction.CC_OP);
		plugin.onMenuOptionClicked(event);
	}

	private void click(MenuAction action, int id)
	{
		MenuOptionClicked event = mock(MenuOptionClicked.class);
		when(event.getMenuOption()).thenReturn("Jump-to");
		when(event.getMenuAction()).thenReturn(action);
		when(event.getId()).thenReturn(id);
		plugin.onMenuOptionClicked(event);
	}

	@Test
	public void agilityIgnoresJumpsThatNeedAClickEach()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		for (int obstacle : new int[]{ObjectID.GRAVEYARD_POR_OBSTACLE_7A_FAST, ObjectID.GRAVEYARD_POR_STEPPINGSTONE_0_WEST})
		{
			click(MenuAction.GAME_OBJECT_FIRST_OPTION, obstacle);
			for (int i = 0; i < 20; i++)
			{
				standAt(2700 + i, 10540);
				assertFalse(tick());
			}
		}
	}

	/** What shortcuts, rooftop courses and the two supported courses look like: climbs, jumps, balancing and ziplines. */
	@Test
	public void agilityAnimationsNeverDarkenByThemselves()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		when(config.agilityColossalWyrm()).thenReturn(true);
		int[] animations = {534, 820, 827, 828, 1603, 1995, 11650, 11655, 11656, 11657, 11659, 11665, 11666, 11667,
			15256, 15257, 15260, 15261, 15263};
		int[][] places = {{3222, 3218}, {2729, 3488}, {2700, 10540}, {1640, 2920}};
		for (int[] place : places)
		{
			for (int animation : animations)
			{
				state(GameState.HOPPING);
				standAt(place[0], place[1]);
				animate(animation);
				for (int i = 0; i < 15; i++)
				{
					assertFalse("Animation " + animation, tick());
				}
			}
		}
	}

	@Test
	public void agilityIsOffByDefault()
	{
		click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_OBSTACLE_12);
		for (int i = 0; i < 20; i++)
		{
			standAt(2700 + i, 10540);
			assertFalse(tick());
		}
	}

	@Test
	public void agilityWaitsAFewTicksAfterEachClick()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		int x = 2700;
		// Fast route: a click every four ticks never darkens
		for (int i = 0; i < 5; i++)
		{
			click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_OBSTACLE_4_PARENT);
			for (int j = 0; j < 4; j++)
			{
				standAt(x++, 10540);
				assertFalse(tick());
			}
		}
		standAt(x, 10540);
		assertTrue(tick());
	}

	@Test
	public void agilityDarkensOnTheClickThatStartsALongStretch()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		standAt(2684, 10547);
		assertFalse(tick());
		click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_OBSTACLE_12);
		assertTrue("Still walking to the obstacle", tick());
		click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_OBSTACLE_12);
		assertTrue("Clicking it again changes nothing", tick());
	}

	@Test
	public void agilityStaysDarkWhateverIsClickedOnALongStretch()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		standAt(2684, 10547);
		tick();
		click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_OBSTACLE_12);
		assertTrue(tick());
		standAt(2680, 10547);
		assertTrue("Jumped on", tick());
		click(MenuAction.CC_OP, 1);
		assertTrue(tick());
		click(MenuAction.WALK, 0);
		standAt(2680, 10546);
		assertTrue(tick());
		click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_COURSE_END);
		assertTrue(tick());

		standAt(3222, 3218);
		assertFalse("Teleported away", tick());
		assertFalse(tick());
	}

	@Test
	public void agilityClearsWhenWalkingAwayBeforeTheFirstJump()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		standAt(2684, 10547);
		tick();
		click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_OBSTACLE_12);
		assertTrue(tick());
		click(MenuAction.WALK, 0);
		standAt(2686, 10547);
		assertFalse(tick());
	}

	@Test
	public void agilityClearsJustBeforeTheLastJumpLands()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_OBSTACLE_12);
		standAt(2680, 10509);
		assertTrue(tick());
		assertTrue(tick());
		standAt(2680, 10508);
		assertTrue(tick());
		assertTrue(tick());
		assertFalse("One tick before landing", tick());
		standAt(2682, 10507);
		animate(AnimationID.HUMAN_YAMA_SHORTJUMP02);
		assertFalse("Landed", tick());
		assertFalse(tick());
	}

	@Test
	public void agilityStaysClearForClickedPillarsAndDarkensForTheSlowWay()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		animate(AnimationID.HUMAN_YAMA_SHORTJUMP02);
		for (int x = 2733; x < 2749; x += 2)
		{
			click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_STEPPINGSTONE_CLICK_LARGE);
			standAt(x, 10512);
			assertFalse(tick());
		}

		state(GameState.HOPPING);
		click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_STEPPINGSTONE_CLICK_LARGE);
		int darkTicks = 0;
		for (int x = 2733; x <= 2749; x += 2)
		{
			standAt(x, 10512);
			for (int i = 0; i < 5; i++)
			{
				darkTicks += tick() ? 1 : 0;
			}
		}
		// Nine pillars of five ticks, without the first four ticks and the last one
		assertEquals(40, darkTicks);
	}

	@Test
	public void agilityNeedsAClickOnTheCourse()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		// A shortcut elsewhere with the same animation and movement
		click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.ROOFTOPS_VARROCK_LEAPDOWN);
		animate(AnimationID.GRAVEYARD_LONG_JUMP);
		for (int i = 0; i < 20; i++)
		{
			standAt(3200 + i, 3200);
			assertFalse(tick());
		}
	}

	@Test
	public void agilityClearsAtOnceWhenThePlayerActsOrStops()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		cross();
		click(MenuAction.CC_OP, 1);
		assertTrue("Opening a tab does not stop the character", tick());

		cross();
		click(MenuAction.WALK, 0);
		for (int i = 0; i < 20; i++)
		{
			standAt(2708 + i, 10540);
			assertFalse("Walked away", tick());
		}

		cross();
		assertTrue(tick());
		assertTrue(tick());
		assertTrue(tick());
		assertFalse("Stopped for the next click", tick());
		assertFalse(tick());

		cross();
		when(player.isDead()).thenReturn(true);
		assertFalse(tick());
	}

	@Test
	public void agilityStretchDoesNotSurviveHopping()
	{
		when(config.agilityPrisonOfRaeun()).thenReturn(true);
		cross();
		state(GameState.HOPPING);
		for (int i = 0; i < 20; i++)
		{
			standAt(3200 + i, 3200);
			assertFalse(tick());
		}
	}

	private void cross()
	{
		animate(-1);
		// Forget the previous stretch
		state(GameState.HOPPING);
		click(MenuAction.GAME_OBJECT_FIRST_OPTION, ObjectID.GRAVEYARD_POR_OBSTACLE_12);
		boolean dark = false;
		for (int i = 0; i < 8; i++)
		{
			standAt(2700 + i, 10540);
			dark = tick();
		}
		assertTrue(dark);
	}

	private void state(GameState gameState)
	{
		GameStateChanged event = new GameStateChanged();
		event.setGameState(gameState);
		plugin.onGameStateChanged(event);
	}

	private NPC fight(String name)
	{
		NPC npc = mock(NPC.class);
		when(npc.getName()).thenReturn(name);
		when(player.getInteracting()).thenReturn(npc);
		return npc;
	}

	private void press(Consumer<Keybind> setting, int keyCode)
	{
		Keybind key = new Keybind(keyCode, 0);
		setting.accept(key);
		ArgumentCaptor<KeyListener> listeners = ArgumentCaptor.forClass(KeyListener.class);
		verify(keyManager, times(2)).registerKeyListener(listeners.capture());
		for (KeyListener listener : listeners.getAllValues())
		{
			listener.keyPressed(keyEvent(KeyEvent.KEY_PRESSED, keyCode));
			listener.keyReleased(keyEvent(KeyEvent.KEY_RELEASED, keyCode));
		}
	}

	private static KeyEvent keyEvent(int type, int keyCode)
	{
		return new KeyEvent(new Container(), type, 0, 0, keyCode, KeyEvent.CHAR_UNDEFINED)
		{
			@Override
			public int getExtendedKeyCode()
			{
				return keyCode;
			}
		};
	}

	private void pressPause()
	{
		press(key -> when(config.toggleHotkey()).thenReturn(key), KeyEvent.VK_F7);
	}

	private void pressBlackout()
	{
		press(key -> when(config.blackoutHotkey()).thenReturn(key), KeyEvent.VK_F8);
	}

	@Test
	public void everydaySkillingWithDefaultSettings()
	{
		for (int animation : new int[]{
			MINING,
			AnimationID.HUMAN_WOODCUTTING_GILDED_AXE,
			AnimationID.HUMAN_SPINNINGWHEEL_60,
			AnimationID.FORESTRY_CAMPFIRE_BURNING_YEW_LOGS_NOLOOP,
			AnimationID.HUMAN_FLETCHING_ADD_ARROW_TIPS,
			AnimationID.HUMAN_HERBING_VIAL_RESTART,
			AnimationID.HUMAN_XBOW_ENCHANT_ARROWTIP,
			AnimationID.DREAM_PLAYER_MAKE_PLANK_SPELL,
			AnimationID.HUMAN_GOLEM_CHISEL,
			AnimationID.HUMAN_PRAY_BLESSED_BONE_SHARDS_01,
			AnimationID.HUMAN_PICKPOCKET})
		{
			assertTrue("Animation " + animation, darkWhile(animation));
		}
		assertFalse(darkWhile(-1));
	}

	@Test
	public void combatSpellsNeverDarken()
	{
		for (int animation : new int[]{
			AnimationID.HUMAN_CASTWAVE,
			AnimationID.HUMAN_CASTSTUN,
			AnimationID.HUMAN_CASTENFEEBLE,
			AnimationID.HUMAN_CASTCRUMBLEUNDEAD,
			AnimationID.HUMAN_CASTTELEGRAB})
		{
			assertFalse("Animation " + animation, darkWhile(animation));
		}
	}

	@Test
	public void switchedOffSkillsStayClear()
	{
		when(config.mining()).thenReturn(false);
		assertFalse(darkWhile(MINING));

		when(config.crafting()).thenReturn(false);
		assertFalse("Magic must not catch battlestaves", darkWhile(AnimationID.HUMAN_BATTLESTAFF_CRAFTING));

		when(config.plankMakeSpell()).thenReturn(false);
		assertFalse(darkWhile(AnimationID.DREAM_PLAYER_MAKE_PLANK_SPELL));
	}

	@Test
	public void switchingASkillOffClearsOnTheNextTick()
	{
		assertTrue(darkWhile(MINING));
		when(config.mining()).thenReturn(false);
		plugin.onConfigChanged(configEvent());
		assertFalse(tick());
	}

	@Test
	public void activationDelayWorks()
	{
		when(config.activationDelay()).thenReturn(3);
		animate(MINING);
		assertFalse(tick());
		assertFalse(tick());
		assertTrue(tick());
	}

	@Test
	public void walkingClears()
	{
		assertTrue(darkWhile(MINING));
		standAt(3201, 3200);
		assertFalse(tick());
	}

	@Test
	public void wildernessIsClearUnlessChosen()
	{
		varbit(VarbitID.INSIDE_WILDERNESS, 1);
		assertFalse(darkWhile(MINING));
		fight("Gemstone Crab");
		animate(-1);
		assertFalse(tick());

		when(config.skillingInWilderness()).thenReturn(true);
		when(player.getInteracting()).thenReturn(null);
		assertTrue(darkWhile(MINING));
		assertFalse("Bones never darken in the Wilderness", darkWhile(AnimationID.HUMAN_BONE_SACRIFICE));

		when(config.enableWildernessOverride()).thenReturn(true);
		fight("Gemstone Crab");
		animate(-1);
		assertTrue(tick());
	}

	@Test
	public void damageClearsSkillingAtOnce()
	{
		assertTrue(darkWhile(MINING));
		hit(HitsplatID.HEAL, 5);
		assertTrue(overlay.isVisible());

		hit(HitsplatID.DAMAGE_ME, 5);
		assertFalse(overlay.isVisible());
		assertFalse(tick());
	}

	@Test
	public void damageFromAChosenMonsterDoesNotClear()
	{
		fight("Gemstone Crab");
		assertTrue(tick());
		hit(HitsplatID.DAMAGE_ME, 1);
		assertTrue(overlay.isVisible());
		assertTrue(tick());
	}

	@Test
	public void raidsAndSkillingBossesStayClear()
	{
		varbit(VarbitID.TOB_CLIENT_PARTYSTATUS, 2);
		assertFalse(darkWhile(MINING));
		varbit(VarbitID.TOB_CLIENT_PARTYSTATUS, 1);
		assertTrue(darkWhile(MINING));

		varbit(VarbitID.PLAYER_IN_GAUNTLET, 1);
		assertFalse(darkWhile(MINING));
		varbit(VarbitID.PLAYER_IN_GAUNTLET, 0);

		standAt((12126 >> 8) * 64 + 20, (12126 & 0xff) * 64 + 20);
		tick();
		assertFalse("Zalcano", darkWhile(MINING));
	}

	@Test
	public void combatMatchesNamesAndIds()
	{
		when(config.monsterNames()).thenReturn("Vyrewatch*, , sand crab");
		when(config.monsterIds()).thenReturn("42, oops, 43");
		plugin.onConfigChanged(configEvent());

		fight("Vyrewatch Sentinel");
		assertTrue(tick());

		plugin.onConfigChanged(configEvent());
		fight("<col=ff9040>Sand\u00A0Crab</col>");
		assertTrue(tick());

		plugin.onConfigChanged(configEvent());
		fight("Goblin");
		assertFalse(tick());
		fight("");
		assertFalse(tick());

		NPC byId = fight("Goblin");
		when(byId.getId()).thenReturn(43);
		assertTrue(tick());
	}

	@Test
	public void combatClearsAtLowHealth()
	{
		fight("Gemstone Crab");
		assertTrue(tick());
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(30);
		assertFalse(tick());
	}

	@Test
	public void lowLevelAccountsStillGetCombatBlackout()
	{
		fight("Gemstone Crab");
		when(client.getRealSkillLevel(Skill.HITPOINTS)).thenReturn(20);
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(20);
		assertTrue(tick());
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(10);
		assertFalse(tick());
	}

	@Test
	public void lowPrayerClearsEvenBeforeAnyPrayerIsUsed()
	{
		fight("Gemstone Crab");
		assertTrue(tick());
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(5);
		assertFalse(tick());
	}

	@Test
	public void damageThatIsPartOfTheActivityStaysDark()
	{
		assertTrue(darkWhile(MINING));
		hit(HitsplatID.POISON, 4);
		hit(HitsplatID.DISEASE, 2);
		assertTrue(overlay.isVisible());

		click("Pickpocket");
		assertTrue(darkWhile(AnimationID.HUMAN_PICKPOCKET));
		hit(HitsplatID.DAMAGE_ME, 3);
		assertTrue(tick());

		click("Chop");
		hit(HitsplatID.DAMAGE_ME, 3);
		assertFalse(tick());

		state(GameState.HOPPING);
		standAt(1630, 3980); // Wintertodt
		assertTrue(darkWhile(MINING));
		hit(HitsplatID.DAMAGE_ME, 3);
		assertTrue(tick());
	}

	@Test
	public void relogDoesNotStartDark()
	{
		fight("Gemstone Crab");
		assertTrue(tick());
		state(GameState.HOPPING);
		assertFalse(overlay.isVisible());
		when(player.getInteracting()).thenReturn(null);
		state(GameState.LOGGED_IN);
		assertFalse(tick());
	}

	@Test
	public void restartingThePluginForgetsTheOldActivity()
	{
		assertTrue(darkWhile(MINING));
		plugin.shutDown();
		assertFalse(overlay.isVisible());
		animate(-1);
		plugin.startUp();
		assertFalse(tick());
	}

	@Test
	public void bankingClears()
	{
		assertTrue(darkWhile(MINING));
		when(client.getWidget(InterfaceID.Bankmain.INFINITE)).thenReturn(mock(Widget.class));
		assertFalse(tick());
	}

	@Test
	public void screenshotsAreClean()
	{
		assertTrue(darkWhile(MINING));
		message(ChatMessageType.GAMEMESSAGE, "Congratulations, you've just advanced your Mining level. You are now level 50.");
		assertFalse(overlay.isVisible());

		tick();
		tick();
		assertTrue(tick());
		when(client.getVarcStrValue(VarClientID.NOTIFICATION_TITLE)).thenReturn("Combat Task Completed!");
		plugin.onScriptPreFired(new ScriptPreFired(ScriptID.NOTIFICATION_START));
		plugin.onScriptPreFired(new ScriptPreFired(ScriptID.NOTIFICATION_DELAY));
		assertFalse(overlay.isVisible());
	}

	@Test
	public void dropsOnlyClearWhenThePlayerScreenshotsThem()
	{
		String drop = "<col=ef1020>Valuable drop: Uncut onyx (2,000,000 coins)</col>";
		assertTrue(darkWhile(MINING));
		message(ChatMessageType.GAMEMESSAGE, drop);
		assertTrue(overlay.isVisible());
		when(configManager.getConfiguration("screenshot", "valuableDrop")).thenReturn("true");
		message(ChatMessageType.GAMEMESSAGE, drop);
		assertFalse(overlay.isVisible());
	}

	@Test
	public void pauseHotkeyStopsAndResumes()
	{
		assertTrue(darkWhile(MINING));
		pressPause();
		assertFalse(overlay.isVisible());
		assertFalse(tick());
		verify(client).addChatMessage(any(), any(), any(), any());
		pressPause();
		assertTrue(tick());
	}

	@Test
	public void blackoutHotkeyWaitsForATrade()
	{
		pressBlackout();
		assertTrue(overlay.isVisible());
		for (int i = 0; i < 50; i++)
		{
			assertTrue(tick());
		}
		message(ChatMessageType.TRADEREQ, "Zezima wishes to trade with you.");
		assertFalse(overlay.isVisible());
		assertFalse(tick());
	}

	@Test
	public void blackoutHotkeyRefusesInTheWilderness()
	{
		varbit(VarbitID.INSIDE_WILDERNESS, 1);
		pressBlackout();
		assertFalse(overlay.isVisible());
		assertFalse(tick());
	}

	@Test
	public void sharedPickupAnimationNeedsTheRightClick()
	{
		click("Steal-from");
		click("Examine");
		assertTrue(darkWhile(AnimationID.HUMAN_PICKUPTABLE));
		click("Search");
		assertFalse(darkWhile(AnimationID.HUMAN_PICKUPTABLE));

		ItemContainer inventory = mock(ItemContainer.class);
		when(inventory.contains(ItemID.AMMO_MOULD)).thenReturn(true);
		when(client.getItemContainer(InventoryID.INV)).thenReturn(inventory);
		click("Bury");
		assertFalse("Burying bones with a mould", darkWhile(AnimationID.HUMAN_PICKUPFLOOR));
		click("Make");
		assertTrue("Casting cannonballs", darkWhile(AnimationID.HUMAN_PICKUPFLOOR));
	}

	@Test
	public void bakePieIsNotConfusedWithNpcContact()
	{
		when(config.bakePie()).thenReturn(true);
		assertFalse(darkWhile(AnimationID.LUNAR_HUMAN_MAGIC_SUMMON2));
		when(player.hasSpotAnim(SpotanimID.QUEST_LUNAR_BAKEPIE_SPOTANIM)).thenReturn(true);
		assertTrue(darkWhile(AnimationID.LUNAR_HUMAN_MAGIC_SUMMON2));
	}

	@Test
	public void houseIsRecognisedFromAnotherFloorAndScannedOnce()
	{
		GameObject portal = mock(GameObject.class);
		when(portal.getId()).thenReturn(ObjectID.POH_EXIT_PORTAL);
		Tile tile = mock(Tile.class);
		when(tile.getGameObjects()).thenReturn(new GameObject[]{null, portal});
		Tile[][][] tiles = new Tile[4][104][104];
		tiles[1][60][60] = tile;
		Scene scene = mock(Scene.class);
		when(scene.getTiles()).thenReturn(tiles);
		when(worldView.isInstance()).thenReturn(true);
		when(worldView.getScene()).thenReturn(scene);
		when(worldView.getInstanceTemplateChunks()).thenReturn(new int[4][13][13]);

		assertFalse(darkWhile(MINING));
		assertFalse(tick());
		verify(worldView, times(1)).getScene();
		assertTrue("Altars count inside a house", darkWhile(AnimationID.HUMAN_BONE_SACRIFICE));
		assertTrue("So do tablets", darkWhile(AnimationID.POH_CREATE_MAGIC_TABLET));

		when(config.enableInPOH()).thenReturn(true);
		assertTrue(darkWhile(MINING));
	}

	@Test
	public void playersCanAddAndIgnoreAnimations()
	{
		assertFalse(darkWhile(777));
		when(config.extraAnimationIds()).thenReturn("777, abc");
		assertTrue(darkWhile(777));
		when(config.ignoredAnimationIds()).thenReturn("777 " + MINING);
		assertFalse(darkWhile(777));
		assertFalse(darkWhile(MINING));
	}

	@Test
	public void levelUpTextIsRecognised()
	{
		assertTrue(ScreenshotTriggers.isLevelUpText("Your Hunter level is now 50."));
		assertTrue(ScreenshotTriggers.isLevelUpText("Your Hitpoints are now 99."));
		assertFalse(ScreenshotTriggers.isLevelUpText("You can't carry any more logs."));
		assertFalse(ScreenshotTriggers.isLevelUpText(null));
		assertFalse(ScreenshotTriggers.isDefaultMessage("You catch a shark."));
	}

	@Test
	public void thresholdsAreCappedForLowLevels()
	{
		assertEquals(7, CombatDetector.effectiveThreshold(30, 10));
		assertEquals(30, CombatDetector.effectiveThreshold(30, 31));
	}

	/** Every switch must both work and be the only thing that controls its activity. */
	@Test
	public void eachSwitchControlsItsActivity()
	{
		varbit(VarbitID.SPELLBOOK, 2);
		Map<Function<DistractionReducerConfig, Boolean>, int[]> switches = new HashMap<>();
		switches.put(DistractionReducerConfig::woodcutting, new int[]{AnimationID.HUMAN_WOODCUTTING_DRAGON_AXE,
			AnimationID.HUMAN_PICKUPTABLE_WALKMERGE_NOHELD});
		switches.put(DistractionReducerConfig::fishing, new int[]{AnimationID.HUMAN_LOBSTER, AnimationID.HUMAN_HARPOON_CRYSTAL});
		switches.put(DistractionReducerConfig::mining, new int[]{MINING, AnimationID.PICKAXE_POWER_SWING_DRAGON});
		switches.put(DistractionReducerConfig::cooking, new int[]{AnimationID.HUMAN_COOKING, AnimationID.HUMAN_FIRECOOKING,
			AnimationID.HUMAN_MAKE_WINE, AnimationID.BRUT_HUMAN_KNIFEUSE, AnimationID.INFERNALEEL_BREAK});
		switches.put(DistractionReducerConfig::herblore, new int[]{AnimationID.HUMAN_HERBING_VIAL});
		switches.put(DistractionReducerConfig::crafting, new int[]{AnimationID.HUMAN_GLASSBLOWING});
		switches.put(DistractionReducerConfig::fletching, new int[]{AnimationID.HUMAN_FLETCHING});
		switches.put(DistractionReducerConfig::smithing, new int[]{AnimationID.HUMAN_SMITHING, AnimationID.HUMAN_FURNACE});
		switches.put(DistractionReducerConfig::firemaking, new int[]{AnimationID.FORESTRY_CAMPFIRE_BURNING_LOGS});
		switches.put(DistractionReducerConfig::magic, new int[]{AnimationID.HUMAN_CASTCHARGEORB,
			AnimationID.HUMAN_CASTSUPERHEATITEM, AnimationID.POH_CREATE_MAGIC_TABLET,
			AnimationID.DREAM_PLAYER_MAKE_PLANK_SPELL});
		switches.put(DistractionReducerConfig::stringJewelry, new int[]{AnimationID.LUNAR_HUMAN_MAGIC_SUMMON1});
		switches.put(DistractionReducerConfig::boneOffering, new int[]{AnimationID.HUMAN_BONE_SACRIFICE,
			AnimationID.HUMAN_PRAY_BLESSED_BONE_SHARDS_01});
		switches.put(DistractionReducerConfig::thieving, new int[]{AnimationID.HUMAN_PICKPOCKET});
		switches.put(DistractionReducerConfig::sailing, new int[]{AnimationID.SAILING_HUMAN_SALVAGE_HOOK_KANDARIN_1X3_IDLE01});
		switches.put(DistractionReducerConfig::sailingSorting, new int[]{AnimationID.SAILING_HUMAN_SALVAGE_HOOK_KANDARIN_1X3_INTERACT01});
		switches.put(DistractionReducerConfig::sailingTrawling, new int[]{AnimationID.SAILING_HUMAN_TRAWLING_NET_KANDARIN_2X5_IDLE01});

		switches.forEach((setting, animations) ->
		{
			for (int animation : animations)
			{
				when(setting.apply(config)).thenReturn(true);
				assertTrue("On: animation " + animation, darkWhile(animation));
				when(setting.apply(config)).thenReturn(false);
				assertFalse("Off: animation " + animation, darkWhile(animation));
				when(setting.apply(config)).thenReturn(true);
			}
		});
	}

	@Test
	public void blockedHitsAlsoClear()
	{
		assertTrue(darkWhile(MINING));
		hit(HitsplatID.BLOCK_ME, 0);
		assertFalse(overlay.isVisible());
		assertFalse(tick());
	}

	@Test
	public void boatDamageClears()
	{
		varbit(VarbitID.SAILING_SIDEPANEL_BOAT_HP, 100);
		assertTrue(darkWhile(MINING));
		assertTrue(tick());
		varbit(VarbitID.SAILING_SIDEPANEL_BOAT_HP, 90);
		for (int i = 0; i < 4; i++)
		{
			assertFalse(tick());
		}
		assertTrue(tick());
		varbit(VarbitID.SAILING_SIDEPANEL_BOAT_HP, 95);
		assertTrue(tick());
		when(config.clearOnDamage()).thenReturn(false);
		varbit(VarbitID.SAILING_SIDEPANEL_BOAT_HP, 50);
		assertTrue(tick());
	}

	@Test
	public void staysClearWhileDying()
	{
		fight("Gemstone Crab");
		assertTrue(tick());
		when(player.isDead()).thenReturn(true);
		assertFalse(tick());
		assertFalse(tick());
	}

	@Test
	public void fletchingDuringAnotherFightStaysClear()
	{
		assertTrue(darkWhile(AnimationID.HUMAN_FLETCHING));
		NPC boss = fight("Vorkath");
		when(boss.getCombatLevel()).thenReturn(732);
		assertFalse(darkWhile(AnimationID.HUMAN_FLETCHING));
		assertTrue(darkWhile(AnimationID.HUMAN_PICKPOCKET));
	}

	@Test
	public void rewardChestsClearForTheirScreenshot()
	{
		assertTrue(darkWhile(MINING));
		loadWidget(InterfaceID.BARROWS_REWARD);
		assertFalse(overlay.isVisible());
	}

	@Test
	public void spellsNeedTheirSpellbook()
	{
		when(config.stringJewelry()).thenReturn(true);
		varbit(VarbitID.SPELLBOOK, 0);
		assertTrue(darkWhile(AnimationID.HUMAN_CAST_ENCHANTRING));
		assertFalse(darkWhile(AnimationID.LUNAR_HUMAN_MAGIC_SUMMON1));
		varbit(VarbitID.SPELLBOOK, 2);
		assertFalse(darkWhile(AnimationID.HUMAN_CAST_ENCHANTRING));
	}

	@Test
	public void dangerousRegionsStayClear()
	{
		for (int region : new int[]{12132, 12126, 14160, 15698, 15700, 14162, 14164, 15186, 15188, 14674, 14676,
			15184, 15696, 14672, 16214, 16215, 16216, 16472, 16474, 16726, 16727, 16728})
		{
			standAt((region >> 8) * 64 + 20, (region & 0xff) * 64 + 20);
			tick();
			assertFalse("Region " + region, darkWhile(MINING));
		}
	}

	@Test
	public void chambersOfXericIsClearInsideButNotInTheLobby()
	{
		varbit(VarbitID.RAIDS_CLIENT_INDUNGEON, 1);
		assertTrue(darkWhile(MINING));
		when(worldView.isInstance()).thenReturn(true);
		when(worldView.getInstanceTemplateChunks()).thenReturn(new int[4][13][13]);
		assertFalse(darkWhile(MINING));
	}

	@Test
	public void pvpAreasOutsideTheWildernessCountToo()
	{
		varbit(VarbitID.PVP_AREA_CLIENT, 1);
		assertFalse(darkWhile(MINING));
	}

	@Test
	public void interfacesThatNeedThePlayerClear()
	{
		for (int component : new int[]{InterfaceID.BankDepositbox.UNIVERSE, InterfaceID.BankpinKeypad.UNIVERSE,
			InterfaceID.SharedBank.INFINITE, InterfaceID.SeedVault.INFINITY, InterfaceID.GeOffers.UNIVERSE,
			InterfaceID.GeCollect.UNIVERSE, InterfaceID.Shopmain.UNIVERSE, InterfaceID.Trademain.WHOLESCREEN,
			InterfaceID.Tradeconfirm.ROOT_RECT0, InterfaceID.SailingBoatCargohold.UNIVERSE,
			InterfaceID.BankDepositImp.UNIVERSE})
		{
			state(GameState.HOPPING);
			animate(MINING);
			assertTrue(tick());
			when(client.getWidget(component)).thenReturn(mock(Widget.class));
			assertFalse("Component " + component, tick());
			when(client.getWidget(component)).thenReturn(null);
		}
	}

	@Test
	public void screenshotWindowsAndSwitch()
	{
		for (int group : new int[]{InterfaceID.LEVELUP_DISPLAY, InterfaceID.QUESTSCROLL, InterfaceID.TRAIL_REWARDSCREEN})
		{
			state(GameState.HOPPING);
			assertTrue(darkWhile(MINING));
			loadWidget(group);
			assertFalse(overlay.isVisible());
		}

		state(GameState.HOPPING);
		assertTrue(darkWhile(MINING));
		Widget text = mock(Widget.class);
		when(text.getText()).thenReturn("Your Hunter level is now 50.");
		when(client.getWidget(InterfaceID.Objectbox.TEXT)).thenReturn(text);
		loadWidget(InterfaceID.OBJECTBOX);
		assertFalse(tick());

		when(config.hideOverlayForScreenshots()).thenReturn(false);
		state(GameState.HOPPING);
		assertTrue(darkWhile(MINING));
		loadWidget(InterfaceID.LEVELUP_DISPLAY);
		assertTrue(overlay.isVisible());
	}

	private void loadWidget(int group)
	{
		WidgetLoaded event = new WidgetLoaded();
		event.setGroupId(group);
		plugin.onWidgetLoaded(event);
	}

	@Test
	public void screenshotMessages()
	{
		assertTrue(ScreenshotTriggers.isDefaultMessage("You have a funny feeling like you're being followed."));
		assertTrue(ScreenshotTriggers.isDefaultMessage("New item added to your collection log: Heron"));
		assertTrue(ScreenshotTriggers.isDefaultMessage("Congratulations, you've completed a hard combat task: <col=06600c>Whack-a-Mole</col>"));
		assertTrue(ScreenshotTriggers.isPopupTitle("Collection log"));
		assertTrue(ScreenshotTriggers.isPopupTitle("League Task Complete!"));
		assertFalse(ScreenshotTriggers.isPopupTitle("Notice board"));
		when(configManager.getConfiguration("screenshot", "boss")).thenReturn("true");
		assertTrue(new ScreenshotTriggers(configManager).matchesMessage("Your Zulrah kill count is: <col=ff0000>12</col>."));
	}

	@Test
	public void combatSettingsAreRespected()
	{
		fight("Gemstone Crab");
		when(config.enableCombatBlackout()).thenReturn(false);
		assertFalse(tick());
		when(config.enableCombatBlackout()).thenReturn(true);
		assertTrue(tick());

		when(client.getVarpValue(VarPlayerID.PRAYER0)).thenReturn(1);
		when(client.getBoostedSkillLevel(Skill.HITPOINTS)).thenReturn(5);
		when(client.getBoostedSkillLevel(Skill.PRAYER)).thenReturn(5);
		assertFalse(tick());
		when(config.enableHealthOverride()).thenReturn(false);
		assertFalse(tick());
		when(config.enablePrayerOverride()).thenReturn(false);
		assertTrue(tick());

		when(config.requireActivePrayer()).thenReturn(true);
		assertTrue(tick());
		when(client.getVarpValue(VarPlayerID.PRAYER0)).thenReturn(0);
		assertFalse(tick());
	}

	@Test
	public void delaysComeFromTheSettings()
	{
		when(config.restoreDelay()).thenReturn(1);
		assertTrue(darkWhile(MINING));
		animate(-1);
		assertFalse(tick());

		when(config.combatRestoreDelay()).thenReturn(2);
		fight("Gemstone Crab");
		assertTrue(tick());
		when(player.getInteracting()).thenReturn(null);
		assertTrue(tick());
		assertFalse(tick());
	}

	@Test
	public void switchingTargetToAnUnlistedMonsterClears()
	{
		fight("Gemstone Crab");
		assertTrue(tick());
		NPC other = fight("Abyssal demon");
		assertTrue("Talking to someone harmless is not a new fight", tick());
		when(other.getCombatLevel()).thenReturn(124);
		assertFalse(tick());
	}

	@Test
	public void damageSwitchIsRespected()
	{
		when(config.clearOnDamage()).thenReturn(false);
		assertTrue(darkWhile(MINING));
		hit(HitsplatID.DAMAGE_ME, 5);
		assertTrue(tick());
	}

	@Test
	public void dyingLoggingOutAndMissingPlayerClear()
	{
		assertTrue(darkWhile(MINING));
		plugin.onActorDeath(new ActorDeath(player));
		assertFalse(overlay.isVisible());

		for (GameState gameState : new GameState[]{GameState.LOGIN_SCREEN, GameState.CONNECTION_LOST})
		{
			assertTrue(darkWhile(MINING));
			state(gameState);
			assertFalse(overlay.isVisible());
		}

		assertTrue(darkWhile(MINING));
		when(client.getLocalPlayer()).thenReturn(null);
		assertFalse(tick());
	}

	@Test
	public void aFailureLeavesTheScreenClear()
	{
		assertTrue(darkWhile(MINING));
		when(player.getAnimation()).thenThrow(new IllegalStateException());
		assertThrows(IllegalStateException.class, this::tick);
		assertFalse(overlay.isVisible());
	}

	@Test
	public void changingTheColorDoesNotInterrupt()
	{
		when(config.activationDelay()).thenReturn(3);
		animate(MINING);
		tick();
		tick();
		assertTrue(tick());
		ConfigChanged event = configEvent();
		event.setKey("overlayColor");
		plugin.onConfigChanged(event);
		assertTrue(tick());
	}

	@Test
	public void maniacalMonkeyTrapsDarken()
	{
		GameObject trap = mock(GameObject.class);
		Tile tile = mock(Tile.class);
		when(tile.getGameObjects()).thenReturn(new GameObject[]{trap});
		Tile[][][] tiles = new Tile[4][104][104];
		tiles[0][52][50] = tile;
		Scene scene = mock(Scene.class);
		when(scene.getTiles()).thenReturn(tiles);
		when(worldView.getScene()).thenReturn(scene);

		when(trap.getId()).thenReturn(ObjectID.HUNTING_MONKEYTRAP_UNSET);
		standAt((11662 >> 8) * 64 + 20, (11662 & 0xff) * 64 + 20);
		tick();
		assertFalse(tick());
		when(trap.getId()).thenReturn(ObjectID.HUNTING_MONKEYTRAP_SET);
		assertTrue(tick());
	}

	@Test
	public void leavingAHouseIsNoticedAfterLoading()
	{
		Scene empty = mock(Scene.class);
		when(empty.getTiles()).thenReturn(new Tile[4][104][104]);
		when(worldView.isInstance()).thenReturn(true);
		when(worldView.getScene()).thenReturn(empty);
		when(worldView.getInstanceTemplateChunks()).thenReturn(new int[4][13][13]);
		assertTrue(darkWhile(MINING));
		tick();
		state(GameState.LOADING);
		tick();
		verify(worldView, times(2)).getScene();
	}

	@Test
	public void addsAndRemovesItselfFromRuneLite()
	{
		verify(overlayManager).add(overlay);
		plugin.shutDown();
		verify(overlayManager).remove(overlay);
		verify(keyManager, times(2)).unregisterKeyListener(any());
		assertEquals(OverlayLayer.ALWAYS_ON_TOP, overlay.getLayer());
	}
}
